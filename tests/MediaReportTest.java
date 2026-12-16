import ar.ricefish.bridge.MediaReport;
public class MediaReportTest {
    public static void main(String[] args){
        for(var key:MediaReport.Button.values())if(MediaReport.press(key)[0]!=(1<<key.ordinal()))throw new AssertionError(key);
        if(MediaReport.release()[0]!=0)throw new AssertionError("release");
        byte[] d=MediaReport.descriptor();d[0]=0;
        if(MediaReport.descriptor()[0]!=5||MediaReport.ID!=1)throw new AssertionError("descriptor");
        System.out.println("Media consumer reports: OK");
    }
}
