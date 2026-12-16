package ar.ricefish.bridge;
import android.os.SystemClock;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;

final class MediaSnapshot {
    record Track(String title,String artist,long expires){}
    private static Track latest;
    static void receive(byte[] bytes)throws Exception{
        JSONObject o=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
        String title=o.getString("title"),artist=o.optString("artist","");
        if(title.trim().isEmpty()||title.length()>200||artist.length()>200)throw new IllegalArgumentException("metadata");
        latest=new Track(title,artist,SystemClock.elapsedRealtime()+300000);
    }
    static Track current(){if(latest!=null&&SystemClock.elapsedRealtime()>=latest.expires())latest=null;return latest;}
    static void clear(){latest=null;}
}
