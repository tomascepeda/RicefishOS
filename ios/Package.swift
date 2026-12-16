// swift-tools-version: 5.9
import PackageDescription
let package = Package(name: "RicefishCore", products: [.library(name: "RicefishCore", targets: ["RicefishCore"])], targets: [
    .target(name: "RicefishCore", path: "RicefishCore"),
    .testTarget(name: "RicefishCoreTests", dependencies: ["RicefishCore"], path: "Tests")
])
