package ar.ricefish.bridge;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.time.*;
import java.util.*;

public final class ActivityStatsActivity extends Activity {
    private LinearLayout body;
    private int period=7;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);
        int pad=WatchUi.dp(this,14);body.setPadding(pad,pad,pad,pad);scroll.addView(body);setContentView(scroll);
    }
    @Override protected void onResume(){super.onResume();render();}
    private void render(){
        body.removeAllViews();body.addView(WatchUi.heading(this,"Actividad"));
        LinearLayout buttons=new LinearLayout(this);body.addView(buttons);
        for(int n:new int[]{1,7,30}){Button b=WatchUi.action(this,n==1?"Hoy":n+"d",period==n?0xff235b35:WatchUi.CARD,()->{period=n;render();});b.setMinWidth(0);buttons.addView(b,new LinearLayout.LayoutParams(0,-2,1));}
        List<ActivityStatistics.Entry> entries=new ArrayList<>();
        for(JSONObject row:new HealthHistory(this).list()){
            String kind=row.optString("kind","steps");
            if(kind.equals("heart"))entries.add(new ActivityStatistics.Entry(row.optString("id"),row.optLong("time"),0,0,false,row.optInt("bpm",-1)));
            else if(kind.equals("steps"))entries.add(new ActivityStatistics.Entry(row.optString("id"),row.optLong("end"),row.optLong("steps",-1),row.optLong("activeSeconds",row.optLong("end")-row.optLong("start")),!row.optString("workout").isEmpty(),0));
        }
        ZoneId zone=ZoneId.systemDefault();
        var days=ActivityStatistics.days(entries,LocalDate.now(zone),zone,period,Instant.now().getEpochSecond());
        long steps=0,seconds=0,sum=0;int workouts=0,readings=0;
        for(var d:days){steps+=d.steps();seconds+=d.seconds();workouts+=d.workouts();readings+=d.readings();sum+=d.bpmSum();}
        metric(String.format(Locale.getDefault(),"%,d",steps),"Pasos registrados",WatchUi.GREEN);
        if(period>1){Bars bars=new Bars(days);body.addView(bars,new LinearLayout.LayoutParams(-1,WatchUi.dp(this,62)));}
        metric(String.format(Locale.getDefault(),"%d",seconds/60),"Minutos registrados",WatchUi.ORANGE);
        metric(String.valueOf(workouts),"Entrenamientos",WatchUi.BLUE);
        metric(readings==0?"—":Math.round(sum/(double)readings)+" lpm","Promedio de "+readings+" lecturas guardadas",WatchUi.RED);
        WatchUi.add(body,WatchUi.text(this,"Solo sesiones guardadas en RicefishOS; no representa actividad de todo el día. El registro se asigna al día en que finalizó.",11,WatchUi.MUTED));
        WatchUi.add(body,WatchUi.action(this,"Historial",WatchUi.CARD,()->startActivity(new android.content.Intent(this,HealthHistoryActivity.class))));
    }
    private void metric(String value,String label,int color){
        LinearLayout card=new LinearLayout(this);card.setOrientation(1);int p=WatchUi.dp(this,10);card.setPadding(p,p,p,p);card.setBackground(WatchUi.shape(this,WatchUi.CARD,18));
        card.addView(WatchUi.text(this,value,25,color));card.addView(WatchUi.text(this,label,11,WatchUi.MUTED));WatchUi.add(body,card);
    }
    private final class Bars extends View {
        private final List<ActivityStatistics.Day> days;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Bars(List<ActivityStatistics.Day> days){super(ActivityStatsActivity.this);this.days=days;StringBuilder description=new StringBuilder("Pasos por día: ");for(var d:days)description.append(d.date()).append(": ").append(d.steps()).append("; ");setContentDescription(description);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(),cell=w/days.size();long max=1;
            for(var day:days)max=Math.max(max,day.steps());
            for(int i=0;i<days.size();i++){
                long steps=days.get(i).steps();float bar=steps==0?2:Math.max(2,(h-8)*steps/max);
                paint.setColor(steps==0?0xff303034:WatchUi.GREEN);
                c.drawRoundRect(i*cell+1,h-bar,(i+1)*cell-1,h,2,2,paint);
            }
        }
    }
}
