package ar.ricefish.bridge;

/** Monotonic workout accounting. A fresh counter baseline is required after each pause. */
public final class WorkoutCounter {
    public static final long MAX_MS=3600000L;
    public enum Result { ACCEPTED, INVALID, RESET, LIMIT, EXPIRED }
    private final long requestedAt;
    private long started=-1,startEpoch=-1,segmentStart=-1,activeMs;
    private int baseline=-1,last=-1,total;
    private boolean paused;
    public WorkoutCounter(long requestedAt){this.requestedAt=requestedAt;}
    public boolean expired(long now){return now<requestedAt||now-requestedAt>=MAX_MS;}
    private long capped(long now){return Math.min(now,requestedAt+MAX_MS);}
    public Result accept(float raw,long now,long epoch){
        if(expired(now))return Result.EXPIRED;
        if(paused||!Float.isFinite(raw)||raw<0||(double)raw>Integer.MAX_VALUE||raw!=Math.floor(raw)||epoch<0)return Result.INVALID;
        int value=(int)raw;
        if(baseline<0){baseline=last=value;segmentStart=now;if(started<0){started=now;startEpoch=epoch;}return Result.ACCEPTED;}
        if(value<last)return Result.RESET;
        if((long)total+value-baseline>20000)return Result.LIMIT;
        last=value;return Result.ACCEPTED;
    }
    public void pause(long now){
        if(paused)return;
        activeMs=elapsed(now);if(baseline>=0)total+=last-baseline;
        baseline=last=-1;segmentStart=-1;paused=true;
    }
    public void resume(){if(paused)paused=false;}
    public boolean paused(){return paused;}
    public long segmentStart(){return segmentStart;}
    public int steps(){return started<0?-1:total+(baseline<0?0:last-baseline);}
    public long elapsed(long now){return activeMs+(segmentStart<0?0:Math.max(0,capped(now)-segmentStart));}
    public long wallElapsed(long now){return started<0?0:Math.max(0,capped(now)-started);}
    public long startEpoch(){return startEpoch;}
    public boolean canSave(long now){return steps()>0&&elapsed(now)>=1000;}
}
