package ar.ricefish.bridge;
import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import android.widget.*;
import android.view.View;
import java.math.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONObject;
import javax.net.ssl.HttpsURLConnection;

/** Daily indicative exchange rates, cached locally. Only the fixed USD endpoint is contacted. */
public final class CurrencyActivity extends Activity {
    private static final String[] CODES={"ARS","USD","EUR","GBP","BRL","UYU","CLP","PYG","BOB","PEN","MXN","COP","CAD","CHF","JPY","CNY","INR","NPR","MVR","AED","AUD","NZD","ZAR","TRY"};
    private static final int MAX_BYTES=65536;
    private static final String ENDPOINT="https://open.er-api.com/v6/latest/USD";
    private android.content.SharedPreferences prefs;
    private JSONObject rates;
    private long updated,next;
    private Spinner from,to;
    private EditText amount;
    private TextView result,status;
    private Button refresh;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private boolean busy,destroyed;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=getSharedPreferences("currency_cache",MODE_PRIVATE);
        LinearLayout body=new LinearLayout(this);body.setOrientation(1);int pad=WatchUi.dp(this,14);body.setPadding(pad,pad,pad,pad);
        ScrollView scroll=new ScrollView(this);scroll.addView(body);setContentView(scroll);body.addView(WatchUi.heading(this,"Divisas"));
        amount=new EditText(this);amount.setSingleLine(true);amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);amount.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(16)});amount.setText("1");amount.setHint("Importe");WatchUi.add(body,amount);
        from=spinner(body,"De",prefs.getInt("from",1));to=spinner(body,"A",prefs.getInt("to",0));
        WatchUi.add(body,WatchUi.action(this,"Intercambiar",WatchUi.CARD,()->{int i=from.getSelectedItemPosition();from.setSelection(to.getSelectedItemPosition());to.setSelection(i);calculate();}));
        result=WatchUi.text(this,"—",25,WatchUi.GREEN);result.setGravity(android.view.Gravity.CENTER);WatchUi.add(body,result);
        status=WatchUi.text(this,"",12,WatchUi.MUTED);WatchUi.add(body,status);
        refresh=WatchUi.action(this,"Actualizar cotizaciones",WatchUi.CARD,this::fetch);WatchUi.add(body,refresh);
        WatchUi.add(body,WatchUi.text(this,"Referencia diaria, no precio de compra/venta. ARS no representa dólar blue, MEP ni tarjeta. Sin comisiones incluidas.",11,WatchUi.MUTED));
        WatchUi.add(body,WatchUi.action(this,"Rates By Exchange Rate API",WatchUi.CARD,()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.exchangerate-api.com")));}catch(ActivityNotFoundException e){Toast.makeText(this,"exchangerate-api.com",Toast.LENGTH_LONG).show();}}));
        android.widget.AdapterView.OnItemSelectedListener listener=new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> a,View v,int pos,long id){prefs.edit().putInt("from",from.getSelectedItemPosition()).putInt("to",to.getSelectedItemPosition()).apply();calculate();}
            public void onNothingSelected(AdapterView<?> a){}
        };from.setOnItemSelectedListener(listener);to.setOnItemSelectedListener(listener);
        amount.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){calculate();}
            public void afterTextChanged(android.text.Editable s){}
        });
        try{load(prefs.getString("data",""));}catch(Exception ignored){}
        calculate();showStatus("");if(rates==null||System.currentTimeMillis()/1000>=next)fetch();
    }
    private Spinner spinner(LinearLayout body,String label,int selection){
        body.addView(WatchUi.text(this,label,12,WatchUi.MUTED));Spinner s=new Spinner(this);s.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,CODES));s.setSelection(Math.max(0,Math.min(CODES.length-1,selection)));WatchUi.add(body,s);return s;
    }
    private static JSONObject validate(String data)throws Exception{
        if(data.length()>MAX_BYTES)throw new IOException("size");
        JSONObject root=new JSONObject(data);long now=System.currentTimeMillis()/1000;
        long u=root.getLong("time_last_update_unix"),n=root.getLong("time_next_update_unix");
        if(!"success".equals(root.getString("result"))||!"USD".equals(root.getString("base_code"))||u<=0||u>now+300||n<=u||n-u>172800)throw new IOException("invalid response");
        JSONObject table=root.getJSONObject("rates");
        if(rate(table,"USD").compareTo(BigDecimal.ONE)!=0)throw new IOException("base");
        for(String code:CODES)if(table.has(code))rate(table,code);
        return root;
    }
    private static BigDecimal rate(JSONObject table,String code)throws Exception{
        String raw=table.getString(code);if(raw.length()>40)throw new IOException("rate");
        BigDecimal v=new BigDecimal(raw);if(!CurrencyMath.validRate(v))throw new IOException("rate");return v;
    }
    private void load(String data)throws Exception{
        JSONObject root=validate(data);rates=root.getJSONObject("rates");updated=root.getLong("time_last_update_unix");next=root.getLong("time_next_update_unix");
    }
    private void calculate(){
        if(result==null)return;
        try{
            BigDecimal a=new BigDecimal(amount.getText().toString().replace(',','.'));
            String f=(String)from.getSelectedItem(),t=(String)to.getSelectedItem();
            if(rates==null&&!f.equals(t)){result.setText("Sin cotización");return;}
            BigDecimal value=f.equals(t)?CurrencyMath.convert(a,BigDecimal.ONE,BigDecimal.ONE):CurrencyMath.convert(a,rate(rates,f),rate(rates,t));
            int digits=java.util.Currency.getInstance(t).getDefaultFractionDigits();result.setText(value.setScale(Math.max(0,digits),RoundingMode.HALF_UP).toPlainString()+" "+t);
        }catch(Exception e){result.setText("—");}
    }
    private void showStatus(String note){
        String text=rates==null?"Sin datos descargados":(System.currentTimeMillis()/1000>=next?"Cotización guardada · vencida":"Última cotización")+"\n"+DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(updated*1000));
        status.setText(text+(note.isEmpty()?"":"\n"+note));
    }
    private void fetch(){
        if(busy||destroyed)return;long now=System.currentTimeMillis()/1000;
        if(rates!=null&&now<next){showStatus("No hay una actualización diaria pendiente.");return;}
        long last=prefs.getLong("lastAttempt",0);
        if(last<=now&&now-last<1200){showStatus("Reintento disponible en "+((1200-now+last+59)/60)+" min.");return;}
        prefs.edit().putLong("lastAttempt",now).apply();busy=true;refresh.setEnabled(false);showStatus("Actualizando…");
        worker.execute(()->{
            String data=null;
            try{String response=download();validate(response);data=response;}catch(Exception ignored){}
            final String received=data;
            runOnUiThread(()->{if(destroyed)return;busy=false;refresh.setEnabled(true);
                try{if(received==null)throw new IOException();load(received);prefs.edit().putString("data",received).apply();calculate();showStatus("");}
                catch(Exception e){showStatus("No se pudo actualizar; se conserva la última cotización.");}
            });
        });
    }
    private static String download()throws Exception{
        HttpsURLConnection c=(HttpsURLConnection)new URL(ENDPOINT).openConnection();
        c.setConnectTimeout(8000);c.setReadTimeout(8000);c.setInstanceFollowRedirects(false);c.setRequestProperty("Accept","application/json");
        try{
            if(c.getResponseCode()!=200||c.getContentLengthLong()>MAX_BYTES)throw new IOException("HTTP");
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[2048];int n;while((n=in.read(buf))!=-1){if(out.size()+n>MAX_BYTES)throw new IOException("size");out.write(buf,0,n);}
                return new String(out.toByteArray(),StandardCharsets.UTF_8);
            }
        }finally{c.disconnect();}
    }
    @Override protected void onDestroy(){destroyed=true;worker.shutdownNow();super.onDestroy();}
}
