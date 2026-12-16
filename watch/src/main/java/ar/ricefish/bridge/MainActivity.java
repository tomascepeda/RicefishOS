package ar.ricefish.bridge;
import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.view.WindowManager;
import android.widget.*;
import java.util.*;

@SuppressLint("MissingPermission")
public final class MainActivity extends Activity {
    private final Handler main=new Handler(Looper.getMainLooper());
    private BluetoothAdapter adapter;
    private BluetoothDevice phone;
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic control,notification,data;
    private TextView status,events;
    private LinearLayout devices;
    private final LinkedHashMap<Long,String> active=new LinkedHashMap<>();
    private final LinkedHashSet<Long> queue=new LinkedHashSet<>();
    private AncsAttributes pending;
    private boolean running,preview,ready,writing,blocked;
    private int retries,discoveries;
    private final Runnable timeout=()->fail("Tiempo de espera agotado");
    private final Runnable requestTimeout=()->blockPreview("Tiempo de espera de atributos agotado");
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        adapter=getSystemService(BluetoothManager.class).getAdapter();
        ScrollView scroll=new ScrollView(this);
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);layout.setPadding(20,20,20,20);
        scroll.addView(layout);setContentView(scroll);
        status=new TextView(this);events=new TextView(this);layout.addView(status);
        Switch toggle=new Switch(this);toggle.setText("Mostrar texto privado");layout.addView(toggle);
        toggle.setOnCheckedChangeListener((v,on)->{preview=on;if(phone!=null&&running){retries=0;connect();}});
        Button disconnect=new Button(this);disconnect.setText("Desconectar");layout.addView(disconnect);
        disconnect.setOnClickListener(v->{phone=null;close();status.setText("Desconectado");});
        devices=new LinearLayout(this);devices.setOrientation(1);layout.addView(devices);layout.addView(events);
    }
    @Override protected void onStart(){
        super.onStart();running=true;
        if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},1);
        else showDevices();
    }
    @Override protected void onStop(){running=false;phone=null;close();super.onStop();}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){
        super.onRequestPermissionsResult(r,p,g);
        if(r==1&&running&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)showDevices();
    }
    private void showDevices(){
        devices.removeAllViews();
        if(adapter==null||!adapter.isEnabled()){status.setText("Activá Bluetooth");return;}
        status.setText("Elegí un iPhone ya vinculado");
        for(BluetoothDevice d:adapter.getBondedDevices()){
            Button b=new Button(this);b.setText(d.getName()==null?"Dispositivo vinculado":d.getName());
            b.setOnClickListener(v->{phone=d;retries=0;connect();});devices.addView(b);
        }
    }
    private void close(){
        main.removeCallbacksAndMessages(null);
        BluetoothGatt old=gatt;gatt=null;
        if(old!=null){try{old.disconnect();old.close();}catch(SecurityException ignored){}}
        ready=false;writing=false;blocked=false;pending=null;control=null;notification=null;data=null;queue.clear();active.clear();events.setText("");
    }
    private void connect(){
        close();if(!running||phone==null)return;
        discoveries=0;status.setText("Conectando…");
        try{gatt=phone.connectGatt(this,false,callback,BluetoothDevice.TRANSPORT_LE);}
        catch(SecurityException ex){phone=null;status.setText("Permiso Bluetooth requerido");return;}
        if(gatt==null){fail("No se pudo conectar");return;}main.postDelayed(timeout,20000);
    }
    private void fail(String why){
        close();status.setText(why);
        if(running&&phone!=null&&retries<3){
            long delay=2000L<<retries++;status.setText(why+" · reintentando");main.postDelayed(this::connect,delay);
        }
    }
    private void post(BluetoothGatt g,Runnable r){main.post(()->{if(running&&gatt==g)try{r.run();}catch(SecurityException ex){phone=null;fail("Permiso Bluetooth revocado");}});}
    private void discover(BluetoothGatt g){if(!g.discoverServices())fail("No se pudo descubrir servicios");}
    private boolean subscribe(BluetoothGattCharacteristic c){
        if(c==null||!gatt.setCharacteristicNotification(c,true))return false;
        BluetoothGattDescriptor d=c.getDescriptor(Ancs.CCCD);
        if(d==null)return false;d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);return gatt.writeDescriptor(d);
    }
    private final BluetoothGattCallback callback=new BluetoothGattCallback(){
        @Override public void onConnectionStateChange(BluetoothGatt g,int s,int state){post(g,()->{
            if(s==BluetoothGatt.GATT_SUCCESS&&state==BluetoothProfile.STATE_CONNECTED){status.setText("Buscando ANCS…");discover(g);}
            else fail("Sin conexión ("+s+")");
        });}
        @Override public void onServicesDiscovered(BluetoothGatt g,int s){post(g,()->{
            if(s!=BluetoothGatt.GATT_SUCCESS){fail("Error de servicios: "+s);return;}
            BluetoothGattService service=g.getService(Ancs.SERVICE);
            if(service==null){
                if(++discoveries<4)main.postDelayed(()->{if(gatt==g)post(g,()->discover(g));},2000);
                else fail("ANCS no disponible en el enlace");return;
            }
            control=service.getCharacteristic(Ancs.CONTROL);notification=service.getCharacteristic(Ancs.NOTIFICATION);data=service.getCharacteristic(Ancs.DATA);
            if(preview&&control!=null&&data!=null){if(!subscribe(data))fail("Error Data Source");}
            else if(!subscribe(notification))fail("Error Notification Source");
        });}
        @Override public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int s){post(g,()->{
            if(s!=BluetoothGatt.GATT_SUCCESS){fail("Suscripción rechazada: "+s);return;}
            if(Ancs.DATA.equals(d.getCharacteristic().getUuid())){if(!subscribe(notification))fail("Error Notification Source");}
            else if(Ancs.NOTIFICATION.equals(d.getCharacteristic().getUuid())){ready=true;main.removeCallbacks(timeout);status.setText("ANCS conectado");pump();}
        });}
        @Override public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic c,int s){post(g,()->{
            if(!Ancs.CONTROL.equals(c.getUuid()))return;writing=false;
            if(s!=BluetoothGatt.GATT_SUCCESS){blockPreview("Control Point rechazado: "+s);return;}pump();
        });}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){
            byte[] value=c.getValue();if(value!=null)dispatch(g,c.getUuid(),value.clone());
        }
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value){dispatch(g,c.getUuid(),value.clone());}
    };
    private void dispatch(BluetoothGatt g,UUID id,byte[] value){post(g,()->{
        if(Ancs.NOTIFICATION.equals(id)){
            try{
                Ancs.Event e=Ancs.parse(value);
                if(e.type()==2){active.remove(e.uid());queue.remove(e.uid());}
                else if(e.type()==0||e.type()==1){
                    active.put(e.uid(),Ancs.category(e.category()));
                    if(preview&&!blocked&&queue.size()<30)queue.add(e.uid());
                }
                while(active.size()>30){Long first=active.keySet().iterator().next();active.remove(first);queue.remove(first);}
                render();pump();
            }catch(IllegalArgumentException ignored){}
        }else if(Ancs.DATA.equals(id)&&preview&&pending!=null){
            try{
                AncsAttributes.Preview p=pending.accept(value);
                if(p!=null){
                    if(active.containsKey(p.uid()))active.put(p.uid(),p.title()+"\n"+p.message());
                    pending=null;main.removeCallbacks(requestTimeout);render();pump();
                }
            }catch(IllegalArgumentException e){blockPreview("Respuesta ANCS inesperada");}
        }
    });}
    private void render(){events.setText(String.join("\n\n",active.values()));}
    private void blockPreview(String reason){blocked=true;pending=null;queue.clear();main.removeCallbacks(requestTimeout);status.setText(reason+" · solo categorías nuevas");}
    private void pump(){
        if(!ready||!preview||blocked||control==null||data==null||writing||pending!=null||queue.isEmpty())return;
        long uid=queue.iterator().next();queue.remove(uid);
        pending=new AncsAttributes(uid);control.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);control.setValue(pending.request());writing=true;
        if(!gatt.writeCharacteristic(control)){writing=false;blockPreview("No se pudo pedir atributos");return;}
        main.postDelayed(requestTimeout,10000);
    }
}
