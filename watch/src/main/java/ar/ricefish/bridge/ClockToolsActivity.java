package ar.ricefish.bridge;
import android.app.Activity;
import android.content.Intent;
import android.os.*;
import android.provider.AlarmClock;
import android.view.Gravity;
import android.widget.*;

public final class ClockToolsActivity extends Activity {
    private LinearLayout body;
    private TextView time,state,laps;
    private boolean stopwatch,running,finished;
    private long duration=60000,preset=60000,deadline,accumulated,started;
    private int lapCount;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable tick=new Runnable(){public void run(){update();handler.postDelayed(this,100);}};
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        if(saved!=null){stopwatch=saved.getBoolean("stopwatch");running=saved.getBoolean("running");finished=saved.getBoolean("finished");duration=saved.getLong("duration",60000);preset=saved.getLong("preset",60000);deadline=saved.getLong("deadline");accumulated=saved.getLong("accumulated");started=saved.getLong("started");}
        ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);int pad=WatchUi.dp(this,14);body.setPadding(pad,pad,pad,pad);scroll.addView(body);setContentView(scroll);render();
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putBoolean("stopwatch",stopwatch);out.putBoolean("running",running);out.putBoolean("finished",finished);out.putLong("duration",duration);out.putLong("preset",preset);out.putLong("deadline",deadline);out.putLong("accumulated",accumulated);out.putLong("started",started);}
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(tick);handler.post(tick);}
    @Override protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
    private void render(){
        body.removeAllViews();body.addView(WatchUi.heading(this,stopwatch?"Cronómetro":"Temporizador"));
        time=WatchUi.text(this,"00:00",34,WatchUi.INK);time.setGravity(Gravity.CENTER);WatchUi.add(body,time);
        state=WatchUi.text(this,"",12,WatchUi.MUTED);state.setGravity(Gravity.CENTER);WatchUi.add(body,state);
        if(!stopwatch){
            LinearLayout row=new LinearLayout(this);body.addView(row);
            for(int m:new int[]{1,5,10}){Button key=WatchUi.action(this,m+"m",WatchUi.CARD,()->{if(!running){preset=duration=m*60000L;finished=false;update();}});row.addView(key,new LinearLayout.LayoutParams(0,-2,1));}
        }
        WatchUi.add(body,WatchUi.action(this,"Iniciar / pausar",0xff235b35,this::toggle));
        WatchUi.add(body,WatchUi.action(this,"Reiniciar",WatchUi.CARD,()->{running=false;finished=false;duration=preset;accumulated=0;lapCount=0;if(laps!=null)laps.setText("");update();}));
        if(stopwatch){laps=WatchUi.text(this,"",12,WatchUi.MUTED);WatchUi.add(body,WatchUi.action(this,"Vuelta",WatchUi.CARD,()->{if(running&&lapCount<20){laps.append("V"+(++lapCount)+"  "+ClockMath.format(elapsed(),true)+"\n");}}));WatchUi.add(body,laps);}else laps=null;
        WatchUi.add(body,WatchUi.action(this,stopwatch?"Temporizador":"Cronómetro",WatchUi.CARD,()->{running=false;finished=false;accumulated=0;lapCount=0;stopwatch=!stopwatch;render();}));
        WatchUi.add(body,WatchUi.action(this,"Alarmas del sistema",WatchUi.CARD,()->{try{startActivity(new Intent(AlarmClock.ACTION_SHOW_ALARMS));}catch(android.content.ActivityNotFoundException e){state.setText("Alarmas no disponibles");}}));
        WatchUi.add(body,WatchUi.text(this,"Aviso del temporizador solo mientras esta pantalla está activa.",11,WatchUi.MUTED));update();
    }
    private long elapsed(){return accumulated+(running?SystemClock.elapsedRealtime()-started:0);}
    private void toggle(){
        long now=SystemClock.elapsedRealtime();
        if(stopwatch){if(running){accumulated=elapsed();running=false;}else{started=now;running=true;}}
        else if(running){duration=ClockMath.remaining(deadline,now);running=false;finished=duration==0;}else{if(duration==0)duration=preset;deadline=now+duration;running=true;finished=false;}
        update();
    }
    private void update(){
        if(time==null)return;
        long value=stopwatch?elapsed():running?ClockMath.remaining(deadline,SystemClock.elapsedRealtime()):duration;
        if(!stopwatch&&running&&value==0){running=false;duration=0;finished=true;time.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);}
        time.setText(ClockMath.format(stopwatch?value:(value+999)/1000*1000,stopwatch));state.setText(finished?"Finalizado":running?"En marcha":"En pausa");
    }
}
