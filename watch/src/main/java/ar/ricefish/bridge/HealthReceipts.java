package ar.ricefish.bridge;
import android.content.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** Local bounded receipt ledger for a single selected bonded recipient. */
final class HealthReceipts {
    private final SharedPreferences p;
    private final String peer;
    HealthReceipts(Context c,String address){p=c.getSharedPreferences("health_receipts",Context.MODE_PRIVATE);peer=UUID.nameUUIDFromBytes(address.getBytes(StandardCharsets.UTF_8)).toString();}
    Set<String> sent(){return peer.equals(p.getString("peer",""))?new HashSet<>(p.getStringSet("sent",Collections.emptySet())):new HashSet<>();}
    void confirm(String id,Set<String> current){
        Set<String> sent=sent();sent.retainAll(current);if(current.contains(id))sent.add(id);
        p.edit().putString("peer",peer).putStringSet("sent",sent).apply();
    }
    void reset(){if(peer.equals(p.getString("peer","")))p.edit().clear().apply();}
}
