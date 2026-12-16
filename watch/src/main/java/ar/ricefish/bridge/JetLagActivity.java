package ar.ricefish.bridge;
import android.os.Bundle;
import android.widget.*;
import java.time.*;
import java.util.*;
public final class JetLagActivity extends TravelScreen {
    @Override public void onCreate(Bundle b){
        super.onCreate(b);page("Jet lag",false);
        String[] zones=ZoneId.getAvailableZoneIds().stream().sorted().toArray(String[]::new);
        text("Zona de origen",12,WatchUi.MUTED);Spinner from=choice(zones);from.setSelection(Arrays.asList(zones).indexOf("America/Argentina/Buenos_Aires"));
        text("Zona de destino",12,WatchUi.MUTED);Spinner to=choice(zones);to.setSelection(Arrays.asList(zones).indexOf("Europe/London"));
        EditText date=field("Fecha AAAA-MM-DD",10,1),bed=field("Hora de dormir local HH:mm",5,1),wake=field("Hora de despertar HH:mm",5,1);
        date.setText(LocalDate.now().toString());bed.setText("23:00");wake.setText("07:00");
        TextView result=WatchUi.text(this,"—",15,WatchUi.INK);WatchUi.add(body,result);
        action("Comparar horarios",()->{try{
            String a=(String)from.getSelectedItem(),z=(String)to.getSelectedItem();LocalDate d=LocalDate.parse(value(date));
            LocalTime sleep=LocalTime.parse(value(bed)),rise=LocalTime.parse(value(wake));
            ZonedDateTime start=TravelMath.localAt(d.toString(),sleep.toString(),z),end=TravelMath.localAt((rise.isAfter(sleep)?d:d.plusDays(1)).toString(),rise.toString(),z);
            long offset=start.getOffset().getTotalSeconds()-start.withZoneSameInstant(ZoneId.of(a)).getOffset().getTotalSeconds();
            result.setText("Destino: "+start.toLocalTime()+" – "+end.toLocalTime()+"\nEquivalente origen: "+start.withZoneSameInstant(ZoneId.of(a)).toLocalDateTime()+" – "+end.withZoneSameInstant(ZoneId.of(a)).toLocalDateTime()+"\nDiferencia: "+(offset/3600.0)+" h");
        }catch(Exception e){result.setText("Revisá fecha, hora o cambio de horario de verano.");}});
        text("Comparador de horarios de descanso elegido por vos. No prescribe tratamientos, luz ni medicación.",11,WatchUi.MUTED);
    }
}
