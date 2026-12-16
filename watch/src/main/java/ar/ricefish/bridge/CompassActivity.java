package ar.ricefish.bridge;
import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.hardware.*;
import android.location.*;
import android.net.Uri;
import android.os.*;
import android.widget.*;
import java.util.Locale;
public final class CompassActivity extends TravelScreen implements SensorEventListener,LocationListener {
    private SensorManager sensors;private Sensor orientation;private LocationManager gps;private TextView heading,fix,hotel;private Location last;private boolean active,locating;private long requested;
    private final Handler handler=new Handler(Looper.getMainLooper());private final Runnable timeout=()->{stopGps();fix.setText("Sin ubicación reciente. Intentá al aire libre.");};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);page("Brújula",true);sensors=getSystemService(SensorManager.class);orientation=sensors==null?null:sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);gps=getSystemService(LocationManager.class);
        heading=WatchUi.text(this,orientation==null?"Brújula no disponible":"—°",30,WatchUi.BLUE);WatchUi.add(body,heading);
        fix=WatchUi.text(this,"Ubicación no consultada",14,WatchUi.INK);WatchUi.add(body,fix);
        action("Obtener GPS",this::request);action("Guardar ubicación como hotel",()->{
            if(last==null||SystemClock.elapsedRealtime()-last.getElapsedRealtimeNanos()/1000000>60000){error("Obtené una ubicación reciente");return;}
            var p=store("hotel");p.edit().putString("lat",Double.toString(last.getLatitude())).putString("lon",Double.toString(last.getLongitude())).putString("accuracy",Float.toString(last.getAccuracy())).apply();showHotel();
        });hotel=WatchUi.text(this,"",13,WatchUi.GREEN);WatchUi.add(body,hotel);showHotel();
        action("Abrir hotel en Maps",()->{var p=store("hotel");if(!p.contains("lat")){error("No hay hotel guardado");return;}try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("geo:"+p.getString("lat","")+","+p.getString("lon",""))).setPackage(NativeApps.MAPS));}catch(ActivityNotFoundException e){error("Google Maps no disponible");}});
        action("Borrar hotel",()->new android.app.AlertDialog.Builder(this).setMessage("¿Borrar ubicación guardada?").setNegativeButton("Cancelar",null).setPositiveButton("Borrar",(d,w)->{store("hotel").edit().clear().apply();showHotel();}).show());
        text("Rumbo magnético orientativo, no navegación de seguridad. GPS solo al solicitarlo. Coordenadas privadas salvo que abras Maps.",11,WatchUi.MUTED);
    }
    private void showHotel(){var p=store("hotel");hotel.setText(p.contains("lat")?"Hotel: "+p.getString("lat","")+", "+p.getString("lon","")+"\nPrecisión "+p.getString("accuracy","")+" m":"Hotel no guardado");}
    @Override protected void onResume(){super.onResume();active=true;if(orientation!=null&&!sensors.registerListener(this,orientation,SensorManager.SENSOR_DELAY_UI))heading.setText("Sensor no disponible");}
    @Override protected void onPause(){active=false;if(sensors!=null)sensors.unregisterListener(this);stopGps();last=null;fix.setText("Ubicación no consultada");super.onPause();}
    @Override public void onSensorChanged(SensorEvent e){
        if(!active||e.accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE){heading.setText("Rumbo no confiable");return;}
        float[] r=new float[9],angles=new float[3];SensorManager.getRotationMatrixFromVector(r,e.values);SensorManager.getOrientation(r,angles);double deg=(Math.toDegrees(angles[0])+360)%360;
        String[] dirs={"N","NE","E","SE","S","SO","O","NO"};heading.setText(String.format(Locale.getDefault(),"%.0f° %s",deg,dirs[(int)Math.round(deg/45)%8]));
    }
    @Override public void onAccuracyChanged(Sensor s,int accuracy){if(accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE)heading.setText("Rumbo no confiable");}
    private void request(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},30);return;}begin();}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==30&&active&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)begin();}
    private void begin(){
        if(!active||locating)return;last=null;try{if(gps==null||!gps.isProviderEnabled(LocationManager.GPS_PROVIDER)){fix.setText("GPS apagado o no disponible");return;}requested=SystemClock.elapsedRealtime();locating=true;gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,this,Looper.getMainLooper());fix.setText("Buscando señal…");handler.postDelayed(timeout,30000);}catch(RuntimeException e){stopGps();fix.setText("GPS no disponible");}
    }
    private void stopGps(){handler.removeCallbacks(timeout);if(locating&&gps!=null)try{gps.removeUpdates(this);}catch(RuntimeException ignored){}locating=false;}
    @Override public void onLocationChanged(Location l){if(!active||!locating||!l.hasAccuracy()||l.getAccuracy()>50||l.getAccuracy()<=0||l.getElapsedRealtimeNanos()/1000000<requested)return;last=new Location(l);stopGps();fix.setText(String.format(Locale.ROOT,"%.5f, %.5f\nPrecisión %.0f m%s",l.getLatitude(),l.getLongitude(),l.getAccuracy(),l.hasAltitude()?"\nAltitud GPS "+Math.round(l.getAltitude())+" m":""));}
    @Override public void onProviderEnabled(String s){}
    @Override public void onProviderDisabled(String s){stopGps();fix.setText("GPS apagado");}
    @Override public void onStatusChanged(String s,int status,Bundle b){}
}
