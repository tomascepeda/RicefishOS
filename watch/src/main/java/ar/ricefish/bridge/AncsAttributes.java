package ar.ricefish.bridge;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Decoder for one outstanding ANCS attributes request. */
public final class AncsAttributes {
    private final long uid;
    private final ByteArrayOutputStream buffer=new ByteArrayOutputStream();
    private boolean finished;
    public AncsAttributes(long uid){
        if(uid<0||uid>0xffffffffL)throw new IllegalArgumentException("UID");
        this.uid=uid;
    }
    public byte[] request(){
        return ByteBuffer.allocate(11).order(ByteOrder.LITTLE_ENDIAN).put((byte)0).putInt((int)uid)
            .put((byte)1).putShort((short)96).put((byte)3).putShort((short)256).array();
    }
    public record Preview(long uid,String title,String message){}
    public Preview accept(byte[] part){
        if(finished||part==null||part.length>512-buffer.size())throw new IllegalArgumentException("Response size/state");
        buffer.write(part,0,part.length);
        byte[] b=buffer.toByteArray();
        if(b.length<5)return null;
        ByteBuffer r=ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
        if(r.get()!=0||Integer.toUnsignedLong(r.getInt())!=uid)throw new IllegalArgumentException("Unexpected response");
        Map<Integer,String> attrs=new HashMap<>();
        while(r.hasRemaining()){
            if(r.remaining()<3)return null;
            int id=Byte.toUnsignedInt(r.get()),len=Short.toUnsignedInt(r.getShort());
            int limit=id==1?96:id==3?256:-1;
            if(limit<0||len>limit||attrs.containsKey(id))throw new IllegalArgumentException("Attribute");
            if(r.remaining()<len)return null;
            byte[] value=new byte[len];r.get(value);attrs.put(id,new String(value,StandardCharsets.UTF_8));
        }
        if(attrs.size()!=2)return null;
        finished=true;return new Preview(uid,attrs.get(1),attrs.get(3));
    }
}
