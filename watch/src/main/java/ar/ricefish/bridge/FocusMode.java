package ar.ricefish.bridge;
import android.content.Context;
import android.os.SystemClock;
final class FocusMode {
    private static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("ricefish_focus",Context.MODE_PRIVATE);}
    static boolean active(Context c){long until=prefs(c).getLong("until",0),wall=prefs(c).getLong("wall",0);return until>SystemClock.elapsedRealtime()&&wall>System.currentTimeMillis()&&wall-System.currentTimeMillis()<=8*3600000L;}
    static void enable(Context c,int minutes){if(minutes<1||minutes>480)throw new IllegalArgumentException();long ms=minutes*60000L;prefs(c).edit().putLong("until",SystemClock.elapsedRealtime()+ms).putLong("wall",System.currentTimeMillis()+ms).apply();}
    static void clear(Context c){prefs(c).edit().clear().apply();}
}
