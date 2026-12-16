package ar.ricefish.bridge;
import android.os.Bundle;
import android.widget.*;
import java.time.*;
import java.util.*;
import org.json.*;
public final class ItineraryActivity extends TravelScreen {
    @Override public void onCreate(Bundle b){super.onCreate(b);render();}
    private void render(){
        page("Itinerario",true);
        Spinner kind=choice(new String[]{"Hotel","Excursión","Traslado","Vuelo","Actividad"});
        EditText title=field("Nombre",80,1),when=field("Fecha y hora con zona ISO",40,1),notes=field("Dirección o detalle",160,1);
        when.setText(OffsetDateTime.now().withSecond(0).withNano(0).toString());
        action("Agregar",()->{try{String name=value(title);if(name.isEmpty())throw new IllegalArgumentException();OffsetDateTime date=OffsetDateTime.parse(value(when));addRecord("itinerary",new JSONObject().put("name",name).put("kind",kind.getSelectedItem()).put("when",date.toString()).put("notes",value(notes)),100);render();}catch(Exception e){error("Usá fecha ISO con zona, ej. 2026-12-16T10:00-03:00");}});
        JSONArray rows=records("itinerary");ArrayList<Integer> order=new ArrayList<>();for(int i=0;i<rows.length();i++)if(rows.optJSONObject(i)!=null)order.add(i);
        order.sort(Comparator.comparing(i->{try{return OffsetDateTime.parse(rows.optJSONObject(i).optString("when")).toInstant();}catch(Exception e){return Instant.MAX;}}));
        for(int i:order){JSONObject row=rows.optJSONObject(i);text(row.optString("kind")+" · "+row.optString("when"),12,WatchUi.BLUE);text(row.optString("name")+"\n"+row.optString("notes"),16,WatchUi.INK);action("Eliminar actividad",()->removeRecord("itinerary",i,this::render));}
        text("Hasta 100 actividades offline. Sin importación de correo ni alarmas.",11,WatchUi.MUTED);
    }
}
