package ar.ricefish.bridge;

/** Pure geometry for a centered, staggered icon lattice. */
public final class HoneycombLayout {
    private HoneycombLayout(){}
    public record Point(float x,float y){}
    public static Point point(int index,int count,float spacing){
        if(index<0||index>=count||count<1||spacing<=0)throw new IllegalArgumentException();
        int columns=count<=7?3:4;
        int row=index/columns, col=index%columns, rows=(count+columns-1)/columns;
        int inRow=Math.min(columns,count-row*columns);
        return new Point((col-(inRow-1)*.5f)*spacing+(row%2==0?-.25f:.25f)*spacing,
            (row-(rows-1)*.5f)*spacing*.8660254f);
    }
    public static float scale(float distance,float radius,float zoom){
        float t=Math.min(1,Math.max(0,distance/Math.max(1,radius)));
        return Math.max(.45f,Math.min(1.5f,zoom*(1-.48f*t*t)));
    }
    public static float clamp(float value,float limit){return Math.max(-limit,Math.min(limit,value));}
}
