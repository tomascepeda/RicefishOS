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
    private TextView status;private Switch sleep,fall,steps,pulse,hints,restore;
    private boolean busy,visible;
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("platform_health",Context.MODE_PRIVATE);}
    @Override public void onCreate(Bundle b){super.onCreate(b);page("Salud del sistema",true);
        status=WatchUi.text(this,"Consultá las capacidades del reloj.",14,WatchUi.INK);WatchUi.add(body,status);
        sleep=new Switch(this);sleep.setText("Detectar sueño si está disponible");sleep.setChecked(true);WatchUi.add(body,sleep);
        fall=new Switch(this);fall.setText("Avisos de posibles caídas");WatchUi.add(body,fall);
        steps=new Switch(this);steps.setText("Pasos diarios del sistema");WatchUi.add(body,steps);
        pulse=new Switch(this);pulse.setText("Pulso en segundo plano");WatchUi.add(body,pulse);
        hints=new Switch(this);hints.setText("Sugerencias por actividad detectada");WatchUi.add(body,hints);
        restore=new Switch(this);restore.setText("Restaurar tras reiniciar");WatchUi.add(body,restore);
        action("Permitir pulso",()->{if(checkSelfPermission(Manifest.permission.BODY_SENSORS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.BODY_SENSORS},72);else if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.BODY_SENSORS_BACKGROUND")!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{"android.permission.BODY_SENSORS_BACKGROUND"},73);else error("Permiso concedido");});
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
        SharedPreferences p=prefs(this);boolean wantSleep=sleep.isChecked(),wantFall=fall.isChecked(),wantSteps=steps.isChecked(),wantPulse=pulse.isChecked(),wantHints=hints.isChecked(),wantRestore=restore.isChecked();
        if(mode==2){p.edit().putBoolean("enabled",false).putBoolean("restore",false).remove("open").apply();androidx.work.WorkManager.getInstance(this).cancelUniqueWork("restore-platform-health");}
        status.setText("Consultando servicio…");Context app=getApplicationContext();
        executor.execute(()->{
            String message;
            try{
                if(mode==2){PlatformHealthRegistration.stop(app);message="Desactivado";}
                else message=PlatformHealthRegistration.configure(app,mode==1,wantSleep,wantFall,wantSteps,wantPulse,wantHints,wantRestore);
            }catch(Exception e){if(mode!=0)p.edit().putBoolean("enabled",false).remove("open").apply();message="Servicio no disponible o permiso rechazado.";}
            String result=message;runOnUiThread(()->{busy=false;if(!isDestroyed())status.setText(result);});
        });
    }
    @Override protected void onResume(){super.onResume();visible=true;if(status!=null&&PlatformHealthRegistration.enabled(this)){status.setText("Registro activo; recepción de datos según Wear OS.");var p=prefs(this);sleep.setChecked(p.getBoolean("sleep",false));fall.setChecked(p.getBoolean("fall",false));steps.setChecked(p.getBoolean("steps",false));pulse.setChecked(p.getBoolean("pulse",false));hints.setChecked(p.getBoolean("hints",false));restore.setChecked(p.getBoolean("restore",false));}}
    @Override protected void onPause(){visible=false;super.onPause();}
}
