import Foundation
public enum PhoneFrames {
    public enum Failure:Error {case invalid}
    public static func encode(_ object:[String:Any])throws->[Data] {
        let data=try JSONSerialization.data(withJSONObject:object,options:[.sortedKeys])
        guard data.count>18,data.count<=512 else{throw Failure.invalid}
        let bytes=[UInt8](data)
        return stride(from:0,to:bytes.count,by:18).enumerated().map { index,start in
            let end=min(start+18,bytes.count)
            return Data([UInt8(start==0 ? 0 : end==bytes.count ? 2 : 1),UInt8(index)]+Array(bytes[start..<end]))
        }
    }
    public static func command(_ bytes:Data)->(sequence:UInt8,kind:UInt8)? {
        let a=[UInt8](bytes);guard a.count==3,a[0]==1,a[1]>0,(1...2).contains(a[2]) else{return nil}
        return (a[1],a[2])
    }
}
