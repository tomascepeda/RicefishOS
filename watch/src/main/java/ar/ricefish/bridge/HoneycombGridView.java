package ar.ricefish.bridge;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.widget.ImageButton;
import java.util.*;

/** Native accessible buttons on a pannable, pinch-zoomable staggered lattice. */
final class HoneycombGridView extends android.view.ViewGroup {
    private final List<ImageButton> icons=new ArrayList<>();
    private final ScaleGestureDetector pinch;
    private float offsetX,offsetY,zoom=1,downX,downY,lastX,lastY;
    private boolean dragging,multi;
    private final int slop;
    HoneycombGridView(Context c){
        super(c);setClipChildren(true);setClipToPadding(true);setBackgroundColor(0xff000000);
        slop=ViewConfiguration.get(c).getScaledTouchSlop();
        pinch=new ScaleGestureDetector(c,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(ScaleGestureDetector detector){
                zoom=Math.max(.7f,Math.min(1.35f,zoom*detector.getScaleFactor()));clamp();requestLayout();return true;
            }
        });
    }
    void addIcon(String name,Drawable icon,int color,Runnable click,Runnable edit){
        ImageButton b=new ImageButton(getContext());b.setImageDrawable(icon);
        b.setBackground(WatchUi.ripple(getContext(),color,32));b.setContentDescription(name);b.setTooltipText(name);
        b.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        int pad=WatchUi.dp(getContext(),12);b.setPadding(pad,pad,pad,pad);
        b.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);click.run();});
        b.setOnLongClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);edit.run();return true;});
        icons.add(b);addView(b);requestLayout();
    }
    private void clamp(){
        float limitX=0,limitY=0,spacing=WatchUi.dp(getContext(),68)*zoom;
        for(int i=0;i<icons.size();i++){HoneycombLayout.Point p=HoneycombLayout.point(i,icons.size(),spacing);limitX=Math.max(limitX,Math.abs(p.x()));limitY=Math.max(limitY,Math.abs(p.y()));}
        limitX+=WatchUi.dp(getContext(),12);limitY+=WatchUi.dp(getContext(),12);
        offsetX=HoneycombLayout.clamp(offsetX,limitX);offsetY=HoneycombLayout.clamp(offsetY,limitY);
    }
    @Override protected void onMeasure(int ws,int hs){
        int w=MeasureSpec.getSize(ws),h=MeasureSpec.getSize(hs);
        setMeasuredDimension(w,h);int d=WatchUi.dp(getContext(),62);
        for(ImageButton b:icons)b.measure(MeasureSpec.makeMeasureSpec(d,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(d,MeasureSpec.EXACTLY));
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        float cx=getWidth()/2f,cy=getHeight()/2f,spacing=WatchUi.dp(getContext(),68)*zoom;
        for(int i=0;i<icons.size();i++){
            ImageButton v=icons.get(i);HoneycombLayout.Point p=HoneycombLayout.point(i,icons.size(),spacing);
            float x=cx+p.x()+offsetX,y=cy+p.y()+offsetY;
            float factor=HoneycombLayout.scale((float)Math.hypot(x-cx,y-cy),Math.min(cx,cy),zoom);
            int d=v.getMeasuredWidth(),left=Math.round(x-d/2f),top=Math.round(y-d/2f);
            v.layout(left,top,left+d,top+d);v.setScaleX(factor);v.setScaleY(factor);
        }
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        pinch.onTouchEvent(e);
        if(e.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN){multi=true;getParent().requestDisallowInterceptTouchEvent(true);}
        if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL)getParent().requestDisallowInterceptTouchEvent(false);
        return super.dispatchTouchEvent(e);
    }
    @Override public boolean onInterceptTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN: downX=lastX=e.getX();downY=lastY=e.getY();dragging=false;multi=false;getParent().requestDisallowInterceptTouchEvent(true);return false;
            case MotionEvent.ACTION_POINTER_DOWN: multi=true;return true;
            case MotionEvent.ACTION_MOVE:
                if(multi||Math.hypot(e.getX()-downX,e.getY()-downY)>slop){dragging=true;lastX=e.getX();lastY=e.getY();return true;}break;
        }
        return false;
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN: lastX=e.getX();lastY=e.getY();return true;
            case MotionEvent.ACTION_MOVE:
                if(!multi&&!pinch.isInProgress()){offsetX+=e.getX()-lastX;offsetY+=e.getY()-lastY;clamp();requestLayout();}
                lastX=e.getX();lastY=e.getY();return true;
            case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: dragging=false;multi=false;return true;
            default:return true;
        }
    }
}
