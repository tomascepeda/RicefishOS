package ar.ricefish.bridge;
/** Only explicit platform asleep/awake transitions yield an interval. */
public final class SleepTransitions {
    public record Result(long start,long end,long last,long open){}
    public static Result accept(long last,long open,int state,long time,long enabled,long now){
        if(time<enabled||time<=last||time>now+60)return new Result(0,0,last,open);
        if(state==1)return new Result(0,0,time,open>0?open:time);
        if(state==2&&open>0&&time-open>=60&&time-open<=86400)return new Result(open,time,time,0);
        return new Result(0,0,time,0);
    }
}
