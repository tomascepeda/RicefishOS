package ar.ricefish.bridge;
import android.Manifest;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.*;
import android.os.Build;
final class ConnectivityStatus {
    static String wifi(Context c){
        try{ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);Network n=cm.getActiveNetwork();NetworkCapabilities caps=n==null?null:cm.getNetworkCapabilities(n);
            if(caps==null)return "Sin red activa";
            return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?"Wi-Fi conectado":"Otra red activa";
        }catch(SecurityException|NullPointerException e){return "Red desconocida";}
    }
    static String bluetooth(Context c){
        if(Build.VERSION.SDK_INT>=31&&c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)return "Permiso Bluetooth pendiente";
        try{var manager=c.getSystemService(BluetoothManager.class);var a=manager==null?null:manager.getAdapter();return a==null?"Bluetooth no disponible":a.isEnabled()?"Bluetooth activado":"Bluetooth desactivado";}
        catch(SecurityException e){return "Bluetooth desconocido";}
    }
}
