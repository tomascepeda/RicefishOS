package ar.ricefish.bridge;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.*;
import org.json.*;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

public final class FlightActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout body,results,favorites,pinned;
    private EditText number;
    private TextView status;
    private Button dateButton,search;
    private LocalDate date=LocalDate.now();
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private boolean destroyed,busy;
    private long generation;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);prefs=getSharedPreferences("flight_tracker",MODE_PRIVATE);
        ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);int pad=WatchUi.dp(this,14);body.setPadding(pad,pad,pad,pad);scroll.addView(body);setContentView(scroll);
        body.addView(WatchUi.heading(this,"Vuelos"));
        number=new EditText(this);number.setSingleLine(true);number.setHint("Ej. AR1300");number.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);number.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(10)});WatchUi.add(body,number);
        dateButton=WatchUi.action(this,date.toString(),WatchUi.CARD,this::pickDate);WatchUi.add(body,dateButton);
        search=WatchUi.action(this,"Consultar vuelo",0xff145c9e,this::lookup);WatchUi.add(body,search);
        WatchUi.add(body,WatchUi.action(this,"Guardar favorito",WatchUi.CARD,this::saveFavorite));
        status=WatchUi.text(this,"Fecha local de salida del vuelo.",12,WatchUi.MUTED);WatchUi.add(body,status);
        results=new LinearLayout(this);results.setOrientation(1);body.addView(results);
        pinned=new LinearLayout(this);pinned.setOrientation(1);body.addView(pinned);renderPinned();
        favorites=new LinearLayout(this);favorites.setOrientation(1);body.addView(favorites);renderFavorites();
        WatchUi.add(body,WatchUi.action(this,"Configurar proveedor",WatchUi.CARD,this::configure));
        WatchUi.add(body,WatchUi.text(this,"Datos informativos de AeroDataBox. Confirmá horarios y puerta con la aerolínea. Alertas opcionales cada 30 minutos aproximadamente.",11,WatchUi.MUTED));
    }
    @Override protected void onResume(){super.onResume();if(pinned!=null)renderPinned();}
    private void renderPinned(){
        pinned.removeAllViews();JSONObject row=PinnedFlight.read(this);
        if(row==null)return;
        pinned.addView(WatchUi.heading(this,"Vuelo en esfera"));
        WatchUi.add(pinned,WatchUi.text(this,row.optString("number")+" · "+row.optString("origin")+" → "+row.optString("destination"),16,WatchUi.INK));
        long now=Instant.now().getEpochSecond();
        WatchUi.add(pinned,WatchUi.text(this,FlightCountdown.label(row.optLong("departure"),now,row.optLong("fetched"),row.optString("status")),13,WatchUi.BLUE));
        WatchUi.add(pinned,WatchUi.text(this,"Puerta "+row.optString("gate","—")+" · "+row.optString("status"),12,WatchUi.MUTED));
        WatchUi.add(pinned,WatchUi.action(this,"Consultar fijado",WatchUi.CARD,()->{number.setText(row.optString("number"));date=LocalDate.parse(row.optString("date"));dateButton.setText(date.toString());lookup();}));
        boolean enabled=row.optLong("alertsUntil")>now;
        WatchUi.add(pinned,WatchUi.action(this,enabled?"Detener alertas":"Activar alertas",WatchUi.CARD,()->{
            if(enabled){PinnedFlight.stopAlerts(this);renderPinned();return;}
            new AlertDialog.Builder(this).setMessage("Consultar cada 30 minutos aproximadamente, hasta 24 horas. Consume datos y cuota de la API. ¿Activar?").setNegativeButton("Cancelar",null).setPositiveButton("Activar",(d,w)->{if(!PinnedFlight.enableAlerts(this))Toast.makeText(this,"Disponible para salidas dentro de las próximas 24 horas",Toast.LENGTH_LONG).show();renderPinned();}).show();
        }));
        WatchUi.add(pinned,WatchUi.action(this,"Quitar de esfera",WatchUi.CARD,()->{PinnedFlight.clear(this);renderPinned();}));
    }
    private void pickDate(){new DatePickerDialog(this,(v,y,m,d)->{date=LocalDate.of(y,m+1,d);dateButton.setText(date.toString());},date.getYear(),date.getMonthValue()-1,date.getDayOfMonth()).show();}
    private FlightQuery query(){return new FlightQuery(number.getText().toString(),date.toString());}
    private LinkedHashSet<String> saved(){LinkedHashSet<String> out=new LinkedHashSet<>();try{JSONArray a=new JSONArray(prefs.getString("favorites","[]"));for(int i=0;i<Math.min(12,a.length());i++)out.add(a.getString(i));}catch(JSONException ignored){}return out;}
    private void persist(Set<String> list){prefs.edit().putString("favorites",new JSONArray(list).toString()).apply();renderFavorites();}
    private void saveFavorite(){try{String k=query().key();var list=saved();if(list.size()>=12&&!list.contains(k)){status.setText("Máximo 12 favoritos");return;}list.add(k);persist(list);status.setText("Favorito guardado");}catch(Exception e){status.setText("Ingresá un número válido");}}
    private void renderFavorites(){
        favorites.removeAllViews();favorites.addView(WatchUi.heading(this,"Mis vuelos"));
        for(String key:saved()){
            Button btn=WatchUi.action(this,key,WatchUi.CARD,()->{try{String[] parts=key.split(" ");FlightQuery q=new FlightQuery(parts[0],parts[1]);number.setText(q.number());date=LocalDate.parse(q.date());dateButton.setText(q.date());lookup();}catch(Exception e){status.setText("Favorito inválido");}});
            btn.setOnLongClickListener(v->{new AlertDialog.Builder(this).setMessage("¿Quitar favorito?").setNegativeButton("Cancelar",null).setPositiveButton("Quitar",(d,w)->{var list=saved();list.remove(key);persist(list);}).show();return true;});WatchUi.add(favorites,btn);
        }
    }
    private void configure(){
        if(busy)return;
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);
        EditText host=new EditText(this);host.setHint("https://servidor/v1/flights");host.setSingleLine(true);host.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);host.setText(prefs.getString("endpoint",""));panel.addView(host);
        EditText token=new EditText(this);token.setHint("Token de acceso");token.setSingleLine(true);token.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);panel.addView(token);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Servidor de vuelos").setView(panel).setNegativeButton("Cancelar",null).setNeutralButton("Borrar",(d,w)->{PinnedFlight.clear(this);renderPinned();prefs.edit().remove("endpoint").remove("token").apply();results.removeAllViews();status.setText("Proveedor no configurado");}).setPositiveButton("Guardar",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try{String url=host.getText().toString().trim(),key=token.getText().toString().trim();validateEndpoint(url);
                if(!key.matches("[A-Za-z0-9_-]{32,128}"))throw new IllegalArgumentException();
                PinnedFlight.clear(this);renderPinned();prefs.edit().putString("endpoint",url).putString("token",key).apply();results.removeAllViews();status.setText("Proveedor configurado");dialog.dismiss();
            }catch(Exception e){host.setError("HTTPS válido y token de 32–128 caracteres");}
        }));dialog.show();
    }
    private static URI validateEndpoint(String value)throws Exception{
        URI uri=new URI(value);if(!"https".equals(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null||uri.getQuery()!=null||uri.getFragment()!=null||!"/v1/flights".equals(uri.getPath())||uri.getPort()!=-1&&uri.getPort()!=443)throw new IllegalArgumentException();return uri;
    }
    private void lookup(){
        if(busy)return;FlightQuery q;
        try{q=query();}catch(Exception e){status.setText("Número o fecha inválidos");return;}
        String endpoint=prefs.getString("endpoint",""),token=prefs.getString("token","");
        if(endpoint.isEmpty()||token.isEmpty()){results.removeAllViews();status.setText("Configurá el servidor de vuelos para consultar datos reales.");return;}
        busy=true;search.setEnabled(false);results.removeAllViews();status.setText("Consultando "+q.key()+"…");long request=++generation;
        worker.execute(()->{
            JSONObject response=null;try{response=download(endpoint,token,q);}catch(Exception ignored){}
            JSONObject data=response;
            runOnUiThread(()->{if(destroyed||request!=generation)return;busy=false;search.setEnabled(true);if(data==null){status.setText("No se pudo consultar. Revisá conexión, servidor o cuota.");return;}render(q,data);});
        });
    }
    static JSONObject download(String endpoint,String token,FlightQuery q)throws Exception{
        validateEndpoint(endpoint);if(!token.matches("[A-Za-z0-9_-]{32,128}"))throw new IOException();
        HttpsURLConnection c=(HttpsURLConnection)new URL(endpoint+"?number="+q.number()+"&date="+q.date()).openConnection();
        c.setConnectTimeout(8000);c.setReadTimeout(12000);c.setInstanceFollowRedirects(false);c.setRequestProperty("Authorization","Bearer "+token);c.setRequestProperty("Accept","application/json");
        try{
            if(c.getResponseCode()!=200||c.getContentLengthLong()>65536)throw new IOException();
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[2048];int n;while((n=in.read(buf))!=-1){if(out.size()+n>65536)throw new IOException();out.write(buf,0,n);}
                JSONObject data=new JSONObject(out.toString("UTF-8"));
                if(!q.number().equals(data.getString("number"))||!q.date().equals(data.getString("date"))||!"AeroDataBox".equals(data.getString("source"))||data.getJSONArray("flights").length()>12)throw new IOException();
                Instant.parse(data.getString("fetchedAt"));return data;
            }
        }finally{c.disconnect();}
    }
    private String field(JSONObject f,String key){String s=f.optString(key,"").trim();return s.isEmpty()||"null".equals(s)?"—":s.substring(0,Math.min(100,s.length()));}
    private void render(FlightQuery q,JSONObject data){
        results.removeAllViews();
        try{
            JSONArray flights=data.getJSONArray("flights");status.setText(q.key()+"\n"+(flights.length()==0?"Sin resultados":flights.length()+" tramo(s)")+" · consulta "+data.getString("fetchedAt")+" UTC");
            for(int i=0;i<flights.length();i++){
                JSONObject f=flights.getJSONObject(i);
                WatchUi.add(results,WatchUi.text(this,field(f,"origin")+" → "+field(f,"destination"),23,WatchUi.INK));
                WatchUi.add(results,WatchUi.text(this,"Estado: "+field(f,"status"),15,WatchUi.BLUE));
                WatchUi.add(results,WatchUi.text(this,"Salida programada: "+field(f,"departureScheduled")+"\nSalida revisada: "+field(f,"departureRevised")+"\nLlegada programada: "+field(f,"arrivalScheduled")+"\nLlegada revisada: "+field(f,"arrivalRevised"),12,WatchUi.INK));
                WatchUi.add(results,WatchUi.text(this,"Terminal "+field(f,"terminal")+" · puerta "+field(f,"gate")+"\nDemora salida: "+field(f,"departureDelayMinutes")+" min\nÚltimo dato: "+field(f,"updated"),12,WatchUi.MUTED));
                WatchUi.add(results,WatchUi.action(this,"Fijar en esfera",WatchUi.CARD,()->{try{PinnedFlight.pin(this,PinnedFlight.snapshot(q,f,data));renderPinned();}catch(Exception ex){status.setText("No hay horario válido para fijar este tramo");}}));
            }
        }catch(Exception e){results.removeAllViews();status.setText("Respuesta inválida del servidor");}
    }
    @Override protected void onDestroy(){destroyed=true;generation++;worker.shutdownNow();super.onDestroy();}
}
