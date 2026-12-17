package ar.ricefish.bridge;

/** Session-scoped commands: one outstanding request, no repeated execution after polling. */
public final class PhoneProtocol {
    private int seq,kind;
    private long deadline;
    public boolean request(int command,long now){
        if(command<1||command>2||pending(now)||seq>=255)return false;
        seq++;kind=command;deadline=now+15000;return true;
    }
    public boolean pending(long now){if(kind!=0&&now>=deadline)kind=0;return kind!=0;}
    public byte[] read(long now){return new byte[]{1,(byte)seq,(byte)(pending(now)?kind:0)};}
    public boolean acknowledge(int sequence,long now){if(!pending(now)||sequence!=seq)return false;kind=0;return true;}
    public void clear(){kind=0;}
}
