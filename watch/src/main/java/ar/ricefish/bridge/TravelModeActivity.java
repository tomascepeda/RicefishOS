package ar.ricefish.bridge;
import android.os.*;
import android.widget.*;
import android.view.Gravity;
import java.time.*;
public final class TravelModeActivity extends TravelScreen {
    private TextView flight;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable tick=new Runnable(){public void run(){String s=PinnedFlight.label(TravelModeActivity.this,Instant.now().getEpochSecond());flight.setText(s.isEmpty()?"Sin vuelo fijado":s);handler.postDelayed(this,30000);}};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);page("Modo viaje",true);
        TextClock local=new TextClock(this);local.setFormat12Hour("h:mm a");local.setFormat24Hour("HH:mm");local.setTextSize(35);local.setGravity(Gravity.CENTER);WatchUi.add(body,local);
        String home=getSharedPreferences("world_clock",MODE_PRIVATE).getString("zone0","America/Argentina/Buenos_Aires");
        if(!ZoneId.getAvailableZoneIds().contains(home))home="America/Argentina/Buenos_Aires";
        text("Referencia · "+home.substring(home.lastIndexOf('/')+1).replace('_',' '),11,WatchUi.MUTED);
        TextClock reference=new TextClock(this);reference.setTimeZone(home);reference.setFormat12Hour("h:mm a");reference.setFormat24Hour("HH:mm");reference.setTextColor(WatchUi.BLUE);reference.setTextSize(23);reference.setGravity(Gravity.CENTER);WatchUi.add(body,reference);
        flight=WatchUi.text(this,"",13,WatchUi.BLUE);flight.setOnClickListener(v->open(FlightActivity.class));WatchUi.add(body,flight);
        action("Vuelos",()->open(FlightActivity.class));action("Tarjetero",()->open(TicketsActivity.class));action("Traductor",()->open(TranslateActivity.class));action("Clima",()->open(TravelWeatherActivity.class));action("Gastos",()->open(ExpensesActivity.class));action("Divisas",()->open(CurrencyActivity.class));action("Itinerario",()->open(ItineraryActivity.class));action("Brújula y hotel",()->open(CompassActivity.class));action("Reloj mundial",()->open(WorldClockActivity.class));action("Jet lag",()->open(JetLagActivity.class));action("Propinas",()->open(TipsActivity.class));action("Unidades",()->open(UnitsActivity.class));action("Emergencias",()->open(EmergencyActivity.class));
        action("Google Maps",()->{if(!NativeApps.open(this,NativeApps.MAPS))NativeApps.store(this,NativeApps.MAPS);});
        text("Accesos rápidos. No modifica radios, notificaciones ni ajustes del sistema.",11,WatchUi.MUTED);
    }
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(tick);handler.post(tick);}
    @Override protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
}
