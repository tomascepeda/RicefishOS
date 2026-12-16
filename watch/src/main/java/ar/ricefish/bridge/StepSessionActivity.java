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
    private TextView status,elapsedView,gpsMetrics;
    private Switch gpsToggle,heartToggle;
    private EditText maximum,weight;
    private TextView energy;
    private TextView heartMetrics;
    private ProgressRing ring;
    private Button start,finish,discard,pause;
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
        gpsToggle=new Switch(this);gpsToggle.setText("GPS (caminata y carrera)");gpsToggle.setChecked(false);WatchUi.add(layout,gpsToggle);
        gpsMetrics=WatchUi.text(this,"GPS desactivado",13,WatchUi.BLUE);gpsMetrics.setGravity(Gravity.CENTER);WatchUi.add(layout,gpsMetrics);
        heartToggle=new Switch(this);heartToggle.setText("Medir pulso");WatchUi.add(layout,heartToggle);
        maximum=new EditText(this);maximum.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);maximum.setHint("FC máxima opcional");maximum.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});maximum.setTextSize(13);WatchUi.add(layout,maximum);
        heartMetrics=WatchUi.text(this,"Pulso desactivado",13,WatchUi.RED);WatchUi.add(layout,heartMetrics);
        weight=new EditText(this);weight.setHint("Peso kg (opcional, adultos)");weight.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);weight.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});weight.setTextSize(13);WatchUi.add(layout,weight);
        energy=WatchUi.text(this,"Calorías estimadas · caminata/carrera",12,WatchUi.ORANGE);WatchUi.add(layout,energy);
        ring=new ProgressRing(this);LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(WatchUi.dp(this,96),WatchUi.dp(this,96));params.gravity=Gravity.CENTER;layout.addView(ring,params);ring.setProgress(-1,1000,"pasos",WatchUi.GREEN);
        status=WatchUi.text(this,"Conectando…",13,WatchUi.MUTED);status.setGravity(Gravity.CENTER);WatchUi.add(layout,status);
        start=WatchUi.action(this,"Iniciar",0xff23683a,this::request);WatchUi.add(layout,start);
        finish=WatchUi.action(this,"Finalizar y guardar",WatchUi.CARD,()->{if(service!=null)service.finishFromUi(true);refresh();});WatchUi.add(layout,finish);
        pause=WatchUi.action(this,"Pausar",WatchUi.CARD,()->{if(service!=null)service.togglePause();refresh();});WatchUi.add(layout,pause);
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
        requestGps();
    }
    private void requestGps(){
        if(!started)return;
        int selected=workout.getSelectedItemPosition();
        if(gpsToggle.isChecked()&&(selected==1||selected==2)&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},8);return;
        }
        requestHeart();
    }
    private void requestHeart(){
        if(!started)return;
        if(heartToggle.isChecked()&&checkSelfPermission(Manifest.permission.BODY_SENSORS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.BODY_SENSORS},9);return;}
        begin();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==7&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED&&started)requestGps();
        if(r==8&&started){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)requestHeart();else{gpsToggle.setChecked(false);new android.app.AlertDialog.Builder(this).setMessage("GPS requiere ubicación precisa. ¿Iniciar solo con pasos?").setNegativeButton("Cancelar",null).setPositiveButton("Iniciar",(d,w)->requestHeart()).show();}}
        if(r==9&&started){if(checkSelfPermission(Manifest.permission.BODY_SENSORS)==PackageManager.PERMISSION_GRANTED)begin();else{heartToggle.setChecked(false);new android.app.AlertDialog.Builder(this).setMessage("¿Iniciar sin medir pulso?").setNegativeButton("Cancelar",null).setPositiveButton("Iniciar",(d,w)->begin()).show();}}}
    private void begin(){
        if(!started||starting||service==null||service.running())return;
        String kind=new String[]{"","walking","running","other"}[Math.max(0,workout.getSelectedItemPosition())];
        int max=0;String raw=maximum.getText().toString().trim();
        if(heartToggle.isChecked()&&!raw.isEmpty()){try{max=Integer.parseInt(raw);}catch(NumberFormatException ignored){}if(max<100||max>250){maximum.setError("Ingresá un valor entre 100 y 250");return;}}
        double kg=0;String w=weight.getText().toString().trim();
        if(!w.isEmpty()){try{kg=Double.parseDouble(w.replace(',','.'));}catch(NumberFormatException ignored){}if(!EnergyEstimate.validWeight(kg)){weight.setError("Peso válido: 30–250 kg");return;}}
        try{
            starting=true;startForegroundService(new Intent(this,WorkoutService.class).setAction(WorkoutService.START).putExtra("kind",kind).putExtra("gps",gpsToggle.isChecked()).putExtra("heart",heartToggle.isChecked()).putExtra("zoneMax",max).putExtra("estimateWeight",kg));
            weight.setText("");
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
        workout.setEnabled(!active&&!starting);gpsToggle.setEnabled(!active&&!starting);heartToggle.setEnabled(!active&&!starting);maximum.setEnabled(!active&&!starting);weight.setEnabled(!active&&!starting);
        int kcal=active?service.estimatedKcal():-1;
        energy.setText(kcal>=0?kcal+" kcal activas aprox.":"Calorías estimadas · opcional");
        heartMetrics.setText(active?service.pulseText():"Pulso opcional · zonas con FC máxima ingresada");
        pause.setEnabled(active);pause.setText(active&&service.paused()?"Reanudar":"Pausar");
        if(active&&service.gpsRequested()){
            double d=service.distance(),speed=service.speed(),avg=GpsTrack.averageKmh(d,service.elapsed());long pace=GpsTrack.paceSeconds(d,service.elapsed());
            gpsMetrics.setText(service.gpsStatus()+"\n"+(Double.isFinite(d)?String.format(java.util.Locale.getDefault(),"%.2f km",d/1000):"— km")+"\n"+(Double.isFinite(speed)?String.format(java.util.Locale.getDefault(),"%.1f km/h",speed*3.6):"— km/h")+"\n"+(Double.isFinite(avg)?String.format(java.util.Locale.getDefault(),"Media %.1f km/h",avg):"Media —")+"\n"+(pace>=0?ClockMath.format(pace*1000,false)+" min/km":"— min/km"));
        }else gpsMetrics.setText(active?service.gpsStatus():gpsToggle.isChecked()?"GPS opcional · sin guardar ruta":"GPS desactivado");
        finish.setEnabled(active&&service.canSave());discard.setEnabled(active);
    }
}
