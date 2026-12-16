package ar.ricefish.bridge;
import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.widget.*;
import java.util.*;

/** Explicit media-only HID session. No keyboard reports or background commands. */
@SuppressLint("MissingPermission")
public final class MediaActivity extends Activity {
    private BluetoothAdapter adapter;private BluetoothHidDevice hid;private BluetoothDevice recipient;
    private boolean visible,registered,connected,busy;
    private final Handler main=new Handler(Looper.getMainLooper());
    private TextView status;private LinearLayout devices,controls;
    private final List<Button> keys=new ArrayList<>();
    private final Runnable timeout=()->{stop();status.setText("El iPhone no confirmó el perfil HID.");};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        ScrollView scroll=new ScrollView(this);LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(WatchUi.dp(this,14),WatchUi.dp(this,8),WatchUi.dp(this,14),WatchUi.dp(this,14));scroll.addView(body);setContentView(scroll);
        body.addView(WatchUi.heading(this,"En reproducción"));
        status=WatchUi.text(this,"Elegí el iPhone",13,WatchUi.MUTED);WatchUi.add(body,status);
        devices=new LinearLayout(this);devices.setOrientation(1);body.addView(devices);
        controls=new LinearLayout(this);controls.setOrientation(1);body.addView(controls);
        String[] labels={"Reproducir / pausar","Siguiente","Anterior","Subir volumen","Bajar volumen"};
        for(MediaReport.Button key:MediaReport.Button.values()){
            Button button=WatchUi.action(this,labels[key.ordinal()],key==MediaReport.Button.PLAY_PAUSE?0xff3a3a3e:WatchUi.CARD,()->send(key));button.setEnabled(false);button.setAlpha(.4f);WatchUi.add(controls,button);keys.add(button);
        }
        WatchUi.add(body,WatchUi.action(this,"Desconectar",0xff572020,()->{stop();status.setText("Desconectado");}));
    }
    @Override protected void onStart(){
        super.onStart();visible=true;
        if(Build.VERSION.SDK_INT<28){status.setText("Perfil HID requiere Android 9+");return;}
        if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},9);else list();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==9&&visible&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)list();}
    private void list(){
        adapter=getSystemService(BluetoothManager.class).getAdapter();devices.removeAllViews();
        if(adapter==null||!adapter.isEnabled()){status.setText("Activá Bluetooth");return;}
        for(BluetoothDevice d:adapter.getBondedDevices()){
            WatchUi.add(devices,WatchUi.action(this,d.getName()==null?"Dispositivo vinculado":d.getName(),WatchUi.CARD,()->open(d)));
        }
    }
    private void open(BluetoothDevice d){
        stop();
        try{
            if(d.getBondState()!=BluetoothDevice.BOND_BONDED)return;
            recipient=d;status.setText("Solicitando perfil HID…");
            if(!adapter.getProfileProxy(this,listener,BluetoothProfile.HID_DEVICE)){stop();status.setText("Perfil HID no soportado");return;}
            main.postDelayed(timeout,20000);
        }catch(SecurityException e){stop();status.setText("Permiso Bluetooth requerido");}
    }
    private final BluetoothProfile.ServiceListener listener=new BluetoothProfile.ServiceListener(){
        @Override public void onServiceConnected(int profile,BluetoothProfile proxy){
            if(profile!=BluetoothProfile.HID_DEVICE)return;
            if(!visible||recipient==null){adapter.closeProfileProxy(profile,proxy);return;}
            hid=(BluetoothHidDevice)proxy;
            try{
                BluetoothHidDeviceAppSdpSettings sdp=new BluetoothHidDeviceAppSdpSettings("Ricefish media","Consumer media control","RicefishOS",BluetoothHidDevice.SUBCLASS2_REMOTE_CONTROL,MediaReport.descriptor());
                if(!hid.registerApp(sdp,null,null,getMainExecutor(),callback)){stop();status.setText("El sistema rechazó el perfil HID");}
            }catch(SecurityException e){stop();status.setText("Perfil HID no disponible");}
        }
        @Override public void onServiceDisconnected(int profile){if(profile==BluetoothProfile.HID_DEVICE){hid=null;registered=false;connected=false;refresh();status.setText("Perfil desconectado");}}
    };
    private final BluetoothHidDevice.Callback callback=new BluetoothHidDevice.Callback(){
        @Override public void onAppStatusChanged(BluetoothDevice plugged,boolean ok){
            if(!visible||hid==null||recipient==null)return;registered=ok;
            try{
                if(!ok){stop();status.setText("Registro HID rechazado");return;}
                if(plugged!=null&&!plugged.equals(recipient))hid.disconnect(plugged);
                if(hid.getConnectionState(recipient)==BluetoothProfile.STATE_CONNECTED){connected=true;main.removeCallbacks(timeout);refresh();status.setText("Control listo");}
                else if(!hid.connect(recipient))status.setText("Confirmá el accesorio desde Bluetooth del iPhone.");
            }catch(SecurityException e){stop();status.setText("Permiso revocado");}
        }
        @Override public void onConnectionStateChanged(BluetoothDevice d,int state){
            if(!visible||hid==null||recipient==null)return;
            if(!d.equals(recipient)){if(state==BluetoothProfile.STATE_CONNECTED)try{hid.disconnect(d);}catch(SecurityException ignored){}return;}
            connected=state==BluetoothProfile.STATE_CONNECTED;refresh();
            if(connected){main.removeCallbacks(timeout);status.setText("Control listo");}
            else status.setText("Control no conectado");
        }
    };
    private void refresh(){for(Button b:keys){boolean enabled=visible&&registered&&connected&&!busy;b.setEnabled(enabled);b.setAlpha(enabled?1f:.4f);}}
    private void send(MediaReport.Button key){
        if(!visible||!connected||!registered||busy||hid==null||recipient==null)return;
        try{
            busy=true;refresh();
            if(!hid.sendReport(recipient,MediaReport.ID,MediaReport.press(key))){busy=false;refresh();status.setText("Comando rechazado");return;}
            main.postDelayed(()->{
                if(hid!=null&&recipient!=null)try{
                    if(!hid.sendReport(recipient,MediaReport.ID,MediaReport.release())){stop();status.setText("No se confirmó la liberación HID");return;}
                }catch(SecurityException ignored){stop();return;}
                busy=false;refresh();
            },80);
        }catch(SecurityException e){stop();status.setText("Permiso revocado");}
    }
    private void stop(){
        main.removeCallbacksAndMessages(null);BluetoothHidDevice old=hid;BluetoothDevice d=recipient;hid=null;recipient=null;
        registered=false;connected=false;busy=false;refresh();
        if(old!=null){
            try{if(d!=null){old.sendReport(d,MediaReport.ID,MediaReport.release());old.disconnect(d);}old.unregisterApp();}catch(SecurityException ignored){}
            if(adapter!=null)try{adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE,old);}catch(SecurityException ignored){}
        }
    }
    @Override protected void onStop(){visible=false;stop();super.onStop();}
}
