package ar.ricefish.bridge;
import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.hardware.*;
import android.os.*;
import android.widget.*;
import java.time.*;
import org.json.*;
public final class DailyHealthActivity extends TravelScreen {
    private DailyHealthStore store;private TextView overview;private Switch pulse,hints;private boolean visible;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable refresh=new Runnable(){public void run(){if(visible){render();handler.postDelayed(this,2000);}}};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);page("Salud diaria",true);store=new DailyHealthStore(this);if(store.active()&&!DailyHealthService.live)store.active(false,"Sesión interrumpida · cobertura parcial");
        overview=WatchUi.text(this,"",15,WatchUi.INK);WatchUi.add(body,overview);
        pulse=new Switch(this);pulse.setText("Muestras de pulso cada 15 min aprox.");WatchUi.add(body,pulse);
        hints=new Switch(this);hints.setText("Sugerir entrenamientos");WatchUi.add(body,hints);
        action("Iniciar seguimiento (24 h máx.)",this::request);
        action("Detener seguimiento",()->{stopService(new Intent(this,DailyHealthService.class));store.active(false,"Seguimiento detenido");render();});
        action("Salud del sistema · sueño y caídas",()->open(PlatformHealthActivity.class));
        action("Ciclismo y fuerza",()->open(TimedWorkoutActivity.class));
        action("Bienestar",()->open(StressCheckActivity.class));
        action("Preparar lecturas de pulso para Salud",()->new android.app.AlertDialog.Builder(this).setMessage("Copiar hasta diez lecturas de pulso de hoy al Historial para compartirlas después. Revisá que no coincidan con registros de otra app.").setNegativeButton("Cancelar",null).setPositiveButton("Preparar",(d,w)->preparePulse()).show());
        action("Sueño · registro",()->open(SleepDiaryActivity.class));
        action("Sensores / SpO₂",()->open(HealthSensorsActivity.class));
        action("Borrar historial diario",()->new android.app.AlertDialog.Builder(this).setMessage("¿Detener seguimiento y borrar pasos y pulso diarios?").setNegativeButton("Cancelar",null).setPositiveButton("Borrar",(d,w)->{stopService(new Intent(this,DailyHealthService.class));PlatformHealthActivity.prefs(this).edit().putBoolean("enabled",false).putBoolean("restore",false).remove("open").apply();androidx.work.WorkManager.getInstance(this).cancelUniqueWork("restore-platform-health");new Thread(()->{try{PlatformHealthRegistration.stop(getApplicationContext());}catch(Exception ignored){}}).start();store.clear();render();}).show());
        text("Cobertura parcial: no cuenta pasos anteriores al inicio ni garantiza medición con el reloj suspendido. No es monitor médico. Podés preparar lecturas de pulso para compartir; no se exporta el total diario de pasos por riesgo de solapamiento.",11,WatchUi.MUTED);
    }
    private void preparePulse(){
        JSONArray samples=store.day(LocalDate.now().toString()).optJSONArray("pulse");if(samples==null){error("Sin lecturas");return;}
        int count=0;
        for(int i=samples.length()-1;i>=0&&count<10;i--){JSONObject row=samples.optJSONObject(i);if(row==null)continue;
            long time=row.optLong("time",-1);int bpm=row.optInt("bpm",-1);if(time<=0||bpm<20||bpm>250)continue;
            try{String id=java.util.UUID.nameUUIDFromBytes(("daily-pulse:"+time).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
                new HealthHistory(this).save(new JSONObject().put("id",id).put("kind","heart").put("time",time).put("bpm",bpm));count++;
            }catch(Exception e){break;}
        }
        error(count+" lecturas preparadas en Historial");
    }
    private void request(){
        if(DailyHealthService.live){error("Ya hay una sesión activa");return;}
        if(Build.VERSION.SDK_INT>=29&&checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION},1);return;}
        if(pulse.isChecked()&&checkSelfPermission(Manifest.permission.BODY_SENSORS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.BODY_SENSORS},2);return;}
        begin();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(!visible)return;if(g.length>0&&g[0]==0)request();else error("Permiso no concedido");}
    private void begin(){if(!visible)return;try{startForegroundService(new Intent(this,DailyHealthService.class).setAction(DailyHealthService.START).putExtra("pulse",pulse.isChecked()).putExtra("hints",hints.isChecked()));}catch(RuntimeException e){error("No se pudo iniciar");}}
    private void render(){
        StringBuilder s=new StringBuilder(store.status()).append("\n");
        LocalDate today=LocalDate.now();
        for(int i=0;i<7;i++){
            String day=today.minusDays(i).toString();JSONObject row=store.day(day);if(i>0&&!row.has("steps")&&!row.has("pulse")&&!row.has("platformSteps"))continue;
            s.append("\n").append(i==0?"Hoy":day).append(" · ").append(DailyHealthStore.description(row));
            JSONArray samples=row.optJSONArray("pulse");if(samples!=null&&samples.length()>0){long sum=0;int n=0,lo=250,hi=0;for(int j=0;j<samples.length();j++){JSONObject x=samples.optJSONObject(j);if(x==null)continue;int bpm=x.optInt("bpm");if(bpm<20||bpm>250)continue;sum+=bpm;n++;lo=Math.min(lo,bpm);hi=Math.max(hi,bpm);}if(n>0)s.append("\nPulso muestreado: ").append(Math.round(sum/(double)n)).append(" lpm · ").append(lo).append("–").append(hi).append(" · ").append(n).append(" lecturas");}
            s.append("\n");
        }
        overview.setText(s.toString());pulse.setEnabled(!store.active());hints.setEnabled(!store.active());
    }
    @Override protected void onResume(){super.onResume();visible=true;handler.removeCallbacks(refresh);handler.post(refresh);}
    @Override protected void onPause(){visible=false;handler.removeCallbacks(refresh);super.onPause();}
}
