package ar.ricefish.bridge;

/** Keeps at most one coordinate in memory. Rejects inaccurate fixes and does not bridge gaps. */
public final class GpsTrack {
    public record Fix(double lat,double lon,double accuracy,long millis){}
    private Fix anchor;
    private long lastSeen=-1,lastSegment=-1;
    private boolean recent;
    private double meters,speed;
    private int segments;
    public boolean accept(Fix fix,long now){
        if(fix==null||!Double.isFinite(fix.lat())||!Double.isFinite(fix.lon())||!Double.isFinite(fix.accuracy())||
            Math.abs(fix.lat())>90||Math.abs(fix.lon())>180||fix.accuracy()<=0||fix.accuracy()>25||
            fix.millis()<0||fix.millis()>now||now-fix.millis()>15000||fix.millis()<=lastSeen)return false;
        lastSeen=fix.millis();recent=true;
        if(anchor==null||fix.millis()-anchor.millis()>30000){anchor=fix;lastSegment=-1;return false;}
        double dt=(fix.millis()-anchor.millis())/1000.0;
        double d=distance(anchor,fix);
        // Retain the anchor for slow movement; ignore displacements within uncertainty.
        if(d<Math.max(5,Math.max(anchor.accuracy(),fix.accuracy())))return false;
        if(d/dt>12){anchor=fix;lastSegment=-1;return false;}
        meters+=d;speed=d/dt;segments++;lastSegment=fix.millis();anchor=fix;
        return true;
    }
    public static double distance(Fix a,Fix b){
        double lat1=Math.toRadians(a.lat()),lat2=Math.toRadians(b.lat());
        double dlat=lat2-lat1,dlon=Math.toRadians(b.lon()-a.lon());
        double h=Math.pow(Math.sin(dlat/2),2)+Math.cos(lat1)*Math.cos(lat2)*Math.pow(Math.sin(dlon/2),2);
        return 6371008.8*2*Math.asin(Math.sqrt(Math.max(0,Math.min(1,h))));
    }
    public double meters(){return meters;}
    public boolean hasDistance(){return segments>0;}
    public double speed(long now){return lastSegment>=0&&now>=lastSegment&&now-lastSegment<=15000?speed:Double.NaN;}
    public boolean hasRecentFix(long now){return recent&&lastSeen>=0&&now>=lastSeen&&now-lastSeen<=15000;}
    public void breakSegment(){anchor=null;lastSegment=-1;recent=false;}
    public static double averageKmh(double distance,long elapsedMs){return distance>0&&elapsedMs>0?distance*3600/elapsedMs:Double.NaN;}
    public static long paceSeconds(double distance,long elapsedMs){return distance>=10&&elapsedMs>0?Math.round(elapsedMs/distance):-1;}
}
