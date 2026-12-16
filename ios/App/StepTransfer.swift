import Foundation
import CoreBluetooth
import Combine

final class StepTransfer: NSObject, ObservableObject, CBCentralManagerDelegate, CBPeripheralDelegate {
    struct Watch: Identifiable {
        let id: UUID
        let name: String
        let peripheral: CBPeripheral
    }
    static let service=CBUUID(string:"FA3B9D01-9D91-4E25-A841-1937DB2BAF40")
    static let session=CBUUID(string:"FA3B9D02-9D91-4E25-A841-1937DB2BAF40")
    @Published private(set) var watches=[Watch]()
    @Published private(set) var status="Abrí Historial o Enviar pasos en el reloj."
    @Published private(set) var received:HealthRecord?
    private var central:CBCentralManager?
    private var active:CBPeripheral?
    private var timeout:DispatchWorkItem?
    private var wantsScan=false
    private var generation=0
    func scan(){
        stop();received=nil;watches=[];wantsScan=true
        scheduleTimeout()
        status="Iniciando Bluetooth…"
        central=CBCentralManager(delegate:self,queue:.main)
    }
    private func begin(){
        guard wantsScan else{return}
        status="Buscando relojes…";central?.scanForPeripherals(withServices:[Self.service])
        scheduleTimeout()
    }
    private func scheduleTimeout(){
        timeout?.cancel()
        let token=generation
        let work=DispatchWorkItem{[weak self] in guard let self=self,self.generation==token else{return};self.fail("Tiempo de espera agotado.")}
        timeout=work;DispatchQueue.main.asyncAfter(deadline:.now()+30,execute:work)
    }
    func connect(_ watch:Watch){
        guard wantsScan, watches.contains(where:{$0.id==watch.id}), central?.state == .poweredOn else{return}
        wantsScan=false;generation+=1;timeout?.cancel();central?.stopScan();watches=[];received=nil;active=watch.peripheral;status="Conectando…"
        watch.peripheral.delegate=self;central?.connect(watch.peripheral);scheduleTimeout()
    }
    func stop(){
        generation+=1;wantsScan=false;timeout?.cancel();timeout=nil;central?.stopScan();watches=[]
        if let p=active{active=nil;p.delegate=nil;central?.cancelPeripheralConnection(p)}
        central?.delegate=nil;central=nil
    }
    private func fail(_ reason:String){stop();status=reason}
    func centralManagerDidUpdateState(_ central:CBCentralManager){
        guard self.central === central else{return}
        if central.state == .poweredOn {begin()}
        else if central.state != .unknown && central.state != .resetting {fail("Bluetooth no disponible o permiso denegado.")}
    }
    func centralManager(_ central:CBCentralManager,didDiscover p:CBPeripheral,advertisementData:[String:Any],rssi:NSNumber){
        guard self.central === central,wantsScan,!watches.contains(where:{$0.id==p.identifier}) else{return}
        watches.append(Watch(id:p.identifier,name:p.name ?? "RicefishOS",peripheral:p))
    }
    func centralManager(_ central:CBCentralManager,didConnect p:CBPeripheral){
        guard self.central === central,active===p else{central.cancelPeripheralConnection(p);return};p.discoverServices([Self.service])
    }
    func centralManager(_ central:CBCentralManager,didFailToConnect p:CBPeripheral,error:Error?){if self.central === central,active===p{fail("No se pudo conectar.")}}
    func centralManager(_ central:CBCentralManager,didDisconnectPeripheral p:CBPeripheral,error:Error?){if self.central === central,active===p{fail("Reloj desconectado.")}}
    func peripheral(_ p:CBPeripheral,didDiscoverServices error:Error?){
        guard active===p else{return}
        guard error==nil,let service=p.services?.first(where:{$0.uuid==Self.service}) else{fail("Servicio no disponible.");return}
        p.discoverCharacteristics([Self.session],for:service)
    }
    func peripheral(_ p:CBPeripheral,didDiscoverCharacteristicsFor s:CBService,error:Error?){
        guard active===p else{return}
        guard error==nil,let c=s.characteristics?.first(where:{$0.uuid==Self.session}) else{fail("Sesión no disponible.");return}
        p.readValue(for:c)
    }
    func peripheral(_ p:CBPeripheral,didUpdateValueFor c:CBCharacteristic,error:Error?){
        guard active===p,c.uuid==Self.session else{return}
        do{
            guard error==nil,let bytes=c.value else{throw StepSession.ValidationError.invalidSession}
            received=try HealthRecord.decode(bytes);stop();status="Sesión recibida. Revisala antes de guardar."
        }catch{fail("Transferencia rechazada o sesión inválida. Confirmá el vínculo en el reloj.")}
    }
}
