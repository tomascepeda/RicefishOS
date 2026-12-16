import ar.ricefish.bridge.*;
import java.util.Arrays;
public class AmsTest{
 public static void main(String[] args){
  var u=Ams.decode(new byte[]{2,2,1,65});if(u.entity()!=2||!u.truncated()||!u.value().equals("A"))throw new AssertionError();
  if(!Arrays.equals(Ams.subscribe(2),new byte[]{2,0,1,2,3})||Ams.commands(new byte[]{0,2,3,-1}).size()!=3)throw new AssertionError();
  var pos=AmsPlayback.parse("1,1.0,15.0",1000);
  if(pos.at(6000,120)!=20||pos.at(600000,120)!=120||AmsPlayback.parse("0,1,20",0).at(5000,100)!=20)throw new AssertionError();
  for(String bad:new String[]{"1,NaN,10","5,1,10","1,1,-1","1,1"})try{AmsPlayback.parse(bad,0);throw new AssertionError();}catch(IllegalArgumentException expected){}
  try{Ams.decode(new byte[]{2,4,0});throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("AMS codec and playback estimate: OK");
 }
}
