package ar.ricefish.bridge;
import android.os.*;
import android.widget.*;
import org.json.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class SmartStackActivity extends TravelScreen {
    @Override public void onCreate(Bundle b){super.onCreate(b);}
    @Override protected void onResume(){super.onResume();render();}
    private void card(String title,String subtitle,Class<?> target,int color){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);int pad=WatchUi.dp(this,12);box.setPadding(pad,pad,pad,pad);box.setBackground(WatchUi.ripple(this,WatchUi.CARD,18));
        box.addView(WatchUi.text(this,title,12,color));TextView value=WatchUi.text(this,subtitle,16,WatchUi.INK);value.setMaxLines(4);box.addView(value);box.setFocusable(true);box.setOnClickListener(v->open(target));WatchUi.add(body,box);
    }
    private void render(){
        page("Widgets",true);
        long now=Instant.now().getEpochSecond();String flight=PinnedFlight.label(this,now);
        if(!flight.isEmpty())card("Vuelos",flight,FlightActivity.class,WatchUi.BLUE);
        JSONObject next=null;Instant earliest=null;
        for(int i=0;i<records("phone_events").length();i++){JSONObject row=records("phone_events").optJSONObject(i);if(row==null)continue;try{Instant t=Instant.parse(row.getString("start"));if(t.isAfter(Instant.ofEpochSecond(now))&&(earliest==null||t.isBefore(earliest))){next=row;earliest=t;}}catch(Exception ignored){}}
        if(next!=null)card("Calendario · copia local",next.optString("name")+"\n"+DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault()).format(earliest),PhoneToolsActivity.class,WatchUi.ORANGE);
        JSONObject day=new DailyHealthStore(this).day(LocalDate.now().toString());
        card("Actividad",day.optBoolean("stepObserved")?day.optLong("steps")+" pasos · cobertura parcial":"Sin seguimiento diario",DailyHealthActivity.class,WatchUi.GREEN);
        String weather=store("weather").getString("display","");String fetched=store("weather").getString("fetched","");
        if(!weather.isEmpty()){String[] lines=weather.split("\n");card("Clima · última consulta",(lines.length>1?lines[0]+"\n"+lines[1]:lines[0])+"\n"+fetched,TravelWeatherActivity.class,WatchUi.BLUE);}
        MediaSnapshot.Track track=MediaSnapshot.current();
        card("Música",track==null?"Abrir reproducción en vivo":track.title()+"\n"+track.artist()+" · última compartida",AmsActivity.class,WatchUi.GREEN);
        if(flight.isEmpty())card("Vuelos","Sin vuelo fijado",FlightActivity.class,WatchUi.BLUE);
        if(next==null)card("Calendario","Sin próximos eventos compartidos",PhoneToolsActivity.class,WatchUi.ORANGE);
        action("Modo viaje",()->open(TravelModeActivity.class));
        text("Los widgets usan información local disponible, no solicitan datos en segundo plano.",11,WatchUi.MUTED);
    }
}
