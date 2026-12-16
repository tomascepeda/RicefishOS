import SwiftUI
import HealthKit
import UniformTypeIdentifiers

@main struct RicefishApp: App {
    var body: some Scene { WindowGroup { ContentView() } }
}
struct ContentView: View {
    @StateObject private var transfer=StepTransfer()
    @StateObject private var music=MusicShare()
    @StateObject private var batch=BatchHealthSync()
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
                    Button("Buscar reloj por Bluetooth") { autoSaveRequested=false;batch.stop();music.stop();transfer.scan() }.disabled(saving)
                    ForEach(transfer.watches) { watch in
                        Button(watch.name) { autoSaveRequested=autoSaveNext;autoSaveNext=false;transfer.connect(watch) }.disabled(saving)
                    }
                    Text(transfer.status).font(.footnote)
                    Button("Cancelar búsqueda") { autoSaveRequested=false;autoSaveNext=false;transfer.stop() }
                    Button("Importar sesión JSON") { autoSaveRequested=false;batch.stop();transfer.stop();importing=true }.disabled(saving)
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
                        case .interval(let interval):
                            Text(interval.kind=="sleep" ? "Sueño estimado por Wear OS" : interval.workout=="cycling" ? "Ciclismo" : "Fuerza")
                            Text(Date(timeIntervalSince1970:Double(interval.start)),style:.date)
                            Text("Duración: \(interval.duration/60) min")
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
                Section("Sincronizar historial") {
                    Text("Importa hasta diez registros pendientes aprobados en el reloj. Los originales se conservan y los identificadores de sincronización evitan duplicados de RicefishOS. No se sincroniza con la app cerrada.").font(.caption)
                    Button("Autorizar y buscar reloj") { autoSaveRequested=false;autoSaveNext=false;transfer.stop();music.stop();batch.prepare() }.disabled(saving || batch.preparing || batch.active)
                    ForEach(batch.watches){watch in Button(watch.name){batch.connect(watch)}}
                    Text(batch.status).font(.footnote)
                    Button("Detener sincronización"){batch.stop()}
                }
                Section("Música") {
                    Text("Comparte la pista actual de Apple Music con el reloj. No incluye Spotify ni otras apps.").font(.caption)
                    Button("Compartir música") { autoSaveRequested=false;batch.stop();transfer.stop();music.prepare() }.disabled(saving)
                    ForEach(music.watches) { watch in Button(watch.name) { music.send(watch) } }
                    Text(music.status).font(.footnote)
                    Button("Cancelar música") { music.stop() }
                }
                Section("Herramientas iPhone") {
                    Button("Abrir herramientas") { autoSaveRequested=false;autoSaveNext=false;batch.stop();transfer.stop();music.stop();phoneTools=true }.disabled(saving)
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
            if phase == .background { music.stop();batch.stop() }
            if phase != .active { autoSaveRequested=false;autoSaveNext=false;transfer.stop() }
        }.onDisappear { autoSaveRequested=false;transfer.stop();music.stop();batch.stop() }.fileImporter(isPresented:$importing,allowedContentTypes:[.json]) { result in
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
            try await HealthWriter.write(record,store:store,requestPermission:true)
            session=nil;status="Registro guardado en Apple Salud."
        } catch {status="No se pudo guardar el registro. Revisá los permisos."}
    }
}
