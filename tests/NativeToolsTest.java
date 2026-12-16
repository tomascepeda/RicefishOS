import ar.ricefish.bridge.*;
import java.math.*;
import java.time.*;
public class NativeToolsTest {
 static BigDecimal n(String s){return new BigDecimal(s);}
 public static void main(String[] args){
  if(!CalculatorMath.display(CalculatorMath.apply(n("0.1"),"+",n("0.2"))).equals("0.3"))throw new AssertionError();
  if(!CalculatorMath.display(CalculatorMath.apply(n("1"),"÷",n("3"))).equals("0.333333333333"))throw new AssertionError();
  if(!CalculatorMath.display(CalculatorMath.percent(n("25"))).equals("0.25"))throw new AssertionError();
  try{CalculatorMath.apply(n("1"),"÷",n("0"));throw new AssertionError();}catch(ArithmeticException expected){}
  if(CurrencyMath.convert(n("10"),n("2"),n("3")).compareTo(n("15"))!=0)throw new AssertionError();
  try{CurrencyMath.convert(n("1"),n("0"),n("1"));throw new AssertionError();}catch(IllegalArgumentException expected){}
  var summer=Instant.parse("2026-07-01T12:00:00Z");var winter=Instant.parse("2026-01-01T12:00:00Z");
  if(summer.atZone(ZoneId.of("Europe/London")).getHour()!=13||winter.atZone(ZoneId.of("Europe/London")).getHour()!=12)throw new AssertionError();
  System.out.println("Native tools: OK");
 }
}
