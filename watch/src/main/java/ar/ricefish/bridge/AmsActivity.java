package ar.ricefish.bridge;
import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.widget.*;
import java.util.*;

/** Explicit foreground AMS session on a selected bonded peer; all ATT operations serialized. */
@SuppressLint("MissingPermission")
public final class AmsActivity extends TravelScreen {
    private final Handler main=new Handler(Looper.getMainLooper());
    private BluetoothDevice peer;private BluetoothGatt gatt;
    private BluetoothGattCharacteristic remote,update,attribute;
    private boolean visible,ready;private int retries,stage,operation;
    private final LinkedHashMap<Integer,Long> fetches=new LinkedHashMap<>();
    private final HashMap<Integer,Long> revisions=new HashMap<>();
    private long revision,readRevision;private int readKey=-1;
    private Set<Integer> supported=Collections.emptySet();
    private String app="",title="",artist="",album="";private double duration=-1,volume=-1;private AmsPlayback.Position position;
    private TextView status,track,progress,player;private ProgressBar bar;private LinearLayout devices;
    private final Map<Integer,Button> buttons=new LinkedHashMap<>();
    private final Runnable timeout=()->failure("Sin respuesta AMS");
    private final Runnable tick=new Runnable(){public void run(){renderProgress();if(visible)main.postDelayed(this,1000);}};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);page("En reproducción",true);
        status=WatchUi.text(this,"Elegí un iPhone vinculado.",12,WatchUi.MUTED);WatchUi.add(body,status);
        player=WatchUi.text(this,"Apple Media Service",13,WatchUi.BLUE);WatchUi.add(body,player);
        ImageView icon=new ImageView(this);icon.setImageDrawable(new WatchGlyph(WatchGlyph.Kind.MUSIC,WatchUi.INK));icon.setContentDescription("Icono de música, no carátula");LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(WatchUi.dp(this,64),WatchUi.dp(this,64));ip.gravity=android.view.Gravity.CENTER;body.addView(icon,ip);
        track=WatchUi.text(this,"Sin pista",18,WatchUi.INK);track.setGravity(android.view.Gravity.CENTER);WatchUi.add(body,track);
        bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);WatchUi.add(body,bar);
        progress=WatchUi.text(this,"— / —",12,WatchUi.MUTED);WatchUi.add(body,progress);
        LinearLayout transport=new LinearLayout(this);body.addView(transport);key(transport,4,"⏮","Anterior");key(transport,2,"▶Ⅱ","Reproducir / pausar");key(transport,3,"⏭","Siguiente");
        LinearLayout controls=new LinearLayout(this);body.addView(controls);key(controls,0,"▶","Reproducir");key(controls,1,"Ⅱ","Pausar");
        LinearLayout vol=new LinearLayout(this);body.addView(vol);key(vol,6,"−","Bajar volumen");key(vol,5,"+","Subir volumen");
        action("Elegir iPhone",this::permissions);devices=new LinearLayout(this);devices.setOrientation(1);body.addView(devices);
        action("Reconectar",()->{if(peer!=null){retries=0;connect();}else permissions();});action("Desconectar",()->{peer=null;close();status.setText("Desconectado");});
        text("Control del reproductor activo de iOS si AMS está disponible. Sin audio ni carátulas. Se cierra al salir.",11,WatchUi.MUTED);refreshButtons();
    }
    private void key(LinearLayout row,int id,String label,String description){Button button=WatchUi.action(this,label,WatchUi.CARD,()->command(id));button.setContentDescription(description);button.setMinWidth(0);button.setMinimumWidth(0);button.setPadding(0,0,0,0);row.addView(button,new LinearLayout.LayoutParams(0,WatchUi.dp(this,44),1));buttons.put(id,button);}
    private void permissions(){
        if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},28);return;}list();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==28&&g.length>0&&g[0]==0&&visible)list();}
    private void list(){
        devices.removeAllViews();try{BluetoothManager m=getSystemService(BluetoothManager.class);BluetoothAdapter a=m==null?null:m.getAdapter();if(a==null||!a.isEnabled()){status.setText("Activá Bluetooth");return;}
            for(BluetoothDevice d:a.getBondedDevices())WatchUi.add(devices,WatchUi.action(this,d.getName()==null?"Dispositivo vinculado":d.getName(),WatchUi.CARD,()->{peer=d;retries=0;connect();}));
        }catch(SecurityException ex){status.setText("Permiso requerido");}
    }
    private void connect(){
        close();if(!visible||peer==null)return;
        try{if(peer.getBondState()!=BluetoothDevice.BOND_BONDED){peer=null;status.setText("Vínculo eliminado");return;}status.setText("Buscando AMS…");gatt=peer.connectGatt(this,false,callback,BluetoothDevice.TRANSPORT_LE);if(gatt==null){failure("No se pudo conectar");return;}arm(20000);}
        catch(RuntimeException ex){peer=null;close();status.setText("Bluetooth no disponible");}
    }
    private void arm(long ms){main.removeCallbacks(timeout);main.postDelayed(timeout,ms);}
    private void close(){
        main.removeCallbacksAndMessages(null);BluetoothGatt old=gatt;gatt=null;if(old!=null)try{old.disconnect();old.close();}catch(RuntimeException ignored){}
        ready=false;stage=0;operation=0;remote=null;update=null;attribute=null;fetches.clear();revisions.clear();supported=Collections.emptySet();readKey=-1;app="";title="";artist="";album="";duration=-1;volume=-1;position=null;renderTrack();refreshButtons();
        if(visible)main.post(tick);
    }
    private void failure(String why){close();status.setText(why);if(visible&&peer!=null&&retries<3){long wait=2000L<<retries++;status.setText(why+" · reintentando");main.postDelayed(this::connect,wait);}}
    private void post(BluetoothGatt g,Runnable action){main.post(()->{if(visible&&gatt==g)try{action.run();}catch(RuntimeException e){failure("Error Bluetooth o permiso revocado");}});}
    private boolean subscribe(BluetoothGattCharacteristic c){
        if(c==null||!gatt.setCharacteristicNotification(c,true))return false;BluetoothGattDescriptor d=c.getDescriptor(Ancs.CCCD);if(d==null)return false;d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);return gatt.writeDescriptor(d);
    }
    private boolean write(BluetoothGattCharacteristic c,byte[] bytes,int op){
        if(c==null||(c.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE)==0)return false;
        operation=op;c.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);c.setValue(bytes);refreshButtons();arm(10000);return gatt.writeCharacteristic(c);
    }
    private void setup(){
        if(stage<3){if(!write(update,Ams.subscribe(stage),1))failure("Registro AMS rechazado");}
        else{ready=true;retries=0;main.removeCallbacks(timeout);status.setText("AMS conectado · esperando datos");pump();}
    }
    private final BluetoothGattCallback callback=new BluetoothGattCallback(){
        @Override public void onConnectionStateChange(BluetoothGatt g,int s,int state){post(g,()->{if(s==BluetoothGatt.GATT_SUCCESS&&state==BluetoothProfile.STATE_CONNECTED){if(!g.discoverServices())failure("No se pudo descubrir servicios");}else failure("iPhone desconectado");});}
        @Override public void onServicesDiscovered(BluetoothGatt g,int s){post(g,()->{
            BluetoothGattService service=g.getService(Ams.SERVICE);if(s!=BluetoothGatt.GATT_SUCCESS||service==null){failure("AMS no disponible en este enlace");return;}
            remote=service.getCharacteristic(Ams.REMOTE);update=service.getCharacteristic(Ams.UPDATE);attribute=service.getCharacteristic(Ams.ATTRIBUTE);
            if(!subscribe(update))failure("Entity Update no disponible");
        });}
        @Override public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int s){post(g,()->{
            if(s!=BluetoothGatt.GATT_SUCCESS){failure("Suscripción rechazada");return;}
            if(Ams.UPDATE.equals(d.getCharacteristic().getUuid())&&remote!=null){if(!subscribe(remote)){remote=null;setup();}}
            else setup();
        });}
        @Override public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic c,int s){post(g,()->{
            int op=operation;if(op!=1&&op!=2&&op!=4)return;if(!c.getUuid().equals(op==1?Ams.UPDATE:op==2?Ams.ATTRIBUTE:Ams.REMOTE))return;operation=0;main.removeCallbacks(timeout);
            if(s!=BluetoothGatt.GATT_SUCCESS){if(op==2){readKey=-1;status.setText("No se pudo recuperar atributo completo");pump();}else if(op==4){status.setText("Comando rechazado");pump();}else failure("Registro AMS rechazado");return;}
            if(op==1){stage++;setup();}
            else if(op==2){operation=3;arm(10000);if(!g.readCharacteristic(attribute)){operation=0;readKey=-1;main.removeCallbacks(timeout);pump();}}
            else if(op==4){status.setText("Comando enviado · esperando estado del reproductor");pump();}
        });}
        @Override public void onCharacteristicRead(BluetoothGatt g,BluetoothGattCharacteristic c,int s){byte[] value=c.getValue();if(value!=null)readResult(g,c,s,value.clone());else readResult(g,c,s,null);}
        @Override public void onCharacteristicRead(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value,int s){readResult(g,c,s,value.clone());}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){byte[] v=c.getValue();if(v!=null)changed(g,c.getUuid(),v.clone());}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] v){changed(g,c.getUuid(),v.clone());}
        @Override public void onServiceChanged(BluetoothGatt g){post(g,()->{status.setText("Servicios modificados");connect();});}
    };
    private void changed(BluetoothGatt g,UUID id,byte[] value){post(g,()->{
        try{
            if(Ams.REMOTE.equals(id)){supported=Ams.commands(value);refreshButtons();return;}
            if(!Ams.UPDATE.equals(id))return;Ams.Update u=Ams.decode(value);int k=u.entity()*16+u.attribute();long rev=++revision;revisions.put(k,rev);
            if(u.truncated()){apply(k,"");if(attribute!=null)fetches.put(k,rev);}
            else{fetches.remove(k);apply(k,u.value());}
            pump();
        }catch(IllegalArgumentException ignored){}
    });}
    private void readResult(BluetoothGatt g,BluetoothGattCharacteristic c,int s,byte[] value){post(g,()->{
        if(operation!=3||!Ams.ATTRIBUTE.equals(c.getUuid()))return;
        operation=0;main.removeCallbacks(timeout);int k=readKey;readKey=-1;
        if(s==BluetoothGatt.GATT_SUCCESS&&revisions.getOrDefault(k,-1L)==readRevision)try{apply(k,Ams.fullText(value));}catch(IllegalArgumentException ignored){}
        pump();
    });}
    private void pump(){
        refreshButtons();if(!ready||operation!=0||fetches.isEmpty())return;
        var item=fetches.entrySet().iterator().next();int k=item.getKey();readRevision=item.getValue();fetches.remove(k);readKey=k;
        if(!write(attribute,new byte[]{(byte)(k/16),(byte)(k%16)},2)){operation=0;readKey=-1;main.removeCallbacks(timeout);fetches.clear();refreshButtons();}
    }
    private void apply(int key,String value){
        String v=value.trim();if(v.length()>200)v=v.substring(0,200);
        switch(key){
            case 0 -> {if(!app.isEmpty()&&!app.equals(v)){title="";artist="";album="";duration=-1;position=null;}app=v;}
            case 1 -> {try{position=AmsPlayback.parse(v,SystemClock.elapsedRealtime());}catch(IllegalArgumentException e){position=null;}}
            case 2 -> {try{double x=Double.parseDouble(v);volume=Double.isFinite(x)&&x>=0&&x<=1?x:-1;}catch(IllegalArgumentException e){volume=-1;}}
            case 32 -> artist=v;
            case 33 -> album=v;
            case 34 -> {if(!title.isEmpty()&&!title.equals(v)){position=null;duration=-1;}title=v;}
            case 35 -> {try{duration=AmsPlayback.duration(v);}catch(IllegalArgumentException e){duration=-1;}}
            default -> {}
        }
        renderTrack();
    }
    private void command(int id){
        if(!visible||!ready||operation!=0||!supported.contains(id)||remote==null)return;
        if(!write(remote,new byte[]{(byte)id},4)){operation=0;main.removeCallbacks(timeout);status.setText("Comando no disponible");pump();}
    }
    private void refreshButtons(){for(var item:buttons.entrySet())item.getValue().setEnabled(visible&&ready&&operation==0&&supported.contains(item.getKey()));}
    private void renderTrack(){if(track==null)return;player.setText(app.isEmpty()?"Apple Media Service":app);track.setText(title.isEmpty()?"Sin pista":title+(artist.isEmpty()?"":"\n"+artist)+(album.isEmpty()?"":"\n"+album));renderProgress();}
    private String time(double n){long s=(long)n;return String.format(Locale.ROOT,"%d:%02d",s/60,s%60);}
    private void renderProgress(){if(progress==null)return;double elapsed=position==null?-1:position.at(SystemClock.elapsedRealtime(),duration);bar.setProgress(elapsed<0||duration<=0?0:(int)(elapsed/duration*1000));String state=position==null?"":position.state()==0?" · pausa":position.state()==1?" · reproduciendo":" · buscando";progress.setText((elapsed<0?"—":time(elapsed))+" / "+(duration<=0?"—":time(duration))+state+(volume<0?"":"\nVolumen "+Math.round(volume*100)+"%"));}
    @Override protected void onResume(){super.onResume();visible=true;main.removeCallbacks(tick);main.post(tick);}
    @Override protected void onStop(){visible=false;peer=null;close();status.setText("Sesión cerrada");super.onStop();}
}
