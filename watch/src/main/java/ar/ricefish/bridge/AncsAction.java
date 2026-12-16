package ar.ricefish.bridge;
import java.nio.*;
/** ANCS action flags and session-scoped command encoding. */
public final class AncsAction {
    private AncsAction(){}
    public static boolean offered(int flags,int action){return action==0?(flags&8)!=0:action==1&&(flags&16)!=0;}
    public static byte[] encode(long uid,int action){
        if(uid<0||uid>0xffffffffL||action<0||action>1)throw new IllegalArgumentException();
        return ByteBuffer.allocate(6).order(ByteOrder.LITTLE_ENDIAN).put((byte)2).putInt((int)uid).put((byte)action).array();
    }
    public static long retryDelay(int failures){return Math.min(120000L,2000L<<Math.max(0,Math.min(failures,6)));}
}
