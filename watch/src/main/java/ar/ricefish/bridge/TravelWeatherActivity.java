package ar.ricefish.bridge;
import android.os.Bundle;
import android.widget.*;
import android.app.AlertDialog;
import org.json.*;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

public final class TravelWeatherActivity extends TravelScreen {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private TextView status,forecast;private Button search;private EditText city;private boolean busy,destroyed;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);page("Clima",false);city=field("Buscar ciudad",70,1);
        search=WatchUi.action(this,"Buscar pronóstico",WatchUi.BLUE,this::search);WatchUi.add(body,search);
        status=WatchUi.text(this,"Elegí una ciudad. Se consulta Open-Meteo.",12,WatchUi.MUTED);WatchUi.add(body,status);
        forecast=WatchUi.text(this,"—",15,WatchUi.INK);WatchUi.add(body,forecast);
        String saved=store("weather").getString("display","");if(!saved.isEmpty()){forecast.setText(saved);status.setText("Última consulta guardada · "+store("weather").getString("fetched",""));}
        text("Datos de Open-Meteo y CAMS (calidad del aire). Pronóstico estimado, no alertas oficiales. API gratuita solo para uso no comercial.",11,WatchUi.MUTED);
    }
    private void busy(boolean value){busy=value;search.setEnabled(!value);}
    private void search(){
        String q=value(city);if(busy||q.length()<2)return;busy(true);status.setText("Buscando ciudad…");
        worker.execute(()->{
            JSONArray rows=null;try{rows=get("geocoding-api.open-meteo.com","/v1/search?name="+URLEncoder.encode(q,"UTF-8")+"&count=6&language=es&format=json").optJSONArray("results");}catch(Exception ignored){}
            JSONArray result=rows;runOnUiThread(()->{if(destroyed)return;busy(false);if(result==null||result.length()==0){status.setText("Sin ciudades o conexión disponible");return;}chooseCity(result);});
        });
    }
    private void chooseCity(JSONArray rows){
        ArrayList<JSONObject> items=new ArrayList<>();ArrayList<String> names=new ArrayList<>();
        for(int i=0;i<Math.min(6,rows.length());i++){JSONObject row=rows.optJSONObject(i);if(row==null)continue;double lat=row.optDouble("latitude"),lon=row.optDouble("longitude");if(!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180)continue;items.add(row);names.add(row.optString("name")+" · "+row.optString("admin1")+" · "+row.optString("country"));}
        if(items.isEmpty()){status.setText("Sin ciudades válidas");return;}
        new AlertDialog.Builder(this).setTitle("Elegir ciudad").setItems(names.toArray(new String[0]),(d,i)->load(items.get(i),names.get(i))).setNegativeButton("Cancelar",null).show();
    }
    private void load(JSONObject row,String name){
        if(busy)return;busy(true);status.setText("Consultando pronóstico…");
        worker.execute(()->{
            String display=null;
            try{
                String coordinates="latitude="+row.getDouble("latitude")+"&longitude="+row.getDouble("longitude")+"&timezone=auto";
                JSONObject weather=get("api.open-meteo.com","/v1/forecast?"+coordinates+"&current=temperature_2m,apparent_temperature,weather_code&hourly=temperature_2m,precipitation_probability&daily=temperature_2m_max,temperature_2m_min,uv_index_max&forecast_days=3");
                JSONObject air=null;try{air=get("air-quality-api.open-meteo.com","/v1/air-quality?"+coordinates+"&current=us_aqi&forecast_days=1");}catch(Exception ignored){}
                display=format(name,weather,air);
            }catch(Exception ignored){}
            String value=display;runOnUiThread(()->{if(destroyed)return;busy(false);if(value==null){status.setText("No se pudo actualizar. Se conserva la consulta anterior.");return;}String now=Instant.now().toString();store("weather").edit().putString("display",value).putString("fetched",now).apply();forecast.setText(value);status.setText("Consulta "+now);});
        });
    }
    private static String v(JSONObject o,String k){Object value=o.opt(k);return value==null||value==JSONObject.NULL?"—":String.valueOf(value);}
    private static String at(JSONObject o,String key,int i){JSONArray a=o.optJSONArray(key);Object value=a==null?null:a.opt(i);return value==null||value==JSONObject.NULL?"—":String.valueOf(value);}
    private static String format(String name,JSONObject weather,JSONObject air)throws Exception{
        JSONObject current=weather.getJSONObject("current"),hourly=weather.getJSONObject("hourly"),daily=weather.getJSONObject("daily");String now=current.getString("time");
        StringBuilder out=new StringBuilder(name).append("\n").append(v(current,"temperature_2m")).append(" °C · ").append(condition(current.optInt("weather_code",-1))).append("\nSensación ").append(v(current,"apparent_temperature")).append(" °C\nHora local ").append(now).append("\n");
        if(air!=null&&air.optJSONObject("current")!=null)out.append("AQI US (CAMS): ").append(v(air.getJSONObject("current"),"us_aqi")).append(" · ").append(v(air.getJSONObject("current"),"time")).append("\n");
        else out.append("Calidad del aire: no disponible\n");
        out.append("\nPróximas horas\n");JSONArray times=hourly.getJSONArray("time");int shown=0;
        for(int i=0;i<times.length()&&shown<6;i++){String t=times.optString(i);if(t.compareTo(now)<0)continue;out.append(t).append(" · ").append(at(hourly,"temperature_2m",i)).append("° · lluvia ").append(at(hourly,"precipitation_probability",i)).append("%\n");shown++;}
        out.append("\nPróximos días\n");JSONArray days=daily.getJSONArray("time");
        for(int i=0;i<Math.min(3,days.length());i++)out.append(days.optString(i)).append(" · ").append(at(daily,"temperature_2m_min",i)).append(" / ").append(at(daily,"temperature_2m_max",i)).append("° · UV ").append(at(daily,"uv_index_max",i)).append("\n");
        return out.toString();
    }
    private static String condition(int code){if(code==0)return "Despejado";if(code<=3&&code>0)return "Nubes";if(code==45||code==48)return "Niebla";if(code>=51&&code<=67||code>=80&&code<=82)return "Lluvia";if(code>=71&&code<=77||code==85||code==86)return "Nieve";if(code>=95&&code<=99)return "Tormenta";return "Estado desconocido";}
    private static JSONObject get(String host,String path)throws Exception{
        if(!Set.of("api.open-meteo.com","geocoding-api.open-meteo.com","air-quality-api.open-meteo.com").contains(host))throw new IOException();
        HttpsURLConnection c=(HttpsURLConnection)new URL("https://"+host+path).openConnection();c.setConnectTimeout(8000);c.setReadTimeout(10000);c.setInstanceFollowRedirects(false);c.setRequestProperty("Accept","application/json");
        try{if(c.getResponseCode()!=200)throw new IOException();try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(out.size()+n>131072)throw new IOException();out.write(buf,0,n);}return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));}}finally{c.disconnect();}
    }
    @Override protected void onDestroy(){destroyed=true;worker.shutdownNow();super.onDestroy();}
}
