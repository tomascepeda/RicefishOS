import SwiftUI
import AVFoundation
import Photos
import UIKit

final class RemoteCamera:NSObject,ObservableObject,AVCapturePhotoCaptureDelegate {
    let session=AVCaptureSession()
    private let output=AVCapturePhotoOutput()
    private let queue=DispatchQueue(label:"ricefish.camera")
    private var generation=0
    private var pendingID:Int64?
    @Published private(set) var ready=false
    @Published private(set) var busy=false
    @Published private(set) var photo:Data?
    @Published private(set) var status="Cámara desactivada."
    func start(){
        stop();let token=generation
        AVCaptureDevice.requestAccess(for:.video){[weak self] allowed in
            DispatchQueue.main.async{
                guard let self=self,self.generation==token,UIApplication.shared.applicationState == .active else{return}
                guard allowed else{self.status="Permiso de cámara no concedido.";return}
                self.status="Preparando cámara…"
                self.queue.async {
                    var ok=true
                    if self.session.inputs.isEmpty || self.session.outputs.isEmpty {
                        self.session.beginConfiguration();self.session.sessionPreset = .photo
                        if self.session.inputs.isEmpty {
                            if let device=AVCaptureDevice.default(.builtInWideAngleCamera,for:.video,position:.back),let input=try? AVCaptureDeviceInput(device:device),self.session.canAddInput(input){self.session.addInput(input)}else{ok=false}
                        }
                        if self.session.outputs.isEmpty {if self.session.canAddOutput(self.output){self.session.addOutput(self.output)}else{ok=false}}
                        self.session.commitConfiguration()
                    }
                    if ok && !self.session.isRunning{self.session.startRunning()}
                    let running=ok && self.session.isRunning
                    DispatchQueue.main.async{guard self.generation==token else{return};self.ready=running;self.status=running ? "Cámara lista. Dispará desde el reloj.":"Cámara no disponible."}
                }
            }
        }
    }
    func capture()->Bool {
        guard ready,!busy,UIApplication.shared.applicationState == .active else{return false}
        let settings=AVCapturePhotoSettings()
        pendingID=settings.uniqueID;busy=true;status="Capturando…"
        queue.async{if self.session.isRunning{self.output.capturePhoto(with:settings,delegate:self)}else{DispatchQueue.main.async{if self.pendingID==settings.uniqueID{self.busy=false;self.pendingID=nil;self.status="Cámara detenida."}}}}
        return true
    }
    func photoOutput(_ output:AVCapturePhotoOutput,didFinishProcessingPhoto photo:AVCapturePhoto,error:Error?){
        let data=error==nil ? photo.fileDataRepresentation():nil
        let id=photo.resolvedSettings.uniqueID
        DispatchQueue.main.async{
            guard self.pendingID==id else{return}
            self.pendingID=nil;self.busy=false
            if let data=data{self.photo=data;self.status="Foto capturada. Guardala si querés conservarla."}
            else{self.status="No se pudo capturar la foto."}
        }
    }
    func stop(){
        generation+=1;pendingID=nil;ready=false;busy=false;status="Cámara desactivada."
        queue.async{if self.session.isRunning{self.session.stopRunning()}}
    }
    func clear(){photo=nil}
    func savePhoto(){
        guard let data=photo else{return}
        PHPhotoLibrary.requestAuthorization(for:.addOnly){permission in
            guard permission == .authorized || permission == .limited else{DispatchQueue.main.async{self.status="Permiso de Fotos no concedido."};return}
            PHPhotoLibrary.shared().performChanges({PHAssetCreationRequest.forAsset().addResource(with:.photo,data:data,options:nil)}){ok,_ in
                DispatchQueue.main.async{self.status=ok ? "Foto guardada en Fotos.":"No se pudo guardar."}
            }
        }
    }
}
struct CameraPreview:UIViewRepresentable {
    let session:AVCaptureSession
    final class Preview:UIView {
        override class var layerClass:AnyClass{AVCaptureVideoPreviewLayer.self}
        var preview:AVCaptureVideoPreviewLayer{layer as! AVCaptureVideoPreviewLayer}
    }
    func makeUIView(context:Context)->Preview{let view=Preview();view.preview.session=session;view.preview.videoGravity = .resizeAspectFill;return view}
    func updateUIView(_ uiView:Preview,context:Context){}
}
