package ar.ricefish.bridge;
import android.os.*;
import android.widget.*;
import org.json.*;
import java.time.Instant;
public final class StressCheckActivity extends TravelScreen {
    @Override public void onCreate(Bundle b){super.onCreate(b);render();}
    private void render(){page("Bienestar",true);text("¿Cómo percibís tu nivel de tensión?",16,WatchUi.INK);
        Spinner rating=choice(new String[]{"1 · Muy bajo","2 · Bajo","3 · Medio","4 · Alto","5 · Muy alto"});
        action("Registrar",()->{try{addRecord("wellbeing",new JSONObject().put("level",rating.getSelectedItemPosition()+1).put("time",Instant.now().toString()),60);render();}catch(Exception e){error("Historial lleno");}});
        JSONArray rows=records("wellbeing");for(int i=rows.length()-1;i>=0;i--){int index=i;JSONObject row=rows.optJSONObject(i);if(row!=null)action(row.optString("time")+" · "+row.optInt("level")+"/5",()->removeRecord("wellbeing",index,this::render));}
        text("Autoevaluación subjetiva, no mide estrés ni variabilidad cardíaca. No diagnostica condiciones.",11,WatchUi.MUTED);}
}
