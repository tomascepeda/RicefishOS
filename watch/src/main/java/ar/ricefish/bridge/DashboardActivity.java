package ar.ricefish.bridge;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.widget.*;
import android.view.Gravity;
import java.util.*;
public final class DashboardActivity extends Activity {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);
        LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(16,16,16,16);body.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(body);setContentView(scroll);
        TextClock clock=new TextClock(this);clock.setTextSize(38);clock.setFormat24Hour("HH:mm");clock.setFormat12Hour("h:mm");body.addView(clock);
        TextView name=new TextView(this);name.setText("RicefishOS");name.setTextSize(18);body.addView(name);
        Button bridge=new Button(this);bridge.setText("iPhone · Notificaciones");body.addView(bridge);
        bridge.setOnClickListener(v->startActivity(new Intent(this,MainActivity.class)));
        Button steps=new Button(this);steps.setText("Sesión de pasos");body.addView(steps);
        steps.setOnClickListener(v->startActivity(new Intent(this,StepSessionActivity.class)));
        Button send=new Button(this);send.setText("Enviar pasos por BLE");body.addView(send);
        send.setOnClickListener(v->startActivity(new Intent(this,StepTransferActivity.class)));
        Button media=new Button(this);media.setText("Control multimedia");body.addView(media);
        media.setOnClickListener(v->startActivity(new Intent(this,MediaActivity.class)));
        Button apps=new Button(this);apps.setText("Aplicaciones");body.addView(apps);
        apps.setOnClickListener(v->{
            apps.setEnabled(false);
            Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> list=new ArrayList<>(getPackageManager().queryIntentActivities(query,0));
            list.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
            for(ResolveInfo info:list){
                if(info.activityInfo.packageName.equals(getPackageName()))continue;
                Button b=new Button(this);b.setText(info.loadLabel(getPackageManager()));body.addView(b);
                b.setOnClickListener(w->{try{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(info.activityInfo.packageName,info.activityInfo.name));}
                    catch(android.content.ActivityNotFoundException|SecurityException ex){Toast.makeText(this,"Aplicación no disponible",Toast.LENGTH_SHORT).show();}});
            }
        });
    }
}
