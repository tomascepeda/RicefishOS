package ar.ricefish.bridge;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import androidx.health.services.client.PassiveListenerService;
import androidx.health.services.client.data.*;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.json.JSONObject;

public final class PlatformHealthService extends PassiveListenerService {
    private boolean permitted(){return checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)==PackageManager.PERMISSION_GRANTED;}
    @Override public void onUserActivityInfoReceived(UserActivityInfo info){
        var p=PlatformHealthActivity.prefs(this);if(!permitted()||!PlatformHealthRegistration.enabled(this))return;
        var state=info.getUserActivityState();
        long eventTime=info.getStateChangeTime().getEpochSecond(),now=Instant.now().getEpochSecond();
        if(p.getBoolean("hints",false)&&state.equals(UserActivityState.USER_ACTIVITY_EXERCISE)&&eventTime>=p.getLong("since",0)&&eventTime<=now+60&&now-eventTime<120&&eventTime-p.getLong("lastHint",0)>3600){p.edit().putLong("lastHint",eventTime).apply();activityHint();}
        if(!p.getBoolean("sleep",false))return;
        int kind=state.equals(UserActivityState.USER_ACTIVITY_ASLEEP)?1:state.equals(UserActivityState.USER_ACTIVITY_PASSIVE)||state.equals(UserActivityState.USER_ACTIVITY_EXERCISE)?2:0;
        var result=SleepTransitions.accept(p.getLong("last",0),p.getLong("open",0),kind,info.getStateChangeTime().getEpochSecond(),p.getLong("since",0),Instant.now().getEpochSecond());
        p.edit().putLong("last",result.last()).putLong("open",result.open()).apply();
        if(result.end()>result.start())try{
            String id=UUID.nameUUIDFromBytes(("sleep:"+result.start()+":"+result.end()).getBytes(StandardCharsets.UTF_8)).toString();
            new HealthHistory(this).save(new JSONObject().put("id",id).put("kind","sleep").put("start",result.start()).put("end",result.end()));
        }catch(Exception ignored){}
    }
    @Override public void onNewDataPointsReceived(DataPointContainer points){
        var p=PlatformHealthActivity.prefs(this);if(!permitted()||!PlatformHealthRegistration.enabled(this))return;
        long now=Instant.now().getEpochSecond(),since=p.getLong("since",0);
        Instant boot=Instant.ofEpochMilli(System.currentTimeMillis()-android.os.SystemClock.elapsedRealtime());
        DailyHealthStore store=new DailyHealthStore(this);
        if(p.getBoolean("steps",false))for(var d:points.getData(DataType.STEPS_DAILY))try{
            long at=d.getEndInstant(boot).getEpochSecond(),value=d.getValue();
            if(at>=since&&at<=now+60&&value>=0&&value<=200000){String date=Instant.ofEpochSecond(at).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString();store.platformSteps(date,value,at);}
        }catch(Exception ignored){}
        if(p.getBoolean("pulse",false)&&PlatformHealthRegistration.heartPermission(this))for(var d:points.getData(DataType.HEART_RATE_BPM))try{
            long at=d.getTimeInstant(boot).getEpochSecond();double value=d.getValue();
            if(at>=since&&at<=now+60&&Double.isFinite(value)&&value>=20&&value<=250){String date=Instant.ofEpochSecond(at).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString();store.pulse(date,(int)Math.round(value),at);}
        }catch(Exception ignored){}
    }
    private void activityHint(){
        NotificationManager n=getSystemService(NotificationManager.class);n.createNotificationChannel(new NotificationChannel("platform_activity","Actividad detectada",NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open=PendingIntent.getActivity(this,84,new Intent(this,StepSessionActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        try{n.notify(84,new Notification.Builder(this,"platform_activity").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Actividad detectada").setContentText("Abrí Entrenamiento para registrar una sesión si querés.").setContentIntent(open).setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).build());}catch(RuntimeException ignored){}
    }
    @Override public void onHealthEventReceived(HealthEvent event){
        var p=PlatformHealthActivity.prefs(this);long t=event.getEventTime().getEpochSecond(),now=Instant.now().getEpochSecond();
        if(!permitted()||!PlatformHealthRegistration.enabled(this)||!p.getBoolean("fall",false)||!HealthEvent.Type.FALL_DETECTED.equals(event.getType())||t<p.getLong("since",0)||t<=p.getLong("lastFall",0)||t>now+60||now-t>120)return;
        p.edit().putLong("lastFall",t).apply();
        NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("possible_fall","Posibles caídas",NotificationManager.IMPORTANCE_HIGH));
        PendingIntent open=PendingIntent.getActivity(this,83,new Intent(this,EmergencyActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        try{nm.notify(83,new Notification.Builder(this,"possible_fall").setSmallIcon(android.R.drawable.ic_dialog_alert).setContentTitle("Posible caída detectada").setContentText("Si necesitás ayuda, abrí Emergencias. No se llamó a nadie.").setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).build());}catch(RuntimeException ignored){}
    }
    @Override public void onPermissionLost(){PlatformHealthActivity.prefs(this).edit().putBoolean("enabled",false).putBoolean("restore",false).remove("open").apply();}
}
