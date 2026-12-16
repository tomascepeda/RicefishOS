import ar.ricefish.bridge.HealthBatch;
import java.nio.ByteBuffer;
import java.util.*;
public class HealthBatchTest {
 static byte[] receipt(UUID id){return ByteBuffer.allocate(16).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();}
 public static void main(String[] args){
  UUID a=UUID.randomUUID(),b=UUID.randomUUID();
  var batch=new HealthBatch(Arrays.asList(new HealthBatch.Item(a,new byte[]{1}),new HealthBatch.Item(b,new byte[]{2})));
  if(batch.advance(receipt(b))||batch.current()[0]!=1||!batch.advance(receipt(a))||batch.advance(receipt(a))||batch.current()[0]!=2||!batch.advance(receipt(b))||batch.remaining()!=0||batch.current().length!=0)throw new AssertionError();
  System.out.println("Health batch receipts: OK");
 }
}
