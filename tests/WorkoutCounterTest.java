import ar.ricefish.bridge.WorkoutCounter;
public class WorkoutCounterTest {
 public static void main(String[] args){
  var c=new WorkoutCounter(1000);
  if(c.steps()!=-1||c.canSave(2000))throw new AssertionError();
  if(c.accept(Float.NaN,1100,100)!=WorkoutCounter.Result.INVALID)throw new AssertionError();
  if(c.accept(100,2000,100)!=WorkoutCounter.Result.ACCEPTED||c.steps()!=0)throw new AssertionError();
  if(c.accept(115,5000,103)!=WorkoutCounter.Result.ACCEPTED||c.steps()!=15||c.elapsed(5000)!=3000||!c.canSave(5000))throw new AssertionError();
  if(c.accept(114,6000,104)!=WorkoutCounter.Result.RESET||c.steps()!=15)throw new AssertionError();
  if(c.accept(20101,7000,105)!=WorkoutCounter.Result.LIMIT)throw new AssertionError();
  if(c.accept(120,3601000,3700)!=WorkoutCounter.Result.EXPIRED||c.elapsed(3601001)!=3599000)throw new AssertionError();
  System.out.println("Workout counter: OK");
 }
}
