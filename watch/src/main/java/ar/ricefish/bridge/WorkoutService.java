package ar.ricefish.bridge;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.*;
import android.os.*;
import android.util.AtomicFile;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** User-started foreground service, survives closing the activity but never auto-restarts. */
public final class WorkoutService extends Service implements SensorEventListener {
    static final String START="ar.ricefish.workout.START",SAVE="ar.ricefish.workout.SAVE",DISCARD="ar.ricefish.workout.DISCARD";
    private static final String CHANNEL="workout_tracking";
    private static final int NOTIFICATION=54;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final LocalBinder binder=new LocalBinder();
    private SensorManager sensors;
    private WorkoutCounter counter;
    private String sessionId,kind,message="Iniciá una sesión de hasta una hora.";
    private boolean running,registered;
    
    private final Runnable timeout=new Runnable(){public void run(){if(!running)return;if(counter.expired(SystemClock.elapsedRealtime()))finishSession(true,"Límite de una hora");else main.postDelayed(this,15000);}};
    public final class LocalBinder extends Binder {WorkoutService service(){return WorkoutService.this;}}
    @Override public IBinder onBind(Intent intent){return binder;}
    @Override public void onCreate(){
        super.onCreate();sensors=getSystemService(SensorManager.class);
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Entrenamiento activo",NotificationManager.IMPORTANCE_LOW));
        var prefs=getSharedPreferences("workout_status",MODE_PRIVATE);
        message=prefs.getBoolean("active",false)?"Sesión interrumpida; no se guardaron datos parciales":prefs.getString("message",message);
        prefs.edit().putBoolean("active",false).putString("message",message).apply();
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null){if(!running)stopSelf(startId);return START_NOT_STICKY;}
        String action=intent.getAction();
        if(START.equals(action)){
            if(!running)begin(intent.getStringExtra("kind"));
        }else if(running&&sessionId.equals(intent.getStringExtra("session"))){
            if(SAVE.equals(action))finishSession(true,"Sesión finalizada");
            else if(DISCARD.equals(action))finishSession(false,"Sesión descartada");
        }else if(!running)stopSelf(startId);
        return START_NOT_STICKY;
    }
    private void begin(String selected){
        kind=selected==null?"":selected;
        if(!kind.equals("walking")&&!kind.equals("running")&&!kind.equals("other"))kind="";
        sessionId=UUID.randomUUID().toString();
        counter=new WorkoutCounter(SystemClock.elapsedRealtime());running=true;
        message="Esperando lectura inicial del sensor…";
        try{
            if(Build.VERSION.SDK_INT>=34)startForeground(NOTIFICATION,notification(),ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH);
            else if(Build.VERSION.SDK_INT>=29)startForeground(NOTIFICATION,notification(),0);
            else startForeground(NOTIFICATION,notification());
            if(Build.VERSION.SDK_INT>=29&&checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED){finishSession(false,"Permiso de actividad requerido");return;}
            Sensor sensor=sensors==null?null:sensors.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            if(sensor==null||!sensors.registerListener(this,sensor,SensorManager.SENSOR_DELAY_NORMAL)){finishSession(false,"Sensor de pasos no disponible");return;}
            registered=true;getSharedPreferences("workout_status",MODE_PRIVATE).edit().putBoolean("active",true).apply();main.post(timeout);
        }catch(RuntimeException ex){finishSession(false,"No se pudo iniciar el servicio de actividad");}
    }
    boolean running(){return running;}
    int steps(){return counter==null?-1:counter.steps();}
    long elapsed(){return counter==null?0:counter.elapsed(SystemClock.elapsedRealtime());}
    String message(){return message;}
    boolean canSave(){return running&&counter.canSave(SystemClock.elapsedRealtime());}
    void finishFromUi(boolean save){if(running)finishSession(save,save?"Sesión finalizada":"Sesión descartada");}
    @Override public void onSensorChanged(SensorEvent event){
        if(!running||event.sensor.getType()!=Sensor.TYPE_STEP_COUNTER||event.values.length==0)return;
        WorkoutCounter.Result result=counter.accept(event.values[0],SystemClock.elapsedRealtime(),System.currentTimeMillis()/1000);
        if(result==WorkoutCounter.Result.EXPIRED){finishSession(true,"Límite de una hora");return;}
        if(result==WorkoutCounter.Result.RESET||result==WorkoutCounter.Result.LIMIT){finishSession(false,"Contador reiniciado o fuera del límite; sesión descartada");return;}
        if(result==WorkoutCounter.Result.INVALID)return;
        message="Entrenamiento activo · "+counter.steps()+" pasos";

    }
    @Override public void onAccuracyChanged(Sensor sensor,int accuracy){}
    private Notification notification(){
        int flags=PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE;
        Intent open=new Intent(this,StepSessionActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent content=PendingIntent.getActivity(this,54,open,flags);
        Intent save=new Intent(this,WorkoutService.class).setAction(SAVE).setData(android.net.Uri.parse("ricefish://workout/"+sessionId+"/save")).putExtra("session",sessionId);
        Intent discard=new Intent(this,WorkoutService.class).setAction(DISCARD).setData(android.net.Uri.parse("ricefish://workout/"+sessionId+"/discard")).putExtra("session",sessionId);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("RicefishOS · Actividad activa").setContentText("Tocá para ver el entrenamiento")
            .setVisibility(Notification.VISIBILITY_PRIVATE).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(content)
            .addAction(new Notification.Action.Builder(null,"Guardar",PendingIntent.getService(this,55,save,flags)).build())
            .addAction(new Notification.Action.Builder(null,"Descartar",PendingIntent.getService(this,56,discard,flags)).build()).build();
    }
    private void finishSession(boolean save,String reason){
        running=false;main.removeCallbacks(timeout);
        if(registered){sensors.unregisterListener(this);registered=false;}
        message=reason;
        if(save){
            long now=SystemClock.elapsedRealtime();
            if(counter==null||!counter.canSave(now))message=reason+" · sin pasos válidos para guardar";
            else{
                boolean historySaved=false;
                AtomicFile latest=new AtomicFile(new File(getFilesDir(),"step-session.json"));FileOutputStream out=null;
                try{
                    JSONObject row=new JSONObject().put("id",sessionId).put("steps",counter.steps()).put("start",counter.startEpoch()).put("end",counter.startEpoch()+counter.elapsed(now)/1000);
                    if(!kind.isEmpty())row.put("workout",kind);
                    new HealthHistory(this).save(row);historySaved=true;
                    out=latest.startWrite();out.write(row.toString().getBytes(StandardCharsets.UTF_8));latest.finishWrite(out);out=null;
                    message=reason+" · guardado en Historial";
                }catch(Exception e){if(out!=null)latest.failWrite(out);message=historySaved?"Guardado en Historial; exportación rápida no disponible":"No se pudo guardar; revisá el historial";}
            }
        }
        counter=null;
        getSharedPreferences("workout_status",MODE_PRIVATE).edit().putBoolean("active",false).putString("message",message).apply();
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    @Override public void onDestroy(){
        main.removeCallbacksAndMessages(null);
        if(registered&&sensors!=null)sensors.unregisterListener(this);
        if(running)getSharedPreferences("workout_status",MODE_PRIVATE).edit().putBoolean("active",false).putString("message","Sesión interrumpida; no se guardaron datos parciales").apply();
        running=false;registered=false;super.onDestroy();
    }
}
