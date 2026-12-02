package net.mercadosocial.moneda.features.push.data

import co.touchlab.kermit.Logger
import com.mmk.kmpnotifier.KMPNotifier
import com.mmk.kmpnotifier.local.localNotifier
import com.mmk.kmpnotifier.notification.PayloadData
import com.mmk.kmpnotifier.push.PushListener
import com.mmk.kmpnotifier.push.firebase.addPushListener
import com.mmk.kmpnotifier.push.firebase.firebasePushNotifier
import kotlinx.coroutines.CancellationException
import net.mercadosocial.moneda.features.push.domain.PushMessage
import net.mercadosocial.moneda.features.push.domain.PushService
import net.mercadosocial.moneda.features.push.domain.parsePush
import net.mercadosocial.moneda.shared.push.PushEventsHolder

/**
 * Firebase push through KMPNotifier (design D1), whose API is common to Android and iOS. The platforms initialise
 * KMPNotifier with `showPushNotification = false` and then call [start] (`AndroidPushSetup`, `initPush` on iOS).
 * Before that every call fails softly, which the topic reconcile retries later.
 */
class KmpNotifierPushService(
    private val holder: PushEventsHolder,
    /** Posts a push the app received with no UI started (design D5); replaced in tests. */
    private val postNotification: (title: String, body: String, payload: Map<String, String>) -> Unit = ::notifyLocally,
) : PushService {

    override suspend fun subscribe(topic: String): Boolean =
        attempt("subscribe $topic") { KMPNotifier.firebasePushNotifier.subscribeToTopic(topic) } != null

    override suspend fun unsubscribe(topic: String): Boolean =
        attempt("unsubscribe $topic") { KMPNotifier.firebasePushNotifier.unSubscribeFromTopic(topic) } != null

    override suspend fun token(): String? = attempt("token") { KMPNotifier.firebasePushNotifier.getToken() }

    /** Registers the listeners once, right after `KMPNotifier.initialize`. */
    fun start() {
        KMPNotifier.addPushListener(object : PushListener {
            // Debug aid: the token to target from the Firebase console's "Send test message". Kermit filters out
            // Debug in release builds (min severity Warn).
            override fun onNewToken(token: String) = Logger.d { "FCM token: $token" }

            override fun onPushNotificationWithPayloadData(title: String?, body: String?, data: PayloadData) =
                onPushReceived(title, body, data)
        })
        KMPNotifier.addListener(object : KMPNotifier.Listener {
            override fun onNotificationClicked(data: PayloadData) = onNotificationTapped(data)
        })
    }

    /**
     * A push the app received: the dialog when the UI is started, otherwise a notification (only data-only pushes get
     * here then; the system shows notification pushes itself). Android reports a tapped notification as a received
     * push too, from the launch intent, which carries `google.sent_time`: [onNotificationTapped] handles that one.
     */
    fun onPushReceived(title: String?, body: String?, data: Map<String, Any?>) {
        if (ANDROID_TAP_KEY in data) return
        val message = parse(data, title, body) ?: return
        when {
            holder.uiStarted -> holder.onForeground(message)
            IOS_APNS_KEY in data -> Unit          // iOS: a tap on a notification the system already showed
            else -> postNotification(message.title.orEmpty(), message.message.orEmpty(), data.toPayload())
        }
    }

    fun onNotificationTapped(data: Map<String, Any?>) {
        val message = parse(data, data["title"]?.toString(), data["message"]?.toString()) ?: return
        holder.onOpened(message.target)
    }

    private fun parse(data: Map<String, Any?>, title: String?, body: String?): PushMessage? =
        parsePush(data, title, body).also { if (it == null) Logger.w { "Ignoring a push without a known type and id: ${data.keys}" } }

    private suspend fun <T> attempt(what: String, block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Logger.w(e) { "Push $what failed" }
        null
    }

    private companion object {
        /** Set by FCM on a notification's launch intent (KMPNotifier `Constants.KEY_ANDROID_FIREBASE_NOTIFICATION`). */
        const val ANDROID_TAP_KEY = "google.sent_time"
        /** Every APNs payload has it; FCM data (`RemoteMessage.data`) never does. */
        const val IOS_APNS_KEY = "aps"
    }
}

/** The values as text, without the `google.` / `gcm.` keys Firebase adds; the tap is parsed from them again. */
private fun Map<String, Any?>.toPayload(): Map<String, String> =
    filterKeys { !it.startsWith("google.") && !it.startsWith("gcm.") && !it.startsWith("com.mmk.") }
        .mapNotNull { (key, value) -> value?.let { key to it.toString() } }
        .toMap()

private fun notifyLocally(title: String, body: String, payload: Map<String, String>) {
    try {
        KMPNotifier.localNotifier.notify {
            this.title = title
            this.body = body
            payloadData = payload
        }
    } catch (e: IllegalStateException) {
        Logger.w(e) { "Push not shown: KMPNotifier is not initialised" }
    }
}
