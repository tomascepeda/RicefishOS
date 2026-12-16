package ar.ricefish.bridge;
import java.util.*;
import java.nio.*;
import java.nio.charset.*;
/** Pure codec for Apple's public media service. */
public final class Ams {
    public static final UUID SERVICE=UUID.fromString("89d3502b-0f36-433a-8ef4-c502ad55f8dc"),REMOTE=UUID.fromString("9b3c81d8-57b1-4a8a-b8df-0e56f7ca51c2"),UPDATE=UUID.fromString("2f7cabce-808d-411f-9a0c-bb92ba96c102"),ATTRIBUTE=UUID.fromString("c6b2f38c-23ab-46d8-a6ab-a3a870bbd5d7");
    private Ams(){}
    public record Update(int entity,int attribute,boolean truncated,String value){}
    public static boolean known(int entity,int attr){return entity==0&&attr>=0&&attr<=2||entity==1&&attr>=0&&attr<=3||entity==2&&attr>=0&&attr<=3;}
    public static Update decode(byte[] data){
        if(data==null||data.length<3||data.length>515)throw new IllegalArgumentException("length");
        int e=data[0]&255,a=data[1]&255,f=data[2]&255;
        if(!known(e,a)||(f&~1)!=0)throw new IllegalArgumentException("attribute");
        return new Update(e,a,(f&1)!=0,new String(data,3,data.length-3,StandardCharsets.UTF_8));
    }
    public static byte[] subscribe(int entity){
        if(entity==0)return new byte[]{0,0,1,2};
        if(entity==1||entity==2)return new byte[]{(byte)entity,0,1,2,3};
        throw new IllegalArgumentException("entity");
    }
    public static Set<Integer> commands(byte[] data){
        if(data==null||data.length>256)throw new IllegalArgumentException();
        Set<Integer> out=new HashSet<>();for(byte v:data)if((v&255)<=13)out.add(v&255);return out;
    }
    public static String fullText(byte[] bytes){
        if(bytes==null||bytes.length>512)throw new IllegalArgumentException();
        try{return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();}
        catch(CharacterCodingException e){throw new IllegalArgumentException(e);}
    }
}
