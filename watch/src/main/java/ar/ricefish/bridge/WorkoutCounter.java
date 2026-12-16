package ar.ricefish.bridge;

/** Pure monotonic-clock step session. No synthetic steps or guessed start baseline. */
public final class WorkoutCounter {
    public static final long MAX_MS=3600000L;
    public enum Result { ACCEPTED, INVALID, RESET, LIMIT, EXPIRED }
    private final long requestedAt;
    private long started=-1,startEpoch=-1;
    private int baseline=-1,last=-1;
    public WorkoutCounter(long requestedAt){this.requestedAt=requestedAt;}
    public boolean expired(long now){return now<requestedAt||now-requestedAt>=MAX_MS;}
    public Result accept(float raw,long now,long epoch){
        if(expired(now))return Result.EXPIRED;
        if(!Float.isFinite(raw)||raw<0||(double)raw>Integer.MAX_VALUE||raw!=Math.floor(raw)||epoch<0)return Result.INVALID;
        int value=(int)raw;
        if(baseline<0){baseline=last=value;started=now;startEpoch=epoch;return Result.ACCEPTED;}
        if(value<last)return Result.RESET;
        if((long)value-baseline>20000)return Result.LIMIT;
        last=value;return Result.ACCEPTED;
    }
    public int steps(){return baseline<0?-1:last-baseline;}
    public long elapsed(long now){return started<0?0:Math.max(0,Math.min(now-requestedAt>=MAX_MS?requestedAt+MAX_MS-started:now-started,MAX_MS));}
    public long startEpoch(){return startEpoch;}
    public boolean canSave(long now){return steps()>0&&elapsed(now)>=1000;}
}
