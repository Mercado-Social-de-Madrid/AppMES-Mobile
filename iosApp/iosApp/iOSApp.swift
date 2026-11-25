import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        // Kotlin/Native prefixes exported functions named init* with "do" (Objective-C reserves init for initializers).
        MainViewControllerKt.doInitKoinIos()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .onOpenURL { url in
                    MainViewControllerKt.handleDeepLink(url: url.absoluteString)
                }
        }
    }
}
