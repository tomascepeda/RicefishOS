import ar.ricefish.bridge.PhoneProtocol;
public class PhoneProtocolTest {
 public static void main(String[] args){
  var p=new PhoneProtocol();
  if(!p.request(1,0)||p.request(2,100)||p.read(100)[2]!=1||p.acknowledge(2,100)||!p.acknowledge(1,200)||p.read(201)[2]!=0)throw new AssertionError();
  if(!p.request(2,300)||p.pending(15300)||p.acknowledge(2,15300))throw new AssertionError();
  if(!p.request(2,16000)||p.read(16000)[1]!=3)throw new AssertionError();
  p.clear();if(p.pending(17000))throw new AssertionError();
  System.out.println("Phone protocol: OK");
 }
}
