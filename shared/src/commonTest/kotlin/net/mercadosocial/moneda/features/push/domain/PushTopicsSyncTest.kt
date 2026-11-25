package net.mercadosocial.moneda.features.push.domain

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.nodes.data.ContentLanguageProvider
import net.mercadosocial.moneda.features.nodes.data.NodeCacheDS
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.features.push.data.FakePushService
import net.mercadosocial.moneda.features.push.data.PushTopicsLocalDS
import net.mercadosocial.moneda.testutil.FakeLanguageProvider
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PushTopicsSyncTest {

    private val madrid = Node(id = 2, name = "Madrid", shortname = "mad", enabledLangs = listOf("es"))
    private val navarra = Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu"))

    private val settings = MapSettings()
    private val nodeCacheDS = NodeCacheDS(settings, testJson)
    private val language = FakeLanguageProvider("es")
    private val localDS = PushTopicsLocalDS(settings, testJson)
    private val push = FakePushService()

    /** A new instance is a new process: the stored topics and the cleanup flag survive, the in-memory state does not. */
    private fun newSync(scope: CoroutineScope) =
        PushTopicsSync(nodeCacheDS, ContentLanguageProvider(nodeCacheDS, language), localDS, push, scope)

    /** The first run on a device, as after the update from the legacy app, then the cleanup is done. */
    private suspend fun firstRun(sync: PushTopicsSync, node: Node) {
        nodeCacheDS.setSelectedNode(node)
        sync.request().join()
        push.calls.clear()
    }

    @Test
    fun theFirstRunCleansUpTheLegacyTopicsOnceAndSubscribesTheNodesTwo() = runTest {
        val sync = newSync(this)
        nodeCacheDS.setSelectedNode(madrid)

        sync.request().join()

        assertEquals(
            listOf("-mad_news", "-mad_offers", "-mad_news_eu", "-mad_offers_eu", "+mad_news_es", "+mad_offers_es"),
            push.calls,
        )
        assertEquals(setOf("mad_news_es", "mad_offers_es"), localDS.getSubscribedTopics())
        assertTrue(localDS.isCleanupDone())

        push.calls.clear()
        newSync(this).request().join()                         // the next start: no cleanup again
        assertEquals(listOf("+mad_news_es", "+mad_offers_es"), push.calls)
    }

    @Test
    fun aNodeChangeMovesBothTopics() = runTest {
        val sync = newSync(this)
        firstRun(sync, madrid)

        nodeCacheDS.setSelectedNode(navarra)
        sync.request().join()

        assertEquals(listOf("-mad_news_es", "-mad_offers_es", "+nav_news_es", "+nav_offers_es"), push.calls)
        assertEquals(setOf("nav_news_es", "nav_offers_es"), localDS.getSubscribedTopics())
    }

    @Test
    fun aLanguageChangeInANodeThatEnablesItMovesTheTopics() = runTest {
        val sync = newSync(this)
        firstRun(sync, navarra)

        language.current = "eu"
        sync.request().join()

        assertEquals(listOf("-nav_news_es", "-nav_offers_es", "+nav_news_eu", "+nav_offers_eu"), push.calls)
    }

    @Test
    fun aLanguageTheNodeDoesNotEnableKeepsTheSpanishTopics() = runTest {
        val sync = newSync(this)
        firstRun(sync, madrid)

        language.current = "eu"
        sync.request().join()

        assertTrue(push.calls.isEmpty())
        assertEquals(setOf("mad_news_es", "mad_offers_es"), localDS.getSubscribedTopics())
    }

    @Test
    fun theNodeEnablingBasqueLaterMovesTheTopicsToBasque() = runTest {
        language.current = "eu"
        val sync = newSync(this)
        firstRun(sync, navarra.copy(enabledLangs = listOf("es")))
        assertEquals(setOf("nav_news_es", "nav_offers_es"), localDS.getSubscribedTopics())

        nodeCacheDS.setSelectedNode(navarra)                    // a nodes sync stored the new enabled languages
        sync.request().join()

        assertEquals(listOf("-nav_news_es", "-nav_offers_es", "+nav_news_eu", "+nav_offers_eu"), push.calls)
    }

    @Test
    fun noNodeUnsubscribesEverything() = runTest {
        val sync = newSync(this)
        firstRun(sync, madrid)

        nodeCacheDS.setSelectedNode(null)
        sync.request().join()

        assertEquals(listOf("-mad_news_es", "-mad_offers_es"), push.calls)
        assertTrue(localDS.getSubscribedTopics().isEmpty())
    }

    @Test
    fun aFailedUnsubscribeKeepsTheTopicStoredAndIsRetriedNextTime() = runTest {
        val sync = newSync(this)
        firstRun(sync, madrid)
        push.failing = setOf("mad_offers_es")

        nodeCacheDS.setSelectedNode(navarra)
        sync.request().join()
        assertEquals(setOf("mad_offers_es", "nav_news_es", "nav_offers_es"), localDS.getSubscribedTopics())

        push.failing = emptySet()
        push.calls.clear()
        sync.request().join()
        assertEquals(listOf("-mad_offers_es"), push.calls)
        assertEquals(setOf("nav_news_es", "nav_offers_es"), localDS.getSubscribedTopics())
    }

    @Test
    fun aFailedSubscribeIsNotStoredAndIsRetriedNextTime() = runTest {
        val sync = newSync(this)
        push.failing = setOf("mad_news_es")
        firstRun(sync, madrid)
        assertEquals(setOf("mad_offers_es"), localDS.getSubscribedTopics())

        push.failing = emptySet()
        sync.request().join()

        assertEquals(listOf("+mad_news_es", "+mad_offers_es"), push.calls, "the heal of this process had not succeeded")
        sync.request().join()
        assertEquals(2, push.calls.size, "then only missing topics are subscribed")
    }

    @Test
    fun aFailedCleanupKeepsItPendingForTheNextStart() = runTest {
        push.failing = setOf("mad_news")
        newSync(this).apply { nodeCacheDS.setSelectedNode(madrid) }.request().join()
        assertFalse(localDS.isCleanupDone())

        push.failing = emptySet()
        push.calls.clear()
        newSync(this).request().join()

        assertEquals(
            listOf("-mad_news", "-mad_offers", "-mad_news_eu", "-mad_offers_eu", "+mad_news_es", "+mad_offers_es"),
            push.calls,
        )
        assertTrue(localDS.isCleanupDone())
    }

    @Test
    fun twoQuickRequestsRunOneAfterTheOther() = runTest {
        val sync = newSync(this)
        firstRun(sync, madrid)
        val gate = CompletableDeferred<Unit>()
        push.gate = gate

        nodeCacheDS.setSelectedNode(navarra)
        val first = sync.request()
        runCurrent()
        language.current = "eu"
        val second = sync.request()
        runCurrent()
        assertEquals(listOf("-mad_news_es"), push.calls, "the second waits while the first is in a call")

        gate.complete(Unit)
        first.join()
        second.join()

        assertEquals(
            listOf(
                "-mad_news_es", "-mad_offers_es", "+nav_news_es", "+nav_offers_es",       // the first request
                "-nav_news_es", "-nav_offers_es", "+nav_news_eu", "+nav_offers_eu",       // the second, after it
            ),
            push.calls,
        )
    }

    @Test
    fun aNewProcessSubscribesTheWantedTopicsAgainOnce() = runTest {
        firstRun(newSync(this), madrid)

        val restarted = newSync(this)
        restarted.request().join()
        restarted.request().join()

        assertEquals(listOf("+mad_news_es", "+mad_offers_es"), push.calls)
    }
}
