package ar.ricefish.bridge;
/** Monotonic, bounded estimate; not a locally playing audio stream. */
public final class AmsPlayback {
    public record Position(int state,double rate,double elapsed,long receivedAt){
        public double at(long now,double duration){
            double value=elapsed+(Math.max(0,now-receivedAt)/1000.0)*rate;
            return Math.max(0,Math.min(duration>0?duration:604800,value));
        }
    }
    private AmsPlayback(){}
    public static Position parse(String text,long now){
        String[] v=text.split(",",-1);if(v.length!=3)throw new IllegalArgumentException();
        int state=Integer.parseInt(v[0]);double rate=Double.parseDouble(v[1]),elapsed=Double.parseDouble(v[2]);
        if(state<0||state>3||!Double.isFinite(rate)||Math.abs(rate)>16||!Double.isFinite(elapsed)||elapsed<0||elapsed>604800)throw new IllegalArgumentException();
        return new Position(state,state==0?0:rate,elapsed,now);
    }
    public static double duration(String value){double n=Double.parseDouble(value);if(!Double.isFinite(n)||n<=0||n>604800)throw new IllegalArgumentException();return n;}
}
