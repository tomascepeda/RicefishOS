import Foundation

public struct HeartReading: Codable, Equatable {
    public let id: UUID
    public let kind: String
    public let bpm: Int
    public let time: Int64
    public func validate(now:Int64 = Int64(Date().timeIntervalSince1970)) throws {
        guard kind == "heart", (20...250).contains(bpm), time >= 0, time <= now + 60 else {
            throw StepSession.ValidationError.invalidSession
        }
    }
}
public struct HealthInterval: Codable, Equatable {
    public let id:UUID
    public let kind:String
    public let start:Int64
    public let end:Int64
    public let workout:String?
    public let activeSeconds:Int64?
    public var duration:Int64 {activeSeconds ?? end-start}
    public func validate(now:Int64=Int64(Date().timeIntervalSince1970))throws{
        guard start>=0,end>start,end<=now+60,end-start<=86400,duration>0,duration<=end-start else{throw StepSession.ValidationError.invalidSession}
        if kind=="sleep"{guard workout==nil,activeSeconds==nil,end-start>=60 else{throw StepSession.ValidationError.invalidSession}}
        else if kind=="timed_workout"{guard workout=="cycling"||workout=="strength",duration<=3600 else{throw StepSession.ValidationError.invalidSession}}
        else{throw StepSession.ValidationError.invalidSession}
    }
}
public enum HealthRecord: Equatable {
    case steps(StepSession)
    case heart(HeartReading)
    case interval(HealthInterval)
    public static func decode(_ data:Data)throws -> HealthRecord {
        guard data.count <= 4096 else {throw StepSession.ValidationError.invalidSession}
        struct Kind:Decodable {let kind:String?}
        let kind=try JSONDecoder().decode(Kind.self,from:data).kind
        if kind == "heart" {
            let value=try JSONDecoder().decode(HeartReading.self,from:data)
            try value.validate();return .heart(value)
        }
        if kind == "sleep" || kind == "timed_workout" {let value=try JSONDecoder().decode(HealthInterval.self,from:data);try value.validate();return .interval(value)}
        guard kind == nil || kind == "steps" else {throw StepSession.ValidationError.invalidSession}
        return .steps(try StepSession.decode(data))
    }
}
