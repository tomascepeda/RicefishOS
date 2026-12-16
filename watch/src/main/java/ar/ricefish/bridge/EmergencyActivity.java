package ar.ricefish.bridge;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import android.widget.*;
public final class EmergencyActivity extends TravelScreen {
    @Override public void onCreate(Bundle b){super.onCreate(b);render();}
    private void render(){
        page("Emergencias",true);var p=store("emergency");
        text("Configurá y verificá el número oficial del país antes de viajar. No se detecta tu país automáticamente.",12,WatchUi.MUTED);
        EditText country=field("País",50,1),number=field("Número oficial",20,3),contact=field("Contacto",20,3),medical=field("Datos médicos (opcional)",180,1),insurance=field("Seguro y teléfono",140,1);
        country.setText(p.getString("country",""));number.setText(p.getString("number",""));contact.setText(p.getString("contact",""));medical.setText(p.getString("medical",""));insurance.setText(p.getString("insurance",""));
        action("Números oficiales de referencia",()->new android.app.AlertDialog.Builder(this).setTitle("Elegí región").setItems(new String[]{"Unión Europea · 112","Reino Unido · 999 / 112","Estados Unidos · 911"},(d,i)->{country.setText(new String[]{"Unión Europea","Reino Unido","Estados Unidos"}[i]);number.setText(new String[]{"112","999","911"}[i]);error("Verificá el país y guardá los datos.");}).setNegativeButton("Cancelar",null).show());
        action("Guardar datos privados",()->{String n=value(number),c=value(contact);if(!valid(n)||!valid(c)){error("Solo dígitos y prefijo +");return;}p.edit().putString("country",value(country)).putString("number",n).putString("contact",c).putString("medical",value(medical)).putString("insurance",value(insurance)).apply();error("Guardado localmente");});
        action("Abrir marcador de emergencia",()->dial(p.getString("number","")));action("Abrir marcador de contacto",()->dial(p.getString("contact","")));
        action("Borrar datos",()->new android.app.AlertDialog.Builder(this).setMessage("¿Borrar datos de emergencia?").setNegativeButton("Cancelar",null).setPositiveButton("Borrar",(d,w)->{p.edit().clear().apply();render();}).show());
        text("No realiza llamadas automáticamente. Si no hay marcador o conexión, usá tu teléfono. No reemplaza un servicio SOS.",11,WatchUi.MUTED);
    }
    private boolean valid(String s){return s.isEmpty()||s.matches("\\+?[0-9]{2,18}");}
    private void dial(String s){if(s.isEmpty()){error("Configurá un número");return;}try{startActivity(new Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",s,null)));}catch(ActivityNotFoundException|SecurityException ex){error("Marcador no disponible; usá tu teléfono: "+s);}}
}
