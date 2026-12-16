package ar.ricefish.bridge;

import android.app.Activity;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Watch-inspired app shell. Does not replace Wear OS HOME or intercept global gestures. */
public final class DashboardActivity extends Activity {
    private LinearLayout body;
    private ScrollView scroll;
    private String screen="face";
    private float startX,startY;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable batteryTick=new Runnable(){public void run(){updateBattery();handler.postDelayed(this,30000);}};
    private TextView battery;
    private int faceStyle;
    private int dp(float n){return WatchUi.dp(this,n);}
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        faceStyle=getPreferences(MODE_PRIVATE).getInt("face",0);
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);scroll.setBackgroundColor(Color.BLACK);
        body=new LinearLayout(this);body.setOrientation(1);body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(dp(16),dp(12),dp(16),dp(18));scroll.addView(body);setContentView(scroll);
        showFace();
    }
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(batteryTick);handler.post(batteryTick);}
    @Override protected void onPause(){handler.removeCallbacks(batteryTick);super.onPause();}
    private void reset(String page){screen=page;battery=null;body.removeAllViews();scroll.scrollTo(0,0);}
    private int batteryPercent(){
        Intent i=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if(i==null)return -1;int level=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=i.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
        return level>=0&&scale>0?Math.round(100f*level/scale):-1;
    }
    private void updateBattery(){if(battery!=null){int p=batteryPercent();battery.setText(p<0?"—":p+"%");}}
    private void open(Class<?> type){startActivity(new Intent(this,type));}
    private void settings(String action){try{startActivity(new Intent(action));}catch(ActivityNotFoundException ex){Toast.makeText(this,"Ajuste no disponible",Toast.LENGTH_SHORT).show();}}
    private TextView center(String text,float size,int color){TextView t=WatchUi.text(this,text,size,color);t.setGravity(Gravity.CENTER);return t;}
    private void showFace(){
        reset("face");
        TextClock date=new TextClock(this);date.setFormat12Hour("EEE d MMM");date.setFormat24Hour("EEE d MMM");
        date.setTextColor(faceStyle==1?WatchUi.ORANGE:WatchUi.GREEN);date.setTextSize(14);date.setGravity(Gravity.CENTER);body.addView(date);
        TextClock clock=new TextClock(this);clock.setFormat12Hour("h:mm");clock.setFormat24Hour("HH:mm");
        clock.setTextSize(48);clock.setTextColor(Color.WHITE);clock.setGravity(Gravity.CENTER);
        clock.setTypeface(Typeface.create(faceStyle==1?"sans-serif-light":"sans-serif-medium",Typeface.NORMAL));clock.setIncludeFontPadding(false);
        body.addView(clock,new LinearLayout.LayoutParams(-1,-2));
        battery=center("—",14,WatchUi.MUTED);body.addView(battery);updateBattery();
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);body.addView(row);
        tile(row,"Notificaciones",WatchGlyph.Kind.BELL,WatchUi.RED,()->open(MainActivity.class),44);
        tile(row,"Aplicaciones",WatchGlyph.Kind.APPS,0xff35353a,this::showApps,44);
        tile(row,"Centro de control",WatchGlyph.Kind.SETTINGS,0xff35353a,this::showControls,44);
        TextView hint=center("Deslizá ↓ avisos · ↑ controles",11,WatchUi.MUTED);WatchUi.add(body,hint);
        clock.setOnLongClickListener(v->{showFacePicker();return true;});
        WatchUi.add(body,WatchUi.action(this,"Cambiar esfera",WatchUi.CARD,this::showFacePicker));
    }
    private void tile(LinearLayout row,String label,WatchGlyph.Kind kind,int color,Runnable click,int diameter){
        ImageButton b=new ImageButton(this);b.setImageDrawable(new WatchGlyph(kind,Color.WHITE));b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        b.setBackground(WatchUi.ripple(this,color,diameter/2f));b.setPadding(dp(diameter/4f),dp(diameter/4f),dp(diameter/4f),dp(diameter/4f));
        b.setContentDescription(label);b.setTooltipText(label);b.setOnClickListener(v->click.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(diameter),dp(diameter));p.setMargins(dp(3),dp(4),dp(3),dp(4));row.addView(b,p);
    }
    private record App(String name,WatchGlyph.Kind kind,int color,Runnable click){}
    private void showApps(){
        reset("apps");body.addView(WatchUi.heading(this,"Apps"));
        ArrayList<App> apps=new ArrayList<>(List.of(
            new App("iPhone",WatchGlyph.Kind.PHONE,WatchUi.GREEN,()->open(MainActivity.class)),
            new App("Música",WatchGlyph.Kind.MUSIC,WatchUi.RED,()->open(MediaActivity.class)),
            new App("Actividad",WatchGlyph.Kind.STEPS,0xff249d4b,()->open(StepSessionActivity.class)),
            new App("Enviar pasos",WatchGlyph.Kind.SHARE,WatchUi.BLUE,()->open(StepTransferActivity.class)),
            new App("Reloj",WatchGlyph.Kind.FACE,0xff434348,this::showFace),
            new App("Bluetooth",WatchGlyph.Kind.LINK,WatchUi.BLUE,()->open(PairingActivity.class)),
            new App("Ajustes",WatchGlyph.Kind.SETTINGS,0xff68686e,()->settings(Settings.ACTION_SETTINGS)),
            new App("Esferas",WatchGlyph.Kind.FACE,WatchUi.ORANGE,this::showFacePicker)));
        // Alternating 2/3 rows produce a honeycomb while retaining native accessible touch targets.
        int i=0,rowIndex=0;
        while(i<apps.size()){
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);body.addView(row);
            int n=(rowIndex++%2==0)?2:3;
            for(int j=0;j<n&&i<apps.size();j++){
                App a=apps.get(i++);tile(row,a.name(),a.kind(),a.color(),a.click(),48);
            }
        }
        WatchUi.add(body,WatchUi.action(this,"Todas las apps",WatchUi.CARD,this::showInstalled));
        WatchUi.add(body,WatchUi.action(this,"Volver al reloj",WatchUi.CARD,this::showFace));
    }
    private void showInstalled(){
        reset("installed");body.addView(WatchUi.heading(this,"Aplicaciones"));
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list=new ArrayList<>(getPackageManager().queryIntentActivities(query,0));
        list.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
        for(ResolveInfo info:list){
            if(info.activityInfo.packageName.equals(getPackageName()))continue;
            Button b=WatchUi.action(this,info.loadLabel(getPackageManager()).toString(),WatchUi.CARD,()->{
                try{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(info.activityInfo.packageName,info.activityInfo.name));}
                catch(ActivityNotFoundException|SecurityException ex){Toast.makeText(this,"App no disponible",Toast.LENGTH_SHORT).show();}
            });
            Drawable icon=info.loadIcon(getPackageManager());icon.setBounds(0,0,dp(24),dp(24));b.setCompoundDrawables(icon,null,null,null);b.setCompoundDrawablePadding(dp(6));WatchUi.add(body,b);
        }
        WatchUi.add(body,WatchUi.action(this,"Volver",WatchUi.CARD,this::showApps));
    }
    private void showControls(){
        reset("controls");body.addView(WatchUi.heading(this,"Control"));
        battery=center("—",28,WatchUi.GREEN);WatchUi.add(body,battery);updateBattery();
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);body.addView(row);
        tile(row,"Ajustes Wi-Fi",WatchGlyph.Kind.WIFI,WatchUi.BLUE,()->settings(Settings.ACTION_WIFI_SETTINGS),48);
        tile(row,"Ajustes Bluetooth",WatchGlyph.Kind.LINK,WatchUi.BLUE,()->settings(Settings.ACTION_BLUETOOTH_SETTINGS),48);
        row=new LinearLayout(this);row.setGravity(Gravity.CENTER);body.addView(row);
        tile(row,"Pantalla y brillo",WatchGlyph.Kind.SUN,0xff35353a,()->settings(Settings.ACTION_DISPLAY_SETTINGS),48);
        tile(row,"Notificaciones iPhone",WatchGlyph.Kind.BELL,0xff35353a,()->open(MainActivity.class),48);
        WatchUi.add(body,center("Accesos a ajustes del reloj",11,WatchUi.MUTED));
        WatchUi.add(body,WatchUi.action(this,"Volver",WatchUi.CARD,this::showFace));
    }
    private void showFacePicker(){
        reset("picker");body.addView(WatchUi.heading(this,"Esferas"));
        WatchUi.add(body,WatchUi.action(this,"Digital · verde",WatchUi.CARD,()->selectFace(0)));
        WatchUi.add(body,WatchUi.action(this,"Digital · naranja",WatchUi.CARD,()->selectFace(1)));
        WatchUi.add(body,WatchUi.action(this,"Analógica · vista previa",WatchUi.CARD,()->open(FacePreviewActivity.class)));
        WatchUi.add(body,WatchUi.action(this,"Volver",WatchUi.CARD,this::showFace));
    }
    private void selectFace(int choice){faceStyle=choice;getPreferences(MODE_PRIVATE).edit().putInt("face",choice).apply();showFace();}
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN){startX=e.getX();startY=e.getY();}
        else if(e.getActionMasked()==MotionEvent.ACTION_UP&&screen.equals("face")){
            float dx=e.getX()-startX,dy=e.getY()-startY;
            if(Math.abs(dy)>dp(65)&&Math.abs(dy)>Math.abs(dx)*1.6f){
                MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();
                if(dy>0)open(MainActivity.class);else showControls();return true;
            }
        }
        return super.dispatchTouchEvent(e);
    }
    @Override public void onBackPressed(){if(screen.equals("installed"))showApps();else if(!screen.equals("face"))showFace();else super.onBackPressed();}
}
