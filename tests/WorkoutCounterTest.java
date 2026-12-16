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
  var p=new WorkoutCounter(1000);p.accept(100,2000,100);p.accept(110,6000,104);
  p.pause(7000);if(p.steps()!=10||p.elapsed(10000)!=5000||p.accept(150,10000,108)!=WorkoutCounter.Result.INVALID)throw new AssertionError("pause");
  p.resume();p.accept(160,12000,110);p.accept(165,15000,113);
  if(p.steps()!=15||p.elapsed(15000)!=8000||p.wallElapsed(15000)!=13000)throw new AssertionError("resume");
  System.out.println("Workout counter: OK");
 }
}
