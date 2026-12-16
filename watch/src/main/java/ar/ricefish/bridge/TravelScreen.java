package ar.ricefish.bridge;
import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.widget.*;
import android.view.WindowManager;
import org.json.*;
import java.util.*;

/** Shared native layout and private bounded records for the travel tools. */
abstract class TravelScreen extends Activity {
    LinearLayout body;
    void page(String title,boolean secure){
        if(secure)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);
        int pad=WatchUi.dp(this,14);body.setPadding(pad,pad,pad,pad);scroll.addView(body);setContentView(scroll);body.addView(WatchUi.heading(this,title));
    }
    void text(String value,int size,int color){WatchUi.add(body,WatchUi.text(this,value,size,color));}
    void action(String title,Runnable run){WatchUi.add(body,WatchUi.action(this,title,WatchUi.CARD,run));}
    EditText field(String hint,int limit,int type){EditText e=new EditText(this);e.setHint(hint);e.setInputType(type);e.setSingleLine(true);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(limit)});WatchUi.add(body,e);return e;}
    Spinner choice(String[] options){Spinner s=new Spinner(this);s.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,options));WatchUi.add(body,s);return s;}
    String value(EditText e){return e.getText().toString().trim();}
    void error(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    void open(Class<?> c){startActivity(new Intent(this,c));}
    SharedPreferences store(String name){return getSharedPreferences("travel_"+name,MODE_PRIVATE);}
    JSONArray records(String name){try{return new JSONArray(store(name).getString("rows","[]"));}catch(JSONException e){return new JSONArray();}}
    void addRecord(String name,JSONObject row,int limit)throws JSONException{
        JSONArray a=records(name);if(a.length()>=limit)throw new IllegalArgumentException("Límite alcanzado");
        a.put(row);store(name).edit().putString("rows",a.toString()).apply();
    }
    void removeRecord(String name,int index,Runnable done){
        new AlertDialog.Builder(this).setMessage("¿Eliminar este registro local?").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{
            JSONArray a=records(name),next=new JSONArray();for(int i=0;i<a.length();i++)if(i!=index)next.put(a.opt(i));
            store(name).edit().putString("rows",next.toString()).apply();done.run();
        }).show();
    }
}
