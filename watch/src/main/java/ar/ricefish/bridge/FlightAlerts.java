package ar.ricefish.bridge;
import android.app.*;
import android.content.*;
import androidx.work.*;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.json.*;

public final class FlightAlerts extends Worker {
    private static final String NAME="ricefish-flight-alerts",CHANNEL="flight_changes";
    public FlightAlerts(Context context,WorkerParameters params){super(context,params);}
    static void schedule(Context c){
        Constraints constraints=new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
        PeriodicWorkRequest work=new PeriodicWorkRequest.Builder(FlightAlerts.class,30,TimeUnit.MINUTES).setInitialDelay(30,TimeUnit.MINUTES).setConstraints(constraints).build();
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(NAME,ExistingPeriodicWorkPolicy.REPLACE,work);
    }
    static void cancel(Context c){
        WorkManager.getInstance(c).cancelUniqueWork(NAME);
        c.getSystemService(NotificationManager.class).cancel(72);
    }
    @Override public Result doWork(){
        Context c=getApplicationContext();JSONObject old=PinnedFlight.read(c);long now=Instant.now().getEpochSecond();
        if(old==null)return Result.success();
        if(old.optLong("alertsUntil")<=now){PinnedFlight.expire(c,old);return Result.success();}
        try{
            var prefs=c.getSharedPreferences("flight_tracker",Context.MODE_PRIVATE);
            FlightQuery q=new FlightQuery(old.getString("number"),old.getString("date"));
            JSONObject response=FlightActivity.download(prefs.getString("endpoint",""),prefs.getString("token",""),q);
            JSONArray legs=response.getJSONArray("flights");JSONObject exact=null,route=null;int routes=0,exacts=0;
            for(int i=0;i<legs.length();i++){
                JSONObject row;
                try{row=PinnedFlight.snapshot(q,legs.getJSONObject(i),response);}catch(Exception invalid){continue;}
                if(row.optString("origin").equals(old.optString("origin"))&&row.optString("destination").equals(old.optString("destination"))){
                    route=row;routes++;
                    if(row.optLong("scheduled")==old.optLong("scheduled")){exact=row;exacts++;}
                }
            }
            JSONObject next=exacts==1?exact:exacts==0&&routes==1?route:null;
            if(next==null||isStopped())return Result.success();
            long scheduled=next.getLong("scheduled");
            Long revised=next.optBoolean("hasRevisedDeparture")?next.getLong("departure"):null;
            next.put("departure",FlightCountdown.effectiveDeparture(old.optLong("scheduled"),old.optLong("departure"),scheduled,revised));
            boolean changed=old.optLong("scheduled")!=next.optLong("scheduled")||old.optLong("departure")!=next.optLong("departure")||FlightCountdown.changed(old.optString("status"),next.optString("status"))||FlightCountdown.changed(old.optString("gate"),next.optString("gate"))||FlightCountdown.changed(old.optString("terminal"),next.optString("terminal"));
            synchronized(PinnedFlight.class){if(!isStopped()&&PinnedFlight.update(c,old,next)&&changed)notifyChange(c);}
        }catch(Exception ignored){}
        return Result.success();
    }
    private void notifyChange(Context c){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Cambios de vuelos",NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open=PendingIntent.getActivity(c,72,new Intent(c,FlightActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        nm.notify(72,new Notification.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("RicefishOS · Vuelo actualizado").setContentText("Revisá el cambio y confirmalo con la aerolínea").setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).build());
    }
}
