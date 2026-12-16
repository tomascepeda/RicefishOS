package ar.ricefish.bridge;
import android.os.Bundle;
import android.widget.*;
import java.util.Locale;
public final class UnitsActivity extends TravelScreen {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);page("Unidades",false);
        Spinner pair=choice(new String[]{"°C → °F","°F → °C","km → mi","mi → km","kg → lb","lb → kg","cm → in","in → cm","km/h → mph","mph → km/h","L → gal US","gal US → L"});
        EditText input=field("Valor",18,8194|4096);
        TextView result=WatchUi.text(this,"—",26,WatchUi.GREEN);WatchUi.add(body,result);
        action("Convertir",()->{try{double n=Double.parseDouble(value(input).replace(',','.'));result.setText(String.format(Locale.getDefault(),"%.5f",TravelMath.unit(pair.getSelectedItemPosition(),n)).replaceFirst("([.,]\\d*?)0+$","$1").replaceFirst("[.,]$",""));}catch(Exception e){result.setText("Valor inválido");}});
        text("Conversión local, sin Internet.",11,WatchUi.MUTED);
    }
}
