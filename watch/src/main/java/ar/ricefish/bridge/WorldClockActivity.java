package ar.ricefish.bridge;
import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.widget.*;
import java.time.ZoneId;
import java.util.*;

public final class WorldClockActivity extends Activity {
    private static final String[] DEFAULTS={"America/Argentina/Buenos_Aires","Europe/London"};
    private final TextClock[] clocks=new TextClock[2],dates=new TextClock[2];
    private final TextView[] labels=new TextView[2];
    private final String[] zones=new String[2];
    private SharedPreferences prefs;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=getSharedPreferences("world_clock",MODE_PRIVATE);
        LinearLayout body=new LinearLayout(this);body.setOrientation(1);int pad=WatchUi.dp(this,14);body.setPadding(pad,pad,pad,pad);
        ScrollView scroll=new ScrollView(this);scroll.addView(body);setContentView(scroll);body.addView(WatchUi.heading(this,"Reloj mundial"));
        for(int i=0;i<2;i++){
            final int index=i;zones[i]=prefs.getString("zone"+i,DEFAULTS[i]);if(!ZoneId.getAvailableZoneIds().contains(zones[i]))zones[i]=DEFAULTS[i];
            labels[i]=WatchUi.text(this,"",13,i==0?WatchUi.GREEN:WatchUi.BLUE);labels[i].setGravity(Gravity.CENTER);body.addView(labels[i]);
            clocks[i]=new TextClock(this);clocks[i].setFormat12Hour("h:mm a");clocks[i].setFormat24Hour("HH:mm");clocks[i].setTextColor(WatchUi.INK);clocks[i].setTextSize(31);clocks[i].setGravity(Gravity.CENTER);body.addView(clocks[i]);
            dates[i]=new TextClock(this);dates[i].setFormat12Hour("EEE d MMM · z");dates[i].setFormat24Hour("EEE d MMM · z");dates[i].setTextColor(WatchUi.MUTED);dates[i].setTextSize(12);dates[i].setGravity(Gravity.CENTER);body.addView(dates[i]);
            WatchUi.add(body,WatchUi.action(this,"Cambiar ciudad",WatchUi.CARD,()->choose(index)));render(i);
        }
        WatchUi.add(body,WatchUi.action(this,"Intercambiar",WatchUi.CARD,()->{String t=zones[0];zones[0]=zones[1];zones[1]=t;persist();render(0);render(1);}));
    }
    private void persist(){prefs.edit().putString("zone0",zones[0]).putString("zone1",zones[1]).apply();}
    private String label(String id){return id.substring(id.lastIndexOf('/')+1).replace('_',' ');}
    private void render(int i){labels[i].setText(label(zones[i]));clocks[i].setTimeZone(zones[i]);dates[i].setTimeZone(zones[i]);}
    private void choose(int i){
        ArrayList<String> ids=new ArrayList<>(ZoneId.getAvailableZoneIds());Collections.sort(ids);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Buscar ciudad o zona");panel.addView(search);
        ListView list=new ListView(this);panel.addView(list,new LinearLayout.LayoutParams(-1,WatchUi.dp(this,180)));
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<>(ids));list.setAdapter(adapter);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle("Zona "+(i+1)).setView(panel).setNegativeButton("Cancelar",null).create();
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){String q=s.toString().toLowerCase(Locale.ROOT).replace(' ','_');adapter.clear();for(String id:ids)if(id.toLowerCase(Locale.ROOT).contains(q))adapter.add(id);adapter.notifyDataSetChanged();}
            public void afterTextChanged(android.text.Editable s){}
        });
        list.setOnItemClickListener((parent,v,pos,id)->{String selected=adapter.getItem(pos);if(selected!=null){zones[i]=selected;persist();render(i);}dialog.dismiss();});dialog.show();
    }
}
