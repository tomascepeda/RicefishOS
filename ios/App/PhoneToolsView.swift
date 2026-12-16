import SwiftUI
import ContactsUI
import EventKit
import UIKit

struct PhoneToolsView:View {
    @StateObject private var link=PhoneLink()
    @StateObject private var camera=RemoteCamera()
    @Environment(\.scenePhase) private var phase
    @Environment(\.dismiss) private var dismiss
    @State private var picking=false
    @State private var contactName=""
    @State private var contactPhone=""
    @State private var events=[CalendarItem]()
    @State private var calendarStatus="Elegí qué evento compartir."
    @State private var calendarGeneration=0
    private let calendar=EKEventStore()
    struct CalendarItem:Identifiable {
        let id=UUID()
        let name:String
        let start:Date
        let end:Date
        let allDay:Bool
    }
    var body:some View{
        NavigationStack{
            Form{
                Section("Conexión"){
                    Button("Buscar reloj"){camera.stop();link.scan()}
                    ForEach(link.watches){watch in Button(watch.name){link.connect(watch)}}
                    Text(link.status).font(.footnote)
                    Button("Desconectar"){link.stop();camera.stop()}
                    Text("Sesión de hasta cinco minutos, con ambas apps abiertas.").font(.caption)
                }
                Section("Buscar iPhone"){
                    Toggle("Permitir sonido desde el reloj",isOn:$link.allowRing).disabled(!link.connected)
                    Text("Suena tres segundos si el volumen y el modo de audio lo permiten. No es Buscar de Apple.").font(.caption)
                }
                Section("Cámara remota"){
                    if camera.ready {
                        CameraPreview(session:camera.session).frame(height:220).clipped()
                        Button("Desactivar cámara"){camera.stop()}
                    }else{Button("Activar cámara"){camera.start()}.disabled(!link.connected)}
                    Text(camera.status).font(.caption)
                    if let data=camera.photo,let image=UIImage(data:data){
                        Image(uiImage:image).resizable().scaledToFit().frame(maxHeight:220)
                        Button("Guardar foto en Fotos"){camera.savePhoto()}
                        Button("Descartar foto",role:.destructive){camera.clear()}
                    }
                    Text("Solo cámara de RicefishOS, visible y activada manualmente.").font(.caption)
                }
                Section("Contactos"){
                    Button("Seleccionar teléfono de un contacto"){camera.stop();picking=true}.disabled(!link.connected)
                    if !contactPhone.isEmpty{
                        Text(contactName+" · "+contactPhone)
                        Button("Enviar contacto"){link.send(["kind":"contact","name":contactName,"phone":contactPhone])}.disabled(!link.connected||link.sending)
                        Button("Descartar"){contactName="";contactPhone=""}
                    }
                }
                Section("Calendario"){
                    Button("Consultar próximos siete días"){camera.stop();loadCalendar()}.disabled(!link.connected)
                    Text(calendarStatus).font(.caption)
                    ForEach(events){event in
                        VStack(alignment:.leading){
                            Text(event.name);Text(event.start,style:.date);Text(event.start,style:.time).font(.caption)
                            Button("Enviar evento"){
                                let formatter=ISO8601DateFormatter()
                                link.send(["kind":"event","name":event.name,"start":formatter.string(from:event.start),"end":formatter.string(from:event.end),"allDay":event.allDay])
                            }.disabled(!link.connected||link.sending)
                        }
                    }
                    Button("Limpiar lista"){calendarGeneration+=1;events=[]}
                }
            }.navigationTitle("Herramientas iPhone").toolbar{ToolbarItem(placement:.cancellationAction){Button("Cerrar"){cleanup();dismiss()}}}
        }.sheet(isPresented:$picking){
            ContactPhonePicker(selected:{ name,phone in contactName=name;contactPhone=phone;picking=false },cancel:{picking=false})
        }.onAppear{link.capture={ [weak camera] in camera?.capture() ?? false }}
        .onChange(of:link.connected){connected in if !connected{camera.stop()}}
        .onChange(of:phase){value in if value == .background{cleanup()}}
        .onDisappear{cleanup()}
    }
    private func cleanup(){calendarGeneration+=1;events=[];contactName="";contactPhone="";link.stop();camera.stop();camera.clear()}
    private func loadCalendar(){
        calendarGeneration+=1;let token=calendarGeneration
        let completion:(Bool,Error?)->Void={allowed,_ in
            DispatchQueue.main.async{
                guard calendarGeneration==token else{return}
                guard allowed else{calendarStatus="Permiso de calendario no concedido.";events=[];return}
                let now=Date(),end=now.addingTimeInterval(7*86400)
                let items=calendar.events(matching:calendar.predicateForEvents(withStart:now,end:end,calendars:nil)).filter{$0.startDate>=now}.sorted{$0.startDate<$1.startDate}.prefix(20)
                events=items.map{CalendarItem(name:String(($0.title ?? "Evento").prefix(50)),start:$0.startDate,end:$0.endDate,allDay:$0.isAllDay)}
                calendarStatus=events.isEmpty ? "No hay próximos eventos.":"Seleccioná un evento. No se envían notas ni asistentes."
            }
        }
        if #available(iOS 17.0,*){calendar.requestFullAccessToEvents(completion:completion)}
        else{calendar.requestAccess(to:.event,completion:completion)}
    }
}
struct ContactPhonePicker:UIViewControllerRepresentable {
    let selected:(String,String)->Void
    let cancel:()->Void
    func makeCoordinator()->Coordinator{Coordinator(selected,cancel)}
    func makeUIViewController(context:Context)->CNContactPickerViewController{
        let picker=CNContactPickerViewController();picker.delegate=context.coordinator
        picker.displayedPropertyKeys=[CNContactPhoneNumbersKey]
        picker.predicateForEnablingContact=NSPredicate(format:"phoneNumbers.@count > 0")
        picker.predicateForSelectionOfProperty=NSPredicate(format:"key == %@",CNContactPhoneNumbersKey)
        return picker
    }
    func updateUIViewController(_ uiViewController:CNContactPickerViewController,context:Context){}
    final class Coordinator:NSObject,CNContactPickerDelegate{
        let selected:(String,String)->Void
        let cancel:()->Void
        init(_ selected:@escaping(String,String)->Void,_ cancel:@escaping()->Void){self.selected=selected;self.cancel=cancel}
        func contactPickerDidCancel(_ picker:CNContactPickerViewController){cancel()}
        func contactPicker(_ picker:CNContactPickerViewController,didSelect contactProperty:CNContactProperty){
            guard let phone=contactProperty.value as? CNPhoneNumber else{return}
            let contact=contactProperty.contact
            let name=CNContactFormatter.string(from:contact,style:.fullName) ?? "Contacto"
            selected(String(name.prefix(50)),String(phone.stringValue.prefix(40)))
        }
    }
}
