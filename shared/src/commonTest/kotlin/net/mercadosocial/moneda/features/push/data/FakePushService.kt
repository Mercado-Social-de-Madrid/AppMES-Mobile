package net.mercadosocial.moneda.features.push.data

import kotlinx.coroutines.CompletableDeferred
import net.mercadosocial.moneda.features.push.domain.PushService

/** Records every topic call as `"+topic"` / `"-topic"`; topics in [failing] fail; [gate], when set, holds each call. */
class FakePushService : PushService {
    val calls = mutableListOf<String>()
    var failing: Set<String> = emptySet()
    var gate: CompletableDeferred<Unit>? = null
    /** Called on every topic call, before it completes: lets a test see what else had happened by then. */
    var onCall: (String) -> Unit = {}
    var token: String? = "test-token"

    override suspend fun subscribe(topic: String): Boolean = call("+$topic", topic)

    override suspend fun unsubscribe(topic: String): Boolean = call("-$topic", topic)

    override suspend fun token(): String? = token

    private suspend fun call(entry: String, topic: String): Boolean {
        calls += entry
        onCall(entry)
        gate?.await()
        return topic !in failing
    }
}
