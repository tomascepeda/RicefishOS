import Foundation
import CoreBluetooth
import MediaPlayer
import Combine

final class MusicShare: NSObject, ObservableObject, CBCentralManagerDelegate, CBPeripheralDelegate {
    struct Watch: Identifiable {
        let id: UUID
        let name: String
        let peripheral: CBPeripheral
    }
    private static let service=CBUUID(string:"FA3B9D11-9D91-4E25-A841-1937DB2BAF40")
    private static let data=CBUUID(string:"FA3B9D12-9D91-4E25-A841-1937DB2BAF40")
    @Published private(set) var watches=[Watch]()
    @Published private(set) var status="Abrí Recibir música en el reloj."
    private var central:CBCentralManager?
    private var peer:CBPeripheral?
    private var frames=[Data]()
    private var index=0
    private var scanning=false
    private var deadline:DispatchWorkItem?
    private var generation=0
    func prepare(){
        stop();watches=[];let token=generation
        MPMediaLibrary.requestAuthorization { [weak self] permission in
            DispatchQueue.main.async {
                guard let self=self,self.generation==token else{return}
                guard permission == .authorized else{self.status="Permiso de Música no concedido.";return}
                guard let item=MPMusicPlayerController.systemMusicPlayer.nowPlayingItem,let title=item.title,!title.isEmpty else{self.status="Apple Music no informa una pista.";return}
                do {
                    self.frames=try MusicFrames.encode(title:title,artist:item.artist ?? "")
                    self.scanning=true
                    if self.central==nil{self.central=CBCentralManager(delegate:self,queue:.main)}
                    else if self.central?.state == .poweredOn {self.begin()}
                    else { self.status="Esperando Bluetooth…"; self.arm() }
                }catch{self.status="Metadatos no disponibles."}
            }
        }
    }
    private func begin(){
        guard scanning else{return}
        status="Elegí el reloj";central?.scanForPeripherals(withServices:[Self.service]);arm()
    }
    private func arm(){
        deadline?.cancel();let token=generation
        let work=DispatchWorkItem{[weak self] in guard let self=self,self.generation==token else{return};self.fail("Tiempo de espera agotado.")}
        deadline=work;DispatchQueue.main.asyncAfter(deadline:.now()+30,execute:work)
    }
    func send(_ watch:Watch){
        guard scanning,!frames.isEmpty else{return}
        scanning=false;central?.stopScan();peer=watch.peripheral;index=0
        watch.peripheral.delegate=self;central?.connect(watch.peripheral);status="Conectando…";arm()
    }
    func stop(){
        generation+=1;scanning=false;deadline?.cancel();deadline=nil;central?.stopScan()
        if let p=peer{peer=nil;central?.cancelPeripheralConnection(p)}
        frames=[];index=0;watches=[]
    }
    private func fail(_ reason:String){stop();status=reason}
    func centralManagerDidUpdateState(_ central:CBCentralManager){
        if central.state == .poweredOn {begin()}
        else if central.state != .unknown && central.state != .resetting {fail("Bluetooth no disponible.")}
    }
    func centralManager(_ central:CBCentralManager,didDiscover p:CBPeripheral,advertisementData:[String:Any],rssi:NSNumber){
        guard scanning,!watches.contains(where:{$0.id==p.identifier}) else{return}
        watches.append(Watch(id:p.identifier,name:p.name ?? "RicefishOS",peripheral:p))
    }
    func centralManager(_ central:CBCentralManager,didConnect p:CBPeripheral){
        guard peer===p else{central.cancelPeripheralConnection(p);return};p.discoverServices([Self.service])
    }
    func centralManager(_ central:CBCentralManager,didFailToConnect p:CBPeripheral,error:Error?){if peer===p{fail("No se pudo conectar.")}}
    func centralManager(_ central:CBCentralManager,didDisconnectPeripheral p:CBPeripheral,error:Error?){if peer===p{fail("Reloj desconectado.")}}
    func peripheral(_ p:CBPeripheral,didDiscoverServices error:Error?){
        guard peer===p else{return}
        guard error==nil,let s=p.services?.first(where:{$0.uuid==Self.service}) else{fail("Servicio no disponible.");return}
        p.discoverCharacteristics([Self.data],for:s)
    }
    func peripheral(_ p:CBPeripheral,didDiscoverCharacteristicsFor s:CBService,error:Error?){
        guard peer===p else{return}
        guard error==nil,let c=s.characteristics?.first(where:{$0.uuid==Self.data}),c.properties.contains(.write) else{fail("Receptor no disponible.");return}
        write(p,c)
    }
    private func write(_ p:CBPeripheral,_ c:CBCharacteristic){
        guard index<frames.count else{fail("Secuencia inválida.");return}
        p.writeValue(frames[index],for:c,type:.withResponse)
    }
    func peripheral(_ p:CBPeripheral,didWriteValueFor c:CBCharacteristic,error:Error?){
        guard peer===p,c.uuid==Self.data else{return}
        guard error==nil else{fail("Envío rechazado; verificá el vínculo.");return}
        index+=1
        if index==frames.count{stop();status="Pista enviada."}else{write(p,c)}
    }
}
