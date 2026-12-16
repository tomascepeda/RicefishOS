package ar.ricefish.bridge;

/** HID consumer-only input report: five allow-listed buttons and three padding bits. */
public final class MediaReport {
    public static final int ID=1;
    public enum Button { PLAY_PAUSE, NEXT, PREVIOUS, VOLUME_UP, VOLUME_DOWN }
    private static final byte[] DESCRIPTOR={
        0x05,0x0c,0x09,0x01,(byte)0xa1,0x01,(byte)0x85,0x01,
        0x15,0x00,0x25,0x01,0x09,(byte)0xcd,0x09,(byte)0xb5,0x09,(byte)0xb6,0x09,(byte)0xe9,0x09,(byte)0xea,
        0x75,0x01,(byte)0x95,0x05,(byte)0x81,0x02,0x75,0x03,(byte)0x95,0x01,(byte)0x81,0x03,(byte)0xc0
    };
    private MediaReport(){}
    public static byte[] descriptor(){return DESCRIPTOR.clone();}
    public static byte[] press(Button button){return new byte[]{(byte)(1<<button.ordinal())};}
    public static byte[] release(){return new byte[]{0};}
}
