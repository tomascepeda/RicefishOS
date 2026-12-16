package ar.ricefish.bridge;
import java.util.Locale;
public final class ClockMath {
    private ClockMath(){}
    public static long remaining(long deadline,long now){return Math.max(0,deadline-now);}
    public static String format(long millis,boolean tenths){
        long seconds=Math.max(0,millis)/1000;
        String base=seconds>=3600?String.format(Locale.ROOT,"%d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60):String.format(Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);
        return tenths?base+"."+Math.max(0,millis)/100%10:base;
    }
}
