package ar.ricefish.bridge;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import android.view.View;
import android.graphics.drawable.Drawable;

/** Entry points and honest availability diagnostics, not certification. */
public final class NativeAppsActivity extends Activity {
    private LinearLayout body;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);
        int pad=WatchUi.dp(this,14);body.setPadding(pad,pad,pad,pad);scroll.addView(body);setContentView(scroll);
    }
    @Override protected void onResume(){super.onResume();render();}
    private void render(){
        body.removeAllViews();body.addView(WatchUi.heading(this,"Apps de Wear OS"));
        app("Google Play",NativeApps.PLAY,false);
        app("Google Maps",NativeApps.MAPS,true);
        app("Spotify",NativeApps.SPOTIFY,true);
        WatchUi.add(body,WatchUi.text(this,"Servicios de Google: "+(NativeApps.enabled(this,NativeApps.SERVICES)?"presentes y habilitados": "no disponibles o deshabilitados"),12,WatchUi.MUTED));
        WatchUi.add(body,WatchUi.text(this,"Usá las apps originales. Con iPhone, conectá ambos a Wi-Fi y configurá tu cuenta de Google en Wear OS. La disponibilidad de paquetes no verifica certificación ni acceso a tu cuenta.",11,WatchUi.MUTED));
        WatchUi.add(body,WatchUi.action(this,"Actualizar estado",WatchUi.CARD,this::render));
    }
    private void app(String label,String pkg,boolean listing){
        WatchUi.add(body,WatchUi.text(this,label,17,WatchUi.INK));
        WatchUi.add(body,WatchUi.text(this,NativeApps.state(this,pkg),12,WatchUi.MUTED));
        if(NativeApps.launchIntent(this,pkg)!=null){
            Button button=WatchUi.action(this,"Abrir "+label,WatchUi.CARD,()->{
                if(!NativeApps.open(this,pkg))Toast.makeText(this,"No se pudo abrir",Toast.LENGTH_SHORT).show();
            });
            try{Drawable icon=getPackageManager().getApplicationIcon(pkg);icon.setBounds(0,0,WatchUi.dp(this,24),WatchUi.dp(this,24));button.setCompoundDrawables(icon,null,null,null);}catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
            WatchUi.add(body,button);
        }
        if(listing)WatchUi.add(body,WatchUi.action(this,"Ver en Google Play",WatchUi.CARD,()->NativeApps.store(this,pkg)));
        if(NativeApps.present(this,pkg))WatchUi.add(body,WatchUi.action(this,"Ajustes de la app",WatchUi.CARD,()->NativeApps.info(this,pkg)));
    }
}
