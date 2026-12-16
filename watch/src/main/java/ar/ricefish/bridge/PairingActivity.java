package ar.ricefish.bridge;
import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.*;
import android.provider.Settings;
import android.widget.*;

/** Explicit, time-limited ANCS solicitation. The OS handles bonding. */
@SuppressLint("MissingPermission")
public final class PairingActivity extends Activity {
    private BluetoothLeAdvertiser advertiser;
    private TextView status;
    private final Handler main=new Handler(Looper.getMainLooper());
    private boolean active;
    private final Runnable expiry=()->{stop();status.setText("Ventana de vinculación finalizada");};
    private final AdvertiseCallback callback=new AdvertiseCallback(){
        @Override public void onStartSuccess(AdvertiseSettings s){if(active)status.setText("Buscá el reloj desde Bluetooth del iPhone. Confirmá el vínculo si aparece.");}
        @Override public void onStartFailure(int error){if(active){active=false;status.setText("Publicidad no disponible: "+error);}}
    };
    @Override public void onCreate(Bundle state){
        super.onCreate(state);LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(WatchUi.dp(this,14),WatchUi.dp(this,8),WatchUi.dp(this,14),WatchUi.dp(this,14));ScrollView scroll=new ScrollView(this);scroll.addView(body);setContentView(scroll);
        body.addView(WatchUi.heading(this,"Bluetooth"));
        status=WatchUi.text(this,"Vinculación experimental",13,WatchUi.MUTED);WatchUi.add(body,status);
        WatchUi.add(body,WatchUi.action(this,"Buscar iPhone (60 s)",0xff145c9e,this::request));
        WatchUi.add(body,WatchUi.action(this,"Ajustes Bluetooth",WatchUi.CARD,()->{try{startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));}catch(android.content.ActivityNotFoundException ex){status.setText("Ajustes no disponibles");}}));
    }
    private void request(){
        if(Build.VERSION.SDK_INT<29){status.setText("Requiere Android 10 o superior");return;}
        if(Build.VERSION.SDK_INT>=31&&(checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)){
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_ADVERTISE,Manifest.permission.BLUETOOTH_CONNECT},2);return;
        }start();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==2&&g.length==2&&g[0]==PackageManager.PERMISSION_GRANTED&&g[1]==PackageManager.PERMISSION_GRANTED)start();}
    private void start(){
        stop();
        try{
            BluetoothAdapter a=getSystemService(BluetoothManager.class).getAdapter();
            if(a==null||!a.isEnabled()||(advertiser=a.getBluetoothLeAdvertiser())==null){status.setText("BLE no disponible");return;}
            AdvertiseData payload=new AdvertiseData.Builder().addServiceSolicitationUuid(new ParcelUuid(Ancs.SERVICE)).build();
            AdvertiseSettings settings=new AdvertiseSettings.Builder().setConnectable(true).setTimeout(60000).setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_POWER).build();
            active=true;advertiser.startAdvertising(settings,payload,callback);main.postDelayed(expiry,60000);
        }catch(SecurityException|IllegalArgumentException ex){stop();status.setText("No se pudo iniciar la publicidad BLE");}
    }
    private void stop(){active=false;main.removeCallbacks(expiry);if(advertiser!=null){try{advertiser.stopAdvertising(callback);}catch(SecurityException ignored){}advertiser=null;}}
    @Override protected void onStop(){stop();super.onStop();}
}