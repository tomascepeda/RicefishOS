package ar.ricefish.bridge;
import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.view.WindowManager;
import android.widget.*;

@SuppressLint("MissingPermission")
public final class MainActivity extends Activity {
    private final Handler main=new Handler(Looper.getMainLooper());
    private BridgeService bridge;
    private boolean bound,started;
    private TextView status,events;
    private LinearLayout devices;
    private Switch background,preview,alerts;
    private final Runnable refresh=new Runnable(){public void run(){
        if(!started)return;
        if(bridge!=null){status.setText(bridge.state());events.setText(bridge.events());}
        main.postDelayed(this,750);
    }};
    private final ServiceConnection connection=new ServiceConnection(){
        public void onServiceConnected(ComponentName n,IBinder b){
            if(!started)return;
            bridge=((BridgeService.LocalBinder)b).service();bridge.setVisible(true);
            background.setChecked(bridge.isBackground());alerts.setChecked(bridge.isAlerts());preview.setChecked(false);
        }
        public void onServiceDisconnected(ComponentName n){bridge=null;status.setText("Servicio desconectado");}
    };
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this);LinearLayout body=new LinearLayout(this);
        body.setOrientation(1);body.setPadding(18,18,18,18);scroll.addView(body);setContentView(scroll);
        status=new TextView(this);events=new TextView(this);body.addView(status);
        background=new Switch(this);background.setText("Mantener conexión");body.addView(background);
        background.setOnCheckedChangeListener((v,on)->{if(bridge!=null)bridge.setBackground(on);});
        alerts=new Switch(this);alerts.setText("Avisos en segundo plano");body.addView(alerts);
        alerts.setOnCheckedChangeListener((v,on)->{if(bridge!=null)bridge.setAlerts(on);});
        preview=new Switch(this);preview.setText("Texto privado (solo aquí)");body.addView(preview);
        preview.setOnCheckedChangeListener((v,on)->{if(bridge!=null)bridge.setPreview(on);});
        Button disconnect=new Button(this);disconnect.setText("Desconectar");body.addView(disconnect);
        disconnect.setOnClickListener(v->{if(bridge!=null)bridge.stopSession();preview.setChecked(false);background.setChecked(false);alerts.setChecked(false);});
        Button pair=new Button(this);pair.setText("Vincular / Bluetooth");body.addView(pair);
        pair.setOnClickListener(v->startActivity(new Intent(this,PairingActivity.class)));
        devices=new LinearLayout(this);devices.setOrientation(1);body.addView(devices);body.addView(events);
    }
    @Override protected void onStart(){
        super.onStart();started=true;bound=bindService(new Intent(this,BridgeService.class),connection,BIND_AUTO_CREATE);
        if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},1);else showDevices();
        main.post(refresh);
    }
    @Override protected void onStop(){
        started=false;main.removeCallbacks(refresh);if(bridge!=null)bridge.setVisible(false);
        if(bound)unbindService(connection);bound=false;bridge=null;events.setText("");preview.setChecked(false);super.onStop();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){
        super.onRequestPermissionsResult(r,p,g);if(r==1&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)showDevices();
    }
    private void showDevices(){
        devices.removeAllViews();BluetoothAdapter a=getSystemService(BluetoothManager.class).getAdapter();
        if(a==null||!a.isEnabled()){status.setText("Activá Bluetooth");return;}
        for(BluetoothDevice d:a.getBondedDevices()){
            Button b=new Button(this);b.setText(d.getName()==null?"Dispositivo vinculado":d.getName());devices.addView(b);
            b.setOnClickListener(v->{
                if(bridge==null){status.setText("Servicio iniciándose");return;}
                try{
                    if(bridge.select(d,background.isChecked())){
                        startForegroundService(new Intent(this,BridgeService.class));bridge.setPreview(preview.isChecked());
                    }
                }catch(SecurityException|IllegalStateException ex){bridge.stopSession();status.setText("No se pudo iniciar Bluetooth");}
            });
        }
    }
}
