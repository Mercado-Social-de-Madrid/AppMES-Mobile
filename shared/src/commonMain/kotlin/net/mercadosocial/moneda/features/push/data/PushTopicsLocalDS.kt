package net.mercadosocial.moneda.features.push.data

import co.touchlab.kermit.Logger
import com.russhwolf.settings.ObservableSettings
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * What `PushTopicsSync` knows about the device's subscriptions (design D2). Firebase keeps topics on its side with no
 * way to list them, so the app remembers the topics it subscribed to, and whether the one-off legacy cleanup is done.
 */
class PushTopicsLocalDS(
    private val settings: ObservableSettings,
    private val json: Json,
) {
    companion object {
        /** A JSON array of topic names. */
        const val SUBSCRIBED_TOPICS = "push_subscribed_topics"
        const val CLEANUP_DONE = "push_cleanup_done"
    }

    private val serializer = SetSerializer(String.serializer())

    fun getSubscribedTopics(): Set<String> {
        val raw = settings.getStringOrNull(SUBSCRIBED_TOPICS) ?: return emptySet()
        return try {
            json.decodeFromString(serializer, raw)
        } catch (e: SerializationException) {
            Logger.w(e) { "Discarding unreadable $SUBSCRIBED_TOPICS" }
            emptySet()
        }
    }

    fun setSubscribedTopics(topics: Set<String>) =
        settings.putString(SUBSCRIBED_TOPICS, json.encodeToString(serializer, topics))

    fun isCleanupDone(): Boolean = settings.getBoolean(CLEANUP_DONE, false)

    fun setCleanupDone() = settings.putBoolean(CLEANUP_DONE, true)
}
