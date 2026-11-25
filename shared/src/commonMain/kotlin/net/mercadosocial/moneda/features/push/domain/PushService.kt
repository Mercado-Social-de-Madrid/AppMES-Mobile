package net.mercadosocial.moneda.features.push.domain

/**
 * The device's push messaging (Firebase through KMPNotifier on both platforms, `KmpNotifierPushService`). Every call
 * returns whether it succeeded and never throws, except `CancellationException`: a failure (offline, Firebase not
 * set up) is retried by the next topic reconcile and never reaches the user (spec `push-notifications`).
 */
interface PushService {
    suspend fun subscribe(topic: String): Boolean
    suspend fun unsubscribe(topic: String): Boolean
    /** The device's FCM token, or null when it is not available. Only logged in debug builds (design D9). */
    suspend fun token(): String?
}
