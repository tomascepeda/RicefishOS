package ar.ricefish.bridge;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.*;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.*;
import java.util.LinkedHashMap;
import java.util.Map;

/** Foreground-only experiment. Requires existing BLE bond and exposed ANCS service. */
@SuppressLint("MissingPermission")
public final class MainActivity extends Activity {
    private BluetoothAdapter adapter;
    private BluetoothGatt gatt;
    private LinearLayout layout;
    private TextView status, events;
    private final Map<Long, String> active = new LinkedHashMap<>();
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        adapter = getSystemService(BluetoothManager.class).getAdapter();
        ScrollView scroll = new ScrollView(this);
        layout = new LinearLayout(this); layout.setOrientation(LinearLayout.VERTICAL); layout.setPadding(20,20,20,20);
        scroll.addView(layout); setContentView(scroll);
        status = new TextView(this); events = new TextView(this);
        layout.addView(status); layout.addView(events);
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, 1);
        } else showDevices();
    }
    @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) {
        super.onRequestPermissionsResult(r,p,g);
        if (r==1 && g.length>0 && g[0]==PackageManager.PERMISSION_GRANTED) showDevices(); else show("Permiso Bluetooth requerido");
    }
    private void show(String s) { runOnUiThread(() -> status.setText(s)); }
    private void showDevices() {
        if (adapter==null || !adapter.isEnabled()) { show("Activá Bluetooth y volvé a abrir la app"); return; }
        show("Elegí el iPhone vinculado. Prototipo ANCS.");
        for (BluetoothDevice d : adapter.getBondedDevices()) {
            Button button = new Button(this); button.setText(d.getName()==null ? "Dispositivo sin nombre" : d.getName());
            button.setOnClickListener(v -> connect(d)); layout.addView(button);
        }
    }
    private void connect(BluetoothDevice d) {
        if (gatt != null) { gatt.close(); gatt = null; }
        active.clear(); events.setText(""); show("Conectando…");
        gatt = d.connectGatt(this, false, callback, BluetoothDevice.TRANSPORT_LE);
    }
    private final BluetoothGattCallback callback = new BluetoothGattCallback() {
        @Override public void onConnectionStateChange(BluetoothGatt g, int s, int state) {
            if (s == BluetoothGatt.GATT_SUCCESS && state == BluetoothProfile.STATE_CONNECTED) {
                show("Buscando ANCS…"); if (!g.discoverServices()) show("No se pudo iniciar descubrimiento");
            } else show("Sin conexión ANCS ("+s+")");
        }
        @Override public void onServicesDiscovered(BluetoothGatt g, int s) {
            if (s != BluetoothGatt.GATT_SUCCESS) { show("Error de descubrimiento: "+s); return; }
            BluetoothGattService service = g.getService(Ancs.SERVICE);
            if (service == null) { show("iPhone no expone ANCS en esta conexión"); return; }
            BluetoothGattCharacteristic c = service.getCharacteristic(Ancs.NOTIFICATION);
            if (c == null || !g.setCharacteristicNotification(c,true)) { show("Notification Source no disponible"); return; }
            BluetoothGattDescriptor descriptor = c.getDescriptor(Ancs.CCCD);
            if (descriptor == null) { show("CCCD ausente"); return; }
            descriptor.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
            if (!g.writeDescriptor(descriptor)) show("No se pudo solicitar suscripción");
        }
        @Override public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int s) {
            show(s==BluetoothGatt.GATT_SUCCESS ? "ANCS suscrito" : "Suscripción rechazada: "+s);
        }
        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
            if (!Ancs.NOTIFICATION.equals(c.getUuid())) return;
            byte[] raw = c.getValue();
            try { Ancs.Event e = Ancs.parse(raw); runOnUiThread(() -> {
                if (g != gatt) return;
                if (e.type()==2) active.remove(e.uid());
                else if (e.type()==0 || e.type()==1) active.put(e.uid(), Ancs.category(e.category())+" ("+e.count()+")");
                while (active.size()>30) active.remove(active.keySet().iterator().next());
                events.setText(String.join("\n", active.values()));
            }); } catch (IllegalArgumentException ignored) { show("Evento ANCS inválido"); }
        }
    };
    @Override protected void onDestroy() { if (gatt!=null) { gatt.close(); gatt=null; } super.onDestroy(); }
}
