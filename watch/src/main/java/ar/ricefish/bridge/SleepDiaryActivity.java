package ar.ricefish.bridge;
import android.os.Bundle;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import org.json.*;
public final class SleepDiaryActivity extends TravelScreen {
    @Override public void onCreate(Bundle b){super.onCreate(b);render();}
    private void render(){
        page("Sueño",true);var p=store("sleep");
        String pending=p.getString("start","");
        if(pending.isEmpty())action("Me voy a dormir",()->{p.edit().putString("start",Instant.now().toString()).apply();render();});
        else{
            text("Inicio marcado: "+pending,14,WatchUi.INK);
            action("Me desperté",()->{try{Instant start=Instant.parse(pending),end=Instant.now();long minutes=Duration.between(start,end).toMinutes();if(minutes<1||minutes>1440)throw new IllegalArgumentException();addRecord("sleep",new JSONObject().put("start",start.toString()).put("end",end.toString()).put("minutes",minutes),60);p.edit().remove("start").apply();render();}catch(Exception e){error("Intervalo inválido o historial lleno");}});
            action("Cancelar intervalo",()->{p.edit().remove("start").apply();render();});
        }
        for(JSONObject row:new HealthHistory(this).list())if("sleep".equals(row.optString("kind")))text("Detectado por Wear OS · "+Instant.ofEpochSecond(row.optLong("start"))+" · "+(row.optLong("end")-row.optLong("start"))/60+" min",13,WatchUi.INK);
        action("Gestionar detección automática",()->open(PlatformHealthActivity.class));
        JSONArray rows=records("sleep");
        DateTimeFormatter fmt=DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.systemDefault());
        for(int i=rows.length()-1;i>=0;i--){final int index=i;JSONObject row=rows.optJSONObject(i);if(row==null)continue;try{long m=row.getLong("minutes");text(fmt.format(Instant.parse(row.getString("start")))+" – "+fmt.format(Instant.parse(row.getString("end")))+"\n"+m/60+" h "+m%60+" min en intervalo marcado",15,WatchUi.INK);action("Eliminar",()->removeRecord("sleep",index,this::render));}catch(Exception ignored){}}
        text("Diario manual de descanso, no mide sueño efectivo, fases REM/profundo ni despertares. Hasta 60 intervalos locales. No exportado a Apple Salud.",11,WatchUi.MUTED);
    }
}
