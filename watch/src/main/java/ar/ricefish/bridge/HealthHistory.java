package ar.ricefish.bridge;
import android.content.Context;
import android.util.AtomicFile;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Private, bounded local records. No network or automatic export. */
final class HealthHistory {
    private static final int LIMIT=200;
    private final File dir;
    HealthHistory(Context c){dir=new File(c.getFilesDir(),"health-history");}
    static String checkedId(String id){return UUID.fromString(id).toString();}
    private File file(String id){return new File(dir,checkedId(id)+".json");}
    void save(JSONObject record)throws Exception{
        byte[] bytes=record.toString().getBytes(StandardCharsets.UTF_8);
        if(bytes.length>512)throw new IOException("record too large");
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("history unavailable");
        File target=file(record.getString("id"));
        if(!target.exists()&&list().size()>=LIMIT)throw new IOException("history full");
        AtomicFile atomic=new AtomicFile(target);FileOutputStream out=null;
        try{out=atomic.startWrite();out.write(bytes);atomic.finishWrite(out);}
        catch(Exception ex){if(out!=null)atomic.failWrite(out);throw ex;}
    }
    byte[] read(String id)throws Exception{
        try(InputStream in=new AtomicFile(file(id)).openRead()){
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[128];int n;
            while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>512)throw new IOException("size");}
            return out.toByteArray();
        }
    }
    List<JSONObject> list(){
        List<JSONObject> result=new ArrayList<>();File[] files=dir.listFiles();if(files==null)return result;
        for(File f:files){String name=f.getName();if(!name.endsWith(".json"))continue;
            try{String id=name.substring(0,name.length()-5);JSONObject row=new JSONObject(new String(read(id),StandardCharsets.UTF_8));if(row.getString("id").equals(id))result.add(row);}catch(Exception ignored){}
        }
        result.sort((a,b)->Long.compare(b.optLong("end",b.optLong("time")),a.optLong("end",a.optLong("time"))));return result;
    }
    void delete(String id){
        new AtomicFile(file(id)).delete();
        // Also remove the old latest-session export if it contains this record.
        AtomicFile latest=new AtomicFile(new File(dir.getParentFile(),"step-session.json"));
        try(InputStream in=latest.openRead()){
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[128];int n;
            while((n=in.read(buffer))!=-1){out.write(buffer,0,n);if(out.size()>512)return;}
            JSONObject row=new JSONObject(out.toString("UTF-8"));
            if(id.equals(row.optString("id")))latest.delete();
        }catch(Exception ignored){}
    }
}
