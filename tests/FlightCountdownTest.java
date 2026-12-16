import ar.ricefish.bridge.FlightCountdown;
public class FlightCountdownTest {
 public static void main(String[] args){
  if(FlightCountdown.parse("2026-12-16 10:00-03:00").getEpochSecond()!=FlightCountdown.parse("2026-12-16T13:00Z").getEpochSecond())throw new AssertionError();
  if(FlightCountdown.parse("2026-12-16T10:00")!=null)throw new AssertionError();
  if(!FlightCountdown.label(4600,1000,1000,"Expected").equals("En 1h 0m"))throw new AssertionError();
  if(!FlightCountdown.label(4600,3000,1000,"Expected").startsWith("Últ. dato"))throw new AssertionError();
  if(!FlightCountdown.label(4600,1000,1000,"Canceled").equals("Cancelado"))throw new AssertionError();
  if(!FlightCountdown.changed("A1","A2")||FlightCountdown.changed("A1",""))throw new AssertionError();
  System.out.println("Flight countdown: OK");
 }
}
