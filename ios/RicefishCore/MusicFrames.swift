import Foundation
public enum MusicFrames {
    enum FrameError: Error {case invalid}
    public static func encode(title:String,artist:String) throws -> [Data] {
        let title=String(title.prefix(48)),artist=String(artist.prefix(48))
        guard !title.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty else{throw FrameError.invalid}
        let data=try JSONEncoder().encode(["title":title,"artist":artist])
        guard data.count>18,data.count<=512,title.utf16.count<=200,artist.utf16.count<=200 else{throw FrameError.invalid}
        let bytes=[UInt8](data)
        var frames=[Data]()
        for start in stride(from:0,to:bytes.count,by:18){
            let end=min(start+18,bytes.count)
            let flag:UInt8=start==0 ? 0 : (end==bytes.count ? 2 : 1)
            frames.append(Data([flag,UInt8(frames.count)]+Array(bytes[start..<end])))
        }
        return frames
    }
}
