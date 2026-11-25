package net.mercadosocial.moneda.features.push.data

import com.mmk.kmpnotifier.KMPNotifier
import com.mmk.kmpnotifier.notification.configuration.NotificationPlatformConfiguration
import com.mmk.kmpnotifier.push.firebase.FirebasePush
import org.koin.mp.KoinPlatform

/**
 * iOS push setup (design D10), to call from the Swift `AppDelegate` on the main thread, after `initKoinIos()` and
 * `FirebaseApp.configure()`. Not called yet: the Xcode, Firebase and APNs steps need a Mac (`docs/plan.md`).
 * The Highlighted tab asks for the permission (D8), so KMPNotifier does not ask on start; pushes received with the app
 * open become the dialog, never a system banner.
 */
fun initPush() {
    KMPNotifier.initialize(
        NotificationPlatformConfiguration.Ios(showPushNotification = false, askNotificationPermissionOnStart = false),
        listOf(FirebasePush),
    )
    KoinPlatform.getKoin().get<KmpNotifierPushService>().start()
}
