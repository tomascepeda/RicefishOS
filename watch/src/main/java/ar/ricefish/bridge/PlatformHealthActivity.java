package ar.ricefish.bridge;
import android.Manifest;
import android.os.Bundle;
import android.content.*;
import android.content.pm.PackageManager;
import android.widget.*;
import androidx.health.services.client.HealthServices;
import androidx.health.services.client.data.*;
import java.util.*;
import java.util.concurrent.*;
import java.time.*;
import org.json.*;
public final class PlatformHealthActivity extends TravelScreen {
    private static final ExecutorService executor=Executors.newSingleThreadExecutor();
    private TextView status;private Switch sleep,fall;
    private boolean busy,visible;
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("platform_health",Context.MODE_PRIVATE);}
    @Override public void onCreate(Bundle b){super.onCreate(b);page("Salud del sistema",true);
        status=WatchUi.text(this,"Consultá las capacidades del reloj.",14,WatchUi.INK);WatchUi.add(body,status);
        sleep=new Switch(this);sleep.setText("Detectar sueño si está disponible");sleep.setChecked(true);WatchUi.add(body,sleep);
        fall=new Switch(this);fall.setText("Avisos de posibles caídas");WatchUi.add(body,fall);
        action("Consultar compatibilidad",()->operate(0));
        action("Activar selección",()->{if(checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION},71);return;}operate(1);});
        action("Desactivar",()->operate(2));
        action("Historial de sueño",()->open(SleepDiaryActivity.class));
        action("Emergencias",()->open(EmergencyActivity.class));
        text("Solo eventos del sistema Wear OS compatibles. Sin detección propia de caídas ni llamadas automáticas. No sustituye un sistema de emergencia. La disponibilidad y la entrega no están garantizadas.",11,WatchUi.MUTED);
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==71&&visible&&g.length>0&&g[0]==0)operate(1);}
    private void operate(int mode){
        if(busy)return;busy=true;
        SharedPreferences p=prefs(this);boolean wantSleep=sleep.isChecked(),wantFall=fall.isChecked();
        if(mode==2)p.edit().putBoolean("enabled",false).remove("open").apply();
        status.setText("Consultando servicio…");Context app=getApplicationContext();
        executor.execute(()->{
            String message;
            try{
                var client=HealthServices.getClient(app).getPassiveMonitoringClient();
                if(mode==2){client.clearPassiveListenerServiceAsync().get(30,TimeUnit.SECONDS);message="Desactivado";}
                else{
                    var caps=client.getCapabilitiesAsync().get(30,TimeUnit.SECONDS);
                    boolean hasSleep=caps.getSupportedUserActivityStates().contains(UserActivityState.USER_ACTIVITY_ASLEEP)&&caps.getSupportedUserActivityStates().contains(UserActivityState.USER_ACTIVITY_PASSIVE);
                    boolean hasFall=caps.getSupportedHealthEventTypes().contains(HealthEvent.Type.FALL_DETECTED);
                    message="Sueño: "+(hasSleep?"compatible":"no disponible")+"\nCaídas: "+(hasFall?"compatible":"no disponible");
                    if(mode==1){
                        if(app.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED)throw new SecurityException();
                        boolean useSleep=wantSleep&&hasSleep,useFall=wantFall&&hasFall;
                        if(!useSleep&&!useFall){message+="\nSin funciones seleccionadas compatibles";}
                        else{
                            p.edit().putBoolean("enabled",false).remove("open").apply();
                            client.clearPassiveListenerServiceAsync().get(30,TimeUnit.SECONDS);
                            var cfg=new PassiveListenerConfig.Builder().setShouldUserActivityInfoBeRequested(useSleep).setHealthEventTypes(useFall?Collections.singleton(HealthEvent.Type.FALL_DETECTED):Collections.emptySet()).build();
                            p.edit().putLong("since",Instant.now().getEpochSecond()).putLong("last",0).putBoolean("sleep",useSleep).putBoolean("fall",useFall).apply();
                            client.setPassiveListenerServiceAsync(PlatformHealthService.class,cfg).get(30,TimeUnit.SECONDS);
                            p.edit().putBoolean("enabled",true).apply();message+="\nRegistro aceptado. Esperando eventos.";
                        }
                    }
                }
            }catch(Exception e){if(mode!=0)p.edit().putBoolean("enabled",false).remove("open").apply();message="Servicio no disponible o permiso rechazado.";}
            String result=message;runOnUiThread(()->{busy=false;if(!isDestroyed())status.setText(result);});
        });
    }
    @Override protected void onResume(){super.onResume();visible=true;if(status!=null&&prefs(this).getBoolean("enabled",false))status.setText("Registro solicitado anteriormente. Verificá compatibilidad tras reiniciar.");}
    @Override protected void onPause(){visible=false;super.onPause();}
}
