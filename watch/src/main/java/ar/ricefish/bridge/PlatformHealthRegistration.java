package ar.ricefish.bridge;
import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import androidx.health.services.client.HealthServices;
import androidx.health.services.client.data.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Shared registration for explicit activation and optional post-boot restoration. */
final class PlatformHealthRegistration {
    static int boot(Context c){return Settings.Global.getInt(c.getContentResolver(),Settings.Global.BOOT_COUNT,-1);}
    static boolean enabled(Context c){var p=PlatformHealthActivity.prefs(c);return p.getBoolean("enabled",false)&&p.getInt("boot",-2)==boot(c);}
    static boolean heartPermission(Context c){return c.checkSelfPermission(Manifest.permission.BODY_SENSORS)==PackageManager.PERMISSION_GRANTED&&(Build.VERSION.SDK_INT<33||c.checkSelfPermission("android.permission.BODY_SENSORS_BACKGROUND")==PackageManager.PERMISSION_GRANTED);}
    static synchronized String configure(Context c,boolean activate,boolean sleep,boolean fall,boolean steps,boolean pulse,boolean hints,boolean restore)throws Exception{
        var p=PlatformHealthActivity.prefs(c);var client=HealthServices.getClient(c).getPassiveMonitoringClient();
        var caps=client.getCapabilitiesAsync().get(30,TimeUnit.SECONDS);
        boolean hasSleep=caps.getSupportedUserActivityStates().contains(UserActivityState.USER_ACTIVITY_ASLEEP)&&caps.getSupportedUserActivityStates().contains(UserActivityState.USER_ACTIVITY_PASSIVE);
        boolean hasFall=caps.getSupportedHealthEventTypes().contains(HealthEvent.Type.FALL_DETECTED);
        boolean hasSteps=caps.getSupportedDataTypesPassiveMonitoring().contains(DataType.STEPS_DAILY);
        boolean hasPulse=caps.getSupportedDataTypesPassiveMonitoring().contains(DataType.HEART_RATE_BPM);
        boolean hasHints=caps.getSupportedUserActivityStates().contains(UserActivityState.USER_ACTIVITY_EXERCISE);
        String result="Sueño: "+(hasSleep?"compatible":"no disponible")+"\nCaídas: "+(hasFall?"compatible":"no disponible")+"\nPasos: "+(hasSteps?"compatible":"no disponible")+"\nPulso: "+(hasPulse?"compatible":"no disponible")+"\nActividad: "+(hasHints?"compatible":"no disponible");
        if(!activate)return result;
        if(c.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED)throw new SecurityException();
        boolean useSleep=sleep&&hasSleep,useFall=fall&&hasFall,useSteps=steps&&hasSteps,usePulse=pulse&&hasPulse&&heartPermission(c),useHints=hints&&hasHints;
        p.edit().putBoolean("enabled",false).remove("open").apply();
        client.clearPassiveListenerServiceAsync().get(30,TimeUnit.SECONDS);
        if(!useSleep&&!useFall&&!useSteps&&!usePulse&&!useHints){p.edit().putBoolean("restore",false).apply();return result+"\nSin funciones autorizadas compatibles";}
        Set<DataType<?,?>> types=new HashSet<>();if(useSteps)types.add(DataType.STEPS_DAILY);if(usePulse)types.add(DataType.HEART_RATE_BPM);
        var cfg=new PassiveListenerConfig.Builder().setDataTypes(types).setShouldUserActivityInfoBeRequested(useSleep||useHints).setHealthEventTypes(useFall?Collections.singleton(HealthEvent.Type.FALL_DETECTED):Collections.emptySet()).build();
        p.edit().putLong("since",Instant.now().getEpochSecond()).putLong("last",0).putBoolean("sleep",useSleep).putBoolean("fall",useFall).putBoolean("steps",useSteps).putBoolean("pulse",usePulse).putBoolean("hints",useHints).putBoolean("restore",restore).putInt("boot",boot(c)).apply();
        client.setPassiveListenerServiceAsync(PlatformHealthService.class,cfg).get(30,TimeUnit.SECONDS);
        p.edit().putBoolean("enabled",true).apply();
        return result+"\nRegistro aceptado. Esperando datos."+(pulse&&!usePulse?"\nPulso no autorizado en segundo plano.":"");
    }
    static synchronized void stop(Context c)throws Exception{
        PlatformHealthActivity.prefs(c).edit().putBoolean("enabled",false).putBoolean("restore",false).remove("open").apply();
        HealthServices.getClient(c).getPassiveMonitoringClient().clearPassiveListenerServiceAsync().get(30,TimeUnit.SECONDS);
    }
}
