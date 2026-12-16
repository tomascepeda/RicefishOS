package ar.ricefish.bridge;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Real measured session progress or battery; no fabricated fitness metrics. */
final class ProgressRing extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int value=-1,max=100,color=WatchUi.GREEN;
    private String unit="%";
    ProgressRing(Context c){super(c);}
    void setProgress(int v,int m,String label,int accent){
        value=v;max=Math.max(1,m);unit=label;color=accent;
        setContentDescription(v<0?"Dato no disponible":v+" "+label);invalidate();
    }
    @Override protected void onDraw(Canvas c){
        float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)*.78f;
        p.setStrokeWidth(r*.19f);p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);p.setColor(0xff303034);
        c.drawCircle(x,y,r,p);
        if(value>=0){p.setColor(color);c.drawArc(x-r,y-r,x+r,y+r,-90,360*Math.min(1,value/(float)max),false,p);}
        p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-medium",0));p.setTextSize(r*.52f);c.drawText(value<0?"—":String.valueOf(value),x,y+r*.04f,p);
        p.setColor(WatchUi.MUTED);p.setTextSize(r*.24f);c.drawText(unit,x,y+r*.39f,p);
    }
}
