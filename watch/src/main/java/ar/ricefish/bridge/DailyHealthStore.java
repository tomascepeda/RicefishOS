package ar.ricefish.bridge;
import android.content.*;
import org.json.*;
import java.time.*;
import java.util.*;
final class DailyHealthStore {
    private final SharedPreferences prefs;
    DailyHealthStore(Context c){prefs=c.getSharedPreferences("daily_health",Context.MODE_PRIVATE);}
    JSONObject day(String date){try{return new JSONObject(prefs.getString("day_"+date,"{}"));}catch(JSONException e){return new JSONObject();}}
    void write(String date,JSONObject row){
        LocalDate today=LocalDate.now();SharedPreferences.Editor editor=prefs.edit().putString("day_"+date,row.toString());
        for(String key:prefs.getAll().keySet())if(key.startsWith("day_"))try{if(LocalDate.parse(key.substring(4)).isBefore(today.minusDays(30)))editor.remove(key);}catch(Exception e){editor.remove(key);}
        editor.apply();
    }
    void steps(String day,long delta,long stamp,boolean gap)throws JSONException{
        JSONObject row=day(day);row.put("steps",Math.min(200000,row.optLong("steps")+delta)).put("lastStepAt",stamp).put("stepObserved",true);
        if(gap)row.put("partial",true);write(day,row);
    }
    void pulse(String day,int bpm,long stamp)throws JSONException{
        JSONObject row=day(day);JSONArray samples=row.optJSONArray("pulse");if(samples==null)samples=new JSONArray();
        if(samples.length()>=100)return;
        samples.put(new JSONObject().put("bpm",bpm).put("time",stamp));row.put("pulse",samples);write(day,row);
    }
    boolean active(){return prefs.getBoolean("active",false);}
    void active(boolean value,String message){prefs.edit().putBoolean("active",value).putString("status",message).apply();}
    String status(){return prefs.getString("status","Seguimiento no iniciado");}
    void clear(){prefs.edit().clear().apply();}
}
