package ar.ricefish.bridge;
import android.content.*;
import android.os.BatteryManager;
import java.time.*;
import java.time.format.DateTimeFormatter;
final class FaceWidget {
    private static long lastBatteryAt=-60000;private static String battery="Batería —";
    static String label(Context c,ZonedDateTime now){
        return switch(FacePreferences.prefs(c).getInt("widget",0)){
            case 1 -> {var row=new DailyHealthStore(c).day(now.toLocalDate().toString());yield DailyHealthStore.description(row);}
            case 2 -> {long ms=android.os.SystemClock.elapsedRealtime();if(ms-lastBatteryAt>=30000){lastBatteryAt=ms;Intent i=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));if(i!=null){int a=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),b=i.getIntExtra(BatteryManager.EXTRA_SCALE,-1);battery=a>=0&&b>0?"Batería "+Math.round(a*100f/b)+"%":"Batería —";}}yield battery;}
            case 3 -> {try{String id=c.getSharedPreferences("world_clock",Context.MODE_PRIVATE).getString("zone0","America/Argentina/Buenos_Aires");yield "Referencia "+now.withZoneSameInstant(ZoneId.of(id)).format(DateTimeFormatter.ofPattern("HH:mm"));}catch(Exception e){yield "";}}
            case 4 -> "";
            default -> PinnedFlight.label(c,now.toEpochSecond());
        };
    }
}
