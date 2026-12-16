package ar.ricefish.bridge;
import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.hardware.*;
import android.os.*;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.*;

/** UI for an explicitly started workout foreground service; leaving UI does not stop it. */
public final class StepSessionActivity extends Activity {
    private TextView status,elapsedView;
    private ProgressRing ring;
    private Button start,finish,discard;
    private Spinner workout;
    private WorkoutService service;
    private boolean bound,started,starting,available;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable tick=new Runnable(){public void run(){refresh();handler.postDelayed(this,1000);}};
    private final Runnable startDeadline=()->{starting=false;refresh();};
    private final ServiceConnection connection=new ServiceConnection(){
        @Override public void onServiceConnected(ComponentName name,IBinder binder){
            service=((WorkoutService.LocalBinder)binder).service();refresh();
        }
        @Override public void onServiceDisconnected(ComponentName name){service=null;starting=false;refresh();}
    };
    @Override public void onCreate(Bundle b){
        super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        SensorManager manager=getSystemService(SensorManager.class);
        available=manager!=null&&manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)!=null;
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);int pad=WatchUi.dp(this,14);layout.setPadding(pad,pad,pad,pad);
        ScrollView scroll=new ScrollView(this);scroll.addView(layout);setContentView(scroll);
        layout.addView(WatchUi.heading(this,"Entrenamiento"));
        elapsedView=WatchUi.text(this,"00:00",32,WatchUi.INK);elapsedView.setGravity(Gravity.CENTER);WatchUi.add(layout,elapsedView);
        workout=new Spinner(this);workout.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Solo pasos","Caminata","Carrera","Otro"}));WatchUi.add(layout,workout);
        ring=new ProgressRing(this);LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(WatchUi.dp(this,96),WatchUi.dp(this,96));params.gravity=Gravity.CENTER;layout.addView(ring,params);ring.setProgress(-1,1000,"pasos",WatchUi.GREEN);
        status=WatchUi.text(this,"Conectando…",13,WatchUi.MUTED);status.setGravity(Gravity.CENTER);WatchUi.add(layout,status);
        start=WatchUi.action(this,"Iniciar",0xff23683a,this::request);WatchUi.add(layout,start);
        finish=WatchUi.action(this,"Finalizar y guardar",WatchUi.CARD,()->{if(service!=null)service.finishFromUi(true);refresh();});WatchUi.add(layout,finish);
        discard=WatchUi.action(this,"Descartar",0xff572020,()->new android.app.AlertDialog.Builder(this).setMessage("¿Descartar el entrenamiento activo?").setNegativeButton("Cancelar",null).setPositiveButton("Descartar",(d,w)->{if(service!=null)service.finishFromUi(false);refresh();}).show());WatchUi.add(layout,discard);
        WatchUi.add(layout,WatchUi.text(this,"La sesión sigue al salir de esta pantalla, hasta una hora. Podés detenerla desde la notificación.",11,WatchUi.MUTED));
        refresh();
    }
    @Override protected void onStart(){super.onStart();started=true;bound=bindService(new Intent(this,WorkoutService.class),connection,BIND_AUTO_CREATE);refresh();}
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(tick);handler.post(tick);}
    @Override protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
    @Override protected void onStop(){started=false;handler.removeCallbacks(startDeadline);starting=false;if(bound){unbindService(connection);bound=false;}service=null;super.onStop();}
    private void request(){
        if(!started||starting||service==null||service.running()||!available)return;
        if(Build.VERSION.SDK_INT>=29&&checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION},7);return;}
        begin();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==7&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED&&started)begin();}
    private void begin(){
        if(!started||starting||service==null||service.running())return;
        String kind=new String[]{"","walking","running","other"}[Math.max(0,workout.getSelectedItemPosition())];
        try{
            starting=true;startForegroundService(new Intent(this,WorkoutService.class).setAction(WorkoutService.START).putExtra("kind",kind));
            handler.postDelayed(startDeadline,3000);refresh();
        }catch(RuntimeException ex){starting=false;refresh();status.setText("No se pudo iniciar el servicio");}
    }
    private void refresh(){
        if(start==null)return;
        boolean active=service!=null&&service.running();
        if(active){starting=false;handler.removeCallbacks(startDeadline);}
        if(active){elapsedView.setText(ClockMath.format(service.elapsed(),false));ring.setProgress(service.steps(),1000,"pasos",WatchUi.GREEN);}
        else{elapsedView.setText("00:00");ring.setProgress(-1,1000,"pasos",WatchUi.GREEN);}
        status.setText(!available?"Sensor de pasos no disponible":starting?"Iniciando…":service==null?"Conectando…":service.message());
        start.setEnabled(available&&service!=null&&!active&&!starting);
        workout.setEnabled(!active&&!starting);
        finish.setEnabled(active&&service.canSave());discard.setEnabled(active);
    }
}
