package ar.ricefish.bridge;
/** Explicit category labels for ANCS; no call audio or automatic call actions. */
public final class NotificationPolicy {
    private NotificationPolicy(){}
    public static boolean incomingCall(int category){return category==1;}
    public static boolean missedCall(int category){return category==2;}
}
