import SwiftUI
import FirebaseCore
import FirebaseMessaging
import Shared

/// Push setup (U17, design D10): Firebase must be configured and the APNs token handed to FCM, otherwise
/// `getToken()` returns nil and topic subscriptions fail.
class AppDelegate: NSObject, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        // GoogleService-Info.plist of the build's configuration, copied by the "Firebase config" build phase.
        FirebaseApp.configure()
        IosPushSetupKt.doInitPush()
        // The permission is asked on the Highlighted tab (D8); registering for APNs needs no permission.
        application.registerForRemoteNotifications()
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        Messaging.messaging().apnsToken = deviceToken
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        print("APNs registration failed: \(error)")
    }

    func application(
        _ application: UIApplication,
        didReceiveRemoteNotification userInfo: [AnyHashable: Any]
    ) async -> UIBackgroundFetchResult {
        KMPNotifier.shared.onApplicationDidReceiveRemoteNotification(userInfo: userInfo)
        return .newData
    }
}

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var delegate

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
