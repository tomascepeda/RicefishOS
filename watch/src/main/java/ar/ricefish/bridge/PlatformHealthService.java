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
        var p=PlatformHealthActivity.prefs(this);if(!permitted()||!p.getBoolean("enabled",false)||!p.getBoolean("sleep",false))return;
        var state=info.getUserActivityState();
        int kind=state.equals(UserActivityState.USER_ACTIVITY_ASLEEP)?1:state.equals(UserActivityState.USER_ACTIVITY_PASSIVE)||state.equals(UserActivityState.USER_ACTIVITY_EXERCISE)?2:0;
        var result=SleepTransitions.accept(p.getLong("last",0),p.getLong("open",0),kind,info.getStateChangeTime().getEpochSecond(),p.getLong("since",0),Instant.now().getEpochSecond());
        p.edit().putLong("last",result.last()).putLong("open",result.open()).apply();
        if(result.end()>result.start())try{
            String id=UUID.nameUUIDFromBytes(("sleep:"+result.start()+":"+result.end()).getBytes(StandardCharsets.UTF_8)).toString();
            new HealthHistory(this).save(new JSONObject().put("id",id).put("kind","sleep").put("start",result.start()).put("end",result.end()));
        }catch(Exception ignored){}
    }
    @Override public void onHealthEventReceived(HealthEvent event){
        var p=PlatformHealthActivity.prefs(this);long t=event.getEventTime().getEpochSecond(),now=Instant.now().getEpochSecond();
        if(!permitted()||!p.getBoolean("enabled",false)||!p.getBoolean("fall",false)||!HealthEvent.Type.FALL_DETECTED.equals(event.getType())||t<p.getLong("since",0)||t<=p.getLong("lastFall",0)||t>now+60||now-t>120)return;
        p.edit().putLong("lastFall",t).apply();
        NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("possible_fall","Posibles caídas",NotificationManager.IMPORTANCE_HIGH));
        PendingIntent open=PendingIntent.getActivity(this,83,new Intent(this,EmergencyActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        try{nm.notify(83,new Notification.Builder(this,"possible_fall").setSmallIcon(android.R.drawable.ic_dialog_alert).setContentTitle("Posible caída detectada").setContentText("Si necesitás ayuda, abrí Emergencias. No se llamó a nadie.").setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).build());}catch(RuntimeException ignored){}
    }
    @Override public void onPermissionLost(){PlatformHealthActivity.prefs(this).edit().putBoolean("enabled",false).remove("open").apply();}
}
