package ar.ricefish.bridge;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.hardware.*;
import android.os.*;
import java.time.*;
import java.util.UUID;

/** User-started, bounded foreground tracking. No boot restart, wakelock or cloud. */
public final class DailyHealthService extends Service implements SensorEventListener {
    static final String START="daily.START",STOP="daily.STOP";
    private static final int ID=81,HINT=82;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private SensorManager sensors;private Sensor step,heart;
    private DailyHealthStore store;private DailyCounter counter;private MovementHint movement;
    static boolean live;
    private boolean running,pulseEnabled,hints,pulseWindow;private long started,expires,pulseStart;
    private String token;
    private final Runnable endPulse=()->{if(pulseWindow){sensors.unregisterListener(this,heart);pulseWindow=false;}};
    private final Runnable nextPulse=new Runnable(){public void run(){
        if(!running)return;if(expired()){finish("Límite de 24 horas");return;}
        if(pulseEnabled&&heart!=null&&checkSelfPermission(Manifest.permission.BODY_SENSORS)==PackageManager.PERMISSION_GRANTED){
            try{pulseStart=SystemClock.elapsedRealtime();pulseWindow=sensors.registerListener(DailyHealthService.this,heart,SensorManager.SENSOR_DELAY_NORMAL);if(pulseWindow)handler.postDelayed(endPulse,30000);}catch(RuntimeException ignored){}
        }
        handler.postDelayed(this,900000);
    }};
    private final Runnable limit=new Runnable(){public void run(){if(!running)return;if(expired())finish("Límite de 24 horas");else handler.postDelayed(this,60000);}};
    @Override public void onCreate(){super.onCreate();store=new DailyHealthStore(this);if(store.active())store.active(false,"Sesión interrumpida; cobertura parcial");sensors=getSystemService(SensorManager.class);if(sensors!=null){step=sensors.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);heart=sensors.getDefaultSensor(Sensor.TYPE_HEART_RATE);}
        NotificationManager n=getSystemService(NotificationManager.class);n.createNotificationChannel(new NotificationChannel("daily_health","Actividad diaria",NotificationManager.IMPORTANCE_LOW));n.createNotificationChannel(new NotificationChannel("movement_hint","Sugerencias de actividad",NotificationManager.IMPORTANCE_DEFAULT));}
    @Override public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i==null){stopSelf();return START_NOT_STICKY;}
        if(STOP.equals(i.getAction())){if(running&&(token.equals(i.getStringExtra("session"))||i.getBooleanExtra("fromScreen",false)))finish("Seguimiento detenido");else if(!running)stopSelf();return START_NOT_STICKY;}
        if(!START.equals(i.getAction())||running)return START_NOT_STICKY;
        token=UUID.randomUUID().toString();started=SystemClock.elapsedRealtime();expires=started+86400000;counter=new DailyCounter();movement=new MovementHint();hints=i.getBooleanExtra("hints",false);pulseEnabled=i.getBooleanExtra("pulse",false);
        try{
            if(Build.VERSION.SDK_INT>=34)startForeground(ID,notification(),ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH);else startForeground(ID,notification());
            if(step==null||Build.VERSION.SDK_INT>=29&&checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED||!sensors.registerListener(this,step,SensorManager.SENSOR_DELAY_NORMAL,60000000)){finish("Sensor de pasos o permiso no disponible");return START_NOT_STICKY;}
            running=true;live=true;store.active(true,"Seguimiento activo · cobertura parcial desde el inicio");handler.post(nextPulse);handler.post(limit);
        }catch(RuntimeException e){finish("No se pudo iniciar el seguimiento");}
        return START_NOT_STICKY;
    }
    private Notification notification(){
        PendingIntent open=PendingIntent.getActivity(this,81,new Intent(this,DailyHealthActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop=PendingIntent.getService(this,81,new Intent(this,DailyHealthService.class).setAction(STOP).putExtra("session",token),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this,"daily_health").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("RicefishOS · Actividad").setContentText("Seguimiento voluntario activo").setVisibility(Notification.VISIBILITY_SECRET).setOngoing(true).setContentIntent(open).addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"Detener",stop).build()).build();
    }
    private boolean expired(){return SystemClock.elapsedRealtime()>=expires;}
    @Override public void onSensorChanged(SensorEvent e){
        if(!running||e.values.length==0)return;if(expired()){finish("Límite de 24 horas");return;}
        long now=SystemClock.elapsedRealtime(),stamp=e.timestamp/1000000L;
        if(stamp<started||stamp>now+1000||e.accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE)return;
        long wall=System.currentTimeMillis()-Math.max(0,now-stamp);
        String date=Instant.ofEpochMilli(wall).atZone(ZoneId.systemDefault()).toLocalDate().toString();
        try{
            if(e.sensor.getType()==Sensor.TYPE_STEP_COUNTER){
                if(Build.VERSION.SDK_INT>=29&&checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED){finish("Permiso revocado");return;}
                float raw=e.values[0];if(!Float.isFinite(raw)||raw<0||raw>100000000||raw!=(long)raw)return;
                DailyCounter.Delta d=counter.accept(raw,stamp,wall,date);store.steps(date,d.steps(),wall/1000,d.gap());
                if(hints&&now-stamp<90000&&movement.accept(d,now))hint();
            }else if(e.sensor.getType()==Sensor.TYPE_HEART_RATE&&pulseWindow&&stamp>=pulseStart&&now-stamp<=30000&&checkSelfPermission(Manifest.permission.BODY_SENSORS)==PackageManager.PERMISSION_GRANTED){
                float bpm=e.values[0];if(Float.isFinite(bpm)&&bpm>=20&&bpm<=250){store.pulse(date,Math.round(bpm),wall/1000);handler.removeCallbacks(endPulse);endPulse.run();}
            }
        }catch(Exception ignored){}
    }
    private void hint(){
        PendingIntent open=PendingIntent.getActivity(this,82,new Intent(this,StepSessionActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        try{getSystemService(NotificationManager.class).notify(HINT,new Notification.Builder(this,"movement_hint").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("¿Registrar actividad?").setContentText("Se detectó movimiento sostenido. Iniciá una sesión si querés.").setContentIntent(open).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build());}catch(RuntimeException ignored){}
    }
    @Override public void onAccuracyChanged(Sensor s,int accuracy){}
    private void finish(String status){running=false;live=false;handler.removeCallbacksAndMessages(null);if(sensors!=null)sensors.unregisterListener(this);pulseWindow=false;store.active(false,status);stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
    @Override public void onDestroy(){live=false;if(running){running=false;if(store.active())store.active(false,"Seguimiento interrumpido");}handler.removeCallbacksAndMessages(null);if(sensors!=null)sensors.unregisterListener(this);super.onDestroy();}
}
