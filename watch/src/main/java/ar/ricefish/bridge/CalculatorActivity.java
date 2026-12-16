package ar.ricefish.bridge;
import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.math.BigDecimal;

public final class CalculatorActivity extends Activity {
    private String entry="0",operator="";
    private BigDecimal accumulator;
    private boolean fresh=true,error;
    private TextView display,detail;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        LinearLayout body=new LinearLayout(this);body.setOrientation(1);int pad=WatchUi.dp(this,12);body.setPadding(pad,pad,pad,pad);
        ScrollView scroll=new ScrollView(this);scroll.addView(body);setContentView(scroll);
        body.addView(WatchUi.heading(this,"Calculadora"));
        detail=WatchUi.text(this,"",12,WatchUi.MUTED);detail.setGravity(Gravity.END);body.addView(detail);
        display=WatchUi.text(this,"0",30,WatchUi.INK);display.setGravity(Gravity.END);display.setMaxLines(2);body.addView(display);
        for(String[] keys:new String[][]{{"AC","±","%","÷"},{"7","8","9","×"},{"4","5","6","-"},{"1","2","3","+"},{"⌫","0",",","="}}){
            LinearLayout row=new LinearLayout(this);body.addView(row);
            for(String key:keys){
                int color="+-×÷=".contains(key)?0xff9a5500:WatchUi.CARD;
                Button button=WatchUi.action(this,key,color,()->press(key));button.setMinWidth(0);button.setMinimumWidth(0);button.setPadding(0,0,0,0);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,WatchUi.dp(this,43),1);lp.setMargins(1,1,1,1);row.addView(button,lp);
            }
        }
        if(saved!=null){entry=saved.getString("entry","0");operator=saved.getString("op","");String a=saved.getString("acc");accumulator=a==null?null:new BigDecimal(a);fresh=saved.getBoolean("fresh",true);error=saved.getBoolean("error");}
        render();
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putString("entry",entry);out.putString("op",operator);out.putString("acc",accumulator==null?null:accumulator.toPlainString());out.putBoolean("fresh",fresh);out.putBoolean("error",error);}
    private void clear(){entry="0";operator="";accumulator=null;fresh=true;error=false;}
    private void press(String key){
        if(key.equals("AC")){clear();render();return;}
        if(error){if(!key.matches("[0-9,]"))return;clear();}
        try{
            if(key.matches("[0-9]")||key.equals(",")){
                if(fresh){entry="0";fresh=false;}
                if(key.equals(",")){if(!entry.contains("."))entry+=".";}
                else if(entry.replace(".","").replace("-","").length()<16)entry=entry.equals("0")?key:entry+key;
            }else if(key.equals("⌫")){if(!fresh){entry=entry.length()>1?entry.substring(0,entry.length()-1):"0";if(entry.equals("-"))entry="0";}}
            else if(key.equals("±")||key.equals("%")){
                BigDecimal n=new BigDecimal(entry);entry=CalculatorMath.display(key.equals("±")?n.negate():CalculatorMath.percent(n));fresh=false;
            }else if(key.equals("=")){
                if(accumulator!=null&&!operator.isEmpty()&&!fresh)entry=CalculatorMath.display(CalculatorMath.apply(accumulator,operator,new BigDecimal(entry)));
                accumulator=null;operator="";fresh=true;
            }else{
                if(accumulator!=null&&!operator.isEmpty()&&!fresh)entry=CalculatorMath.display(CalculatorMath.apply(accumulator,operator,new BigDecimal(entry)));
                accumulator=new BigDecimal(entry);operator=key;fresh=true;
            }
        }catch(ArithmeticException|IllegalArgumentException ex){clear();error=true;}
        render();
    }
    private void render(){display.setText(error?"Error":entry.replace('.',','));detail.setText(accumulator==null?"":accumulator.toPlainString().replace('.',',')+" "+operator);}
}
