import ar.ricefish.bridge.GpsTrack;
public class GpsTrackTest {
 private static GpsTrack.Fix fix(double lon,double accuracy,long ms){return new GpsTrack.Fix(0,lon,accuracy,ms);}
 public static void main(String[] args){
  GpsTrack t=new GpsTrack();
  if(t.accept(fix(0,40,1000),1000)||t.hasRecentFix(1000))throw new AssertionError("accuracy");
  if(t.accept(fix(0,5,2000),2000)||t.hasDistance())throw new AssertionError("baseline");
  if(t.accept(fix(.00001,5,3000),3000))throw new AssertionError("jitter");
  if(!t.accept(fix(.00010,5,7000),7000)||Math.abs(t.meters()-11.12)>.1)throw new AssertionError("distance");
  double before=t.meters();
  if(t.accept(fix(.1,5,8000),8000)||t.meters()!=before)throw new AssertionError("jump");
  if(t.accept(fix(.1001,5,40000),40000)||t.meters()!=before)throw new AssertionError("gap");
  if(t.accept(fix(.1002,5,41000),60000))throw new AssertionError("stale");
  if(!Double.isNaN(t.speed(60000)))throw new AssertionError("stale speed");
  if(Math.abs(GpsTrack.averageKmh(1000,360000)-10)>.001||GpsTrack.paceSeconds(1000,360000)!=360)throw new AssertionError("units");
  t.breakSegment();if(t.accept(fix(.1003,5,61000),61000))throw new AssertionError("segment");
  System.out.println("GPS track: OK");
 }
}
