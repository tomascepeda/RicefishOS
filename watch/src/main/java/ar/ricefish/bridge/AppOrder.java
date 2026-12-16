package ar.ricefish.bridge;
import java.util.*;
/** Stable IDs; stale apps are dropped, new apps appended, duplicate IDs ignored. */
public final class AppOrder {
    private AppOrder(){}
    public static List<String> reconcile(List<String> saved,List<String> available){
        Set<String> known=new LinkedHashSet<>(available);List<String> out=new ArrayList<>();
        for(String id:saved)if(known.remove(id))out.add(id);
        out.addAll(known);return out;
    }
    public static List<String> move(List<String> order,String id,int delta){
        List<String> out=new ArrayList<>(order);int i=out.indexOf(id);
        if(i<0)return out;int j=(int)Math.max(0,Math.min(out.size()-1,(long)i+delta));
        Collections.swap(out,i,j);return out;
    }
    public static List<String> favorites(List<String> order,Set<String> selected,int limit){
        List<String> out=new ArrayList<>();
        for(String id:new LinkedHashSet<>(order))if(selected.contains(id)&&out.size()<Math.max(0,limit))out.add(id);
        return out;
    }
}
