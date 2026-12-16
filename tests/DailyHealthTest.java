import ar.ricefish.bridge.*;
public class DailyHealthTest {
 public static void main(String[] args){
  DailyCounter c=new DailyCounter();
  if(!c.accept(100,1000,100000,"2026-12-16").gap())throw new AssertionError();
  if(c.accept(120,21000,120000,"2026-12-16").steps()!=20)throw new AssertionError();
  if(!c.accept(130,31000,130000,"2026-12-17").gap()||!c.accept(1,41000,140000,"2026-12-17").gap())throw new AssertionError();
  if(c.accept(15,51000,150000,"2026-12-17").steps()!=14)throw new AssertionError();
  if(!c.accept(16,61000,999999,"2026-12-17").gap())throw new AssertionError();
  MovementHint h=new MovementHint();
  for(int i=1;i<=2;i++)if(h.accept(new DailyCounter.Delta(60,60000,false),i*60000))throw new AssertionError();
  if(!h.accept(new DailyCounter.Delta(60,60000,false),180000))throw new AssertionError();
  System.out.println("Daily health counter and hint: OK");
 }
}
