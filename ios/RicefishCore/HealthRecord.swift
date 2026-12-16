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
public enum HealthRecord: Equatable {
    case steps(StepSession)
    case heart(HeartReading)
    public static func decode(_ data:Data)throws -> HealthRecord {
        guard data.count <= 4096 else {throw StepSession.ValidationError.invalidSession}
        struct Kind:Decodable {let kind:String?}
        let kind=try JSONDecoder().decode(Kind.self,from:data).kind
        if kind == "heart" {
            let value=try JSONDecoder().decode(HeartReading.self,from:data)
            try value.validate();return .heart(value)
        }
        guard kind == nil || kind == "steps" else {throw StepSession.ValidationError.invalidSession}
        return .steps(try StepSession.decode(data))
    }
}
