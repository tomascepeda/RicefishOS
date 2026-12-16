import Foundation
import XCTest
@testable import RicefishCore
final class MusicFramesTests:XCTestCase {
    func testFrames()throws{
        let frames=try MusicFrames.encode(title:"Mi canción",artist:"Artista")
        XCTAssertEqual(frames.first?.first,0)
        XCTAssertEqual(frames.last?.first,2)
        XCTAssertTrue(frames.allSatisfy{$0.count<=20})
        let data=Data(frames.flatMap{$0.dropFirst(2)})
        XCTAssertEqual(try JSONDecoder().decode([String:String].self,from:data)["title"],"Mi canción")
        XCTAssertThrowsError(try MusicFrames.encode(title:" ",artist:""))
    }
}
