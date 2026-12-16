package ar.ricefish.bridge;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import java.util.*;
final class AppPreferences {
    private final SharedPreferences prefs;
    AppPreferences(Context c){prefs=c.getSharedPreferences("app_layout",Context.MODE_PRIVATE);}
    private List<String> read(String key){
        ArrayList<String> result=new ArrayList<>();
        try{JSONArray a=new JSONArray(prefs.getString(key,"[]"));for(int i=0;i<Math.min(256,a.length());i++){String id=a.getString(i);if(!id.isEmpty()&&id.length()<=512)result.add(id);}}
        catch(Exception ignored){}return result;
    }
    List<String> order(){return read("order");}
    Set<String> favorites(){return new LinkedHashSet<>(read("favorites"));}
    void saveOrder(List<String> ids){prefs.edit().putString("order",new JSONArray(ids).toString()).apply();}
    void favorite(String id,boolean value){Set<String> ids=favorites();if(value)ids.add(id);else ids.remove(id);prefs.edit().putString("favorites",new JSONArray(ids).toString()).apply();}
    boolean listMode(){return prefs.getBoolean("list",false);}
    void listMode(boolean enabled){prefs.edit().putBoolean("list",enabled).apply();}
    void reset(){prefs.edit().clear().apply();}
}
