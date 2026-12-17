package ar.ricefish.bridge;
import android.os.Bundle;
import android.hardware.*;
public final class HealthSensorsActivity extends TravelScreen {
    @Override public void onCreate(Bundle b){super.onCreate(b);page("Sensores de salud",true);
        SensorManager manager=getSystemService(SensorManager.class);
        if(manager==null){text("No disponible",14,WatchUi.MUTED);return;}
        for(int type:new int[]{Sensor.TYPE_STEP_COUNTER,Sensor.TYPE_HEART_RATE,Sensor.TYPE_ACCELEROMETER,Sensor.TYPE_SIGNIFICANT_MOTION}){
            Sensor s=manager.getDefaultSensor(type);text((type==Sensor.TYPE_STEP_COUNTER?"Pasos":type==Sensor.TYPE_HEART_RATE?"Pulso":type==Sensor.TYPE_ACCELEROMETER?"Acelerómetro":"Movimiento significativo")+": "+(s==null?"no expuesto":s.getName()),13,WatchUi.INK);
        }
        text("SpO₂ · candidatos del fabricante",15,WatchUi.BLUE);boolean found=false;
        for(Sensor s:manager.getSensorList(Sensor.TYPE_ALL)){
            String id=(s.getName()+" "+s.getStringType()).toLowerCase(java.util.Locale.ROOT);
            if(id.contains("spo2")||id.contains("spo_2")||id.contains("oxygen")||id.contains("oximeter")||id.contains("oximetry")){found=true;text(s.getName()+" · tipo "+s.getType()+"\n"+s.getStringType(),12,WatchUi.INK);}
        }
        if(!found)text("Ningún candidato visible mediante SensorManager",12,WatchUi.MUTED);
        text("No se activa ningún sensor de oxígeno: el nombre no valida unidades, permisos ni calidad de lectura. Se necesita confirmar la interfaz de Mobvoi y probarla físicamente.",11,WatchUi.MUTED);
    }
}
