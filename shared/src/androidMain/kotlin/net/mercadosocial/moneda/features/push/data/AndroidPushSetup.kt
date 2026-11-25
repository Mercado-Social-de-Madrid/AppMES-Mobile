package net.mercadosocial.moneda.features.push.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import co.touchlab.kermit.Logger
import com.mmk.kmpnotifier.KMPNotifier
import com.mmk.kmpnotifier.extensions.initialize
import com.mmk.kmpnotifier.notification.configuration.NotificationPlatformConfiguration
import com.mmk.kmpnotifier.push.firebase.FirebasePush
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.channel_news_offers_description
import mes_mobile_app.shared.generated.resources.channel_news_offers_name
import net.mercadosocial.moneda.AppConfig
import org.jetbrains.compose.resources.getString

/**
 * Android push setup (design D9), run by `MesApp` once Koin is up: the notification channel, KMPNotifier with
 * Firebase, and the listeners. Background pushes are shown by FCM on [CHANNEL_ID] (the manifest's default channel);
 * pushes received with the app open reach `KmpNotifierPushService` and are never posted by KMPNotifier.
 */
class AndroidPushSetup(
    private val context: Context,
    private val pushService: KmpNotifierPushService,
    private val appConfig: AppConfig,
) {
    companion object {
        /** The app's only channel ("Noticias y ofertas"), also the manifest's FCM default channel. */
        const val CHANNEL_ID = "channel_news_offers"
        /** The legacy app's channel, created only for data-only pushes, which the server never sends. */
        const val LEGACY_CHANNEL_ID = "channel_payments_notifs"
        /**
         * FCM's fallback channel ("Miscellaneous"), where the legacy app's background pushes landed because its
         * manifest named no default channel. Deleted so the settings list only [CHANNEL_ID] (user decision, 2026-11-25).
         */
        const val FCM_FALLBACK_CHANNEL_ID = "fcm_fallback_notification_channel"
    }

    fun start(notificationIconResId: Int, notificationColorResId: Int) {
        // Before any notification can be shown (spec "Notification channel"). Below Android 13 these texts are in the
        // phone's language: AppCompat applies the in-app one only when it creates the activity (refreshChannelTexts).
        val (name, description) = runBlocking { channelTexts() }
        setUpChannels(name, description)
        KMPNotifier.initialize(
            context,
            NotificationPlatformConfiguration.Android(
                notificationIconResId = notificationIconResId,
                notificationIconColorResId = notificationColorResId,
                // KMPNotifier creates this channel again before each local notification it posts: same id, so it
                // only refreshes the name and description, and the importance set below stays. Only data-only pushes,
                // which the server never sends, are posted that way; the next activity start renames it again.
                notificationChannelData = NotificationPlatformConfiguration.Android.NotificationChannelData(
                    id = CHANNEL_ID,
                    name = name,
                    description = description,
                ),
                showPushNotification = false,
            ),
            FirebasePush,
        )
        pushService.start()
        if (appConfig.isDebug) {
            // Test pushes are sent from the Firebase console to this device token only (user decision 2).
            CoroutineScope(Dispatchers.IO).launch { Logger.i { "FCM token (debug build): ${pushService.token()}" } }
        }
    }

    /**
     * Renames the channel in the app language. `MainActivity` calls it after `super.onCreate`: below Android 13,
     * AppCompat makes the in-app language the default locale only once it has created the activity, so the texts read
     * by [start] in `Application.onCreate` can be in the phone's language. A language change recreates the activity,
     * so it also renames the channel at once.
     */
    suspend fun refreshChannelTexts() {
        val (name, description) = channelTexts()
        setUpChannels(name, description)
    }

    /** The channel's name and description in the default locale's language (compose resources' non-composable read). */
    private suspend fun channelTexts(): Pair<String, String> =
        getString(Res.string.channel_news_offers_name) to getString(Res.string.channel_news_offers_description)

    /**
     * Deletes the legacy channels and creates or updates the app's one. Android keeps an existing channel's importance
     * and the user's settings, and only takes the new name and description.
     */
    fun setUpChannels(name: String, description: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        manager.deleteNotificationChannel(FCM_FALLBACK_CHANNEL_ID)
        // IMPORTANCE_DEFAULT: what legacy users had on FCM's fallback channel (sound, no heads-up).
        val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = description
        manager.createNotificationChannel(channel)
    }
}
