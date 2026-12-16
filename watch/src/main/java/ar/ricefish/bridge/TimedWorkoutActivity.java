package ar.ricefish.bridge;
import android.os.*;
import android.widget.*;
import java.util.UUID;
import org.json.JSONObject;
public final class TimedWorkoutActivity extends TravelScreen {
    private long start,activeStart,elapsed,startEpoch;
    private String type;
    private TextView timer;private Spinner mode;private Button begin,pause,finish;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable tick=new Runnable(){public void run(){refresh();if(start>0)handler.postDelayed(this,1000);}};
    @Override public void onCreate(Bundle b){super.onCreate(b);page("Ciclismo y fuerza",true);
        mode=choice(new String[]{"Ciclismo","Fuerza"});timer=WatchUi.text(this,"00:00",30,WatchUi.INK);WatchUi.add(body,timer);
        begin=WatchUi.action(this,"Iniciar",WatchUi.GREEN,()->{if(start!=0)return;start=SystemClock.elapsedRealtime();startEpoch=System.currentTimeMillis()/1000;activeStart=start;elapsed=0;type=mode.getSelectedItemPosition()==0?"cycling":"strength";handler.post(tick);refresh();});WatchUi.add(body,begin);
        pause=WatchUi.action(this,"Pausar",WatchUi.CARD,()->{if(start==0)return;long now=SystemClock.elapsedRealtime();if(activeStart>0){elapsed+=now-activeStart;activeStart=0;}else activeStart=now;refresh();});WatchUi.add(body,pause);
        finish=WatchUi.action(this,"Guardar entrenamiento",WatchUi.CARD,this::save);WatchUi.add(body,finish);
        action("Descartar",()->new android.app.AlertDialog.Builder(this).setMessage("¿Descartar sesión?").setNegativeButton("Cancelar",null).setPositiveButton("Descartar",(d,w)->reset()).show());
        text("Cronómetro manual sin estimar pasos, calorías ni distancia. Hasta una hora. Al salir de la pantalla se pausa; el proceso no restaura sesiones.",11,WatchUi.MUTED);refresh();
    }
    private long duration(){return Math.min(3600000,elapsed+(activeStart>0?SystemClock.elapsedRealtime()-activeStart:0));}
    private void refresh(){long ms=duration();timer.setText(String.format(java.util.Locale.ROOT,"%02d:%02d",ms/60000,ms/1000%60));if(start>0&&ms>=3600000){elapsed=3600000;activeStart=0;}begin.setEnabled(start==0);mode.setEnabled(start==0);finish.setEnabled(start>0&&ms>=1000);pause.setEnabled(start>0&&ms<3600000);pause.setText(activeStart>0?"Pausar":"Reanudar");}
    private void save(){long seconds=duration()/1000;if(start==0||seconds<1)return;long end=System.currentTimeMillis()/1000;try{if(end<=startEpoch||end-startEpoch>86400||seconds>end-startEpoch)throw new IllegalArgumentException();new HealthHistory(this).save(new JSONObject().put("id",UUID.randomUUID().toString()).put("kind","timed_workout").put("workout",type).put("start",startEpoch).put("end",end).put("activeSeconds",seconds));reset();error("Entrenamiento guardado");}catch(Exception e){error("No se pudo guardar");}}
    private void reset(){start=0;startEpoch=0;activeStart=0;elapsed=0;handler.removeCallbacks(tick);refresh();}
    @Override protected void onPause(){if(activeStart>0){elapsed=duration();activeStart=0;}handler.removeCallbacks(tick);super.onPause();}
    @Override protected void onResume(){super.onResume();if(start>0)handler.post(tick);}
}
