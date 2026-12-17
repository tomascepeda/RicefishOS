package ar.ricefish.bridge;
import android.os.Bundle;
import android.content.*;
public final class FocusActivity extends TravelScreen {
    @Override public void onCreate(Bundle b){super.onCreate(b);render();}
    private void render(){page("Concentración",false);text(FocusMode.active(this)?"Activo":"Desactivado",22,WatchUi.INK);
        for(int minutes:new int[]{30,60,120,480})action("Silenciar avisos Ricefish · "+minutes+" min",()->{FocusMode.enable(this,minutes);getSystemService(android.app.NotificationManager.class).cancel(43);render();});
        action("Desactivar",()->{FocusMode.clear(this);render();});
        action("No molestar del sistema",()->{try{startActivity(new Intent("android.settings.ZEN_MODE_SETTINGS"));}catch(ActivityNotFoundException e){error("Ajuste no disponible");}});
        text("Silencia solo los avisos genéricos de iPhone de RicefishOS. No modifica llamadas, avisos de caídas, alarmas ni notificaciones de otras apps.",11,WatchUi.MUTED);
    }
}
