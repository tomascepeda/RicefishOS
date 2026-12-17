import Foundation
import XCTest
@testable import RicefishCore
final class HealthIntervalTests:XCTestCase {
    func testIntervals()throws{
        let id=UUID().uuidString
        let end=Int(Date().timeIntervalSince1970),start=end-600
        for kind in ["sleep","timed_workout"]{
            var row:[String:Any]=["id":id,"kind":kind,"start":start,"end":end]
            if kind=="timed_workout"{row["workout"]="cycling";row["activeSeconds"]=300}
            let result=try HealthRecord.decode(JSONSerialization.data(withJSONObject:row))
            guard case .interval(let value)=result else{XCTFail();return}
            XCTAssertEqual(value.duration,kind=="sleep" ? 600 : 300)
        }
        let invalid:[String:Any]=["id":id,"kind":"timed_workout","start":start,"end":end,"workout":"cycling","activeSeconds":900]
        XCTAssertThrowsError(try HealthRecord.decode(JSONSerialization.data(withJSONObject:invalid)))
    }
}
