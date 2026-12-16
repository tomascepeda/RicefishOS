package ar.ricefish.bridge;
import java.nio.*;
import java.util.*;
/** Up to ten immutable records, advanced only by the exact UUID receipt. */
public final class HealthBatch {
    public record Item(UUID id,byte[] data){public Item{if(id==null||data==null||data.length<1||data.length>512)throw new IllegalArgumentException();data=data.clone();} @Override public byte[] data(){return data.clone();}}
    private final List<Item> items;private int index;
    public HealthBatch(List<Item> input){
        if(input.isEmpty()||input.size()>10||input.stream().map(Item::id).distinct().count()!=input.size())throw new IllegalArgumentException();
        items=new ArrayList<>(input);
    }
    public UUID currentId(){return index<items.size()?items.get(index).id():null;}
    public byte[] current(){return index<items.size()?items.get(index).data():new byte[0];}
    public boolean advance(byte[] receipt){
        if(index>=items.size()||receipt==null||receipt.length!=16)return false;
        ByteBuffer b=ByteBuffer.wrap(receipt);UUID id=new UUID(b.getLong(),b.getLong());
        if(!items.get(index).id().equals(id))return false;index++;return true;
    }
    public int remaining(){return items.size()-index;}
}
