import ar.ricefish.bridge.MediaFrames;
import java.util.Arrays;
public class MediaFramesTest {
 public static void main(String[] args){
  MediaFrames f=new MediaFrames();
  if(f.accept(new byte[]{0,0,65})!=null)throw new AssertionError();
  if(!Arrays.equals(f.accept(new byte[]{2,1,66}),new byte[]{65,66}))throw new AssertionError();
  try{f.accept(new byte[]{2,2,66});throw new AssertionError();}catch(IllegalArgumentException expected){}
  f.accept(new byte[]{0,0,65});
  try{f.accept(new byte[]{1,2,66});throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("Media frame sequence: OK");
 }
}
