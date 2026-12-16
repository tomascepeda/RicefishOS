import Foundation
import CoreBluetooth
import HealthKit
import Combine
import UIKit

final class BatchHealthSync:NSObject,ObservableObject,CBCentralManagerDelegate,CBPeripheralDelegate {
    struct Watch:Identifiable {let id:UUID;let name:String;let peripheral:CBPeripheral}
    private static let service=CBUUID(string:"FA3B9D31-9D91-4E25-A841-1937DB2BAF40")
    private static let record=CBUUID(string:"FA3B9D32-9D91-4E25-A841-1937DB2BAF40")
    private static let receipt=CBUUID(string:"FA3B9D33-9D91-4E25-A841-1937DB2BAF40")
    @Published private(set) var watches=[Watch]()
    @Published private(set) var status="Abrí Historial → Sincronizar Salud en el reloj."
    @Published private(set) var preparing=false
    @Published private(set) var active=false
    private let store=HKHealthStore()
    private var central:CBCentralManager?,peer:CBPeripheral?,recordChar:CBCharacteristic?,receiptChar:CBCharacteristic?
    private var scanning=false,reading=false,writing=false
    private var deadline:DispatchWorkItem?,generation=0,count=0
    private var seen=Set<UUID>()
    func prepare(){
        stop();guard HKHealthStore.isHealthDataAvailable() else{status="Apple Salud no disponible.";return}
        preparing=true;status="Solicitando permisos de escritura…";let g=generation
        Task { @MainActor in
            do{
                let types=HealthWriter.allTypes()
                try await store.requestAuthorization(toShare:types,read:[])
                guard generation==g else{return}
                preparing=false
                guard UIApplication.shared.applicationState == .active,types.contains(where:{store.authorizationStatus(for:$0) == .sharingAuthorized}) else{status="Autorizá los tipos de registros que quieras importar.";return}
                active=true;scanning=true;status="Buscando reloj…";central=CBCentralManager(delegate:self,queue:.main);arm(30)
            }catch{if generation==g{fail("No se pudo autorizar Apple Salud.")}}
        }
    }
    private func arm(_ seconds:Double){
        deadline?.cancel();let g=generation
        let work=DispatchWorkItem{[weak self] in guard let self=self,self.generation==g else{return};self.fail("Tiempo agotado. Los registros ya guardados se conservan.")}
        deadline=work;DispatchQueue.main.asyncAfter(deadline:.now()+seconds,execute:work)
    }
    func connect(_ watch:Watch){
        guard scanning,watches.contains(where:{$0.id==watch.id}) else{return}
        scanning=false;central?.stopScan();watches=[];peer=watch.peripheral;peer?.delegate=self;central?.connect(watch.peripheral);status="Conectando…";arm(30)
    }
    func stop(){
        generation+=1;deadline?.cancel();deadline=nil;central?.stopScan()
        if let p=peer{p.delegate=nil;central?.cancelPeripheralConnection(p)}
        central?.delegate=nil;central=nil;peer=nil;recordChar=nil;receiptChar=nil
        preparing=false;active=false;scanning=false;reading=false;writing=false;watches=[];count=0;seen=[]
    }
    private func fail(_ reason:String){let saved=count;stop();status=reason+" Confirmados: "+String(saved)}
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
        guard p===peer else{return};guard error==nil,let s=p.services?.first(where:{$0.uuid==Self.service}) else{fail("Servicio no disponible.");return}
        p.discoverCharacteristics([Self.record,Self.receipt],for:s)
    }
    func peripheral(_ p:CBPeripheral,didDiscoverCharacteristicsFor s:CBService,error:Error?){
        guard p===peer else{return}
        guard error==nil,let r=s.characteristics?.first(where:{$0.uuid==Self.record}),r.properties.contains(.read),
              let w=s.characteristics?.first(where:{$0.uuid==Self.receipt}),w.properties.contains(.write) else{fail("Canal no disponible.");return}
        recordChar=r;receiptChar=w;read()
    }
    private func read(){guard active,let p=peer,let c=recordChar else{return};reading=true;arm(30);p.readValue(for:c)}
    func peripheral(_ p:CBPeripheral,didUpdateValueFor c:CBCharacteristic,error:Error?){
        guard p===peer,c.uuid==Self.record,reading else{return};reading=false
        guard error==nil,let data=c.value else{fail("Lectura rechazada.");return}
        if data.isEmpty{let n=count;stop();status="Lote completado: "+String(n)+" registros confirmados.";return}
        do{
            guard count<10,data.count<=512 else{throw StepSession.ValidationError.invalidSession}
            let record=try HealthRecord.decode(data)
            let id:UUID;switch record{case .steps(let s):id=s.id;case .heart(let s):id=s.id;case .interval(let s):id=s.id}
            guard seen.insert(id).inserted else{throw StepSession.ValidationError.invalidSession}
            let g=generation;status="Guardando registro "+String(count+1)+"…";arm(40)
            Task { @MainActor in
                do{
                    guard generation==g,UIApplication.shared.applicationState == .active else{return}
                    try await HealthWriter.write(record,store:store,requestPermission:false)
                    guard generation==g,active,let p=peer,let c=receiptChar else{return}
                    var uuid=id.uuid;let receipt=withUnsafeBytes(of:&uuid){Data($0)}
                    writing=true;arm(20);p.writeValue(receipt,for:c,type:.withResponse)
                }catch{if generation==g{fail("Registro no guardado; revisá permisos o datos.")}}
            }
        }catch{fail("Registro inválido o repetido en el lote.")}
    }
    func peripheral(_ p:CBPeripheral,didWriteValueFor c:CBCharacteristic,error:Error?){
        guard p===peer,c.uuid==Self.receipt,writing else{return};writing=false
        guard error==nil else{fail("Guardado realizado pero recibo no confirmado; se puede reintentar.");return}
        count+=1;status="Confirmados: "+String(count);read()
    }
}
