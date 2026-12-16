import Foundation

public struct StepSession: Codable, Equatable {
    public let id: UUID
    public let steps: Int
    public let start: Int64
    public let end: Int64
    public let workout: String?
    public let distanceMeters: Int?
    public let activeSeconds: Int64?
    public let heartSamples: Int?
    public let heartAverage: Int?
    public let heartMin: Int?
    public let heartMax: Int?
    public let estimatedActiveKcal: Int?
    public let energyMethod: String?
    public var duration: Int64 { activeSeconds ?? (end-start) }
    public init(id: UUID, steps: Int, start: Int64, end: Int64, workout: String? = nil, distanceMeters: Int? = nil, activeSeconds: Int64? = nil, heartSamples: Int? = nil, heartAverage: Int? = nil, heartMin: Int? = nil, heartMax: Int? = nil, estimatedActiveKcal: Int? = nil, energyMethod: String? = nil) {
        self.id=id; self.steps=steps; self.start=start; self.end=end; self.workout=workout; self.distanceMeters=distanceMeters; self.activeSeconds=activeSeconds; self.heartSamples=heartSamples; self.heartAverage=heartAverage; self.heartMin=heartMin; self.heartMax=heartMax; self.estimatedActiveKcal=estimatedActiveKcal; self.energyMethod=energyMethod
    }
    public func validate(now: Int64 = Int64(Date().timeIntervalSince1970)) throws {
        guard start >= 0, end > start, end <= now + 60,
              end-start <= 3600, (1...20000).contains(steps), duration>0, duration<=end-start,
              (workout.map({ ["walking","running","other"].contains($0) }) ?? true),
              (distanceMeters.map({ $0 > 0 && $0 <= 43200 && Double($0) <= Double(duration)*12+1 && (workout == "walking" || workout == "running") }) ?? true) else {
            throw ValidationError.invalidSession
        }
        if estimatedActiveKcal != nil || energyMethod != nil {
            guard let kcal=estimatedActiveKcal, (0...2000).contains(kcal), energyMethod == "met2024-reference-v1",
                  workout == "walking" || workout == "running" else {throw ValidationError.invalidSession}
        }
        if heartSamples != nil || heartAverage != nil || heartMin != nil || heartMax != nil {
            guard let n=heartSamples, let avg=heartAverage, let lo=heartMin, let hi=heartMax,
                  (1...721).contains(n), lo>=20, hi<=250, lo<=avg, avg<=hi else {throw ValidationError.invalidSession}
        }
    }
    public enum ValidationError: Error { case invalidSession }
    public static func decode(_ data: Data) throws -> StepSession {
        guard data.count <= 4096 else { throw ValidationError.invalidSession }
        let value = try JSONDecoder().decode(Self.self, from: data)
        try value.validate()
        return value
    }
}
