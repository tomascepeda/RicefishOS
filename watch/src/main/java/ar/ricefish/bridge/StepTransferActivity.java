package ar.ricefish.bridge;
import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.UUID;

/** One user-approved bonded peer, encrypted read, 60-second sharing window. */
@SuppressLint("MissingPermission")
public final class StepTransferActivity extends Activity {
    static final UUID SERVICE=UUID.fromString("fa3b9d01-9d91-4e25-a841-1937db2baf40");
    static final UUID SESSION=UUID.fromString("fa3b9d02-9d91-4e25-a841-1937db2baf40");
    private final Handler main=new Handler(Looper.getMainLooper());
    private BluetoothManager manager;private BluetoothGattServer server;private BluetoothLeAdvertiser advertiser;
    private AdvertiseCallback advertising;private BluetoothDevice recipient;private byte[] payload;
    private String recordId;
    private TextView status;private LinearLayout devices;private int generation,mtu=23;
    private final Runnable timeout=()->stop("Ventana finalizada");
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);recordId=getIntent().getStringExtra("recordId");
        manager=getSystemService(BluetoothManager.class);
        LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(WatchUi.dp(this,14),WatchUi.dp(this,8),WatchUi.dp(this,14),WatchUi.dp(this,14));ScrollView scroll=new ScrollView(this);scroll.addView(body);setContentView(scroll);
        body.addView(WatchUi.heading(this,"Compartir salud"));
        status=WatchUi.text(this,"Seleccioná el iPhone ya vinculado.",13,WatchUi.MUTED);WatchUi.add(body,status);
        WatchUi.add(body,WatchUi.action(this,"Cancelar envío",0xff572020,()->stop("Cancelado")));
        devices=new LinearLayout(this);devices.setOrientation(1);body.addView(devices);
        if(Build.VERSION.SDK_INT>=31&&(checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE)!=PackageManager.PERMISSION_GRANTED)){
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_ADVERTISE},8);
        }else list();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){
        super.onRequestPermissionsResult(r,p,g);if(r==8&&g.length==2&&g[0]==PackageManager.PERMISSION_GRANTED&&g[1]==PackageManager.PERMISSION_GRANTED)list();
    }
    private void list(){
        devices.removeAllViews();BluetoothAdapter a=manager.getAdapter();
        if(a==null||!a.isEnabled()){status.setText("Activá Bluetooth");return;}
        for(BluetoothDevice d:a.getBondedDevices()){
            WatchUi.add(devices,WatchUi.action(this,d.getName()==null?"Dispositivo vinculado":d.getName(),WatchUi.CARD,()->share(d)));
        }
    }
    private void share(BluetoothDevice d){
        stop("Preparando…");
        if(recordId!=null){
            try{payload=new HealthHistory(this).read(recordId);}catch(Exception ex){stop("Registro no disponible");return;}
        }else{
        File f=new File(getFilesDir(),"step-session.json");
        if(!f.isFile()||f.length()<1||f.length()>512){status.setText("Primero exportá una sesión de pasos.");return;}
        try(InputStream in=new FileInputStream(f)){
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[256];int n;
            while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>512)throw new IOException("size");}
            payload=out.toByteArray();
        }catch(IOException e){stop("No se pudo leer la sesión");return;}
        }
        try{
            if(d.getBondState()!=BluetoothDevice.BOND_BONDED){stop("El iPhone debe estar vinculado");return;}
            recipient=d;mtu=23;int token=++generation;
            server=manager.openGattServer(this,callback(token));
            if(server==null){stop("Servidor BLE no disponible");return;}
            BluetoothGattService service=new BluetoothGattService(SERVICE,BluetoothGattService.SERVICE_TYPE_PRIMARY);
            service.addCharacteristic(new BluetoothGattCharacteristic(SESSION,BluetoothGattCharacteristic.PROPERTY_READ,BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED));
            if(!server.addService(service)){stop("No se pudo registrar el servicio");return;}
            main.postDelayed(timeout,60000);
        }catch(SecurityException|IllegalStateException ex){stop("Bluetooth no disponible");}
    }
    private BluetoothGattServerCallback callback(int token){return new BluetoothGattServerCallback(){
        @Override public void onServiceAdded(int s,BluetoothGattService service){main.post(()->{
            if(token!=generation||server==null)return;
            if(s!=BluetoothGatt.GATT_SUCCESS){stop("No se pudo registrar el servicio");return;}
            try{
                advertiser=manager.getAdapter().getBluetoothLeAdvertiser();if(advertiser==null){stop("Publicidad BLE no disponible");return;}
                advertising=new AdvertiseCallback(){
                    @Override public void onStartSuccess(AdvertiseSettings a){if(token==generation)status.setText("Abrí RicefishOS en iPhone y buscá el reloj (60 s).");}
                    @Override public void onStartFailure(int error){if(token==generation)stop("Publicidad BLE falló: "+error);}
                };
                advertiser.startAdvertising(new AdvertiseSettings.Builder().setConnectable(true).setTimeout(60000).build(),
                    new AdvertiseData.Builder().addServiceUuid(new ParcelUuid(SERVICE)).build(),advertising);
            }catch(SecurityException|IllegalStateException e){stop("Publicidad no disponible");}
        });}
        @Override public void onMtuChanged(BluetoothDevice d,int m){main.post(()->{if(token==generation&&d.equals(recipient))mtu=Math.max(23,Math.min(517,m));});}
        @Override public void onConnectionStateChange(BluetoothDevice d,int s,int state){main.post(()->{
            if(token==generation&&server!=null&&state==BluetoothProfile.STATE_CONNECTED&&!d.equals(recipient))try{server.cancelConnection(d);}catch(SecurityException ignored){}
        });}
        @Override public void onCharacteristicReadRequest(BluetoothDevice d,int request,int offset,BluetoothGattCharacteristic c){main.post(()->{
            if(token!=generation||server==null)return;
            try{
                if(!d.equals(recipient)||d.getBondState()!=BluetoothDevice.BOND_BONDED||!SESSION.equals(c.getUuid())||payload==null){
                    server.sendResponse(d,request,BluetoothGatt.GATT_INSUFFICIENT_AUTHENTICATION,offset,null);return;
                }
                if(offset<0||offset>payload.length){server.sendResponse(d,request,BluetoothGatt.GATT_INVALID_OFFSET,offset,null);return;}
                byte[] part=Arrays.copyOfRange(payload,offset,Math.min(payload.length,offset+mtu-1));
                server.sendResponse(d,request,BluetoothGatt.GATT_SUCCESS,offset,part);
            }catch(SecurityException e){stop("Permiso Bluetooth revocado");}
        });}
    };}
    private void stop(String why){
        ++generation;main.removeCallbacks(timeout);
        if(advertiser!=null&&advertising!=null)try{advertiser.stopAdvertising(advertising);}catch(SecurityException ignored){}
        if(server!=null)try{server.close();}catch(SecurityException ignored){}
        advertiser=null;advertising=null;server=null;recipient=null;payload=null;status.setText(why);
    }
    @Override protected void onStop(){stop("Envío cancelado al salir");super.onStop();}
}
