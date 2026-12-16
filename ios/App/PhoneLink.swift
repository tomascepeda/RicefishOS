import Foundation
import CoreBluetooth
import Combine
import AVFoundation
import UIKit

final class PhoneLink:NSObject,ObservableObject,CBCentralManagerDelegate,CBPeripheralDelegate {
    struct Watch:Identifiable {let id:UUID;let name:String;let peripheral:CBPeripheral}
    private static let service=CBUUID(string:"FA3B9D21-9D91-4E25-A841-1937DB2BAF40")
    private static let command=CBUUID(string:"FA3B9D22-9D91-4E25-A841-1937DB2BAF40")
    private static let data=CBUUID(string:"FA3B9D23-9D91-4E25-A841-1937DB2BAF40")
    @Published private(set) var watches=[Watch]()
    @Published private(set) var status="Abrí Herramientas iPhone en el reloj."
    @Published private(set) var connected=false
    @Published private(set) var sending=false
    @Published var allowRing=false
    var capture:(()->Bool)?
    private var central:CBCentralManager?,peer:CBPeripheral?,readChar:CBCharacteristic?,writeChar:CBCharacteristic?
    private var scanning=false,reading=false
    private var lastSeq:UInt8=0
    private var frames=[Data](),index=0
    private var timer:Timer?,deadline:DispatchWorkItem?,ioDeadline:DispatchWorkItem?
    private var generation=0
    private var player:AVAudioPlayer?
    private var lastRing=Date.distantPast
    func scan(){
        stop();scanning=true;status="Buscando reloj…";central=CBCentralManager(delegate:self,queue:.main);arm(30)
    }
    private func arm(_ seconds:Double){
        deadline?.cancel();let g=generation
        let work=DispatchWorkItem{[weak self] in guard let self=self,self.generation==g else{return};self.fail("Sesión finalizada o tiempo de espera agotado.")}
        deadline=work;DispatchQueue.main.asyncAfter(deadline:.now()+seconds,execute:work)
    }
    private func armIO(){
        ioDeadline?.cancel();let g=generation
        let work=DispatchWorkItem{[weak self] in guard let self=self,self.generation==g else{return};self.fail("Sin respuesta Bluetooth.")}
        ioDeadline=work;DispatchQueue.main.asyncAfter(deadline:.now()+10,execute:work)
    }
    func connect(_ watch:Watch){
        guard scanning,watches.contains(where:{$0.id==watch.id}) else{return}
        scanning=false;central?.stopScan();watches=[];peer=watch.peripheral;peer?.delegate=self
        central?.connect(watch.peripheral);status="Conectando…";arm(30)
    }
    func stop(){
        generation+=1;deadline?.cancel();ioDeadline?.cancel();timer?.invalidate();timer=nil
        central?.stopScan();if let p=peer{p.delegate=nil;central?.cancelPeripheralConnection(p)}
        central?.delegate=nil;central=nil;peer=nil;readChar=nil;writeChar=nil
        scanning=false;connected=false;reading=false;sending=false;watches=[];frames=[];index=0;lastSeq=0
        allowRing=false;player?.stop();player=nil
    }
    private func fail(_ reason:String){stop();status=reason}
    func centralManagerDidUpdateState(_ c:CBCentralManager){
        guard c===central else{return}
        if c.state == .poweredOn,scanning{c.scanForPeripherals(withServices:[Self.service])}
        else if c.state != .unknown && c.state != .resetting && c.state != .poweredOn{fail("Bluetooth no disponible.")}
    }
    func centralManager(_ c:CBCentralManager,didDiscover p:CBPeripheral,advertisementData:[String:Any],rssi:NSNumber){
        guard c===central,scanning,!watches.contains(where:{$0.id==p.identifier}) else{return}
        watches.append(Watch(id:p.identifier,name:p.name ?? "RicefishOS",peripheral:p))
    }
    func centralManager(_ c:CBCentralManager,didConnect p:CBPeripheral){guard c===central,p===peer else{return};p.discoverServices([Self.service])}
    func centralManager(_ c:CBCentralManager,didFailToConnect p:CBPeripheral,error:Error?){if c===central,p===peer{fail("No se pudo conectar.")}}
    func centralManager(_ c:CBCentralManager,didDisconnectPeripheral p:CBPeripheral,error:Error?){if c===central,p===peer{fail("Reloj desconectado.")}}
    func peripheral(_ p:CBPeripheral,didDiscoverServices error:Error?){
        guard p===peer else{return}
        guard error==nil,let s=p.services?.first(where:{$0.uuid==Self.service}) else{fail("Servicio no disponible.");return}
        p.discoverCharacteristics([Self.command,Self.data],for:s)
    }
    func peripheral(_ p:CBPeripheral,didDiscoverCharacteristicsFor s:CBService,error:Error?){
        guard p===peer else{return}
        guard error==nil,let r=s.characteristics?.first(where:{$0.uuid==Self.command}),r.properties.contains(.read),
              let w=s.characteristics?.first(where:{$0.uuid==Self.data}),w.properties.contains(.write) else{fail("Canal no disponible.");return}
        readChar=r;writeChar=w;connected=true;status="Conectado. Habilitá las funciones que quieras usar.";arm(300)
        timer=Timer.scheduledTimer(withTimeInterval:1,repeats:true){[weak self] _ in self?.poll()};poll()
    }
    private func poll(){
        guard connected,!reading,!sending,let p=peer,let c=readChar else{return}
        reading=true;armIO();p.readValue(for:c)
    }
    func peripheral(_ p:CBPeripheral,didUpdateValueFor c:CBCharacteristic,error:Error?){
        guard p===peer,c.uuid==Self.command,reading else{return}
        reading=false;ioDeadline?.cancel()
        guard error==nil,let data=c.value else{fail("Lectura rechazada; verificá el vínculo.");return}
        guard let cmd=PhoneFrames.command(data),cmd.sequence>lastSeq else{return}
        lastSeq=cmd.sequence
        let ok=UIApplication.shared.applicationState == .active && (cmd.kind==1 ? ring() : (capture?() ?? false))
        send(["kind":"ack","seq":Int(cmd.sequence),"ok":ok])
    }
    func send(_ object:[String:Any]){
        guard connected,!sending,!reading,let p=peer,let c=writeChar else{status="Esperá a que termine la consulta Bluetooth.";return}
        do{frames=try PhoneFrames.encode(object);index=0;sending=true;write(p,c)}
        catch{status="Registro demasiado largo. Elegí otro."}
    }
    private func write(_ p:CBPeripheral,_ c:CBCharacteristic){armIO();p.writeValue(frames[index],for:c,type:.withResponse)}
    func peripheral(_ p:CBPeripheral,didWriteValueFor c:CBCharacteristic,error:Error?){
        guard p===peer,c.uuid==Self.data,sending else{return}
        ioDeadline?.cancel()
        guard error==nil else{fail("Registro rechazado (vínculo, datos o espacio).");return}
        index+=1
        if index==frames.count{sending=false;frames=[];index=0;status="Transferencia confirmada."}else{write(p,c)}
    }
    private func ring()->Bool{
        guard allowRing,UIApplication.shared.applicationState == .active,Date().timeIntervalSince(lastRing)>8 else{return false}
        do{
            let sampleRate=16000,count=sampleRate*3
            var wave=Data()
            func str(_ s:String){wave.append(contentsOf:s.utf8)}
            func u32(_ n:Int){var v=UInt32(n).littleEndian;withUnsafeBytes(of:&v){wave.append(contentsOf:$0)}}
            func u16(_ n:Int){var v=UInt16(n).littleEndian;withUnsafeBytes(of:&v){wave.append(contentsOf:$0)}}
            str("RIFF");u32(36+count*2);str("WAVEfmt ");u32(16);u16(1);u16(1);u32(sampleRate);u32(sampleRate*2);u16(2);u16(16);str("data");u32(count*2)
            for i in 0..<count{let t=Double(i)/Double(sampleRate);let sample=Int16(sin(t*2*Double.pi*(i/sampleRate%2==0 ? 660:880))*7000);var v=sample.littleEndian;withUnsafeBytes(of:&v){wave.append(contentsOf:$0)}}
            try AVAudioSession.sharedInstance().setCategory(.ambient,mode:.default,options:[])
            player=try AVAudioPlayer(data:wave);lastRing=Date();return player?.play() ?? false
        }catch{return false}
    }
}
