package net.mercadosocial.moneda.features.highlighted.ui

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.highlighted.domain.HighlightedItem
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.fixtures.NEWS_JSON
import net.mercadosocial.moneda.fixtures.NODES_JSON
import net.mercadosocial.moneda.fixtures.OFFERS_JSON
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.respondFixture
import net.mercadosocial.moneda.testutil.respondJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** Spec `highlighted`, "Highlighted list" and "Highlighted list states" (moved from the U0 `NewsViewModelTest`). */
class HighlightedViewModelTest : ViewModelTest() {

    private val graph = AppGraph().apply {
        nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))
    }

    /** 2026-11-22 at noon UTC: the same day in every European time zone. */
    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-11-22T12:00:00Z")
    }

    private val viewModel = HighlightedViewModel(graph.newsRepository, graph.offersRepository, graph.refreshAllData, clock)

    private suspend fun ReceiveTurbine<HighlightedViewModel.UiState>.awaitUntil(
        predicate: (HighlightedViewModel.UiState) -> Boolean,
    ): HighlightedViewModel.UiState {
        var state = awaitItem()
        while (!predicate(state)) state = awaitItem()
        return state
    }

    /** Serves the nodes, then [body] for the news and the offers (other content gets the fixtures). */
    private fun serve(news: String, offers: String) {
        graph.env.handler = { request ->
            val path = request.url.encodedPath
            when {
                path.endsWith("/news/") -> respondJson(news)
                path.endsWith("/offers/") -> respondJson(offers)
                else -> respondFixture(request)
            }
        }
    }

    @Test
    fun loadingWhileTheFirstSyncRunsWithNothingStored() = runTest {
        val started = CompletableDeferred<Unit>()
        graph.env.handler = { started.complete(Unit); awaitCancellation() }

        viewModel.state.test {
            val sync = launch { graph.refreshAllData() }
            started.await()
            val state = awaitUntil { it.loading }
            assertTrue(state.items.isEmpty())
            assertNull(state.error)
            sync.cancelAndJoin()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun newsAndCurrentOffersAreMergedNewestFirst() = runTest {
        graph.refreshAllData()

        viewModel.state.test {
            val state = awaitUntil { it.items.isNotEmpty() }
            val offers = state.items.filterIsInstance<HighlightedItem.OfferItem>()
            assertEquals(4, offers.size, "only the fixture's 4 current offers")
            assertEquals(7 + 4, state.items.size)
            val dates = state.items.map { it.publishedAt }
            assertEquals(dates.sortedWith(compareByDescending(nullsFirst()) { it }), dates)
            assertIs<HighlightedItem.OfferItem>(state.items.first())           // Jabones Mami, 2026-11-20
            assertFalse(state.loading)
            assertFalse(state.isEmpty)
        }
    }

    @Test
    fun emptyStateWithNoNewsAndNoCurrentOffers() = runTest {
        serve(news = "[]", offers = "[]")
        graph.refreshAllData()

        viewModel.state.test {
            val state = awaitUntil { !it.loading }
            assertTrue(state.isEmpty)
            assertNull(state.error)
        }
    }

    @Test
    fun onlyOffersAreListedWhenThereIsNoNews() = runTest {
        serve(news = "[]", offers = OFFERS_JSON)
        graph.refreshAllData()

        viewModel.state.test {
            val state = awaitUntil { it.items.isNotEmpty() }
            assertTrue(state.items.all { it is HighlightedItem.OfferItem })
            assertFalse(state.isEmpty)
        }
    }

    @Test
    fun offersFailureWithNewsStoredShowsNoError() = runTest {
        graph.env.handler = { request ->
            if (request.url.encodedPath.endsWith("/offers/")) respondJson("{}", HttpStatusCode.NotFound) else respondFixture(request)
        }
        graph.refreshAllData()

        viewModel.state.test {
            val state = awaitUntil { it.items.isNotEmpty() }
            assertNull(state.error)
            assertTrue(state.items.all { it is HighlightedItem.NewsItem })
        }
    }

    @Test
    fun aNodeListFailureDoesNotHideTheEmptyState() = runTest {
        graph.env.handler = { request ->
            if (request.url.encodedPath.endsWith("/nodes/")) respondJson("{}", HttpStatusCode.InternalServerError)
            else respondJson("[]")
        }
        graph.refreshAllData()

        viewModel.state.test {
            val state = awaitUntil { !it.loading }
            assertTrue(state.isEmpty)
            assertNull(state.error)
        }
    }

    @Test
    fun errorWithRetryWhenNothingIsStoredAndTheSyncFails() = runTest {
        graph.env.handler = { respondJson("{}", HttpStatusCode.NotFound) }
        graph.refreshAllData()

        viewModel.state.test {
            val failed = awaitUntil { it.error != null }
            assertNotNull(failed.error)
            assertFalse(failed.isEmpty)

            graph.env.handler = { request ->
                if (request.url.encodedPath.endsWith("/nodes/")) respondJson(NODES_JSON) else respondFixture(request)
            }
            viewModel.onRetry()
            val state = awaitUntil { it.items.isNotEmpty() }
            assertNull(state.error)
        }
    }

    @Test
    fun errorWhenOnlyTheOffersFailAndNothingIsListed() = runTest {
        graph.env.handler = { request ->
            when {
                request.url.encodedPath.endsWith("/news/") -> respondJson("[]")
                request.url.encodedPath.endsWith("/offers/") -> respondJson("{}", HttpStatusCode.NotFound)
                else -> respondFixture(request)
            }
        }
        graph.refreshAllData()

        viewModel.state.test {
            assertNotNull(awaitUntil { !it.loading && it.error != null }.error)
        }
    }

    @Test
    fun storedItemsStayWhenALaterSyncFails() = runTest {
        graph.refreshAllData()
        graph.env.handler = { respondJson("{}", HttpStatusCode.NotFound) }
        graph.refreshAllData()

        viewModel.state.test {
            val state = awaitUntil { it.items.isNotEmpty() }
            assertNull(state.error)
            assertEquals(11, state.items.size)
        }
    }

    @Test
    fun aSyncAddingAnOfferUpdatesTheList() = runTest {
        serve(news = NEWS_JSON, offers = "[]")
        graph.refreshAllData()

        viewModel.state.test {
            assertEquals(7, awaitUntil { it.items.isNotEmpty() }.items.size)
            serve(news = NEWS_JSON, offers = OFFERS_JSON)
            graph.refreshAllData()
            assertEquals(11, awaitUntil { it.items.size == 11 }.items.size)
        }
    }

    /** Spec `push-notifications`, "Notification permission" (legacy `NoveltiesFragment` with Dexter). */
    private fun permissionViewModel() = HighlightedViewModel(graph.newsRepository, graph.offersRepository, graph.refreshAllData, clock)

    @Test
    fun neverAskedAsksTheSystem() = runTest {
        val viewModel = permissionViewModel()

        viewModel.onPermissionState(NotificationPermission.NotDetermined)

        assertEquals(HighlightedViewModel.UiAction.RequestNotificationPermission, viewModel.action.value)
        viewModel.onActionDone(HighlightedViewModel.UiAction.RequestNotificationPermission)
        assertEquals(HighlightedViewModel.UiAction.None, viewModel.action.value)
    }

    @Test
    fun refusedOnceShowsTheExplanationAndAcceptAsksAgain() = runTest {
        val viewModel = permissionViewModel()

        viewModel.state.test {
            viewModel.onPermissionState(NotificationPermission.Denied)
            var state = awaitItem()
            while (!state.notificationRationale) state = awaitItem()
            assertEquals(HighlightedViewModel.UiAction.None, viewModel.action.value, "not asked before the explanation")

            viewModel.onRationaleAccepted()
            assertFalse(awaitItem().notificationRationale)
            assertEquals(HighlightedViewModel.UiAction.RequestNotificationPermission, viewModel.action.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun cancelClosesTheExplanationWithoutAsking() = runTest {
        val viewModel = permissionViewModel()

        viewModel.state.test {
            viewModel.onPermissionState(NotificationPermission.Denied)
            var state = awaitItem()
            while (!state.notificationRationale) state = awaitItem()

            viewModel.onRationaleCancelled()
            assertFalse(awaitItem().notificationRationale)
            assertEquals(HighlightedViewModel.UiAction.None, viewModel.action.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun grantedOrRefusedForGoodAsksNothing() = runTest {
        val viewModel = permissionViewModel()

        viewModel.state.test {
            viewModel.onPermissionState(NotificationPermission.Granted)
            viewModel.onPermissionState(NotificationPermission.DeniedAlways)
            assertFalse(expectMostRecentItem().notificationRationale)
            assertEquals(HighlightedViewModel.UiAction.None, viewModel.action.value)
            cancelAndIgnoreRemainingEvents()
        }
    }
}

