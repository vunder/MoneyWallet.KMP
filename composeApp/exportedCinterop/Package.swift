// swift-tools-version: 5.9

import PackageDescription

let package = Package(
    name: "exportedCinterop",
    platforms: [.iOS("15.0"), .macOS("10.13"), .tvOS("12.0"), .watchOS("4.0")],
    products: [
        .library(
            name: "exportedCinterop",
            type: .static,
            targets: ["exportedCinterop"])
    ],
    dependencies: [
        .package(
            url: "https://github.com/AzureAD/microsoft-authentication-library-for-objc", exact: "2.2.0")
    ],
    targets: [
        .target(
            name: "exportedCinterop",
            dependencies: [
                .product(name: "MSAL", package: "microsoft-authentication-library-for-objc")
            ],
            path: "Sources"

        )

    ]
)
