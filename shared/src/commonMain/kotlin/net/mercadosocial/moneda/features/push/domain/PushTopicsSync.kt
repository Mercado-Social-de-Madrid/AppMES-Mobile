package net.mercadosocial.moneda.features.push.domain

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import net.mercadosocial.moneda.features.nodes.data.ContentLanguageProvider
import net.mercadosocial.moneda.features.nodes.data.NodeCacheDS
import net.mercadosocial.moneda.features.push.data.PushTopicsLocalDS

/**
 * Keeps the device's push topics on the selected node and content language (spec `push-notifications`, design D2).
 * The stored topics are reconciled with the wanted ones whenever [request] is called, which `RefreshAllDataUseCase`
 * does after its nodes step (the node and its enabled languages are final then). Never blocks or fails a sync:
 * Firebase's topic calls can stay pending for a long time offline, so they run in [scope], one reconcile at a time.
 */
class PushTopicsSync(
    private val nodeCacheDS: NodeCacheDS,
    private val contentLanguage: ContentLanguageProvider,
    private val localDS: PushTopicsLocalDS,
    private val pushService: PushService,
    /** App-wide (`SupervisorJob() + Dispatchers.Default`, `di.kt`); tests pass their own. */
    private val scope: CoroutineScope,
) {
    private val mutex = Mutex()

    /** False until every wanted topic was subscribed once in this process: Firebase may have lost a subscription. */
    private var resubscribedThisProcess = false

    /** Starts a reconcile and returns at once; requests made while one runs wait for it and run in turn. */
    fun request(): Job = scope.launch { reconcile() }

    private suspend fun reconcile() = mutex.withLock {
        val shortname = nodeCacheDS.getSelectedNode()?.shortname
        val language = contentLanguage.current()
        val wanted = pushTopics(shortname, language)
        var stored = localDS.getSubscribedTopics()

        // Written after every successful call, so a failure leaves the stored set telling the truth.
        for (topic in stored - wanted) {
            if (pushService.unsubscribe(topic)) {
                stored = stored - topic
                localDS.setSubscribedTopics(stored)
            }
        }

        if (shortname != null && !localDS.isCleanupDone()) {
            val results = (cleanupTopics(shortname, language) - wanted).map { pushService.unsubscribe(it) }
            if (results.all { it }) localDS.setCleanupDone()
        }

        var allSubscribed = true
        for (topic in if (resubscribedThisProcess) wanted - stored else wanted) {
            if (pushService.subscribe(topic)) {
                stored = stored + topic
                localDS.setSubscribedTopics(stored)
            } else {
                allSubscribed = false
            }
        }
        if (allSubscribed) resubscribedThisProcess = true
        Logger.i { "Push topics: $stored (wanted $wanted, cleanup done: ${localDS.isCleanupDone()})" }
        // Debug aid for the Firebase console's "Send test message"; Debug is filtered out in release builds.
        Logger.d { "FCM token: ${pushService.token()}" }
    }
}
