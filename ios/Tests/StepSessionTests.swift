import Foundation
import XCTest
@testable import RicefishCore
final class StepSessionTests: XCTestCase {
    func testValid() throws {
        let s=StepSession(id:UUID(),steps:100,start:100,end:200)
        try s.validate(now:200)
        XCTAssertEqual(try StepSession.decode(JSONEncoder().encode(s)),s)
    }
    func testRejectsInvalid() {
        for s in [StepSession(id:UUID(),steps:0,start:100,end:200),
                  StepSession(id:UUID(),steps:20001,start:100,end:200),
                  StepSession(id:UUID(),steps:1,start:200,end:100),
                  StepSession(id:UUID(),steps:1,start:1,end:3602),
                  StepSession(id:UUID(),steps:1,start:100,end:300)] {
            XCTAssertThrowsError(try s.validate(now:200))
        }
        XCTAssertThrowsError(try StepSession.decode(Data(repeating:0,count:4097)))
    }
}
