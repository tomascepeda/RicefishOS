import ar.ricefish.bridge.*;
import java.util.Arrays;
public class AncsActionTest {
 public static void main(String[] args){
  if(!AncsAction.offered(8,0)||AncsAction.offered(8,1)||!AncsAction.offered(16,1)||AncsAction.offered(0,0))throw new AssertionError();
  if(!Arrays.equals(AncsAction.encode(0x12345678L,1),new byte[]{2,0x78,0x56,0x34,0x12,1}))throw new AssertionError();
  byte[] raw={0,1,0,0,0,6,2,0,79,75,7,2,0,78,111};
  for(int i=0;i<raw.length;i++){
   var parser=new AncsActionLabels(1,24);
   if(!Arrays.equals(parser.request(),new byte[]{0,1,0,0,0,6,7})||parser.accept(Arrays.copyOfRange(raw,0,i))!=null)throw new AssertionError();
   var labels=parser.accept(Arrays.copyOfRange(raw,i,raw.length));
   if(!labels.positive().equals("OK")||!labels.negative().equals("No"))throw new AssertionError();
  }
  if(!new AncsActionLabels(1,16).accept(new byte[]{0,1,0,0,0,7,0,0}).negative().isEmpty())throw new AssertionError();
  try{new AncsActionLabels(1,8).accept(new byte[]{0,1,0,0,0,7,0,0});throw new AssertionError();}catch(IllegalArgumentException expected){}
  if(AncsAction.retryDelay(0)!=2000||AncsAction.retryDelay(99)!=120000)throw new AssertionError();
  System.out.println("ANCS actions and retry policy: OK");
 }
}
