import ar.ricefish.bridge.ClockMath;
public class ClockMathTest {
 public static void main(String[] args){
  if(!ClockMath.format(3723000,false).equals("1:02:03"))throw new AssertionError();
  if(!ClockMath.format(1234,true).equals("00:01.2"))throw new AssertionError();
  if(ClockMath.remaining(100,101)!=0||ClockMath.remaining(100,50)!=50)throw new AssertionError();
  System.out.println("Clock math: OK");
 }
}
