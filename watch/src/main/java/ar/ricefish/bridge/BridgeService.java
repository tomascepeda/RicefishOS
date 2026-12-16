package ar.ricefish.bridge;
import android.Manifest;
import android.annotation.SuppressLint;
import android.app.*;
import android.content.Intent;
import android.bluetooth.*;
import android.content.pm.PackageManager;
import android.os.*;
import java.util.*;

@SuppressLint("MissingPermission")
public final class BridgeService extends Service {
    private final Handler main=new Handler(Looper.getMainLooper());
    private BluetoothAdapter adapter;
    private BluetoothDevice phone;
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic control,notification,data;
    private String state="Desconectado";
    private boolean visible,background,alerts;
    private final LocalBinder binder=new LocalBinder();
    private final LinkedHashMap<Long,String> active=new LinkedHashMap<>();
    private final LinkedHashSet<Long> queue=new LinkedHashSet<>();
    private AncsAttributes pending;
    private boolean running,preview,ready,writing,blocked;
    private int retries,discoveries;
    private final Runnable timeout=()->fail("Tiempo de espera agotado");
    private final Runnable requestTimeout=()->blockPreview("Tiempo de espera de atributos agotado");
    public static final String STOP="ar.ricefish.bridge.STOP";
    private static final String CHANNEL="bridge_session", ALERT_CHANNEL="iphone_events";
    public final class LocalBinder extends Binder {public BridgeService service(){return BridgeService.this;}}
    @Override public void onCreate(){
        super.onCreate();adapter=getSystemService(BluetoothManager.class).getAdapter();
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Conexión RicefishOS",NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel(ALERT_CHANNEL,"Avisos genéricos de iPhone",NotificationManager.IMPORTANCE_DEFAULT));
    }
    @Override public IBinder onBind(Intent i){return binder;}
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i==null||STOP.equals(i.getAction())){stopSession();return START_NOT_STICKY;}
        // A start scheduled just before the user exits must not leave an idle foreground service.
        startForeground(42,card());
        if(!running){stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
        return START_NOT_STICKY;
    }
    private Notification card(){
        int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),flags);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,BridgeService.class).setAction(STOP),flags);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("RicefishOS").setContentText("Sesión Bluetooth activa")
            .setContentIntent(open).addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"Desconectar",stop).build())
            .setVisibility(Notification.VISIBILITY_SECRET).setOngoing(true).setOnlyAlertOnce(true).build();
    }
    public String state(){return state;}
    public String events(){return visible?String.join("\n\n",active.values()):"";}
    public java.util.List<String> notificationCards(){return visible?new java.util.ArrayList<>(active.values()):java.util.Collections.emptyList();}
    public boolean isBackground(){return background;}
    public boolean isAlerts(){return alerts;}
    public void setAlerts(boolean enabled){alerts=enabled;if(!enabled)clearAlert();}
    private void clearAlert(){getSystemService(NotificationManager.class).cancel(43);}
    private void alert(){
        if(!alerts||!background||visible)return;
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n=new Notification.Builder(this,ALERT_CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("iPhone").setContentText("Nueva notificación").setContentIntent(open)
            .setVisibility(Notification.VISIBILITY_SECRET).setAutoCancel(true).build();
        try{getSystemService(NotificationManager.class).notify(43,n);}catch(SecurityException ignored){}
    }
    public void setVisible(boolean value){
        visible=value;
        if(value)clearAlert();
        if(!value){
            if(!background){stopSession();return;}
            if(preview){preview=false;retries=0;if(phone!=null)connect();}
        }
    }
    public void setBackground(boolean value){background=value;if(!value&&!visible)stopSession();}
    public boolean select(BluetoothDevice device,boolean keep){
        if(device==null||device.getBondState()!=BluetoothDevice.BOND_BONDED)return false;
        background=keep;running=true;phone=device;retries=0;connect();return running;
    }
    public void setPreview(boolean value){
        boolean next=visible&&value;
        if(preview==next)return;preview=next;retries=0;
        if(phone!=null&&running)connect();
    }
    public void stopSession(){
        running=false;phone=null;preview=false;background=false;alerts=false;close();state="Desconectado";
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    @Override public void onDestroy(){running=false;phone=null;close();super.onDestroy();}
    private void setState(String value){state=value;}
    private void close(){
        main.removeCallbacksAndMessages(null);clearAlert();
        BluetoothGatt old=gatt;gatt=null;
        if(old!=null){try{old.disconnect();old.close();}catch(SecurityException ignored){}}
        ready=false;writing=false;blocked=false;pending=null;control=null;notification=null;data=null;queue.clear();active.clear();
    }
    private void connect(){
        close();if(!running||phone==null)return;
        discoveries=0;setState("Conectando…");
        try{gatt=phone.connectGatt(this,false,callback,BluetoothDevice.TRANSPORT_LE);}
        catch(SecurityException ex){phone=null;setState("Permiso Bluetooth requerido");return;}
        if(gatt==null){fail("No se pudo conectar");return;}main.postDelayed(timeout,20000);
    }
    private void fail(String why){
        close();setState(why);
        if(running&&phone!=null&&(background||retries<3)){
            long delay=Math.min(60000L,2000L<<Math.min(retries,5));retries=Math.min(retries+1,5);setState(why+" · reintentando");main.postDelayed(this::connect,delay);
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
            if(s==BluetoothGatt.GATT_SUCCESS&&state==BluetoothProfile.STATE_CONNECTED){setState("Buscando ANCS…");discover(g);}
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
            else if(Ancs.NOTIFICATION.equals(d.getCharacteristic().getUuid())){ready=true;retries=0;main.removeCallbacks(timeout);setState("ANCS conectado");pump();}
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
                if(e.type()==2){active.remove(e.uid());queue.remove(e.uid());if(active.isEmpty())clearAlert();}
                else if(e.type()==0||e.type()==1){
                    active.put(e.uid(),NotificationPolicy.incomingCall(e.category())?"Llamada entrante":NotificationPolicy.missedCall(e.category())?"Llamada perdida":Ancs.category(e.category()));
                    if(e.type()==0&&(e.flags()&4)==0&&ready)alert();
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
    private void render(){}
    private void blockPreview(String reason){blocked=true;pending=null;queue.clear();main.removeCallbacks(requestTimeout);setState(reason+" · solo categorías nuevas");}
    private void pump(){
        if(!ready||!preview||blocked||control==null||data==null||writing||pending!=null||queue.isEmpty())return;
        long uid=queue.iterator().next();queue.remove(uid);
        pending=new AncsAttributes(uid);control.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);control.setValue(pending.request());writing=true;
        if(!gatt.writeCharacteristic(control)){writing=false;blockPreview("No se pudo pedir atributos");return;}
        main.postDelayed(requestTimeout,10000);
    }
}
