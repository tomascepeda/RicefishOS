package ar.ricefish.bridge;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.*;
import android.location.*;
import android.os.*;
import android.util.AtomicFile;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** User-started foreground service, survives closing the activity but never auto-restarts. */
public final class WorkoutService extends Service implements SensorEventListener, LocationListener {
    static final String START="ar.ricefish.workout.START",SAVE="ar.ricefish.workout.SAVE",DISCARD="ar.ricefish.workout.DISCARD";
    private static final String CHANNEL="workout_tracking";
    private static final int NOTIFICATION=54;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final LocalBinder binder=new LocalBinder();
    private SensorManager sensors;
    private WorkoutCounter counter;
    private String sessionId,kind,message="Iniciá una sesión de hasta una hora.";
    private boolean running,registered,gpsRequested,gpsRegistered,gpsProviderEnabled,heartRequested,heartRegistered;
    private Sensor heartSensor;
    private WorkoutPulse pulse;
    private int zoneMax;
    private double estimateWeight;
    private long sensorSince;
    private LocationManager locations;
    private GpsTrack gps;
    private long gpsStart;
    private String gpsStatus="GPS desactivado";
    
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
            if(!running)begin(intent.getStringExtra("kind"),intent.getBooleanExtra("gps",false),intent.getBooleanExtra("heart",false),intent.getIntExtra("zoneMax",0),intent.getDoubleExtra("estimateWeight",0));
        }else if(running&&sessionId.equals(intent.getStringExtra("session"))){
            if(SAVE.equals(action))finishSession(true,"Sesión finalizada");
            else if(DISCARD.equals(action))finishSession(false,"Sesión descartada");
        }else if(!running)stopSelf(startId);
        return START_NOT_STICKY;
    }
    private void begin(String selected,boolean useGps,boolean useHeart,int maximum,double weight){
        kind=selected==null?"":selected;
        if(!kind.equals("walking")&&!kind.equals("running")&&!kind.equals("other"))kind="";
        estimateWeight=EnergyEstimate.validWeight(weight)?weight:0;
        heartRequested=useHeart;heartRegistered=false;pulse=new WorkoutPulse();zoneMax=maximum>=100&&maximum<=250?maximum:0;
        gpsRequested=useGps&&(kind.equals("walking")||kind.equals("running"));
        gpsRegistered=false;gpsProviderEnabled=false;gps=null;gpsStatus=gpsRequested?"Buscando GPS…":"GPS desactivado";
        sessionId=UUID.randomUUID().toString();
        counter=new WorkoutCounter(SystemClock.elapsedRealtime());running=true;
        message="Esperando lectura inicial del sensor…";
        try{
            if(gpsRequested&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){gpsRequested=false;gpsStatus="Ubicación precisa no autorizada";}
            if(Build.VERSION.SDK_INT>=29){int type=gpsRequested?ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION:0;
                if(Build.VERSION.SDK_INT>=34)type|=ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH;
                startForeground(NOTIFICATION,notification(),type);
            }
            else startForeground(NOTIFICATION,notification());
            if(Build.VERSION.SDK_INT>=29&&checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED){finishSession(false,"Permiso de actividad requerido");return;}
            Sensor sensor=sensors==null?null:sensors.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            if(sensor==null||!sensors.registerListener(this,sensor,SensorManager.SENSOR_DELAY_NORMAL)){finishSession(false,"Sensor de pasos no disponible");return;}
            registered=true;sensorSince=SystemClock.elapsedRealtime();if(gpsRequested)startGps();startHeart();getSharedPreferences("workout_status",MODE_PRIVATE).edit().putBoolean("active",true).apply();main.post(timeout);
        }catch(RuntimeException ex){finishSession(false,"No se pudo iniciar el servicio de actividad");}
    }
    @android.annotation.SuppressLint("MissingPermission")
    private void startGps(){
        try{
            locations=getSystemService(LocationManager.class);
            if(locations==null||!locations.isProviderEnabled(LocationManager.GPS_PROVIDER)){gpsStatus="GPS no disponible o apagado";return;}
            if(gps==null)gps=new GpsTrack();else gps.breakSegment();gpsStart=SystemClock.elapsedRealtime();
            locations.requestLocationUpdates(LocationManager.GPS_PROVIDER,5000L,3f,this,Looper.getMainLooper());
            gpsRegistered=true;gpsProviderEnabled=true;
        }catch(RuntimeException ex){if(gps!=null)gps.breakSegment();gpsStatus="No se pudo iniciar GPS";}
    }
    @Override public void onLocationChanged(Location l){
        if(!running||counter.paused()||!gpsRegistered||!gpsProviderEnabled||gps==null)return;
        long now=SystemClock.elapsedRealtime(),stamp=l.getElapsedRealtimeNanos()/1000000L;
        if(counter.expired(now)){finishSession(true,"Límite de una hora");return;}
        if(stamp<gpsStart||counter.steps()<0||counter.segmentStart()<0||stamp<counter.segmentStart()||!l.hasAccuracy())return;
        gps.accept(new GpsTrack.Fix(l.getLatitude(),l.getLongitude(),l.getAccuracy(),stamp),now);
    }
    @Override public void onProviderEnabled(String provider){gpsProviderEnabled=true;if(gps!=null)gps.breakSegment();}
    @Override public void onProviderDisabled(String provider){gpsProviderEnabled=false;if(gps!=null)gps.breakSegment();gpsStatus="GPS apagado";}
    @Override public void onStatusChanged(String provider,int status,Bundle extras){}
    private void stopGps(){
        if(gpsRegistered&&locations!=null)try{locations.removeUpdates(this);}catch(RuntimeException ignored){}
        gpsRegistered=false;locations=null;
        if(gps!=null)gps.breakSegment();
    }
    boolean gpsRequested(){return gpsRequested;}
    double distance(){return gps!=null&&gps.hasDistance()?gps.meters():Double.NaN;}
    double speed(){return gps==null?Double.NaN:gps.speed(SystemClock.elapsedRealtime());}
    String gpsStatus(){
        if(counter!=null&&counter.paused()&&gpsRequested)return "GPS en pausa";
        if(gpsRegistered&&!gpsProviderEnabled)return "GPS apagado";
        if(gpsRegistered&&gps!=null&&gps.hasRecentFix(SystemClock.elapsedRealtime()))return "GPS con señal";
        if(gpsRegistered)return "Esperando señal GPS";
        return gpsStatus;
    }
    private void startHeart(){
        if(!heartRequested||sensors==null||checkSelfPermission(Manifest.permission.BODY_SENSORS)!=PackageManager.PERMISSION_GRANTED)return;
        try{heartSensor=sensors.getDefaultSensor(Sensor.TYPE_HEART_RATE);heartRegistered=heartSensor!=null&&sensors.registerListener(this,heartSensor,SensorManager.SENSOR_DELAY_NORMAL);}catch(RuntimeException e){heartRegistered=false;}
    }
    private void stopSensors(){
        stopGps();
        if(sensors!=null&&(registered||heartRegistered))sensors.unregisterListener(this);
        registered=false;heartRegistered=false;
        if(pulse!=null)pulse.clearCurrent();
    }
    boolean paused(){return running&&counter.paused();}
    boolean heartRequested(){return heartRequested;}
    String pulseText(){
        if(!heartRequested)return "Pulso desactivado";
        if(paused())return "Pulso en pausa";
        if(!heartRegistered)return "Sensor de pulso no disponible";
        int bpm=pulse.current(SystemClock.elapsedRealtime());
        if(bpm==0)return "Esperando lectura de pulso…";
        int zone=WorkoutPulse.zone(bpm,zoneMax);
        return bpm+" lpm · media "+pulse.average()+" lpm"+(zoneMax==0?"":zone==0?" · debajo de zona 1":" · zona "+zone);
    }
    void togglePause(){
        if(!running)return;
        long now=SystemClock.elapsedRealtime();
        if(counter.expired(now)){finishSession(true,"Límite de una hora");return;}
        if(!counter.paused()){
            counter.pause(now);stopSensors();message="Entrenamiento en pausa";
        }else{
            try{
                if(Build.VERSION.SDK_INT>=29&&checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED){message="Permiso de actividad requerido";return;}
                Sensor step=sensors==null?null:sensors.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
                sensorSince=now;
                if(step==null||!sensors.registerListener(this,step,SensorManager.SENSOR_DELAY_NORMAL)){message="Sensor de pasos no disponible";return;}
                registered=true;counter.resume();message="Esperando nueva lectura inicial…";
                if(gpsRequested)startGps();startHeart();
            }catch(RuntimeException ex){stopSensors();counter.pause(now);message="No se pudo reanudar";}
        }
        getSystemService(NotificationManager.class).notify(NOTIFICATION,notification());
    }
    int estimatedKcal(){return counter==null?-1:EnergyEstimate.kcal(kind,estimateWeight,elapsed()/1000);}
    boolean running(){return running;}
    int steps(){return counter==null?-1:counter.steps();}
    long elapsed(){return counter==null?0:counter.elapsed(SystemClock.elapsedRealtime());}
    String message(){return message;}
    boolean canSave(){return running&&counter.canSave(SystemClock.elapsedRealtime());}
    void finishFromUi(boolean save){if(running)finishSession(save,save?"Sesión finalizada":"Sesión descartada");}
    @Override public void onSensorChanged(SensorEvent event){
        if(!running||counter.paused()||event.values.length==0)return;
        long now=SystemClock.elapsedRealtime(),stamp=event.timestamp/1000000L;
        if(stamp<sensorSince||stamp>now)return;
        if(counter.expired(now)){finishSession(true,"Límite de una hora");return;}
        if(event.sensor.getType()==Sensor.TYPE_HEART_RATE){
            if(heartRegistered&&counter.segmentStart()>=0&&stamp>=counter.segmentStart()&&event.accuracy>SensorManager.SENSOR_STATUS_UNRELIABLE)pulse.accept(event.values[0],stamp,now);
            else if(pulse!=null)pulse.clearCurrent();return;
        }
        if(event.sensor.getType()!=Sensor.TYPE_STEP_COUNTER)return;
        WorkoutCounter.Result result=counter.accept(event.values[0],now,System.currentTimeMillis()/1000);
        if(result==WorkoutCounter.Result.EXPIRED){finishSession(true,"Límite de una hora");return;}
        if(result==WorkoutCounter.Result.RESET||result==WorkoutCounter.Result.LIMIT){finishSession(false,"Contador reiniciado o fuera del límite; sesión descartada");return;}
        if(result==WorkoutCounter.Result.INVALID)return;
        message="Entrenamiento activo · "+counter.steps()+" pasos";

    }
    @Override public void onAccuracyChanged(Sensor sensor,int accuracy){if(sensor.getType()==Sensor.TYPE_HEART_RATE&&accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE&&pulse!=null)pulse.clearCurrent();}
    private Notification notification(){
        int flags=PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE;
        Intent open=new Intent(this,StepSessionActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent content=PendingIntent.getActivity(this,54,open,flags);
        Intent save=new Intent(this,WorkoutService.class).setAction(SAVE).setData(android.net.Uri.parse("ricefish://workout/"+sessionId+"/save")).putExtra("session",sessionId);
        Intent discard=new Intent(this,WorkoutService.class).setAction(DISCARD).setData(android.net.Uri.parse("ricefish://workout/"+sessionId+"/discard")).putExtra("session",sessionId);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(paused()?"RicefishOS · Actividad en pausa":"RicefishOS · Actividad activa").setContentText("Tocá para ver el entrenamiento")
            .setVisibility(Notification.VISIBILITY_PRIVATE).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(content)
            .addAction(new Notification.Action.Builder(null,"Guardar",PendingIntent.getService(this,55,save,flags)).build())
            .addAction(new Notification.Action.Builder(null,"Descartar",PendingIntent.getService(this,56,discard,flags)).build()).build();
    }
    private void finishSession(boolean save,String reason){
        running=false;main.removeCallbacks(timeout);stopSensors();
        message=reason;
        if(save){
            long now=SystemClock.elapsedRealtime();
            if(counter==null||!counter.canSave(now))message=reason+" · sin pasos válidos para guardar";
            else{
                boolean historySaved=false;
                AtomicFile latest=new AtomicFile(new File(getFilesDir(),"step-session.json"));FileOutputStream out=null;
                try{
                    JSONObject row=new JSONObject().put("id",sessionId).put("steps",counter.steps()).put("start",counter.startEpoch()).put("end",counter.startEpoch()+counter.wallElapsed(now)/1000).put("activeSeconds",counter.elapsed(now)/1000);
                    if(!kind.isEmpty())row.put("workout",kind);
                    if(gps!=null&&gps.hasDistance()){
                        long distance=Math.round(gps.meters()),duration=counter.elapsed(now)/1000;
                        if(distance>0&&distance<=43200&&distance<=duration*12+1)row.put("distanceMeters",distance);
                    }
                    if(pulse!=null&&pulse.count()>0)row.put("heartSamples",pulse.count()).put("heartAverage",pulse.average()).put("heartMin",pulse.min()).put("heartMax",pulse.max());
                    int kcal=EnergyEstimate.kcal(kind,estimateWeight,counter.elapsed(now)/1000);
                    if(kcal>=0)row.put("estimatedActiveKcal",kcal).put("energyMethod","met2024-reference-v1");
                    new HealthHistory(this).save(row);historySaved=true;
                    out=latest.startWrite();out.write(row.toString().getBytes(StandardCharsets.UTF_8));latest.finishWrite(out);out=null;
                    message=reason+" · guardado en Historial";
                }catch(Exception e){if(out!=null)latest.failWrite(out);message=historySaved?"Guardado en Historial; exportación rápida no disponible":"No se pudo guardar; revisá el historial";}
            }
        }
        counter=null;gps=null;pulse=null;estimateWeight=0;gpsRequested=false;heartRequested=false;
        getSharedPreferences("workout_status",MODE_PRIVATE).edit().putBoolean("active",false).putString("message",message).apply();
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    @Override public void onDestroy(){
        main.removeCallbacksAndMessages(null);stopSensors();gps=null;pulse=null;
        if(running)getSharedPreferences("workout_status",MODE_PRIVATE).edit().putBoolean("active",false).putString("message","Sesión interrumpida; no se guardaron datos parciales").apply();
        running=false;registered=false;super.onDestroy();
    }
}
