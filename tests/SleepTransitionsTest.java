import ar.ricefish.bridge.SleepTransitions;
public class SleepTransitionsTest{
 public static void main(String[] args){
  var a=SleepTransitions.accept(0,0,1,1000,900,1000);
  if(a.open()!=1000||a.end()!=0)throw new AssertionError();
  var b=SleepTransitions.accept(a.last(),a.open(),2,5000,900,5000);
  if(b.start()!=1000||b.end()!=5000||b.open()!=0)throw new AssertionError();
  if(SleepTransitions.accept(1000,1000,0,1200,900,1200).open()!=0)throw new AssertionError();
  if(SleepTransitions.accept(1000,1000,2,999,900,1200).open()!=1000)throw new AssertionError();
 }
}
