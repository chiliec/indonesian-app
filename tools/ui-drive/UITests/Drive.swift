import XCTest
// Runs /tmp/shots/script.txt against the installed app (see ../run.sh). XCUITest is the only
// scripted-tap route on Xcode 27, where idb taps silently do nothing.
// Lines: launch | tap <label substring> | tapxy <0..1> <0..1> | shot <name> | dump <name>
//        | sleep <s> | swipeup | allow (accept a system permission alert if one is up)
final class Drive: XCTestCase {
    func testRun() throws {
        let app = XCUIApplication(bundleIdentifier: "cx.viz.lancar")
        let script = try String(contentsOfFile: "/tmp/shots/script.txt", encoding: .utf8)
        for raw in script.split(separator: "\n") {
            let p = raw.split(separator: " ", maxSplits: 1).map(String.init)
            let arg = p.count > 1 ? p[1] : ""
            switch p[0] {
            case "launch": app.launch()
            case "activate": app.activate()
            case "tap":
                let el = app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", arg)).firstMatch
                XCTAssertTrue(el.waitForExistence(timeout: 8), "no element: \(arg)")
                el.tap()
            case "tapxy":
                let c = arg.split(separator: " ").map { Double($0)! }
                app.coordinate(withNormalizedOffset: CGVector(dx: c[0], dy: c[1])).tap()
            case "swipeup": app.swipeUp()
            case "allow":
                let b = XCUIApplication(bundleIdentifier: "com.apple.springboard").buttons["Allow"].firstMatch
                if b.waitForExistence(timeout: 3) { b.tap() }
            case "shot": try XCUIScreen.main.screenshot().pngRepresentation.write(to: URL(fileURLWithPath: "/tmp/shots/\(arg).png"))
            case "dump":
                let s = app.descendants(matching: .any).allElementsBoundByIndex.map { "\($0.elementType.rawValue) \($0.frame.integral) \($0.label.replacingOccurrences(of: "\n", with: " | "))" }.filter { !$0.hasSuffix(" ") }.joined(separator: "\n")
                try s.write(toFile: "/tmp/shots/\(arg).txt", atomically: true, encoding: .utf8)
            case "sleep": Thread.sleep(forTimeInterval: Double(arg)!)
            default: XCTFail("bad line: \(raw)")
            }
        }
    }
}
