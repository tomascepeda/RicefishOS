package ar.ricefish.bridge;
import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.widget.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.UUID;
import org.json.*;

/** Selected bonded peer, encrypted characteristics, foreground-only five-minute session. */
@SuppressLint("MissingPermission")
public final class PhoneToolsActivity extends TravelScreen {
    static final UUID SERVICE=UUID.fromString("fa3b9d21-9d91-4e25-a841-1937db2baf40");
    static final UUID COMMAND=UUID.fromString("fa3b9d22-9d91-4e25-a841-1937db2baf40");
    static final UUID DATA=UUID.fromString("fa3b9d23-9d91-4e25-a841-1937db2baf40");
    private final Handler main=new Handler(Looper.getMainLooper());
    private final MediaFrames frames=new MediaFrames();
    private PhoneProtocol protocol=new PhoneProtocol();
    private BluetoothManager manager;private BluetoothGattServer server;private BluetoothLeAdvertiser advertiser;private AdvertiseCallback advertising;private BluetoothDevice peer;
    private boolean connected,visible;private int generation;private long expires;
    private TextView status;private LinearLayout peers,recordsView;private Button ring,photo;
    private final Runnable tick=new Runnable(){public void run(){if(server==null)return;long now=SystemClock.elapsedRealtime();if(now>=expires){stop("Sesión finalizada");return;}if(connected){boolean pending=protocol.pending(now);ring.setEnabled(!pending);photo.setEnabled(!pending);if(!pending&&status.getText().toString().startsWith("Esperando respuesta"))status.setText("Sin confirmación del iPhone");}main.postDelayed(this,500);}};
    @Override public void onCreate(Bundle state){
        super.onCreate(state);page("Herramientas iPhone",true);manager=getSystemService(BluetoothManager.class);
        status=WatchUi.text(this,"Elegí un iPhone vinculado. Abrí Herramientas iPhone en la app.",13,WatchUi.MUTED);WatchUi.add(body,status);
        action("Elegir teléfono",this::permissions);
        peers=new LinearLayout(this);peers.setOrientation(1);body.addView(peers);
        ring=WatchUi.action(this,"Hacer sonar iPhone",WatchUi.BLUE,()->command(1));photo=WatchUi.action(this,"Disparar cámara",WatchUi.CARD,()->command(2));WatchUi.add(body,ring);WatchUi.add(body,photo);ring.setEnabled(false);photo.setEnabled(false);
        action("Cerrar conexión",()->stop("Desconectado"));
        recordsView=new LinearLayout(this);recordsView.setOrientation(1);body.addView(recordsView);renderRecords();
        text("Requiere la app del iPhone abierta y una conexión seleccionada. No es Buscar de Apple ni controla la cámara del sistema.",11,WatchUi.MUTED);
    }
    private void permissions(){
        if(Build.VERSION.SDK_INT>=31&&(checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE)!=PackageManager.PERMISSION_GRANTED)){requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_ADVERTISE},12);return;}list();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==12&&g.length==2&&g[0]==0&&g[1]==0&&visible)list();}
    private void list(){
        peers.removeAllViews();try{BluetoothAdapter a=manager==null?null:manager.getAdapter();if(a==null||!a.isEnabled()){status.setText("Bluetooth no disponible");return;}for(BluetoothDevice d:a.getBondedDevices())WatchUi.add(peers,WatchUi.action(this,d.getName()==null?"Dispositivo vinculado":d.getName(),WatchUi.CARD,()->start(d)));}catch(SecurityException e){status.setText("Permiso requerido");}
    }
    private void start(BluetoothDevice d){
        stop("Preparando…");if(!visible)return;
        try{
            if(d.getBondState()!=BluetoothDevice.BOND_BONDED)return;
            peer=d;protocol=new PhoneProtocol();int token=++generation;expires=SystemClock.elapsedRealtime()+300000;
            server=manager.openGattServer(this,callback(token));if(server==null){stop("Servidor no disponible");return;}
            BluetoothGattService s=new BluetoothGattService(SERVICE,BluetoothGattService.SERVICE_TYPE_PRIMARY);
            s.addCharacteristic(new BluetoothGattCharacteristic(COMMAND,BluetoothGattCharacteristic.PROPERTY_READ,BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED));
            s.addCharacteristic(new BluetoothGattCharacteristic(DATA,BluetoothGattCharacteristic.PROPERTY_WRITE,BluetoothGattCharacteristic.PERMISSION_WRITE_ENCRYPTED));
            if(!server.addService(s)){stop("Servicio rechazado");return;}main.post(tick);
        }catch(RuntimeException e){stop("Bluetooth no disponible");}
    }
    private boolean allowed(BluetoothDevice d,int token){return token==generation&&server!=null&&visible&&SystemClock.elapsedRealtime()<expires&&d.equals(peer)&&d.getBondState()==BluetoothDevice.BOND_BONDED;}
    private BluetoothGattServerCallback callback(int token){return new BluetoothGattServerCallback(){
        @Override public void onServiceAdded(int s,BluetoothGattService service){main.post(()->{
            if(token!=generation||server==null)return;if(s!=BluetoothGatt.GATT_SUCCESS){stop("Servicio rechazado");return;}
            try{advertiser=manager.getAdapter().getBluetoothLeAdvertiser();if(advertiser==null){stop("Publicidad no disponible");return;}
                advertising=new AdvertiseCallback(){
                    @Override public void onStartSuccess(AdvertiseSettings a){if(token==generation)status.setText("En iPhone: conectar Herramientas (5 min)");}
                    @Override public void onStartFailure(int e){if(token==generation)stop("Publicidad rechazada");}
                };
                advertiser.startAdvertising(new AdvertiseSettings.Builder().setConnectable(true).setTimeout(180000).build(),new AdvertiseData.Builder().addServiceUuid(new ParcelUuid(SERVICE)).build(),advertising);
            }catch(RuntimeException e){stop("Publicidad no disponible");}
        });}
        @Override public void onConnectionStateChange(BluetoothDevice d,int s,int state){main.post(()->{
            if(token!=generation||server==null)return;
            try{if(!allowed(d,token)){if(state==BluetoothProfile.STATE_CONNECTED)server.cancelConnection(d);return;}
                connected=state==BluetoothProfile.STATE_CONNECTED&&s==BluetoothGatt.GATT_SUCCESS;
                if(!connected){stop("iPhone desconectado. Volvé a elegirlo.");return;}
                status.setText("iPhone conectado");ring.setEnabled(true);photo.setEnabled(true);
            }catch(RuntimeException e){stop("Bluetooth no disponible");}
        });}
        @Override public void onCharacteristicReadRequest(BluetoothDevice d,int request,int offset,BluetoothGattCharacteristic c){main.post(()->{
            if(token!=generation||server==null)return;
            try{boolean ok=allowed(d,token)&&connected&&COMMAND.equals(c.getUuid())&&offset==0;
                server.sendResponse(d,request,ok?BluetoothGatt.GATT_SUCCESS:BluetoothGatt.GATT_FAILURE,0,ok?protocol.read(SystemClock.elapsedRealtime()):null);
            }catch(RuntimeException ignored){}
        });}
        @Override public void onCharacteristicWriteRequest(BluetoothDevice d,int req,BluetoothGattCharacteristic c,boolean prepared,boolean response,int offset,byte[] value){
            byte[] copy=value==null?null:value.clone();main.post(()->{
                if(token!=generation||server==null)return;
                try{if(!allowed(d,token)||!connected||!DATA.equals(c.getUuid())||prepared||offset!=0||!response)throw new IllegalArgumentException();
                    byte[] full=frames.accept(copy);if(full!=null)receive(full);server.sendResponse(d,req,BluetoothGatt.GATT_SUCCESS,0,null);
                }catch(Exception ex){frames.reset();if(response)try{server.sendResponse(d,req,BluetoothGatt.GATT_FAILURE,0,null);}catch(RuntimeException ignored){}}
            });
        }
    };}
    private void command(int kind){
        if(!connected||!protocol.request(kind,SystemClock.elapsedRealtime()))return;
        status.setText("Esperando respuesta del iPhone…");ring.setEnabled(false);photo.setEnabled(false);
    }
    private String bounded(JSONObject row,String key,int max)throws JSONException{
        String s=row.getString(key).trim();if(s.isEmpty()||s.length()>max)throw new IllegalArgumentException();return s;
    }
    private void receive(byte[] data)throws Exception{
        JSONObject row=new JSONObject(new String(data,StandardCharsets.UTF_8));String kind=row.getString("kind");
        if("ack".equals(kind)){if(protocol.acknowledge(row.getInt("seq"),SystemClock.elapsedRealtime()))status.setText(row.getBoolean("ok")?"Solicitud aceptada por iPhone":"Solicitud no disponible en iPhone");return;}
        if("contact".equals(kind)){
            String name=bounded(row,"name",100),phone=bounded(row,"phone",40);
            if(!phone.matches("[+0-9(). -]{2,40}")||!phone.matches(".*[0-9].*"))throw new IllegalArgumentException();
            addRecord("phone_contacts",new JSONObject().put("name",name).put("phone",phone),20);
        }else if("event".equals(kind)){
            String name=bounded(row,"name",100),start=bounded(row,"start",40),end=bounded(row,"end",40);
            Instant a=Instant.parse(start),z=Instant.parse(end);if(z.isBefore(a)||a.isBefore(Instant.now().minusSeconds(86400))||a.isAfter(Instant.now().plusSeconds(8*86400)))throw new IllegalArgumentException();
            addRecord("phone_events",new JSONObject().put("name",name).put("start",start).put("end",end).put("allDay",row.optBoolean("allDay",false)),20);
        }else throw new IllegalArgumentException();
        renderRecords();status.setText("Registro recibido y guardado");
    }
    private void renderRecords(){
        recordsView.removeAllViews();
        for(String type:new String[]{"phone_contacts","phone_events"}){
            recordsView.addView(WatchUi.heading(this,type.equals("phone_contacts")?"Contactos":"Calendario"));
            JSONArray rows=records(type);for(int i=0;i<rows.length();i++){int index=i;JSONObject row=rows.optJSONObject(i);if(row==null)continue;
                String detail=type.equals("phone_contacts")?row.optString("phone"):row.optString("start")+" UTC"+(row.optBoolean("allDay")?" · día completo":"");
                WatchUi.add(recordsView,WatchUi.text(this,row.optString("name")+"\n"+detail,14,WatchUi.INK));
                WatchUi.add(recordsView,WatchUi.action(this,"Eliminar",WatchUi.CARD,()->removeRecord(type,index,this::renderRecords)));
            }
        }
    }
    private void stop(String why){
        ++generation;main.removeCallbacksAndMessages(null);protocol.clear();frames.reset();connected=false;
        if(advertiser!=null&&advertising!=null)try{advertiser.stopAdvertising(advertising);}catch(RuntimeException ignored){}
        if(server!=null)try{server.close();}catch(RuntimeException ignored){}
        server=null;advertiser=null;advertising=null;peer=null;if(status!=null)status.setText(why);if(ring!=null)ring.setEnabled(false);if(photo!=null)photo.setEnabled(false);
    }
    @Override protected void onResume(){super.onResume();visible=true;}
    @Override protected void onStop(){visible=false;stop("Sesión cerrada");super.onStop();}
}
