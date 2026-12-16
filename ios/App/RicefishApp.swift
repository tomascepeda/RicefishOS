import SwiftUI
import HealthKit
import UniformTypeIdentifiers

@main struct RicefishApp: App {
    var body: some Scene { WindowGroup { ContentView() } }
}
struct ContentView: View {
    @StateObject private var transfer=StepTransfer()
    @StateObject private var music=MusicShare()
    @State private var session: StepSession?
    @State private var importing=false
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
                    Toggle("Guardar próxima sesión BLE automáticamente",isOn:$autoSaveNext).disabled(saving)
                    Text("Solo una sesión, con el iPhone abierto y tu selección explícita del reloj.").font(.caption)
                    Button("Buscar reloj por Bluetooth") { autoSaveRequested=false;transfer.scan() }.disabled(saving)
                    ForEach(transfer.watches) { watch in
                        Button(watch.name) { autoSaveRequested=autoSaveNext;autoSaveNext=false;transfer.connect(watch) }.disabled(saving)
                    }
                    Text(transfer.status).font(.footnote)
                    Button("Cancelar búsqueda") { autoSaveRequested=false;transfer.stop() }
                    Button("Importar sesión JSON") { autoSaveRequested=false;transfer.stop();importing=true }.disabled(saving)
                    if let s=session {
                        Text("\(s.steps) pasos")
                        Text(Date(timeIntervalSince1970:Double(s.start)),style:.date)
                        Text("Duración: \((s.end-s.start)/60) min")
                        Button("Guardar en Apple Salud") { Task { await save(s) } }.disabled(saving)
                        Button("Descartar",role:.destructive) { session=nil }.disabled(saving)
                    }
                    Text(status).font(.footnote)
                }
                Section("Música") {
                    Text("Comparte la pista actual de Apple Music con el reloj. No incluye Spotify ni otras apps.").font(.caption)
                    Button("Compartir música") { music.prepare() }.disabled(saving)
                    ForEach(music.watches) { watch in Button(watch.name) { music.send(watch) } }
                    Text(music.status).font(.footnote)
                    Button("Cancelar música") { music.stop() }
                }
                Section("Privacidad") {
                    Text("Transferencia local por Bluetooth o archivo; no hay servidor ni sincronización en segundo plano. No importes una sesión que ya registraste con otra app.")
                }
            }.navigationTitle("RicefishOS")
        }.onReceive(transfer.$received) { value in
            if let value=value,!saving {
                session=value;status="Revisá la sesión antes de guardarla."
                let shouldSave=autoSaveRequested && scenePhase == .active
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
                session=try StepSession.decode(Data(contentsOf:url))
                status="Revisá la sesión antes de guardarla."
            } catch { status="Archivo no válido o no accesible." }
        }
    }
    @MainActor private func save(_ s:StepSession) async {
        guard !saving else { return }
        saving=true; defer { saving=false }
        do {
            try s.validate()
            guard HKHealthStore.isHealthDataAvailable(),let type=HKQuantityType.quantityType(forIdentifier:.stepCount) else {
                status="HealthKit no disponible.";return
            }
            try await store.requestAuthorization(toShare:[type],read:[])
            guard store.authorizationStatus(for:type) == .sharingAuthorized else { status="Permiso de escritura no concedido.";return }
            let sample=HKQuantitySample(type:type,quantity:HKQuantity(unit:.count(),doubleValue:Double(s.steps)),
                start:Date(timeIntervalSince1970:Double(s.start)),end:Date(timeIntervalSince1970:Double(s.end)),
                metadata:[HKMetadataKeySyncIdentifier:s.id.uuidString,HKMetadataKeySyncVersion:1])
            try await store.save(sample)
            session=nil;status="Sesión guardada en Apple Salud."
        } catch { status="No se pudo guardar la sesión. Revisá los permisos." }
    }
}
