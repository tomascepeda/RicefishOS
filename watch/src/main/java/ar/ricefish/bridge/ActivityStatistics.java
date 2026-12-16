package ar.ricefish.bridge;
import java.time.*;
import java.util.*;

/** Summarizes saved records only. Sessions belong to their local completion day. */
public final class ActivityStatistics {
    private ActivityStatistics(){}
    public record Entry(String id,long time,long steps,long seconds,boolean workout,int bpm){}
    public record Day(LocalDate date,long steps,long seconds,int workouts,int readings,long bpmSum,int bpmMin,int bpmMax){
        public int averageBpm(){return readings==0?0:(int)Math.round(bpmSum/(double)readings);}
    }
    public static List<Day> days(List<Entry> entries,LocalDate today,ZoneId zone,int count,long now){
        if(count<1||count>31)throw new IllegalArgumentException("period");
        LocalDate first=today.minusDays(count-1);
        long[][] values=new long[count][7];Set<String> seen=new HashSet<>();
        for(Entry e:entries){
            if(e.id()==null||e.id().isEmpty()||e.time()<0||e.time()>now||e.steps()<0||e.steps()>20000||e.seconds()<0||e.seconds()>3600||e.bpm()<0||(e.bpm()!=0&&(e.bpm()<20||e.bpm()>250))|| (e.bpm()!=0&&(e.steps()!=0||e.seconds()!=0||e.workout())) )continue;
            LocalDate date=Instant.ofEpochSecond(e.time()).atZone(zone).toLocalDate();
            long offset=java.time.temporal.ChronoUnit.DAYS.between(first,date);
            if(offset<0||offset>=count||!seen.add(e.id()))continue;
            long[] v=values[(int)offset];v[0]+=e.steps();v[1]+=e.seconds();if(e.workout())v[2]++;
            if(e.bpm()!=0){v[3]++;v[4]+=e.bpm();v[5]=v[5]==0?e.bpm():Math.min(v[5],e.bpm());v[6]=Math.max(v[6],e.bpm());}
        }
        List<Day> result=new ArrayList<>();
        for(int i=0;i<count;i++){long[] v=values[i];result.add(new Day(first.plusDays(i),v[0],v[1],(int)v[2],(int)v[3],v[4],(int)v[5],(int)v[6]));}
        return result;
    }
}
