import ar.ricefish.bridge.ActivityStatistics;
import java.time.*;
import java.util.*;
public class ActivityStatisticsTest {
 public static void main(String[] args){
  ZoneId zone=ZoneId.of("America/Argentina/Buenos_Aires");
  LocalDate today=LocalDate.of(2026,12,16);
  long now=today.atTime(12,0).atZone(zone).toEpochSecond();
  long midnight=today.atStartOfDay(zone).toEpochSecond();
  var step=new ActivityStatistics.Entry("a",midnight,1000,600,true,0);
  var days=ActivityStatistics.days(List.of(step,step,new ActivityStatistics.Entry("b",midnight-1,500,300,false,0),new ActivityStatistics.Entry("c",midnight,0,0,false,60),new ActivityStatistics.Entry("d",midnight,0,0,false,80),new ActivityStatistics.Entry("future",now+1,999,60,false,0),new ActivityStatistics.Entry("bad",midnight,0,0,false,999)),today,zone,7,now);
  var last=days.get(6);
  if(days.size()!=7||days.get(5).steps()!=500||last.steps()!=1000||last.workouts()!=1||last.seconds()!=600||last.readings()!=2||last.averageBpm()!=70||last.bpmMin()!=60||last.bpmMax()!=80)throw new AssertionError(days);
  if(days.get(0).averageBpm()!=0||days.get(0).steps()!=0)throw new AssertionError();
  System.out.println("Activity statistics: OK");
 }
}
