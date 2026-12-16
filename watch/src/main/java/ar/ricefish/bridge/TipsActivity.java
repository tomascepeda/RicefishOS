package ar.ricefish.bridge;
import android.os.Bundle;
import android.widget.*;
import java.math.*;
public final class TipsActivity extends TravelScreen {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);page("Propinas",false);
        EditText total=field("Cuenta",15,8194),percent=field("Propina %",6,8194),people=field("Personas",3,2);
        percent.setText("10");people.setText("1");TextView result=WatchUi.text(this,"—",19,WatchUi.GREEN);WatchUi.add(body,result);
        action("Calcular",()->{try{BigDecimal a=TravelMath.amount(value(total)),t=TravelMath.tip(a,TravelMath.amount(value(percent))),sum=a.add(t);result.setText("Propina: "+t.toPlainString()+"\nTotal: "+sum.toPlainString()+"\nPor persona: "+TravelMath.split(sum,Integer.parseInt(value(people))).toPlainString());}catch(Exception e){result.setText("Revisá los valores");}});
        text("Importes en la misma moneda. Redondeo por persona a dos decimales.",11,WatchUi.MUTED);
    }
}
