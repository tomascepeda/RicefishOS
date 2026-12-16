import XCTest
import Foundation
@testable import RicefishCore
final class HealthRecordTests:XCTestCase {
    func testHeart()throws{
        let id=UUID()
        let json=Data("{\"id\":\"\(id.uuidString)\",\"kind\":\"heart\",\"bpm\":72,\"time\":100}".utf8)
        guard case .heart(let value)=try HealthRecord.decode(json) else {return XCTFail("Wrong record")}
        XCTAssertEqual(value.bpm,72);XCTAssertEqual(value.id,id)
        let invalid=Data("{\"id\":\"\(id.uuidString)\",\"kind\":\"heart\",\"bpm\":999,\"time\":100}".utf8)
        XCTAssertThrowsError(try HealthRecord.decode(invalid))
    }
    func testGPSDistance()throws {
        let valid=StepSession(id:UUID(),steps:100,start:100,end:160,workout:"walking",distanceMeters:80)
        XCTAssertEqual(try HealthRecord.decode(JSONEncoder().encode(valid)),.steps(valid))
        let impossible=StepSession(id:UUID(),steps:100,start:100,end:160,workout:"running",distanceMeters:10000)
        XCTAssertThrowsError(try HealthRecord.decode(JSONEncoder().encode(impossible)))
        let missingType=StepSession(id:UUID(),steps:100,start:100,end:160,distanceMeters:80)
        XCTAssertThrowsError(try HealthRecord.decode(JSONEncoder().encode(missingType)))
    }
    func testEstimatedEnergy()throws {
        let good=StepSession(id:UUID(),steps:100,start:100,end:160,workout:"walking",estimatedActiveKcal:4,energyMethod:"met2024-reference-v1")
        XCTAssertEqual(try HealthRecord.decode(JSONEncoder().encode(good)),.steps(good))
        let bad=StepSession(id:UUID(),steps:100,start:100,end:160,workout:"walking",estimatedActiveKcal:4)
        XCTAssertThrowsError(try HealthRecord.decode(JSONEncoder().encode(bad)))
    }
    func testPausedWorkout()throws {
        let good=StepSession(id:UUID(),steps:100,start:100,end:160,workout:"walking",distanceMeters:80,activeSeconds:40,heartSamples:3,heartAverage:120,heartMin:100,heartMax:140)
        XCTAssertEqual(try HealthRecord.decode(JSONEncoder().encode(good)),.steps(good))
        XCTAssertEqual(good.duration,40)
        let bad=StepSession(id:UUID(),steps:100,start:100,end:160,activeSeconds:61)
        XCTAssertThrowsError(try HealthRecord.decode(JSONEncoder().encode(bad)))
        let partial=StepSession(id:UUID(),steps:100,start:100,end:160,heartAverage:120)
        XCTAssertThrowsError(try HealthRecord.decode(JSONEncoder().encode(partial)))
    }
    func testWorkout()throws {
        let valid=StepSession(id:UUID(),steps:30,start:100,end:110,workout:"walking")
        XCTAssertEqual(try HealthRecord.decode(JSONEncoder().encode(valid)),.steps(valid))
        let invalid=StepSession(id:UUID(),steps:30,start:100,end:110,workout:"unknown")
        XCTAssertThrowsError(try HealthRecord.decode(JSONEncoder().encode(invalid)))
    }
    func testLegacy()throws{
        let value=StepSession(id:UUID(),steps:30,start:100,end:110)
        XCTAssertEqual(try HealthRecord.decode(JSONEncoder().encode(value)),.steps(value))
    }
}
