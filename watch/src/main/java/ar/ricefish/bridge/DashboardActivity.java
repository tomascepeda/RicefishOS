package ar.ricefish.bridge;
import android.app.Activity;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.util.*;

/** Compact dashboard for the E3's circular display. Normal app, never replaces stock HOME. */
public final class DashboardActivity extends Activity {
    private LinearLayout body;
    private TextView battery;
    private boolean drawerOpen;
    private final int ink=0xffeaf2fa, muted=0xffa3b4c6, panel=0xff203246;
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private GradientDrawable tile(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(0xff101923);
        body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(13),dp(15),dp(13),dp(20));body.setGravity(Gravity.CENTER_HORIZONTAL);scroll.addView(body);setContentView(scroll);
        showHome();
    }
    @Override protected void onResume(){super.onResume();updateBattery();}
    private TextView text(String value,int size,int color){
        TextView view=new TextView(this);view.setText(value);view.setTextSize(size);view.setTextColor(color);view.setGravity(Gravity.CENTER);return view;
    }
    private void showHome(){
        drawerOpen=false;body.removeAllViews();
        TextView brand=text("RICEFISH",11,0xff79d4cb);brand.setLetterSpacing(.18f);body.addView(brand);
        TextClock time=new TextClock(this);time.setTextColor(ink);time.setTextSize(36);time.setGravity(Gravity.CENTER);time.setFormat12Hour("h:mm");time.setFormat24Hour("HH:mm");body.addView(time);
        TextClock date=new TextClock(this);date.setTextColor(muted);date.setTextSize(12);date.setGravity(Gravity.CENTER);date.setFormat12Hour("EEE d MMM");date.setFormat24Hour("EEE d MMM");body.addView(date);
        battery=text("",12,0xff79d4cb);body.addView(battery);updateBattery();
        addRow("iPhone",()->open(MainActivity.class),"Música",()->open(MediaActivity.class));
        addRow("Pasos",()->open(StepSessionActivity.class),"Enviar",()->open(StepTransferActivity.class));
        addRow("Apps",this::showApps,"Vincular",()->open(PairingActivity.class));
        addRow("Esferas",()->open(FacePreviewActivity.class),"Ajustes",()->startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)));
    }
    private void updateBattery(){
        if(battery==null)return;
        Intent state=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if(state==null){battery.setText("Batería —");return;}
        int level=state.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=state.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
        battery.setText(level>=0&&scale>0?"Batería "+Math.round(level*100f/scale)+"%":"Batería —");
    }
    private void open(Class<?> activity){startActivity(new Intent(this,activity));}
    private Button button(String label,Runnable action){
        Button b=new Button(this);b.setText(label);b.setTextColor(ink);b.setTextSize(13);b.setAllCaps(false);b.setGravity(Gravity.CENTER);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(3),0,dp(3),0);b.setBackground(tile(panel,16));b.setOnClickListener(v->action.run());return b;
    }
    private void addRow(String a,Runnable first,String b,Runnable second){
        LinearLayout row=new LinearLayout(this);row.setOrientation(0);body.addView(row,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,dp(44),1);left.setMargins(dp(2),dp(4),dp(2),dp(2));
        LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(0,dp(44),1);right.setMargins(dp(2),dp(4),dp(2),dp(2));
        row.addView(button(a,first),left);row.addView(button(b,second),right);
    }
    private void showApps(){
        drawerOpen=true;body.removeAllViews();battery=null;body.addView(text("Aplicaciones",18,ink));
        Button back=button("Volver",this::showHome);body.addView(back,new LinearLayout.LayoutParams(-1,dp(42)));
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list=new ArrayList<>(getPackageManager().queryIntentActivities(query,0));
        list.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
        for(ResolveInfo info:list){
            if(info.activityInfo.packageName.equals(getPackageName()))continue;
            Button b=button(info.loadLabel(getPackageManager()).toString(),()->{
                try{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(info.activityInfo.packageName,info.activityInfo.name));}
                catch(ActivityNotFoundException|SecurityException ex){Toast.makeText(this,"Aplicación no disponible",Toast.LENGTH_SHORT).show();}
            });
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(44));p.topMargin=dp(4);body.addView(b,p);
        }
    }
    @Override public void onBackPressed(){if(drawerOpen)showHome();else super.onBackPressed();}
}
