package ar.ricefish.bridge;
import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.*;
import android.os.*;
import java.util.UUID;

/** Read-only diagnostic; no hidden Bluetooth APIs or forced SCO routing. */
@SuppressLint("MissingPermission")
public final class CallAudioActivity extends TravelScreen {
    private static final UUID AG=UUID.fromString("0000111f-0000-1000-8000-00805f9b34fb");
    @Override public void onCreate(Bundle b){super.onCreate(b);render();}
    private void render(){
        page("Audio de llamadas",true);
        AudioManager audio=getSystemService(AudioManager.class);
        boolean mic=getPackageManager().hasSystemFeature(PackageManager.FEATURE_MICROPHONE),speaker=false;
        if(audio!=null)for(AudioDeviceInfo device:audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS))if(device.getType()==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)speaker=true;
        text("Micrófono declarado: "+(mic?"sí":"no"),14,WatchUi.INK);text("Altavoz detectado: "+(speaker?"sí":"no"),14,WatchUi.INK);
        text("Perfil local HFP manos libres: sin verificar. ANCS no transporta audio.",13,WatchUi.MUTED);
        if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){
            action("Permitir diagnóstico Bluetooth",()->requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},31));
        }else try{
            BluetoothManager manager=getSystemService(BluetoothManager.class);BluetoothAdapter adapter=manager==null?null:manager.getAdapter();
            if(adapter==null||!adapter.isEnabled())text("Bluetooth apagado o no disponible",12,WatchUi.MUTED);
            else for(BluetoothDevice d:adapter.getBondedDevices()){
                ParcelUuid[] uuids=d.getUuids();boolean advertised=false;
                if(uuids!=null)for(ParcelUuid uuid:uuids)if(AG.equals(uuid.getUuid()))advertised=true;
                text((d.getName()==null?"Dispositivo vinculado":d.getName())+" · HFP Audio Gateway: "+(advertised?"anunciado":"no consta en caché"),12,WatchUi.INK);
            }
        }catch(SecurityException e){text("Permiso no disponible",12,WatchUi.MUTED);}
        action("Ajustes Bluetooth originales",()->{try{startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS));}catch(ActivityNotFoundException e){error("Ajustes no disponibles");}});
        action("Actualizar diagnóstico",this::render);
        text("Durante una llamada de prueba, elegí el reloj como salida desde el iPhone si aparece. No se fuerza ni captura audio. El perfil manos libres depende del firmware y requiere prueba física.",11,WatchUi.MUTED);
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==31)render();}
}
