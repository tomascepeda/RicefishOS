import ar.ricefish.bridge.EnergyEstimate;
public class EnergyEstimateTest {
 public static void main(String[] args){
  if(EnergyEstimate.kcal("walking",70,3600)!=206||EnergyEstimate.kcal("running",70,3600)!=551)throw new AssertionError("reference");
  if(EnergyEstimate.kcal("other",70,3600)!=-1||EnergyEstimate.kcal("walking",Double.NaN,3600)!=-1||EnergyEstimate.kcal("walking",70,3601)!=-1)throw new AssertionError("invalid");
  if(EnergyEstimate.kcal("walking",70,1800)!=103)throw new AssertionError("duration");
  System.out.println("Energy estimates: OK");
 }
}
