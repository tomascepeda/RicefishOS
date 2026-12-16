package ar.ricefish.bridge;
import android.content.*;
import org.json.*;
import java.time.*;
import java.util.*;
final class DailyHealthStore {
    // The foreground service and passive callbacks use different store instances.
    private static final Object DAY_LOCK = new Object();
    private final SharedPreferences prefs;
    DailyHealthStore(Context c){prefs=c.getSharedPreferences("daily_health",Context.MODE_PRIVATE);}
    JSONObject day(String date){try{return new JSONObject(prefs.getString("day_"+date,"{}"));}catch(JSONException e){return new JSONObject();}}
    private void write(String date,JSONObject row){
        LocalDate cutoff=LocalDate.now().minusDays(30);
        SharedPreferences.Editor editor=prefs.edit();
        if(!LocalDate.parse(date).isBefore(cutoff))editor.putString("day_"+date,row.toString());
        for(String key:prefs.getAll().keySet())if(key.startsWith("day_"))try{if(LocalDate.parse(key.substring(4)).isBefore(cutoff))editor.remove(key);}catch(java.time.format.DateTimeParseException e){editor.remove(key);}
        editor.apply();
    }
    static long effectiveSteps(JSONObject row){return row.has("platformSteps")?row.optLong("platformSteps"):row.optLong("steps");}
    static boolean observed(JSONObject row){return row.has("platformSteps")||row.optBoolean("stepObserved");}
    static String description(JSONObject row){return observed(row)?effectiveSteps(row)+" pasos · "+(row.has("platformSteps")?"Wear OS":"cobertura parcial"):"Sin datos de pasos";}
    void platformSteps(String day,long value,long stamp)throws JSONException{
        synchronized(DAY_LOCK){
            JSONObject row=day(day);
            if(stamp<=row.optLong("platformStepAt",0))return;
            row.put("platformSteps",value).put("platformStepAt",stamp);
            write(day,row);
        }
    }
    void steps(String day,long delta,long stamp,boolean gap)throws JSONException{
        synchronized(DAY_LOCK){
            JSONObject row=day(day);row.put("steps",Math.min(200000,row.optLong("steps")+delta)).put("lastStepAt",stamp).put("stepObserved",true);
            if(gap)row.put("partial",true);write(day,row);
        }
    }
    void pulse(String day,int bpm,long stamp)throws JSONException{
        synchronized(DAY_LOCK){
            JSONObject row=day(day);JSONArray samples=row.optJSONArray("pulse");if(samples==null)samples=new JSONArray();
            for(int i=0;i<samples.length();i++){JSONObject old=samples.optJSONObject(i);if(old!=null&&Math.abs(old.optLong("time")-stamp)<60)return;}
            if(samples.length()>=100)return;
            samples.put(new JSONObject().put("bpm",bpm).put("time",stamp));row.put("pulse",samples);write(day,row);
        }
    }
    boolean active(){return prefs.getBoolean("active",false);}
    void active(boolean value,String message){prefs.edit().putBoolean("active",value).putString("status",message).apply();}
    String status(){return prefs.getString("status","Seguimiento no iniciado");}
    void clear(){synchronized(DAY_LOCK){prefs.edit().clear().apply();}}
}
