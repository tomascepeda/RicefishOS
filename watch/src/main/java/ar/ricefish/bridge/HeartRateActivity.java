package ar.ricefish.bridge;
import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.hardware.*;
import android.os.*;
import android.view.Gravity;
import android.widget.*;

/** Explicit short foreground measurement, not continuous monitoring or a medical device. */
public final class HeartRateActivity extends Activity implements SensorEventListener {
    private SensorManager manager;private Sensor sensor;
    private TextView reading,status;
    private Button start,stop,save;
    private int latest=-1;
    private long readingTime;
    private boolean measuring,visible;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable expiry=()->end("Medición finalizada");
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);manager=getSystemService(SensorManager.class);sensor=manager==null?null:manager.getDefaultSensor(Sensor.TYPE_HEART_RATE);
        ScrollView scroll=new ScrollView(this);LinearLayout body=new LinearLayout(this);body.setOrientation(1);int pad=WatchUi.dp(this,14);body.setPadding(pad,pad,pad,pad);scroll.addView(body);setContentView(scroll);
        body.addView(WatchUi.heading(this,"Frecuencia cardíaca"));
        reading=WatchUi.text(this,"—",42,WatchUi.RED);reading.setGravity(Gravity.CENTER);WatchUi.add(body,reading);
        status=WatchUi.text(this,sensor==null?"Sensor no disponible":"Medición de hasta 60 segundos",13,WatchUi.MUTED);status.setGravity(Gravity.CENTER);WatchUi.add(body,status);
        start=WatchUi.action(this,"Medir",0xff71302d,this::request);start.setEnabled(sensor!=null);WatchUi.add(body,start);
        stop=WatchUi.action(this,"Detener",WatchUi.CARD,()->end("Medición detenida"));stop.setEnabled(false);WatchUi.add(body,stop);
        save=WatchUi.action(this,"Guardar lectura",WatchUi.CARD,this::saveReading);save.setEnabled(false);WatchUi.add(body,save);
        WatchUi.add(body,WatchUi.text(this,"Lectura orientativa del sensor. No es un diagnóstico.",11,WatchUi.MUTED));
    }
    @Override protected void onResume(){super.onResume();visible=true;}
    private void request(){
        if(!visible||sensor==null||measuring)return;
        if(checkSelfPermission(Manifest.permission.BODY_SENSORS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.BODY_SENSORS},41);return;}begin();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==41&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED&&visible)begin();}
    private void begin(){
        if(!visible||measuring||sensor==null)return;
        try{
            measuring=manager.registerListener(this,sensor,SensorManager.SENSOR_DELAY_NORMAL);
            if(!measuring){end("No se pudo activar el sensor");return;}
            latest=-1;save.setEnabled(false);reading.setText("—");status.setText("Buscando lectura…");start.setEnabled(false);stop.setEnabled(true);handler.postDelayed(expiry,60000);
        }catch(SecurityException ex){end("Permiso requerido");}
    }
    @Override public void onSensorChanged(SensorEvent e){
        if(!measuring||e.sensor.getType()!=Sensor.TYPE_HEART_RATE||e.values.length==0)return;
        float value=e.values[0];
        if(e.accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE||!Float.isFinite(value)||value<20||value>250){latest=-1;save.setEnabled(false);reading.setText("—");status.setText("Esperando lectura válida");return;}
        latest=Math.round(value);readingTime=System.currentTimeMillis()/1000;save.setEnabled(true);reading.setText(latest+"");status.setText("lpm · lectura del sensor");
    }
    @Override public void onAccuracyChanged(Sensor s,int accuracy){if(measuring&&accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE){latest=-1;save.setEnabled(false);reading.setText("—");status.setText("Señal insuficiente");}}
    private void saveReading(){
        if(latest<20||!visible)return;
        try{
            new HealthHistory(this).save(new org.json.JSONObject().put("id",java.util.UUID.randomUUID().toString()).put("kind","heart").put("bpm",latest).put("time",readingTime));
            end("Lectura guardada en Historial");latest=-1;save.setEnabled(false);
        }catch(Exception e){status.setText("No se pudo guardar la lectura");}
    }
    private void end(String why){measuring=false;handler.removeCallbacks(expiry);if(manager!=null)manager.unregisterListener(this);if(start!=null){start.setEnabled(sensor!=null);stop.setEnabled(false);status.setText(why);}}
    @Override protected void onPause(){visible=false;if(measuring)end("Medición detenida al salir");latest=-1;save.setEnabled(false);reading.setText("—");super.onPause();}
}
