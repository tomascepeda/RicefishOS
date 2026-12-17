package ar.ricefish.bridge;
import android.content.*;
import org.json.*;
import java.time.*;
import java.util.UUID;

/** One explicitly selected leg. Local private cache, no networking from watch face. */
final class PinnedFlight {
    static final long MAX_CACHE=172800;
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("pinned_flight",Context.MODE_PRIVATE);}
    static String field(JSONObject f,String k){String s=f.optString(k,"").trim();return "null".equals(s)?"":s.substring(0,Math.min(100,s.length()));}
    static JSONObject read(Context c){
        try{return new JSONObject(prefs(c).getString("record",""));}catch(JSONException e){return null;}
    }
    static JSONObject snapshot(FlightQuery q,JSONObject leg,JSONObject data)throws Exception{
        String origin=field(leg,"origin"),destination=field(leg,"destination");
        if(!origin.matches("[A-Z]{3}")||!destination.matches("[A-Z]{3}"))throw new IllegalArgumentException();
        Instant scheduled=FlightCountdown.parse(field(leg,"departureScheduled"));
        Instant revised=FlightCountdown.parse(field(leg,"departureRevised"));
        Instant fetched=Instant.parse(data.getString("fetchedAt"));
        long now=Instant.now().getEpochSecond();
        if(scheduled==null||fetched.getEpochSecond()>now+300||fetched.getEpochSecond()<now-MAX_CACHE)throw new IllegalArgumentException();
        return new JSONObject().put("number",q.number()).put("date",q.date()).put("origin",origin).put("destination",destination)
            .put("scheduled",scheduled.getEpochSecond()).put("departure",(revised==null?scheduled:revised).getEpochSecond()).put("hasRevisedDeparture",revised!=null).put("fetched",fetched.getEpochSecond())
            .put("gate",field(leg,"gate")).put("terminal",field(leg,"terminal")).put("status",field(leg,"status"));
    }
    static synchronized void pin(Context c,JSONObject row)throws JSONException{
        row.put("id",UUID.randomUUID().toString()).put("alertsUntil",0);
        prefs(c).edit().putString("record",row.toString()).apply();
        FlightAlerts.cancel(c);
    }
    static synchronized void clear(Context c){prefs(c).edit().remove("record").apply();FlightAlerts.cancel(c);}
    static String label(Context c,long now){
        JSONObject row=read(c);if(row==null)return "";
        long fetched=row.optLong("fetched",0),departure=row.optLong("departure",0);
        if(fetched<=0||now-fetched>MAX_CACHE||departure<now-7200)return "";
        return row.optString("number")+" · "+FlightCountdown.label(departure,now,fetched,row.optString("status"));
    }
    static synchronized boolean enableAlerts(Context c){
        JSONObject row=read(c);if(row==null)return false;
        long now=Instant.now().getEpochSecond();
        if(row.optLong("departure")<=now||row.optLong("departure")>now+86400||now-row.optLong("fetched")>MAX_CACHE)return false;
        try{row.put("alertsUntil",Math.min(now+86400,row.optLong("departure")+7200));prefs(c).edit().putString("record",row.toString()).apply();FlightAlerts.schedule(c);return true;}catch(JSONException e){return false;}
    }
    static synchronized void stopAlerts(Context c){
        JSONObject row=read(c);if(row!=null)try{row.put("alertsUntil",0);prefs(c).edit().putString("record",row.toString()).apply();}catch(JSONException ignored){}
        FlightAlerts.cancel(c);
    }
    static synchronized void expire(Context c,JSONObject old){
        JSONObject current=read(c);
        if(current!=null&&old!=null&&current.optString("id").equals(old.optString("id"))&&current.optLong("alertsUntil")==old.optLong("alertsUntil")&&current.optLong("alertsUntil")<=Instant.now().getEpochSecond())stopAlerts(c);
    }
    static synchronized boolean update(Context c,JSONObject old,JSONObject next){
        JSONObject current=read(c);long now=Instant.now().getEpochSecond();
        if(current==null||!current.optString("id").equals(old.optString("id"))||current.optLong("alertsUntil")!=old.optLong("alertsUntil")||current.optLong("alertsUntil")<=now||next.optLong("fetched")<current.optLong("fetched"))return false;
        try{
            next.put("id",current.getString("id")).put("alertsUntil",current.getLong("alertsUntil"));
            prefs(c).edit().putString("record",next.toString()).apply();
            return true;
        }catch(JSONException e){return false;}
    }
}
