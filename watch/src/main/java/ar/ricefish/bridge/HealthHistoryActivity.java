package ar.ricefish.bridge;
import android.app.*;
import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.*;
import org.json.JSONObject;
import java.text.DateFormat;
import java.util.Date;

public final class HealthHistoryActivity extends Activity {
    private LinearLayout body;private HealthHistory history;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);history=new HealthHistory(this);
        ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);int pad=WatchUi.dp(this,14);body.setPadding(pad,pad,pad,pad);scroll.addView(body);setContentView(scroll);
    }
    @Override protected void onResume(){super.onResume();render();}
    private void render(){
        body.removeAllViews();body.addView(WatchUi.heading(this,"Historial"));
        WatchUi.add(body,WatchUi.action(this,"Estadísticas",WatchUi.CARD,()->startActivity(new Intent(this,ActivityStatsActivity.class))));
        WatchUi.add(body,WatchUi.action(this,"Sincronizar Salud",WatchUi.BLUE,()->startActivity(new Intent(this,HealthBatchActivity.class))));
        var records=history.list();
        if(records.isEmpty())WatchUi.add(body,WatchUi.text(this,"No hay registros guardados.",14,WatchUi.MUTED));
        for(JSONObject record:records){
            String id=record.optString("id"),kind=record.optString("kind","steps");
            String label=kind.equals("heart")?record.optInt("bpm")+" lpm":record.optInt("steps")+" pasos · "+record.optLong("activeSeconds",record.optLong("end")-record.optLong("start"))/60+" min";
            if(kind.equals("sleep"))label="Sueño detectado · "+(record.optLong("end")-record.optLong("start"))/60+" min";
            if(kind.equals("timed_workout"))label=(record.optString("workout").equals("cycling")?"Ciclismo":"Fuerza")+" · "+(record.optLong("activeSeconds",record.optLong("end")-record.optLong("start")))/60+" min";
            String workout=kind.equals("timed_workout")?"":record.optString("workout");if(!workout.isEmpty())label+=workout.equals("walking")?" · Caminata":workout.equals("running")?" · Carrera":" · Otro";
            if(record.has("distanceMeters"))label+=String.format(java.util.Locale.getDefault()," · %.2f km GPS",record.optDouble("distanceMeters")/1000);
            if(record.has("heartAverage"))label+=" · "+record.optInt("heartAverage")+" lpm media";
            if(record.has("estimatedActiveKcal"))label+=" · "+record.optInt("estimatedActiveKcal")+" kcal aprox.";
            long stamp=record.optLong("end",record.optLong("time"));
            String date=DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(stamp*1000));
            WatchUi.add(body,WatchUi.action(this,label+"\n"+date,WatchUi.CARD,()->details(id)));
        }
        WatchUi.add(body,WatchUi.text(this,"Hasta 200 registros privados. Elegí uno para compartirlo o borrarlo.",11,WatchUi.MUTED));
    }
    private void details(String id){
        new AlertDialog.Builder(this).setTitle("Registro").setItems(new String[]{"Enviar al iPhone","Eliminar"},(dialog,which)->{
            if(which==0)startActivity(new Intent(this,StepTransferActivity.class).putExtra("recordId",id));
            else new AlertDialog.Builder(this).setMessage("¿Eliminar este registro local?").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{history.delete(id);render();}).show();
        }).show();
    }
}
