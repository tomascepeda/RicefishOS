import ar.ricefish.bridge.NotificationPolicy;
public class NotificationPolicyTest {
 public static void main(String[] args){
  for(int i=0;i<256;i++)if(NotificationPolicy.incomingCall(i)!=(i==1)||NotificationPolicy.missedCall(i)!=(i==2))throw new AssertionError();
  System.out.println("Notification categories: OK");
 }
}
