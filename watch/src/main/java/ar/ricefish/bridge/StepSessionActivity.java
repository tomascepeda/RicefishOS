package ar.ricefish.bridge;
import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.hardware.*;
import android.os.*;
import android.util.AtomicFile;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.json.JSONObject;

/** Explicit foreground step session. No background tracking or network. */
public final class StepSessionActivity extends Activity implements SensorEventListener {
    private SensorManager manager;
    private Sensor counter;
    private TextView status,elapsedView;
    private final Runnable elapsedTick=new Runnable(){public void run(){if(!measuring)return;if(baseline>=0){long elapsed=SystemClock.elapsedRealtime()-startElapsed;elapsedView.setText(ClockMath.format(elapsed,false));}handler.postDelayed(this,1000);}};
    private ProgressRing ring;
    private static final int SESSION_GOAL=1000;
    private Button start,finish;
    private boolean measuring;
    private Spinner workout;
    private String workoutKind;
    private int baseline=-1,last=-1;
    private long startEpoch,startElapsed;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable expiry=()->cancel("Sesión de una hora finalizada sin exportar.");
    @Override public void onCreate(Bundle b){
        super.onCreate(b);getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);manager=getSystemService(SensorManager.class);
        counter=manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(WatchUi.dp(this,14),WatchUi.dp(this,8),WatchUi.dp(this,14),WatchUi.dp(this,14));ScrollView scroll=new ScrollView(this);scroll.addView(layout);setContentView(scroll);
        layout.addView(WatchUi.heading(this,"Entrenamiento"));
        elapsedView=WatchUi.text(this,"00:00",32,WatchUi.INK);elapsedView.setGravity(android.view.Gravity.CENTER);WatchUi.add(layout,elapsedView);
        workout=new Spinner(this);workout.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Solo pasos","Caminata","Carrera","Otro"}));WatchUi.add(layout,workout);
        ring=new ProgressRing(this);LinearLayout.LayoutParams ringParams=new LinearLayout.LayoutParams(WatchUi.dp(this,100),WatchUi.dp(this,100));ringParams.gravity=android.view.Gravity.CENTER;layout.addView(ring,ringParams);ring.setProgress(-1,SESSION_GOAL,"pasos",WatchUi.GREEN);
        TextView goal=WatchUi.text(this,"Meta de esta sesión: 1.000 pasos",11,WatchUi.MUTED);goal.setGravity(android.view.Gravity.CENTER);WatchUi.add(layout,goal);
        status=WatchUi.text(this,counter==null?"Sensor de pasos no disponible":"Iniciá una sesión de hasta una hora.",16,WatchUi.GREEN);status.setGravity(android.view.Gravity.CENTER);WatchUi.add(layout,status);
        start=WatchUi.action(this,"Iniciar",0xff23683a,this::request);start.setEnabled(counter!=null);WatchUi.add(layout,start);
        finish=WatchUi.action(this,"Finalizar y exportar",WatchUi.CARD,this::export);finish.setEnabled(false);WatchUi.add(layout,finish);
    }
    private void request(){
        if(Build.VERSION.SDK_INT>=29&&checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION},7);return;
        }begin();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==7&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)begin();}
    private void begin(){
        if(counter==null||measuring)return;
        workoutKind=new String[]{"","walking","running","other"}[workout.getSelectedItemPosition()];workout.setEnabled(false);baseline=-1;last=-1;measuring=true;ring.setProgress(-1,SESSION_GOAL,"pasos",WatchUi.GREEN);
        if(!manager.registerListener(this,counter,SensorManager.SENSOR_DELAY_NORMAL)){cancel("No se pudo iniciar sensor.");return;}
        start.setEnabled(false);finish.setEnabled(false);status.setText("Esperando lectura inicial del sensor…");
        elapsedView.setText("00:00");handler.post(elapsedTick);handler.postDelayed(expiry,3600000);
    }
    @Override public void onSensorChanged(SensorEvent e){
        if(!measuring||e.sensor.getType()!=Sensor.TYPE_STEP_COUNTER||e.values.length==0)return;
        float raw=e.values[0];if(!Float.isFinite(raw)||raw<0||raw>Integer.MAX_VALUE){cancel("Lectura inválida.");return;}
        int value=(int)raw;
        if(baseline<0){baseline=value;startEpoch=System.currentTimeMillis()/1000;startElapsed=SystemClock.elapsedRealtime();}
        if(last>value){cancel("Contador reiniciado.");return;}
        last=value;int steps=last-baseline;
        if(steps>20000){cancel("Sesión fuera del límite.");return;}
        status.setText(steps+" pasos");ring.setProgress(steps,SESSION_GOAL,"pasos",WatchUi.GREEN);finish.setEnabled(steps>0);
    }
    @Override public void onAccuracyChanged(Sensor s,int a){}
    private void export(){
        if(!measuring||baseline<0||last<=baseline)return;
        long duration=(SystemClock.elapsedRealtime()-startElapsed)/1000;
        if(duration<1||duration>3600){cancel("Duración inválida.");return;}
        AtomicFile file=new AtomicFile(new File(getFilesDir(),"step-session.json"));FileOutputStream out=null;boolean historySaved=false;
        try{
            JSONObject json=new JSONObject().put("id",UUID.randomUUID().toString()).put("steps",last-baseline).put("start",startEpoch).put("end",startEpoch+duration);
            if(!workoutKind.isEmpty())json.put("workout",workoutKind);
            new HealthHistory(this).save(json);historySaved=true;
            out=file.startWrite();out.write(json.toString().getBytes(StandardCharsets.UTF_8));file.finishWrite(out);out=null;
            cancel("Sesión guardada en Historial. Podés compartirla.");
        }catch(Exception ex){if(out!=null)file.failWrite(out);cancel(historySaved?"Guardado en Historial; exportación rápida no disponible.":"No se pudo guardar. Revisá el espacio del historial.");}
    }
    private void cancel(String reason){
        measuring=false;manager.unregisterListener(this);handler.removeCallbacks(expiry);handler.removeCallbacks(elapsedTick);baseline=-1;last=-1;
        workout.setEnabled(true);start.setEnabled(counter!=null);finish.setEnabled(false);status.setText(reason);
    }
    @Override protected void onStop(){if(measuring)cancel("Sesión cancelada al salir.");super.onStop();}
}
