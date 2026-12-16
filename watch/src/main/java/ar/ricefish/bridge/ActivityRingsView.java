package ar.ricefish.bridge;
import android.content.Context;
import android.graphics.*;
import android.view.View;
/** Three independent progress rings for saved sessions, not Apple Fitness stand metrics. */
final class ActivityRingsView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final double[] fractions;
    private final int[] colors={WatchUi.RED,WatchUi.GREEN,WatchUi.BLUE};
    ActivityRingsView(Context c,long steps,long seconds,int workouts,ActivityGoals g){
        super(c);fractions=new double[]{steps/(double)g.steps(),seconds/(60.0*g.minutes()),workouts/(double)g.workouts()};
        setContentDescription("Pasos "+steps+" de "+g.steps()+", minutos "+seconds/60+" de "+g.minutes()+", entrenamientos "+workouts+" de "+g.workouts());
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }
    @Override protected void onDraw(Canvas c){
        float size=Math.min(getWidth(),getHeight()),cx=getWidth()/2f,cy=getHeight()/2f;
        float stroke=size*.102f;paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(stroke);paint.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<3;i++){
            float radius=size*.42f-i*stroke*1.27f;
            if(radius<=0)break;
            RectF oval=new RectF(cx-radius,cy-radius,cx+radius,cy+radius);
            paint.setColor(colors[i]);paint.setAlpha(45);c.drawOval(oval,paint);
            paint.setAlpha(255);float sweep=(float)(360*Math.min(1,Math.max(0,fractions[i])));
            if(sweep>0)c.drawArc(oval,-90,sweep,false,paint);
        }
    }
}
