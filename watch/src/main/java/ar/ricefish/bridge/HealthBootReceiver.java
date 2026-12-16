package ar.ricefish.bridge;
import android.content.*;
import androidx.work.*;
public final class HealthBootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()))return;
        var p=PlatformHealthActivity.prefs(c);p.edit().putBoolean("enabled",false).remove("open").apply();
        if(p.getBoolean("restore",false))WorkManager.getInstance(c).enqueueUniqueWork("restore-platform-health",ExistingWorkPolicy.KEEP,new OneTimeWorkRequest.Builder(HealthRestoreWorker.class).build());
    }
}
