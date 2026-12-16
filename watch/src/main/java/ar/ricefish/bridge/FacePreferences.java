package ar.ricefish.bridge;
import android.content.Context;
import android.content.SharedPreferences;
final class FacePreferences {
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("native_face",Context.MODE_PRIVATE);}
    static int accent(Context c){return switch(prefs(c).getInt("accent",0)){case 1->WatchUi.ORANGE;case 2->WatchUi.BLUE;case 3->WatchUi.RED;default->WatchUi.GREEN;};}
    static boolean date(Context c){return prefs(c).getBoolean("date",true);}
    static boolean seconds(Context c){return prefs(c).getBoolean("seconds",false);}
    static boolean analog(Context c){return prefs(c).getBoolean("analog",false);}
}
