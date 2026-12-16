package ar.ricefish.bridge;
import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.view.WindowManager;
import android.widget.*;
import java.util.UUID;

/** Receive one explicitly shared snapshot from a selected bonded phone. */
@SuppressLint("MissingPermission")
public final class MediaReceiveActivity extends Activity {
    static final UUID SERVICE=UUID.fromString("fa3b9d11-9d91-4e25-a841-1937db2baf40");
    static final UUID DATA=UUID.fromString("fa3b9d12-9d91-4e25-a841-1937db2baf40");
    private final Handler main=new Handler(Looper.getMainLooper());
    private final MediaFrames frames=new MediaFrames();
    private BluetoothManager manager;private BluetoothGattServer server;private BluetoothLeAdvertiser advertiser;
    private AdvertiseCallback advertising;private BluetoothDevice peer;private TextView status;private LinearLayout peers;private int generation;
    private final Runnable timeout=()->stop("Ventana finalizada");
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        manager=getSystemService(BluetoothManager.class);
        ScrollView scroll=new ScrollView(this);LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(14,8,14,14);scroll.addView(body);setContentView(scroll);
        body.addView(WatchUi.heading(this,"Recibir música"));
        status=WatchUi.text(this,"Elegí un iPhone vinculado.",13,WatchUi.MUTED);WatchUi.add(body,status);
        peers=new LinearLayout(this);peers.setOrientation(1);body.addView(peers);
        WatchUi.add(body,WatchUi.action(this,"Cancelar / borrar",WatchUi.CARD,()->{MediaSnapshot.clear();stop("Cancelado");}));
        WatchUi.add(body,WatchUi.action(this,"Ver reproducción",WatchUi.CARD,()->{stop("Finalizado");finish();}));
        if(Build.VERSION.SDK_INT>=31&&(checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE)!=PackageManager.PERMISSION_GRANTED))
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_ADVERTISE},1);
        else list();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==1&&g.length==2&&g[0]==0&&g[1]==0)list();}
    private void list(){
        peers.removeAllViews();BluetoothAdapter a=manager.getAdapter();
        if(a==null||!a.isEnabled()){status.setText("Activá Bluetooth");return;}
        for(BluetoothDevice d:a.getBondedDevices())WatchUi.add(peers,WatchUi.action(this,d.getName()==null?"Dispositivo vinculado":d.getName(),WatchUi.CARD,()->start(d)));
    }
    private void start(BluetoothDevice d){
        stop("Preparando…");MediaSnapshot.clear();
        try{
            if(d.getBondState()!=BluetoothDevice.BOND_BONDED)return;
            peer=d;int token=++generation;
            server=manager.openGattServer(this,callback(token));if(server==null){stop("Servidor no disponible");return;}
            BluetoothGattService service=new BluetoothGattService(SERVICE,BluetoothGattService.SERVICE_TYPE_PRIMARY);
            service.addCharacteristic(new BluetoothGattCharacteristic(DATA,BluetoothGattCharacteristic.PROPERTY_WRITE,BluetoothGattCharacteristic.PERMISSION_WRITE_ENCRYPTED));
            if(!server.addService(service)){stop("Servicio rechazado");return;}
            main.postDelayed(timeout,60000);
        }catch(SecurityException|IllegalStateException ex){stop("Bluetooth no disponible");}
    }
    private BluetoothGattServerCallback callback(int token){return new BluetoothGattServerCallback(){
        @Override public void onServiceAdded(int s,BluetoothGattService service){main.post(()->{
            if(token!=generation||server==null)return;if(s!=BluetoothGatt.GATT_SUCCESS){stop("Servicio rechazado");return;}
            try{
                advertiser=manager.getAdapter().getBluetoothLeAdvertiser();if(advertiser==null){stop("Publicidad no disponible");return;}
                advertising=new AdvertiseCallback(){
                    @Override public void onStartSuccess(AdvertiseSettings a){if(token==generation)status.setText("En iPhone: Compartir música (60 s)");}
                    @Override public void onStartFailure(int error){if(token==generation)stop("Publicidad rechazada");}
                };
                advertiser.startAdvertising(new AdvertiseSettings.Builder().setConnectable(true).setTimeout(60000).build(),new AdvertiseData.Builder().addServiceUuid(new ParcelUuid(SERVICE)).build(),advertising);
            }catch(SecurityException|IllegalStateException e){stop("Publicidad no disponible");}
        });}
        @Override public void onConnectionStateChange(BluetoothDevice d,int s,int state){main.post(()->{
            if(token==generation&&server!=null){if(!d.equals(peer)&&state==BluetoothProfile.STATE_CONNECTED)try{server.cancelConnection(d);}catch(SecurityException ignored){}
            else if(d.equals(peer)&&state==BluetoothProfile.STATE_DISCONNECTED)frames.reset();}
        });}
        @Override public void onCharacteristicWriteRequest(BluetoothDevice d,int req,BluetoothGattCharacteristic c,boolean prepared,boolean response,int offset,byte[] value){
            byte[] copy=value==null?null:value.clone();main.post(()->{
                if(token!=generation||server==null)return;
                try{
                    if(!d.equals(peer)||d.getBondState()!=BluetoothDevice.BOND_BONDED||!DATA.equals(c.getUuid())||prepared||offset!=0||!response){
                        if(response)server.sendResponse(d,req,BluetoothGatt.GATT_INSUFFICIENT_AUTHENTICATION,offset,null);return;
                    }
                    byte[] full=frames.accept(copy);
                    if(full!=null)MediaSnapshot.receive(full);
                    server.sendResponse(d,req,BluetoothGatt.GATT_SUCCESS,0,null);
                    if(full!=null){status.setText("Pista recibida. Volvé a reproducción.");main.postDelayed(()->{if(token==generation)stop("Pista recibida");},500);}
                }catch(Exception ex){frames.reset();try{server.sendResponse(d,req,BluetoothGatt.GATT_FAILURE,0,null);}catch(SecurityException ignored){}}
            });
        }
    };}
    private void stop(String why){
        ++generation;main.removeCallbacksAndMessages(null);frames.reset();
        if(advertiser!=null&&advertising!=null)try{advertiser.stopAdvertising(advertising);}catch(SecurityException ignored){}
        if(server!=null)try{server.close();}catch(SecurityException ignored){}
        advertiser=null;advertising=null;server=null;peer=null;status.setText(why);
    }
    @Override protected void onStop(){stop("Ventana cerrada");super.onStop();}
}
