package ar.ricefish.bridge;
/** Never extrapolate across midnight, reset, clock changes or an unobserved baseline. */
public final class DailyCounter {
    private long raw=-1,stamp=-1,epoch=-1;private String day="";
    public record Delta(long steps,long millis,boolean gap){}
    public Delta accept(float value,long millis,long wall,String date){
        if(!Float.isFinite(value)||value<0||value>100000000||value!=(long)value||millis<0||wall<0||date==null)return new Delta(0,0,true);
        long n=(long)value;if(millis<=stamp)return new Delta(0,0,true);
        long dt=millis-stamp,d=n-raw;
        boolean gap=raw<0||!day.equals(date)||d<0||Math.abs((wall-epoch)-dt)>120000||d>Math.max(20,dt/1000*5+20);
        raw=n;stamp=millis;epoch=wall;day=date;
        return gap?new Delta(0,0,true):new Delta(d,dt,false);
    }
}
