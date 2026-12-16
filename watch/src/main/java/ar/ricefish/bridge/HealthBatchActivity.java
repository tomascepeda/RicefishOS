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
public final class HealthBatchActivity extends Activity {
    static final UUID SERVICE=UUID.fromString("fa3b9d31-9d91-4e25-a841-1937db2baf40");
    static final UUID SESSION=UUID.fromString("fa3b9d32-9d91-4e25-a841-1937db2baf40");
    static final UUID RECEIPT=UUID.fromString("fa3b9d33-9d91-4e25-a841-1937db2baf40");
    private HealthBatch batch;
    private HealthReceipts receipts;
    private Set<String> historyIds=Collections.emptySet();
    private final Handler main=new Handler(Looper.getMainLooper());
    private BluetoothManager manager;private BluetoothGattServer server;private BluetoothLeAdvertiser advertiser;
    private AdvertiseCallback advertising;private BluetoothDevice recipient;private byte[] payload;

    private TextView status;private LinearLayout devices;private int generation,mtu=23;
    private final Runnable timeout=()->stop("Ventana finalizada");
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        manager=getSystemService(BluetoothManager.class);
        LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(WatchUi.dp(this,14),WatchUi.dp(this,8),WatchUi.dp(this,14),WatchUi.dp(this,14));ScrollView scroll=new ScrollView(this);scroll.addView(body);setContentView(scroll);
        body.addView(WatchUi.heading(this,"Sincronizar Salud"));
        status=WatchUi.text(this,"Compartí hasta 10 registros sin confirmar de un iPhone vinculado. No se borran del reloj.",13,WatchUi.MUTED);WatchUi.add(body,status);
        WatchUi.add(body,WatchUi.action(this,"Cancelar envío",0xff572020,()->stop("Cancelado")));
        WatchUi.add(body,WatchUi.action(this,"Restablecer confirmaciones",WatchUi.CARD,()->new android.app.AlertDialog.Builder(this).setMessage("¿Volver a ofrecer todos los registros? Los originales no se borran.").setNegativeButton("Cancelar",null).setPositiveButton("Restablecer",(dialog,w)->{stop("Confirmaciones restablecidas");getSharedPreferences("health_receipts",MODE_PRIVATE).edit().clear().apply();}).show()));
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
            WatchUi.add(devices,WatchUi.action(this,d.getName()==null?"Dispositivo vinculado":d.getName(),WatchUi.CARD,()->new android.app.AlertDialog.Builder(this).setMessage("¿Compartir hasta 10 registros de salud pendientes con este teléfono?").setNegativeButton("Cancelar",null).setPositiveButton("Compartir",(dialog,w)->share(d)).show()));
        }
    }
    private void share(BluetoothDevice d){
        stop("Preparando…");
        try{
            if(d.getBondState()!=BluetoothDevice.BOND_BONDED){stop("El iPhone debe estar vinculado");return;}
            receipts=new HealthReceipts(this,d.getAddress());Set<String> sent=receipts.sent();
            HealthHistory history=new HealthHistory(this);var records=history.list();Collections.reverse(records);historyIds=new HashSet<>();for(var row:records)historyIds.add(row.getString("id"));
            ArrayList<HealthBatch.Item> items=new ArrayList<>();
            for(org.json.JSONObject row:records){
                if(items.size()>=10)break;
                String id=row.getString("id");if(sent.contains(id))continue;items.add(new HealthBatch.Item(UUID.fromString(id),history.read(id)));
            }
            if(items.isEmpty()){stop("No hay registros pendientes para este teléfono");return;}
            batch=new HealthBatch(items);payload=batch.current();
        }catch(Exception ex){stop("No se pudo preparar el historial");return;}
        try{
            if(d.getBondState()!=BluetoothDevice.BOND_BONDED){stop("El iPhone debe estar vinculado");return;}
            recipient=d;mtu=23;int token=++generation;
            server=manager.openGattServer(this,callback(token));
            if(server==null){stop("Servidor BLE no disponible");return;}
            BluetoothGattService service=new BluetoothGattService(SERVICE,BluetoothGattService.SERVICE_TYPE_PRIMARY);
            service.addCharacteristic(new BluetoothGattCharacteristic(SESSION,BluetoothGattCharacteristic.PROPERTY_READ,BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED));
            service.addCharacteristic(new BluetoothGattCharacteristic(RECEIPT,BluetoothGattCharacteristic.PROPERTY_WRITE,BluetoothGattCharacteristic.PERMISSION_WRITE_ENCRYPTED));
            if(!server.addService(service)){stop("No se pudo registrar el servicio");return;}
            main.postDelayed(timeout,180000);
        }catch(SecurityException|IllegalStateException ex){stop("Bluetooth no disponible");}
    }
    private BluetoothGattServerCallback callback(int token){return new BluetoothGattServerCallback(){
        @Override public void onServiceAdded(int s,BluetoothGattService service){main.post(()->{
            if(token!=generation||server==null)return;
            if(s!=BluetoothGatt.GATT_SUCCESS){stop("No se pudo registrar el servicio");return;}
            try{
                advertiser=manager.getAdapter().getBluetoothLeAdvertiser();if(advertiser==null){stop("Publicidad BLE no disponible");return;}
                advertising=new AdvertiseCallback(){
                    @Override public void onStartSuccess(AdvertiseSettings a){if(token==generation)status.setText("En iPhone: Sincronizar historial (3 min).");}
                    @Override public void onStartFailure(int error){if(token==generation)stop("Publicidad BLE falló: "+error);}
                };
                advertiser.startAdvertising(new AdvertiseSettings.Builder().setConnectable(true).setTimeout(180000).build(),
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
        @Override public void onCharacteristicWriteRequest(BluetoothDevice d,int request,BluetoothGattCharacteristic c,boolean prepared,boolean response,int offset,byte[] value){
            byte[] copy=value==null?null:value.clone();main.post(()->{
                if(token!=generation||server==null)return;
                try{
                    UUID current=batch==null?null:batch.currentId();
                    boolean ok=d.equals(recipient)&&d.getBondState()==BluetoothDevice.BOND_BONDED&&RECEIPT.equals(c.getUuid())&&!prepared&&response&&offset==0&&batch!=null&&batch.advance(copy);
                    if(ok&&current!=null&&receipts!=null)receipts.confirm(current.toString(),historyIds);
                    if(response)server.sendResponse(d,request,ok?BluetoothGatt.GATT_SUCCESS:BluetoothGatt.GATT_FAILURE,0,null);
                    if(ok){payload=batch.current();status.setText(batch.remaining()==0?"Lote confirmado por iPhone":"Pendientes en lote: "+batch.remaining());}
                }catch(SecurityException e){stop("Permiso revocado");}
            });
        }
    };}
    private void stop(String why){
        ++generation;main.removeCallbacks(timeout);
        if(advertiser!=null&&advertising!=null)try{advertiser.stopAdvertising(advertising);}catch(SecurityException ignored){}
        if(server!=null)try{server.close();}catch(SecurityException ignored){}
        advertiser=null;advertising=null;server=null;recipient=null;payload=null;batch=null;receipts=null;historyIds=Collections.emptySet();status.setText(why);
    }
    @Override protected void onStop(){stop("Envío cancelado al salir");super.onStop();}
}
