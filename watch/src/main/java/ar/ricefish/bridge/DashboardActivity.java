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
    private ProgressRing batteryRing;
    private final LinkedHashMap<String,Runnable> recent=new LinkedHashMap<>();
    private final LinkedHashMap<String,WatchGlyph.Kind> recentGlyph=new LinkedHashMap<>();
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
    private void reset(String page){
        screen=page;battery=null;batteryRing=null;body.animate().cancel();body.removeAllViews();scroll.scrollTo(0,0);
        body.setAlpha(.65f);body.setScaleX(.96f);body.setScaleY(.96f);
        body.animate().alpha(1).scaleX(1).scaleY(1).setDuration(180).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }
    private int batteryPercent(){
        Intent i=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if(i==null)return -1;int level=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=i.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
        return level>=0&&scale>0?Math.round(100f*level/scale):-1;
    }
    private void updateBattery(){if(battery!=null||batteryRing!=null){int p=batteryPercent();if(battery!=null)battery.setText(p<0?"—":p+"%");if(batteryRing!=null)batteryRing.setProgress(p,100,"%",WatchUi.GREEN);}}
    private void open(Class<?> type){
        String label=type==MainActivity.class?"Notificaciones":type==MediaActivity.class?"En reproducción":type==StepSessionActivity.class?"Actividad":type==StepTransferActivity.class?"Compartir":type==PairingActivity.class?"Bluetooth":type==HeartRateActivity.class?"Frecuencia cardíaca":type==ClockToolsActivity.class?"Reloj":type==FlashlightActivity.class?"Linterna":"Esferas";
        WatchGlyph.Kind kind=type==MainActivity.class?WatchGlyph.Kind.BELL:type==MediaActivity.class?WatchGlyph.Kind.MUSIC:type==StepSessionActivity.class?WatchGlyph.Kind.STEPS:type==StepTransferActivity.class?WatchGlyph.Kind.SHARE:type==PairingActivity.class?WatchGlyph.Kind.LINK:type==HeartRateActivity.class?WatchGlyph.Kind.HEART:type==FlashlightActivity.class?WatchGlyph.Kind.SUN:WatchGlyph.Kind.FACE;
        remember(label,kind,()->open(type));startActivity(new Intent(this,type));
    }
    private void remember(String label,WatchGlyph.Kind glyph,Runnable action){
        recent.remove(label);recentGlyph.remove(label);recent.put(label,action);recentGlyph.put(label,glyph);
        if(recent.size()>6){String first=recent.keySet().iterator().next();recent.remove(first);recentGlyph.remove(first);}
    }
    private void showDock(){
        reset("dock");body.addView(WatchUi.heading(this,"Recientes"));
        ArrayList<String> names=new ArrayList<>(recent.keySet());Collections.reverse(names);
        if(names.isEmpty())WatchUi.add(body,center("Las apps que abras aparecerán aquí",13,WatchUi.MUTED));
        for(String name:names){
            Button card=WatchUi.action(this,name,WatchUi.CARD,recent.get(name));card.setGravity(Gravity.CENTER_VERTICAL);
            Drawable glyph=new WatchGlyph(recentGlyph.get(name),WatchUi.BLUE);glyph.setBounds(0,0,dp(28),dp(28));card.setCompoundDrawables(glyph,null,null,null);card.setCompoundDrawablePadding(dp(10));WatchUi.add(body,card);
        }
        WatchUi.add(body,WatchUi.action(this,"Todas las apps",WatchUi.CARD,this::showApps));
        WatchUi.add(body,WatchUi.action(this,"Volver",WatchUi.CARD,this::showFace));
    }
    private void settings(String action){try{startActivity(new Intent(action));}catch(ActivityNotFoundException ex){Toast.makeText(this,"Ajuste no disponible",Toast.LENGTH_SHORT).show();}}
    private TextView center(String text,float size,int color){TextView t=WatchUi.text(this,text,size,color);t.setGravity(Gravity.CENTER);return t;}
    private void showFace(){
        reset("face");
        TextClock date=new TextClock(this);date.setFormat12Hour("EEE d MMM");date.setFormat24Hour("EEE d MMM");
        date.setTextColor(faceStyle==1?WatchUi.ORANGE:WatchUi.GREEN);date.setTextSize(14);date.setGravity(Gravity.CENTER);body.addView(date);
        TextClock clock=new TextClock(this);clock.setFormat12Hour("h:mm");clock.setFormat24Hour("HH:mm");
        clock.setTextSize(52);clock.setTextColor(Color.WHITE);clock.setGravity(Gravity.CENTER);
        clock.setTypeface(Typeface.create(faceStyle==1?"sans-serif-light":"sans-serif-medium",Typeface.NORMAL));clock.setIncludeFontPadding(false);
        body.addView(clock,new LinearLayout.LayoutParams(-1,-2));
        batteryRing=new ProgressRing(this);body.addView(batteryRing,new LinearLayout.LayoutParams(dp(58),dp(58)));batteryRing.setOnClickListener(v->showControls());updateBattery();
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);body.addView(row);
        tile(row,"Actividad",WatchGlyph.Kind.STEPS,0xff20382a,()->open(StepSessionActivity.class),44);
        tile(row,"Aplicaciones",WatchGlyph.Kind.APPS,0xff35353a,this::showApps,44);
        tile(row,"Notificaciones",WatchGlyph.Kind.BELL,0xff35353a,()->open(MainActivity.class),44);
        TextView hint=center("↓ avisos · ↑ control · → recientes",11,WatchUi.MUTED);WatchUi.add(body,hint);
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
            new App("Ajustes",WatchGlyph.Kind.SETTINGS,0xff68686e,this::showSettings),
            new App("Esferas",WatchGlyph.Kind.FACE,WatchUi.ORANGE,this::showFacePicker),
            new App("Pulso",WatchGlyph.Kind.HEART,WatchUi.RED,()->open(HeartRateActivity.class)),
            new App("Temporizador",WatchGlyph.Kind.FACE,WatchUi.ORANGE,()->open(ClockToolsActivity.class)),
            new App("Linterna",WatchGlyph.Kind.SUN,0xff68686e,()->open(FlashlightActivity.class))));
        HoneycombGridView grid=new HoneycombGridView(this);
        for(App app:apps)grid.addIcon(app.name(),new WatchGlyph(app.kind(),Color.WHITE),app.color(),app.click());
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> installed=new ArrayList<>(getPackageManager().queryIntentActivities(query,0));
        installed.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
        int added=0;
        for(ResolveInfo info:installed){
            if(info.activityInfo.packageName.equals(getPackageName()))continue;
            if(added++>=16)break;
            grid.addIcon(info.loadLabel(getPackageManager()).toString(),info.loadIcon(getPackageManager()),WatchUi.CARD,()->launchInstalled(info));
        }
        body.addView(grid,new LinearLayout.LayoutParams(-1,dp(210)));
        WatchUi.add(body,WatchUi.action(this,"Todas las apps",WatchUi.CARD,this::showInstalled));
        WatchUi.add(body,WatchUi.action(this,"Volver al reloj",WatchUi.CARD,this::showFace));
    }
    private void launchInstalled(ResolveInfo info){
        try{
            startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(info.activityInfo.packageName,info.activityInfo.name));
        }catch(ActivityNotFoundException|SecurityException ex){Toast.makeText(this,"App no disponible",Toast.LENGTH_SHORT).show();}
    }
    private void settingRow(String name,String subtitle,WatchGlyph.Kind glyph,Runnable action){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(10),dp(10),dp(10),dp(10));row.setBackground(WatchUi.ripple(this,WatchUi.CARD,16));
        ImageView icon=new ImageView(this);icon.setImageDrawable(new WatchGlyph(glyph,WatchUi.BLUE));row.addView(icon,new LinearLayout.LayoutParams(dp(25),dp(25)));
        LinearLayout labels=new LinearLayout(this);labels.setOrientation(1);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=dp(8);row.addView(labels,lp);
        labels.addView(WatchUi.text(this,name,14,WatchUi.INK));labels.addView(WatchUi.text(this,subtitle,11,WatchUi.MUTED));
        row.addView(WatchUi.text(this,"›",22,WatchUi.MUTED));row.setContentDescription(name+", "+subtitle);row.setFocusable(true);row.setOnClickListener(v->action.run());WatchUi.add(body,row);
    }
    private void showSettings(){
        reset("settings");body.addView(WatchUi.heading(this,"Ajustes"));
        settingRow("Esferas","Personalizar",WatchGlyph.Kind.FACE,this::showFacePicker);
        settingRow("Bluetooth","Ajustes del reloj",WatchGlyph.Kind.LINK,()->settings(Settings.ACTION_BLUETOOTH_SETTINGS));
        settingRow("Wi-Fi","Ajustes del reloj",WatchGlyph.Kind.WIFI,()->settings(Settings.ACTION_WIFI_SETTINGS));
        settingRow("Pantalla","Brillo",WatchGlyph.Kind.SUN,()->settings(Settings.ACTION_DISPLAY_SETTINGS));
        settingRow("Notificaciones","iPhone y privacidad",WatchGlyph.Kind.BELL,()->open(MainActivity.class));
        settingRow("Pantalla de inicio","Launcher opcional",WatchGlyph.Kind.APPS,this::showHomeChoice);
        settingRow("General","Ajustes de Wear OS",WatchGlyph.Kind.SETTINGS,()->settings(Settings.ACTION_SETTINGS));
        WatchUi.add(body,WatchUi.action(this,"Volver",WatchUi.CARD,this::showApps));
    }
    private void showHomeChoice(){
        reset("homeChoice");body.addView(WatchUi.heading(this,"Inicio"));
        android.content.pm.PackageManager pm=getPackageManager();
        ComponentName alias=new ComponentName(this,getPackageName()+".OptionalHome");
        boolean enabled=pm.getComponentEnabledSetting(alias)==android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
        WatchUi.add(body,center(enabled?"Ricefish Home habilitado como opción":"Inicio original sin cambios",13,WatchUi.MUTED));
        WatchUi.add(body,WatchUi.action(this,"Habilitar opción de inicio",WatchUi.CARD,()->{
            pm.setComponentEnabledSetting(alias,android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,android.content.pm.PackageManager.DONT_KILL_APP);
            settings(Settings.ACTION_HOME_SETTINGS);showHomeChoice();
        }));
        WatchUi.add(body,WatchUi.action(this,"Elegir inicio del sistema",WatchUi.CARD,()->settings(Settings.ACTION_HOME_SETTINGS)));
        WatchUi.add(body,WatchUi.action(this,"Quitar opción Ricefish",0xff572020,()->{
            pm.setComponentEnabledSetting(alias,android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,android.content.pm.PackageManager.DONT_KILL_APP);
            showHomeChoice();
        }));
        WatchUi.add(body,center("Wear OS puede no admitir un launcher alternativo.",11,WatchUi.MUTED));
        WatchUi.add(body,WatchUi.action(this,"Volver",WatchUi.CARD,this::showSettings));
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
        batteryRing=new ProgressRing(this);body.addView(batteryRing,new LinearLayout.LayoutParams(dp(80),dp(80)));updateBattery();
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);body.addView(row);
        tile(row,"Ajustes Wi-Fi",WatchGlyph.Kind.WIFI,WatchUi.BLUE,()->settings(Settings.ACTION_WIFI_SETTINGS),48);
        tile(row,"Ajustes Bluetooth",WatchGlyph.Kind.LINK,WatchUi.BLUE,()->settings(Settings.ACTION_BLUETOOTH_SETTINGS),48);
        row=new LinearLayout(this);row.setGravity(Gravity.CENTER);body.addView(row);
        tile(row,"Pantalla y brillo",WatchGlyph.Kind.SUN,0xff35353a,()->settings(Settings.ACTION_DISPLAY_SETTINGS),48);
        tile(row,"Notificaciones iPhone",WatchGlyph.Kind.BELL,0xff35353a,()->open(MainActivity.class),48);
                row=new LinearLayout(this);row.setGravity(Gravity.CENTER);body.addView(row);
        tile(row,"Sonido y silencio",WatchGlyph.Kind.MUSIC,0xff35353a,()->settings(Settings.ACTION_SOUND_SETTINGS),48);
        tile(row,"No molestar",WatchGlyph.Kind.BELL,0xff35353a,()->settings("android.settings.ZEN_MODE_SETTINGS"),48);
        WatchUi.add(body,center(ConnectivityStatus.wifi(this)+"\n"+ConnectivityStatus.bluetooth(this),11,WatchUi.MUTED));
        WatchUi.add(body,WatchUi.action(this,"Linterna",WatchUi.CARD,()->open(FlashlightActivity.class)));
        WatchUi.add(body,WatchUi.action(this,"Ahorro de batería",WatchUi.CARD,()->settings(Settings.ACTION_BATTERY_SAVER_SETTINGS)));
        WatchUi.add(body,WatchUi.action(this,"Volver",WatchUi.CARD,this::showFace));
    }
    private void showFacePicker(){
        reset("picker");body.addView(WatchUi.heading(this,"Esferas"));
        WatchUi.add(body,WatchUi.action(this,"Digital · verde",WatchUi.CARD,()->selectFace(0)));
        WatchUi.add(body,WatchUi.action(this,"Digital · naranja",WatchUi.CARD,()->selectFace(1)));
        WatchUi.add(body,WatchUi.action(this,"Personalizar esfera nativa",WatchUi.CARD,()->open(FaceSettingsActivity.class)));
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
            if(dx>dp(65)&&dx>Math.abs(dy)*1.6f){
                MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();showDock();return true;
            }
        }
        return super.dispatchTouchEvent(e);
    }
    @Override public void onBackPressed(){if(screen.equals("installed"))showApps();else if(screen.equals("homeChoice"))showSettings();else if(screen.equals("settings"))showApps();else if(!screen.equals("face"))showFace();else super.onBackPressed();}
}
