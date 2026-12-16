import ar.ricefish.bridge.FlightQuery;
public class FlightQueryTest{
 public static void main(String[] args){
  if(!new FlightQuery("ar 1300","2026-12-16").key().equals("AR1300 2026-12-16"))throw new AssertionError();
  for(String[] bad:new String[][]{{"1234","2026-12-16"},{"AR/1","2026-12-16"},{"AR1","2026-02-30"}}){try{new FlightQuery(bad[0],bad[1]);throw new AssertionError();}catch(RuntimeException expected){}}
  System.out.println("Flight queries: OK");
 }
}
