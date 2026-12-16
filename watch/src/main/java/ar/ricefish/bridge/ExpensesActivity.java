package ar.ricefish.bridge;
import android.os.Bundle;
import android.widget.*;
import org.json.*;
import java.math.*;
import java.util.*;
import java.time.Instant;
public final class ExpensesActivity extends TravelScreen {
    private static final String[] CODES={"ARS","USD","EUR","GBP","BRL","UYU","CLP","PYG","BOB","PEN","MXN","COP","CAD","CHF","JPY","CNY","INR","NPR","MVR","AED","AUD","NZD","ZAR","TRY"};
    @Override public void onCreate(Bundle b){super.onCreate(b);render();}
    private void render(){
        page("Gastos de viaje",true);
        EditText name=field("Concepto",60,1),amount=field("Importe",15,8194);
        Spinner currency=choice(CODES);currency.setSelection(1);
        action("Registrar gasto",()->{try{String label=value(name);if(label.isEmpty())throw new IllegalArgumentException();BigDecimal a=TravelMath.amount(value(amount));if(a.signum()<=0)throw new IllegalArgumentException();addRecord("expenses",new JSONObject().put("name",label).put("amount",a.toPlainString()).put("currency",currency.getSelectedItem()).put("at",Instant.now().toString()),200);render();}catch(Exception e){error("Datos inválidos o historial lleno");}});
        Spinner base=choice(CODES);base.setSelection(Math.max(0,Math.min(CODES.length-1,store("expenses").getInt("base",1))));
        EditText budget=field("Presupuesto en moneda elegida",15,8194);budget.setText(store("expenses").getString("budget",""));
        action("Guardar presupuesto",()->{try{String v=value(budget);if(!v.isEmpty())TravelMath.amount(v);store("expenses").edit().putString("budget",v).putInt("base",base.getSelectedItemPosition()).apply();render();}catch(Exception e){error("Presupuesto inválido");}});
        JSONArray rows=records("expenses");TreeMap<String,BigDecimal> sums=new TreeMap<>();
        for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);if(row==null)continue;try{sums.merge(row.getString("currency"),TravelMath.amount(row.getString("amount")),BigDecimal::add);}catch(Exception ignored){}}
        for(var e:sums.entrySet())text(e.getKey()+" "+e.getValue().toPlainString(),16,WatchUi.INK);
        String target=CODES[Math.max(0,Math.min(CODES.length-1,store("expenses").getInt("base",1)))];
        try{
            boolean needsRates=sums.keySet().stream().anyMatch(code->!code.equals(target));
            JSONObject data=needsRates?new JSONObject(getSharedPreferences("currency_cache",MODE_PRIVATE).getString("data","")):null;
            JSONObject rates=needsRates?data.getJSONObject("rates"):null;
            BigDecimal converted=BigDecimal.ZERO;for(var e:sums.entrySet())converted=converted.add(e.getKey().equals(target)?e.getValue():CurrencyMath.convert(e.getValue(),new BigDecimal(rates.getString(e.getKey())),new BigDecimal(rates.getString(target))));
            text((needsRates?"Total referencial: ":"Total: ")+converted.setScale(2,RoundingMode.HALF_UP)+" "+target,20,WatchUi.GREEN);
            if(needsRates){long updated=data.getLong("time_last_update_unix");text("Cotización de "+Instant.ofEpochSecond(updated)+(Instant.now().getEpochSecond()>=data.getLong("time_next_update_unix")?" · vencida":"")+" · no es el tipo de cambio de cada compra.",11,WatchUi.MUTED);}
            String saved=store("expenses").getString("budget","");if(!saved.isEmpty())text("Restante aprox.: "+TravelMath.amount(saved).subtract(converted).setScale(2,RoundingMode.HALF_UP)+" "+target,15,WatchUi.INK);
        }catch(Exception e){text("Para total convertido, descargá cotizaciones en Divisas.",12,WatchUi.MUTED);}
        action("Actualizar en Divisas",()->open(CurrencyActivity.class));
        for(int i=rows.length()-1;i>=0;i--){final int index=i;JSONObject row=rows.optJSONObject(i);if(row!=null)action(row.optString("name")+" · "+row.optString("amount")+" "+row.optString("currency")+" · eliminar",()->removeRecord("expenses",index,this::render));}
        text("Hasta 200 gastos locales. No se envían importes.",11,WatchUi.MUTED);
    }
}
