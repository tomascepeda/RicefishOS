package ar.ricefish.bridge;
import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.widget.*;

public final class FaceSettingsActivity extends Activity {
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);SharedPreferences pref=FacePreferences.prefs(this);
        ScrollView scroll=new ScrollView(this);LinearLayout body=new LinearLayout(this);body.setOrientation(1);
        int pad=WatchUi.dp(this,14);body.setPadding(pad,pad,pad,pad);scroll.addView(body);setContentView(scroll);
        body.addView(WatchUi.heading(this,"Esfera nativa"));
        for(int i=0;i<4;i++){
            final int index=i;String name=new String[]{"Verde","Naranja","Azul","Rojo"}[i];
            WatchUi.add(body,WatchUi.action(this,name,new int[]{0xff235b35,0xff8c4a08,0xff145c9e,0xff71302d}[i],()->{pref.edit().putInt("accent",index).apply();Toast.makeText(this,"Color guardado",Toast.LENGTH_SHORT).show();}));
        }
        toggle(body,pref,"analog","Esfera analógica",false);toggle(body,pref,"date","Mostrar fecha",true);toggle(body,pref,"seconds","Mostrar segundos",false);
        WatchUi.add(body,WatchUi.text(this,"Seleccioná Ricefish Digital en el selector de esferas del sistema. Los cambios se aplican al volver a la esfera.",12,WatchUi.MUTED));
        WatchUi.add(body,WatchUi.action(this,"Listo",WatchUi.CARD,this::finish));
    }
    private void toggle(LinearLayout body,SharedPreferences p,String key,String label,boolean def){
        Switch s=new Switch(this);s.setText(label);s.setChecked(p.getBoolean(key,def));s.setTextSize(13);s.setOnCheckedChangeListener((v,on)->p.edit().putBoolean(key,on).apply());WatchUi.add(body,s);
    }
}
