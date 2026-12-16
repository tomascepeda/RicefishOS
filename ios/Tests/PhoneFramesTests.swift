import Foundation
import XCTest
@testable import RicefishCore
final class PhoneFramesTests:XCTestCase {
    func testFrames()throws {
        let object:[String:Any]=["kind":"ack","seq":1,"ok":true]
        let frames=try PhoneFrames.encode(object)
        XCTAssertEqual(frames.first?.first,0);XCTAssertEqual(frames.last?.first,2)
        XCTAssertTrue(frames.allSatisfy{$0.count<=20})
        let data=frames.reduce(into:Data()){$0.append(contentsOf:$1.dropFirst(2))}
        XCTAssertEqual((try JSONSerialization.jsonObject(with:data) as? [String:Any])?["kind"] as? String,"ack")
        XCTAssertThrowsError(try PhoneFrames.encode(["text":String(repeating:"x",count:600)]))
    }
    func testCommand(){
        XCTAssertEqual(PhoneFrames.command(Data([1,7,2]))?.sequence,7)
        XCTAssertNil(PhoneFrames.command(Data([1,7,0])))
        XCTAssertNil(PhoneFrames.command(Data([2,7,1])))
    }
}
