package ar.ricefish.bridge;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.UUID;

/** ANCS Notification Source, as specified by Apple. No transport assumptions. */
public final class Ancs {
    public static final UUID SERVICE = UUID.fromString("7905f431-b5ce-4e99-a40f-4b1e122d00d0");
    public static final UUID NOTIFICATION = UUID.fromString("9fbf120d-6301-42d9-8c58-25e699a21dbd");
    public static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    public static final UUID CONTROL = UUID.fromString("69d1d8f3-45e1-49a8-9821-9bbdfdaad9d9");
    public static final UUID DATA = UUID.fromString("22eac6e9-24d6-4bb5-be44-b36ace7c7bfb");
    private Ancs() {}
    public record Event(int type, int flags, int category, int count, long uid) {}
    public static Event parse(byte[] bytes) {
        if (bytes == null || bytes.length != 8) throw new IllegalArgumentException("Expected 8 bytes");
        ByteBuffer b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int type = Byte.toUnsignedInt(b.get());
        int flags = Byte.toUnsignedInt(b.get());
        int category = Byte.toUnsignedInt(b.get());
        int count = Byte.toUnsignedInt(b.get());
        return new Event(type, flags, category, count, Integer.toUnsignedLong(b.getInt()));
    }
    public static String category(int c) {
        return switch (c) { case 1 -> "Llamada entrante"; case 2 -> "Llamada perdida"; case 3 -> "Buzón de voz";
            case 4 -> "Social"; case 5 -> "Calendario"; case 6 -> "Correo"; case 7 -> "Noticias";
            case 8 -> "Salud"; case 9 -> "Negocios"; case 10 -> "Ubicación"; case 11 -> "Entretenimiento"; default -> "Otra"; };
    }
}
