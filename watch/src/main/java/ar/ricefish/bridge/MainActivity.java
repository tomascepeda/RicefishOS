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
    private TextView status;
    private LinearLayout events;
    private java.util.List<String> lastCards=java.util.Collections.emptyList();
    private LinearLayout devices;
    private Switch background,preview,alerts;
    private final Runnable refresh=new Runnable(){public void run(){
        if(!started)return;
        if(bridge!=null){status.setText(bridge.state());renderCards(bridge.notificationCards());}
        main.postDelayed(this,750);
    }};
    private final ServiceConnection connection=new ServiceConnection(){
        public void onServiceConnected(ComponentName n,IBinder b){
            if(!started)return;
            bridge=((BridgeService.LocalBinder)b).service();bridge.setVisible(true);
            background.setChecked(bridge.isBackground());alerts.setChecked(bridge.isAlerts());preview.setChecked(false);
        }
        public void onServiceDisconnected(ComponentName n){bridge=null;renderCards(java.util.Collections.emptyList());status.setText("Servicio desconectado");}
    };
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this);LinearLayout body=new LinearLayout(this);
        body.setOrientation(1);body.setPadding(WatchUi.dp(this,14),WatchUi.dp(this,8),WatchUi.dp(this,14),WatchUi.dp(this,14));scroll.setVerticalScrollBarEnabled(false);scroll.addView(body);setContentView(scroll);
        body.addView(WatchUi.heading(this,"Notificaciones"));
        status=WatchUi.text(this,"Conectando…",12,WatchUi.MUTED);status.setGravity(android.view.Gravity.CENTER);WatchUi.add(body,status);
        events=new LinearLayout(this);events.setOrientation(1);body.addView(events);renderCards(java.util.Collections.emptyList());
        body.addView(WatchUi.heading(this,"Conexión"));
        background=new Switch(this);background.setText("Mantener conexión");styleSwitch(background);WatchUi.add(body,background);
        background.setOnCheckedChangeListener((v,on)->{if(bridge!=null)bridge.setBackground(on);});
        alerts=new Switch(this);alerts.setText("Avisos en segundo plano");styleSwitch(alerts);WatchUi.add(body,alerts);
        alerts.setOnCheckedChangeListener((v,on)->{if(bridge!=null)bridge.setAlerts(on);});
        preview=new Switch(this);preview.setText("Texto privado (solo aquí)");styleSwitch(preview);WatchUi.add(body,preview);
        preview.setOnCheckedChangeListener((v,on)->{if(bridge!=null)bridge.setPreview(on);});
        WatchUi.add(body,WatchUi.action(this,"Desconectar",0xff572020,()->{if(bridge!=null)bridge.stopSession();preview.setChecked(false);background.setChecked(false);alerts.setChecked(false);}));
        WatchUi.add(body,WatchUi.action(this,"Vincular / Bluetooth",WatchUi.CARD,()->startActivity(new Intent(this,PairingActivity.class))));
        devices=new LinearLayout(this);devices.setOrientation(1);body.addView(devices);
    }
    private void styleSwitch(Switch toggle){
        toggle.setTextSize(13);toggle.setPadding(WatchUi.dp(this,10),WatchUi.dp(this,10),WatchUi.dp(this,10),WatchUi.dp(this,10));
        toggle.setBackground(WatchUi.shape(this,WatchUi.CARD,16));
    }
    private void renderCards(java.util.List<String> values){
        if(values.equals(lastCards)&&events.getChildCount()>0)return;
        lastCards=new java.util.ArrayList<>(values);events.removeAllViews();
        if(values.isEmpty()){
            TextView empty=WatchUi.text(this,"Sin notificaciones",15,WatchUi.MUTED);empty.setGravity(android.view.Gravity.CENTER);
            empty.setPadding(0,WatchUi.dp(this,20),0,WatchUi.dp(this,20));WatchUi.add(events,empty);return;
        }
        for(int i=values.size()-1;i>=0;i--){
            LinearLayout card=new LinearLayout(this);card.setOrientation(1);int padding=WatchUi.dp(this,12);
            card.setPadding(padding,padding,padding,padding);card.setBackground(WatchUi.shape(this,WatchUi.CARD,20));
            TextView source=WatchUi.text(this,"iPhone",11,WatchUi.MUTED);card.addView(source);
            TextView message=WatchUi.text(this,values.get(i),15,WatchUi.INK);message.setPadding(0,WatchUi.dp(this,6),0,0);card.addView(message);
            WatchUi.add(events,card);
        }
    }
    @Override protected void onStart(){
        super.onStart();started=true;bound=bindService(new Intent(this,BridgeService.class),connection,BIND_AUTO_CREATE);
        if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},1);else showDevices();
        main.post(refresh);
    }
    @Override protected void onStop(){
        started=false;main.removeCallbacks(refresh);if(bridge!=null)bridge.setVisible(false);
        if(bound)unbindService(connection);bound=false;bridge=null;renderCards(java.util.Collections.emptyList());preview.setChecked(false);super.onStop();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){
        super.onRequestPermissionsResult(r,p,g);if(r==1&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)showDevices();
    }
    private void showDevices(){
        devices.removeAllViews();BluetoothAdapter a=getSystemService(BluetoothManager.class).getAdapter();
        if(a==null||!a.isEnabled()){status.setText("Activá Bluetooth");return;}
        for(BluetoothDevice d:a.getBondedDevices()){
            Button b=WatchUi.action(this,d.getName()==null?"Dispositivo vinculado":d.getName(),WatchUi.CARD,()->{});WatchUi.add(devices,b);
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
