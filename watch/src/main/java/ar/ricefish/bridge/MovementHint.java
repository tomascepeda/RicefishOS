package ar.ricefish.bridge;
/** A sustained step-rate hint, not an exercise classification or automatic recording. */
public final class MovementHint {
    private long ms,steps,lastHint=-3600000;
    public boolean accept(DailyCounter.Delta d,long now){
        if(d.gap()||d.millis()>90000||d.steps()==0||d.steps()*60000.0/d.millis()<50){ms=0;steps=0;return false;}
        ms+=d.millis();steps+=d.steps();
        if(ms>=180000){boolean hint=steps>=150&&now-lastHint>=3600000;ms=0;steps=0;if(hint)lastHint=now;return hint;}
        return false;
    }
}
