package ar.ricefish.bridge;

/** Bounded sample summaries; no invented max heart rate and no clinical interpretation. */
public final class WorkoutPulse {
    private long last=-1;private int current,min,max,count;private long sum;
    public boolean accept(float raw,long timestamp,long now){
        if(!Float.isFinite(raw)||raw<20||raw>250||timestamp<0||timestamp>now||now-timestamp>15000||(last>=0&&timestamp-last<5000))return false;
        current=Math.round(raw);last=timestamp;min=count==0?current:Math.min(min,current);max=Math.max(max,current);sum+=current;count++;return true;
    }
    public int current(long now){return last>=0&&now>=last&&now-last<=15000?current:0;}
    public int count(){return count;}
    public int average(){return count==0?0:(int)Math.round(sum/(double)count);}
    public int min(){return min;}
    public int max(){return max;}
    public void clearCurrent(){current=0;}
    public static int zone(int bpm,int maximum){
        if(bpm<20||maximum<100||maximum>250)return 0;
        double ratio=bpm/(double)maximum;
        return ratio<.5?0:ratio<.6?1:ratio<.7?2:ratio<.8?3:ratio<.9?4:5;
    }
}
