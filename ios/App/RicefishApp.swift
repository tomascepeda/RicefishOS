import SwiftUI
import HealthKit
import UniformTypeIdentifiers

@main struct RicefishApp: App {
    var body: some Scene { WindowGroup { ContentView() } }
}
struct ContentView: View {
    @StateObject private var transfer=StepTransfer()
    @StateObject private var music=MusicShare()
    @State private var session: HealthRecord?
    @State private var importing=false
    @State private var phoneTools=false
    @State private var saving=false
    @State private var autoSaveNext=false
    @State private var autoSaveRequested=false
    @Environment(\.scenePhase) private var scenePhase
    @State private var status="Seleccioná una sesión exportada desde el reloj."
    private let store=HKHealthStore()
    var body: some View {
        NavigationStack {
            Form {
                Section("Actividad") {
                    Toggle("Guardar próxima sesión de solo pasos automáticamente",isOn:$autoSaveNext).disabled(saving)
                    Text("Solo pasos, una sesión, con el iPhone abierto. Pulso y entrenamientos requieren confirmación.").font(.caption)
                    Button("Buscar reloj por Bluetooth") { autoSaveRequested=false;music.stop();transfer.scan() }.disabled(saving)
                    ForEach(transfer.watches) { watch in
                        Button(watch.name) { autoSaveRequested=autoSaveNext;autoSaveNext=false;transfer.connect(watch) }.disabled(saving)
                    }
                    Text(transfer.status).font(.footnote)
                    Button("Cancelar búsqueda") { autoSaveRequested=false;autoSaveNext=false;transfer.stop() }
                    Button("Importar sesión JSON") { autoSaveRequested=false;transfer.stop();importing=true }.disabled(saving)
                    if let s=session {
                        switch s {
                        case .steps(let steps):
                            Text("\(steps.steps) pasos")
                            Text(Date(timeIntervalSince1970:Double(steps.start)),style:.date)
                            Text("Duración activa: \(steps.duration/60) min")
                            if let avg=steps.heartAverage, let lo=steps.heartMin, let hi=steps.heartMax { Text("Pulso: \(avg) lpm promedio (\(lo)–\(hi))").font(.caption); Text("Resumen del reloj; no se importan muestras de pulso del entrenamiento.").font(.caption) }
                            if let kcal=steps.estimatedActiveKcal { Text("Energía activa estimada: \(kcal) kcal").font(.caption); Text("Estimación de referencia, no se escribe como energía en Apple Salud.").font(.caption) }
                            if let distance=steps.distanceMeters { Text(String(format:"Distancia GPS: %.2f km",Double(distance)/1000)) }
                            if let kind=steps.workout { Text(kind == "walking" ? "Caminata" : kind == "running" ? "Carrera" : "Otro entrenamiento") }
                        case .heart(let reading):
                            Text("\(reading.bpm) lpm")
                            Text(Date(timeIntervalSince1970:Double(reading.time)),style:.date)
                            Text("Lectura individual del reloj").font(.caption)
                        }
                        Button("Guardar en Apple Salud") { Task { await save(s) } }.disabled(saving)
                        Button("Descartar",role:.destructive) { session=nil }.disabled(saving)
                    }
                    Text(status).font(.footnote)
                }
                Section("Música") {
                    Text("Comparte la pista actual de Apple Music con el reloj. No incluye Spotify ni otras apps.").font(.caption)
                    Button("Compartir música") { autoSaveRequested=false;transfer.stop();music.prepare() }.disabled(saving)
                    ForEach(music.watches) { watch in Button(watch.name) { music.send(watch) } }
                    Text(music.status).font(.footnote)
                    Button("Cancelar música") { music.stop() }
                }
                Section("Herramientas iPhone") {
                    Button("Abrir herramientas") { autoSaveRequested=false;autoSaveNext=false;transfer.stop();music.stop();phoneTools=true }.disabled(saving)
                    Text("Buscar teléfono, cámara y compartir contactos o eventos seleccionados.").font(.caption)
                }
                Section("Privacidad") {
                    Text("Transferencia local por Bluetooth o archivo; no hay servidor ni sincronización en segundo plano. No importes una sesión que ya registraste con otra app.")
                }
            }.navigationTitle("RicefishOS")
        }.sheet(isPresented:$phoneTools){PhoneToolsView()}.onReceive(transfer.$received) { value in
            if let value=value,!saving {
                session=value;status="Revisá la sesión antes de guardarla."
                let shouldSave=autoSaveRequested && scenePhase == .active && isPlainSteps(value)
                autoSaveRequested=false
                if shouldSave { Task { await save(value) } }
            }
        }.onChange(of:scenePhase) { phase in
            if phase == .background { music.stop() }
            if phase != .active { autoSaveRequested=false;autoSaveNext=false;transfer.stop() }
        }.onDisappear { autoSaveRequested=false;transfer.stop();music.stop() }.fileImporter(isPresented:$importing,allowedContentTypes:[.json]) { result in
            session=nil
            do {
                let url=try result.get()
                let access=url.startAccessingSecurityScopedResource()
                defer { if access { url.stopAccessingSecurityScopedResource() } }
                let size=try url.resourceValues(forKeys:[.fileSizeKey]).fileSize ?? 0
                guard size>0 && size<=4096 else { throw StepSession.ValidationError.invalidSession }
                session=try HealthRecord.decode(Data(contentsOf:url))
                status="Revisá la sesión antes de guardarla."
            } catch { status="Archivo no válido o no accesible." }
        }
    }
    private func isPlainSteps(_ record:HealthRecord)->Bool {
        if case .steps(let value)=record {return value.workout == nil && value.heartSamples == nil}
        return false
    }
    @MainActor private func save(_ record:HealthRecord) async {
        guard !saving else {return}
        saving=true;defer {saving=false}
        do {
            guard HKHealthStore.isHealthDataAvailable() else {status="HealthKit no disponible.";return}
            var objects=[HKObject]()
            var types=Set<HKSampleType>()
            switch record {
            case .steps(let s):
                try s.validate()
                guard let type=HKQuantityType.quantityType(forIdentifier:.stepCount) else {return}
                let start=Date(timeIntervalSince1970:Double(s.start)),end=Date(timeIntervalSince1970:Double(s.end))
                let metadata:[String:Any]=[HKMetadataKeySyncIdentifier:s.id.uuidString,HKMetadataKeySyncVersion:1]
                objects.append(HKQuantitySample(type:type,quantity:HKQuantity(unit:.count(),doubleValue:Double(s.steps)),start:start,end:end,metadata:metadata))
                types.insert(type)
                if let kind=s.workout {
                    let activity:HKWorkoutActivityType=kind == "walking" ? .walking : kind == "running" ? .running : .other
                    let distance=s.distanceMeters.map { HKQuantity(unit:.meter(),doubleValue:Double($0)) }
                    let workout=HKWorkout(activityType:activity,start:start,end:end,duration:Double(s.duration),totalEnergyBurned:nil,totalDistance:distance,metadata:[HKMetadataKeySyncIdentifier:s.id.uuidString+"-workout",HKMetadataKeySyncVersion:1])
                    objects.append(workout);types.insert(HKObjectType.workoutType())
                    if let distance=distance,let distanceType=HKQuantityType.quantityType(forIdentifier:.distanceWalkingRunning) {
                        objects.append(HKQuantitySample(type:distanceType,quantity:distance,start:start,end:end,metadata:[HKMetadataKeySyncIdentifier:s.id.uuidString+"-distance",HKMetadataKeySyncVersion:1]))
                        types.insert(distanceType)
                    }
                }
            case .heart(let s):
                try s.validate()
                guard let type=HKQuantityType.quantityType(forIdentifier:.heartRate) else {return}
                let time=Date(timeIntervalSince1970:Double(s.time))
                let unit=HKUnit.count().unitDivided(by:HKUnit.minute())
                objects.append(HKQuantitySample(type:type,quantity:HKQuantity(unit:unit,doubleValue:Double(s.bpm)),start:time,end:time,metadata:[HKMetadataKeySyncIdentifier:s.id.uuidString,HKMetadataKeySyncVersion:1]))
                types.insert(type)
            }
            try await store.requestAuthorization(toShare:types,read:[])
            guard types.allSatisfy({store.authorizationStatus(for:$0) == .sharingAuthorized}) else {status="Permiso de escritura no concedido.";return}
            try await store.save(objects)
            session=nil;status="Registro guardado en Apple Salud."
        } catch {status="No se pudo guardar el registro. Revisá los permisos."}
    }
}
