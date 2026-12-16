import ar.ricefish.bridge.HoneycombLayout;
public class HoneycombLayoutTest {
    public static void main(String[] args){
        var a=HoneycombLayout.point(0,8,60);var b=HoneycombLayout.point(1,8,60);
        if(Math.abs(b.x()-a.x()-60)>.01)throw new AssertionError("spacing");
        if(HoneycombLayout.scale(0,100,1)<=HoneycombLayout.scale(100,100,1))throw new AssertionError("focus");
        if(HoneycombLayout.clamp(200,90)!=90||HoneycombLayout.clamp(-200,90)!=-90)throw new AssertionError("pan");
        try{HoneycombLayout.point(-1,8,60);throw new AssertionError("invalid index");}catch(IllegalArgumentException expected){}
        System.out.println("Honeycomb geometry: OK");
    }
}
