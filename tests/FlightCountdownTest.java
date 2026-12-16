import ar.ricefish.bridge.FlightCountdown;
public class FlightCountdownTest {
 public static void main(String[] args){
  if(FlightCountdown.parse("2026-12-16 10:00-03:00").getEpochSecond()!=FlightCountdown.parse("2026-12-16T13:00Z").getEpochSecond())throw new AssertionError();
  if(FlightCountdown.parse("2026-12-16T10:00")!=null)throw new AssertionError();
  if(!FlightCountdown.label(4600,1000,1000,"Expected").equals("En 1h 0m"))throw new AssertionError();
  if(!FlightCountdown.label(4600,3000,1000,"Expected").startsWith("Últ. dato"))throw new AssertionError();
  if(!FlightCountdown.label(4600,1000,1000,"Canceled").equals("Cancelado"))throw new AssertionError();
  if(!FlightCountdown.changed("A1","A2")||FlightCountdown.changed("A1",""))throw new AssertionError();
  if(FlightCountdown.effectiveDeparture(4600,5500,4600,null)!=5500)throw new AssertionError("missing revision cleared known delay");
  if(FlightCountdown.effectiveDeparture(4600,5500,4600,4600L)!=4600)throw new AssertionError("explicit revision must clear delay");
  if(FlightCountdown.effectiveDeparture(4600,5500,6500,null)!=6500)throw new AssertionError("old estimate leaked to new schedule");
  if(FlightCountdown.effectiveDeparture(4600,5500,6500,7200L)!=7200)throw new AssertionError("new revision ignored");
  System.out.println("Flight countdown: OK");
 }
}
