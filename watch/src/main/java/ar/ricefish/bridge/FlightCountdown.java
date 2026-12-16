package ar.ricefish.bridge;
import java.time.*;
public final class FlightCountdown {
    private FlightCountdown(){}
    public static Instant parse(String value){
        if(value==null||value.length()>64)return null;
        try{return OffsetDateTime.parse(value.trim().replace(' ','T')).toInstant();}
        catch(java.time.DateTimeException e){return null;}
    }
    /** Never infer a cleared delay just because a refresh omitted the revised time. */
    public static long effectiveDeparture(long previousSchedule,long previousDeparture,long scheduled,Long revised){
        if(revised!=null)return revised;
        return previousSchedule==scheduled&&previousDeparture>0?previousDeparture:scheduled;
    }
    public static String label(long departure,long now,long fetched,String status){
        if("Canceled".equalsIgnoreCase(status)||"Cancelled".equalsIgnoreCase(status))return "Cancelado";
        long diff=departure-now;
        if(diff<=0)return "Salida prevista pasada";
        long minutes=(diff+59)/60;
        String time=minutes>=1440?minutes/1440+"d "+minutes/60%24+"h":minutes/60+"h "+minutes%60+"m";
        return (now-fetched>1800||fetched>now?"Últ. dato · ":"En ")+time;
    }
    public static boolean changed(String old,String next){return old!=null&&!old.trim().isEmpty()&&next!=null&&!next.trim().isEmpty()&&!old.equals(next);}
}
