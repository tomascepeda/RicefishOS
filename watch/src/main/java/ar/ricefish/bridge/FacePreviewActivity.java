package ar.ricefish.bridge;
import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import java.util.Calendar;

/** Low-frequency custom clock preview; deliberately not registered as a system watch face. */
public final class FacePreviewActivity extends Activity {
    @Override public void onCreate(Bundle saved){super.onCreate(saved);setContentView(new Face(this));}
    static final class Face extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler h=new Handler(Looper.getMainLooper());
        private int theme;
        private final Runnable tick=new Runnable(){public void run(){invalidate();h.postDelayed(this,1000);}};
        Face(Context c){super(c);setContentDescription("Esfera Ricefish. Tocá para cambiar diseño.");setOnClickListener(v->{theme=(theme+1)%3;invalidate();});}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();h.post(tick);}
        @Override protected void onDetachedFromWindow(){h.removeCallbacks(tick);super.onDetachedFromWindow();}
        private void line(Canvas c,float x,float y,float a,float r1,float r2,int color,float width){
            p.setColor(color);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(x+(float)Math.sin(a)*r1,y-(float)Math.cos(a)*r1,x+(float)Math.sin(a)*r2,y-(float)Math.cos(a)*r2,p);
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)*.91f;int ink=0xfff1f4f8,accent=theme==2?0xffffb66c:0xff74ddd1;
            c.drawColor(0xff080d15);Calendar now=Calendar.getInstance();float sec=now.get(Calendar.SECOND),min=now.get(Calendar.MINUTE)+sec/60,hr=now.get(Calendar.HOUR)+min/60;
            if(theme==1){
                p.setColor(ink);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));p.setTextSize(r*.60f);
                c.drawText(String.format(java.util.Locale.getDefault(),"%02d:%02d",now.get(Calendar.HOUR_OF_DAY),now.get(Calendar.MINUTE)),x,y+r*.16f,p);
                p.setColor(accent);p.setTextSize(r*.15f);c.drawText("RICEFISH",x,y-r*.38f,p);return;
            }
            for(int i=0;i<60;i++){float a=(float)(i*Math.PI/30);line(c,x,y,a,r*(i%5==0?.82f:.91f),r,i%5==0?ink:0xff3e5163,r*(i%5==0?.026f:.013f));}
            line(c,x,y,(float)(hr*Math.PI/6),0,r*.49f,ink,r*.065f);line(c,x,y,(float)(min*Math.PI/30),0,r*.72f,ink,r*.04f);
            line(c,x,y,(float)(sec*Math.PI/30),-r*.1f,r*.79f,accent,r*.016f);p.setColor(accent);c.drawCircle(x,y,r*.045f,p);
            p.setColor(ink);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(r*.13f);c.drawText("RICEFISH",x,y-r*.40f,p);
        }
    }
}
