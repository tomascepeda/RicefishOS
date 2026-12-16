package ar.ricefish.bridge;
import android.graphics.*;
import android.os.*;
import android.support.wearable.watchface.CanvasWatchFaceService;
import android.support.wearable.watchface.WatchFaceStyle;
import android.text.format.DateFormat;
import android.view.SurfaceHolder;
import java.util.Date;

/** Legacy Wear OS native watch face. Ambient scheduling is owned by the system. */
public final class RicefishFaceService extends CanvasWatchFaceService {
    @Override public Engine onCreateEngine(){return new FaceEngine();}
    private final class FaceEngine extends Engine {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler main=new Handler(Looper.getMainLooper());
        private boolean lowBit,burnIn;
        private final Runnable tick=new Runnable(){public void run(){invalidate();schedule();}};
        @Override public void onCreate(SurfaceHolder holder){
            super.onCreate(holder);setWatchFaceStyle(new WatchFaceStyle.Builder(RicefishFaceService.this).setAcceptsTapEvents(false).build());
        }
        @Override public void onPropertiesChanged(Bundle properties){
            super.onPropertiesChanged(properties);lowBit=properties.getBoolean(PROPERTY_LOW_BIT_AMBIENT);burnIn=properties.getBoolean(PROPERTY_BURN_IN_PROTECTION);
        }
        @Override public void onVisibilityChanged(boolean visible){super.onVisibilityChanged(visible);invalidate();schedule();}
        @Override public void onAmbientModeChanged(boolean ambient){super.onAmbientModeChanged(ambient);invalidate();schedule();}
        @Override public void onTimeTick(){super.onTimeTick();invalidate();}
        private void schedule(){
            main.removeCallbacks(tick);
            if(isVisible()&&!isInAmbientMode())main.postDelayed(tick,1000-System.currentTimeMillis()%1000);
        }
        @Override public void onDraw(Canvas c,Rect bounds){
            c.drawColor(Color.BLACK);boolean ambient=isInAmbientMode();Date now=new Date();
            float w=bounds.width(),h=bounds.height(),x=w/2f,y=h/2f;
            if(ambient&&burnIn){long minute=System.currentTimeMillis()/60000;x+=(minute%3-1)*w*.018f;y+=((minute/3)%3-1)*h*.018f;}
            paint.setAntiAlias(!ambient||!lowBit);paint.setStyle(Paint.Style.FILL);paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            paint.setColor(ambient?Color.WHITE:WatchUi.GREEN);paint.setTextSize(w*.072f);
            c.drawText(DateFormat.format("EEE d MMM",now).toString(),x,y-h*.16f,paint);
            paint.setColor(Color.WHITE);paint.setTextSize(w*.24f);
            String format=DateFormat.is24HourFormat(RicefishFaceService.this)?"HH:mm":"h:mm";
            c.drawText(DateFormat.format(format,now).toString(),x,y+h*.075f,paint);
            if(!ambient){
                paint.setColor(WatchUi.MUTED);paint.setTextSize(w*.065f);
                c.drawText(DateFormat.format("ss",now).toString(),x,y+h*.25f,paint);
            }
        }
        @Override public void onDestroy(){main.removeCallbacks(tick);super.onDestroy();}
    }
}
