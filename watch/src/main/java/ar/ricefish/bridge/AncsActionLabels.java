package ar.ricefish.bridge;
import java.io.ByteArrayOutputStream;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** Parse only requested action labels, never guess their semantics. */
public final class AncsActionLabels {
    private final long uid;
    private final int[] ids;
    private final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
    private boolean finished;
    public AncsActionLabels(long uid,int flags){
        if(uid<0||uid>0xffffffffL||(!AncsAction.offered(flags,0)&&!AncsAction.offered(flags,1)))throw new IllegalArgumentException();
        this.uid=uid;ids=AncsAction.offered(flags,0)?AncsAction.offered(flags,1)?new int[]{6,7}:new int[]{6}:new int[]{7};
    }
    public byte[] request(){ByteBuffer b=ByteBuffer.allocate(5+ids.length).order(ByteOrder.LITTLE_ENDIAN).put((byte)0).putInt((int)uid);for(int id:ids)b.put((byte)id);return b.array();}
    public record Labels(long uid,String positive,String negative){}
    public Labels accept(byte[] part){
        if(finished||part==null||part.length>512-bytes.size())throw new IllegalArgumentException();
        bytes.write(part,0,part.length);ByteBuffer b=ByteBuffer.wrap(bytes.toByteArray()).order(ByteOrder.LITTLE_ENDIAN);
        if(b.remaining()<5)return null;
        if(b.get()!=0||Integer.toUnsignedLong(b.getInt())!=uid)throw new IllegalArgumentException();
        String positive="",negative="";
        for(int expected:ids){
            if(b.remaining()<3)return null;
            int id=Byte.toUnsignedInt(b.get()),len=Short.toUnsignedInt(b.getShort());
            if(id!=expected||len>200)throw new IllegalArgumentException();
            if(b.remaining()<len)return null;
            byte[] value=new byte[len];b.get(value);
            String label=new String(value,StandardCharsets.UTF_8).trim();
            if(label.codePoints().anyMatch(Character::isISOControl))throw new IllegalArgumentException();
            if(id==6)positive=label;else negative=label;
        }
        if(b.hasRemaining())throw new IllegalArgumentException();
        finished=true;return new Labels(uid,positive,negative);
    }
}
