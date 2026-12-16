import ar.ricefish.bridge.Ancs;
public class AncsTest {
    public static void main(String[] args) {
        var e=Ancs.parse(new byte[]{0, 4, 1, 2, 0x78, 0x56, 0x34, 0x12});
        if(e.type()!=0 || e.flags()!=4 || e.category()!=1 || e.count()!=2 || e.uid()!=0x12345678L) throw new AssertionError(e);
        var r=Ancs.parse(new byte[]{2,0,0,0,-1,-1,-1,-1});
        if(r.type()!=2 || r.uid()!=4294967295L) throw new AssertionError(r);
        for(byte[] invalid:new byte[][]{null,new byte[0],new byte[7],new byte[9]}) {
            try { Ancs.parse(invalid); throw new AssertionError("Accepted invalid packet"); } catch(IllegalArgumentException expected) {}
        }
        if(!Ancs.category(1).equals("Llamada entrante")) throw new AssertionError();
        System.out.println("ANCS codec: OK (valid events, unsigned UID, invalid lengths, category)");
    }
}
