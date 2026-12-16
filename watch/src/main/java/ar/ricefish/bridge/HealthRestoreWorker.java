package ar.ricefish.bridge;
import android.content.Context;
import androidx.work.*;
public final class HealthRestoreWorker extends Worker {
    public HealthRestoreWorker(Context c,WorkerParameters p){super(c,p);}
    @Override public Result doWork(){
        Context c=getApplicationContext();var p=PlatformHealthActivity.prefs(c);
        if(!p.getBoolean("restore",false))return Result.success();
        try{
            synchronized(PlatformHealthRegistration.class){
                if(!p.getBoolean("restore",false))return Result.success();
                PlatformHealthRegistration.configure(c,true,p.getBoolean("sleep",false),p.getBoolean("fall",false),p.getBoolean("steps",false),p.getBoolean("pulse",false),p.getBoolean("hints",false),true);
            }
            return Result.success();
        }catch(Exception ex){p.edit().putBoolean("enabled",false).remove("open").apply();return getRunAttemptCount()<2?Result.retry():Result.failure();}
    }
}
