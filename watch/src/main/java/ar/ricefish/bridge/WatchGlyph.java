package ar.ricefish.bridge;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Original vector symbols, no proprietary fonts or image assets. */
final class WatchGlyph extends Drawable {
    enum Kind { PHONE, MUSIC, STEPS, SHARE, APPS, LINK, FACE, SETTINGS, BELL, BATTERY, WIFI, SUN, BACK, HEART, CALCULATOR, WORLD, CURRENCY, FLIGHT, LANGUAGE, TICKET, WEATHER, COMPASS, CALENDAR, RULER, MOON }
    private final Kind kind;private final int color;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    WatchGlyph(Kind kind,int color){this.kind=kind;this.color=color;}
    private void line(Canvas c,float x,float y,float xx,float yy){c.drawLine(x,y,xx,yy,p);}
    @Override public void draw(Canvas c){
        Rect b=getBounds();c.save();c.translate(b.left,b.top);c.scale(b.width()/48f,b.height()/48f);
        p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.2f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        switch(kind){
            case PHONE -> {c.drawRoundRect(14,5,34,43,4,4,p);line(c,21,10,27,10);line(c,22,37,26,37);}
            case MUSIC -> {line(c,20,12,20,34);line(c,20,12,37,8);line(c,37,8,37,30);p.setStyle(Paint.Style.FILL);c.drawOval(8,29,21,39,p);c.drawOval(25,25,38,35,p);}
            case STEPS -> {p.setStyle(Paint.Style.FILL);c.drawCircle(28,9,4,p);p.setStyle(Paint.Style.STROKE);line(c,26,16,21,27);line(c,21,27,32,31);line(c,32,31,35,41);line(c,21,27,11,39);line(c,26,16,35,22);line(c,35,22,40,19);line(c,26,16,15,20);}
            case SHARE -> {c.drawRoundRect(9,19,39,42,5,5,p);line(c,24,29,24,5);line(c,24,5,15,14);line(c,24,5,33,14);}
            case APPS -> {p.setStyle(Paint.Style.FILL);for(int y=0;y<3;y++)for(int x=0;x<3;x++)c.drawCircle(12+x*12,12+y*12,4,p);}
            case LINK -> {line(c,17,12,24,6);line(c,24,6,34,15);line(c,34,15,24,24);line(c,24,24,14,15);line(c,24,6,24,42);line(c,24,42,34,33);line(c,34,33,14,15);}
            case FACE -> {c.drawCircle(24,24,18,p);line(c,24,24,24,12);line(c,24,24,34,28);}
            case SETTINGS -> {c.drawCircle(24,24,12,p);c.drawCircle(24,24,4,p);for(int i=0;i<8;i++){double a=i*Math.PI/4;line(c,24+(float)Math.cos(a)*13,24+(float)Math.sin(a)*13,24+(float)Math.cos(a)*19,24+(float)Math.sin(a)*19);}}
            case BELL -> {Path path=new Path();path.moveTo(10,34);path.lineTo(15,28);path.lineTo(15,18);path.cubicTo(15,5,33,5,33,18);path.lineTo(33,28);path.lineTo(38,34);path.close();c.drawPath(path,p);c.drawArc(19,32,29,42,0,180,false,p);}
            case BATTERY -> {c.drawRoundRect(5,15,40,33,3,3,p);line(c,44,20,44,28);p.setStyle(Paint.Style.FILL);c.drawRoundRect(9,19,30,29,1,1,p);}
            case WIFI -> {c.drawArc(3,7,45,43,225,90,false,p);c.drawArc(10,15,38,43,225,90,false,p);c.drawArc(17,23,31,43,225,90,false,p);p.setStyle(Paint.Style.FILL);c.drawCircle(24,36,2.5f,p);}
            case SUN -> {c.drawCircle(24,24,9,p);for(int i=0;i<8;i++){double a=i*Math.PI/4;line(c,24+(float)Math.cos(a)*14,24+(float)Math.sin(a)*14,24+(float)Math.cos(a)*20,24+(float)Math.sin(a)*20);}}
            case HEART -> {Path heart=new Path();heart.moveTo(24,39);heart.cubicTo(10,28,5,22,8,14);heart.cubicTo(11,5,21,7,24,14);heart.cubicTo(27,7,37,5,40,14);heart.cubicTo(43,22,38,28,24,39);heart.close();p.setStyle(Paint.Style.FILL);c.drawPath(heart,p);}
            case CALCULATOR -> {c.drawRoundRect(10,5,38,43,5,5,p);c.drawRect(15,10,33,19,p);p.setStyle(Paint.Style.FILL);for(int y=0;y<3;y++)for(int x=0;x<3;x++)c.drawCircle(17+x*7,25+y*6,1.8f,p);}
            case WORLD -> {c.drawCircle(24,24,18,p);c.drawOval(16,6,32,42,p);line(c,6,24,42,24);line(c,10,15,38,15);line(c,10,33,38,33);}
            case CURRENCY -> {line(c,7,15,39,15);line(c,39,15,32,8);line(c,39,15,32,22);line(c,41,33,9,33);line(c,9,33,16,26);line(c,9,33,16,40);}
            case FLIGHT -> {line(c,24,6,24,40);line(c,24,15,6,27);line(c,24,15,42,27);line(c,24,33,15,39);line(c,24,33,33,39);}
            case LANGUAGE -> {c.drawRoundRect(4,6,29,31,5,5,p);c.drawRoundRect(20,18,44,42,5,5,p);line(c,10,13,23,13);line(c,16,9,16,17);line(c,10,16,22,23);line(c,22,16,10,23);line(c,27,35,32,23);line(c,32,23,38,35);line(c,29,31,36,31);}
            case TICKET -> {Path t=new Path();t.moveTo(6,13);t.lineTo(42,13);t.lineTo(42,19);t.cubicTo(34,19,34,29,42,29);t.lineTo(42,35);t.lineTo(6,35);t.lineTo(6,29);t.cubicTo(14,29,14,19,6,19);t.close();c.drawPath(t,p);for(int y=17;y<34;y+=7)line(c,29,y,29,y+2);}
            case WEATHER -> {c.drawCircle(15,15,8,p);line(c,15,2,15,4);line(c,2,15,4,15);line(c,5,5,7,7);Path cloud=new Path();cloud.moveTo(12,37);cloud.cubicTo(3,37,3,24,13,24);cloud.cubicTo(14,12,33,13,34,24);cloud.cubicTo(47,23,47,37,37,37);cloud.close();c.drawPath(cloud,p);}
            case COMPASS -> {c.drawCircle(24,24,19,p);Path arrow=new Path();arrow.moveTo(32,14);arrow.lineTo(28,28);arrow.lineTo(14,34);arrow.lineTo(20,20);arrow.close();c.drawPath(arrow,p);line(c,20,20,28,28);}
            case CALENDAR -> {c.drawRoundRect(6,9,42,42,4,4,p);line(c,6,20,42,20);line(c,16,5,16,14);line(c,32,5,32,14);p.setStyle(Paint.Style.FILL);for(int y=0;y<2;y++)for(int x=0;x<3;x++)c.drawCircle(14+x*10,27+y*8,1.8f,p);}
            case RULER -> {c.save();c.rotate(-40,24,24);c.drawRoundRect(5,16,43,32,2,2,p);for(int x=11;x<42;x+=6)line(c,x,17,x,x%2==0?23:25);c.restore();}
            case MOON -> {Path moon=new Path();moon.moveTo(29,6);moon.cubicTo(8,2,2,28,18,39);moon.cubicTo(28,46,41,38,43,29);moon.cubicTo(23,35,15,16,29,6);moon.close();c.drawPath(moon,p);}
            case BACK -> {line(c,29,10,15,24);line(c,15,24,29,38);}
        }
        c.restore();
    }
    @Override public void setAlpha(int alpha){p.setAlpha(alpha);}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
