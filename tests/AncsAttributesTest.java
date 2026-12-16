import ar.ricefish.bridge.AncsAttributes;
import java.util.Arrays;
public class AncsAttributesTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    static void rejects(Runnable r){try{r.run();throw new AssertionError("Accepted invalid packet");}catch(IllegalArgumentException expected){}}
    public static void main(String[] args){
        byte[] response={0,1,0,0,0,1,2,0,72,105,3,1,0,65};
        for(int split=0;split<response.length;split++){
            var p=new AncsAttributes(1);
            check(Arrays.equals(p.request(),new byte[]{0,1,0,0,0,1,96,0,3,0,1}));
            check(p.accept(Arrays.copyOfRange(response,0,split))==null);
            var got=p.accept(Arrays.copyOfRange(response,split,response.length));
            check(got.uid()==1&&got.title().equals("Hi")&&got.message().equals("A"));
        }
        var empty=new AncsAttributes(1).accept(new byte[]{0,1,0,0,0,1,0,0,3,0,0});
        check(empty.title().isEmpty()&&empty.message().isEmpty());
        rejects(()->new AncsAttributes(2).accept(response));
        rejects(()->new AncsAttributes(1).accept(new byte[513]));
        rejects(()->new AncsAttributes(1).accept(new byte[]{0,1,0,0,0,1,97,0}));
        rejects(()->new AncsAttributes(1).accept(new byte[]{0,1,0,0,0,1,0,0,1,0,0}));
        System.out.println("ANCS attributes: command, all fragment boundaries, empty and malformed inputs OK");
    }
}
