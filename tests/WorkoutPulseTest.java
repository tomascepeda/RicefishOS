import ar.ricefish.bridge.WorkoutPulse;
public class WorkoutPulseTest {
 public static void main(String[] args){
  var p=new WorkoutPulse();
  if(p.accept(Float.NaN,1000,1000)||p.accept(10,1000,1000))throw new AssertionError();
  if(!p.accept(100,1000,1000)||p.accept(140,2000,2000)||!p.accept(140,6000,6000))throw new AssertionError();
  if(p.average()!=120||p.count()!=2||p.min()!=100||p.max()!=140||p.current(22000)!=0)throw new AssertionError();
  if(WorkoutPulse.zone(140,200)!=3||WorkoutPulse.zone(100,0)!=0||WorkoutPulse.zone(180,200)!=5)throw new AssertionError();
  p.clearCurrent();if(p.current(7000)!=0)throw new AssertionError();
  System.out.println("Workout pulse: OK");
 }
}
