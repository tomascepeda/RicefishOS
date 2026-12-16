import ar.ricefish.bridge.TravelMath;
import java.math.*;
public class TravelMathTest {
 public static void main(String[] args){
  if(TravelMath.tip(TravelMath.amount("100,00"),new BigDecimal("15")).compareTo(new BigDecimal("15"))!=0)throw new AssertionError();
  if(!TravelMath.split(new BigDecimal("115"),3).toPlainString().equals("38.33"))throw new AssertionError();
  if(Math.abs(TravelMath.unit(0,0)-32)>1e-8||Math.abs(TravelMath.unit(3,1)-1.609344)>1e-8)throw new AssertionError();
  try{TravelMath.localAt("2026-03-29","01:30","Europe/London");throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("Travel math: OK");
 }
}
