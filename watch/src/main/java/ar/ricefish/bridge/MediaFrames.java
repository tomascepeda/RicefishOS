package ar.ricefish.bridge;
import java.io.ByteArrayOutputStream;

/** Sequential 20-byte writes, bounded to 512 bytes. Reset on new start or error. */
public final class MediaFrames {
    private ByteArrayOutputStream data;
    private int seq;
    public void reset(){data=null;seq=0;}
    public byte[] accept(byte[] frame){
        try{
            if(frame==null||frame.length<3||frame.length>20)throw new IllegalArgumentException("frame");
            int flag=frame[0]&255,index=frame[1]&255;
            if(flag>2)throw new IllegalArgumentException("flag");
            if(flag==0){if(index!=0)throw new IllegalArgumentException("start");data=new ByteArrayOutputStream();seq=0;}
            if(data==null||index!=seq||data.size()+frame.length-2>512)throw new IllegalArgumentException("sequence or size");
            data.write(frame,2,frame.length-2);seq++;
            if(flag==2){byte[] result=data.toByteArray();reset();return result;}
            return null;
        }catch(IllegalArgumentException e){reset();throw e;}
    }
}
