import ar.ricefish.bridge.AppOrder;
import java.util.*;
public class AppOrderTest {
 public static void main(String[] args){
  var ids=AppOrder.reconcile(List.of("b","b","gone","a"),List.of("a","b","c","c"));
  if(!ids.equals(List.of("b","a","c")))throw new AssertionError(ids);
  if(!AppOrder.move(ids,"c",-1).equals(List.of("b","c","a")))throw new AssertionError();
  if(!AppOrder.move(ids,"b",-1).equals(ids))throw new AssertionError();
  if(!AppOrder.move(ids,"missing",1).equals(ids))throw new AssertionError();
  if(!AppOrder.favorites(ids,Set.of("gone","a","c"),1).equals(List.of("a")))throw new AssertionError();
  System.out.println("App order reconciliation: OK");
 }
}
