package ar.ricefish.bridge;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.widget.*;

final class WatchUi {
    static final int BG=Color.BLACK, INK=Color.WHITE, MUTED=0xff98989d, CARD=0xff202024, BLUE=0xff0a84ff, GREEN=0xff30d158, RED=0xffff453a, ORANGE=0xffff9f0a;
    private WatchUi(){}
    static int dp(Context c,float n){return Math.round(c.getResources().getDisplayMetrics().density*n);}
    static GradientDrawable shape(Context c,int color,float radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));return d;
    }
    static RippleDrawable ripple(Context c,int color,float radius){
        return new RippleDrawable(ColorStateList.valueOf(0x33ffffff),shape(c,color,radius),shape(c,Color.WHITE,radius));
    }
    static TextView text(Context c,String value,float size,int color){
        TextView t=new TextView(c);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(false);return t;
    }
    static TextView heading(Context c,String value){
        TextView t=text(c,value,20,INK);t.setGravity(Gravity.CENTER);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        t.setPadding(0,dp(c,10),0,dp(c,12));return t;
    }
    static Button action(Context c,String value,int color,Runnable action){
        Button b=new Button(c);b.setText(value);b.setTextColor(INK);b.setTextSize(13);b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);b.setMinHeight(0);b.setMinimumHeight(dp(c,44));b.setPadding(dp(c,8),dp(c,8),dp(c,8),dp(c,8));
        b.setBackground(ripple(c,color,22));b.setOnClickListener(v->{v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);action.run();});return b;
    }
    static void add(LinearLayout parent,android.view.View child){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(parent.getContext(),6);parent.addView(child,p);
    }
}
