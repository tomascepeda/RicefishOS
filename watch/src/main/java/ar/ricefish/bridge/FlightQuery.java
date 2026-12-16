package ar.ricefish.bridge;
import java.time.LocalDate;
import java.util.Locale;
public record FlightQuery(String number,String date){
    public FlightQuery{
        number=number.trim().toUpperCase(Locale.ROOT).replace(" ","");
        if(!number.matches("[A-Z0-9]{2}[0-9]{1,4}[A-Z]?")||!number.substring(0,2).matches(".*[A-Z].*"))throw new IllegalArgumentException("Número de vuelo");
        if(!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw new IllegalArgumentException("Fecha");
        LocalDate.parse(date);
    }
    public String key(){return number+" "+date;}
}
