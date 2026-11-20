package net.mercadosocial.moneda.features.news.ui.list

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.fixtures.NEWS_JSON
import net.mercadosocial.moneda.fixtures.NODES_JSON
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.respondJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NewsViewModelTest : ViewModelTest() {

    private val graph = AppGraph().apply {
        nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))
    }
    private val viewModel = NewsViewModel(graph.newsRepository, graph.refreshAllData, graph.nodesRepository)

    private suspend fun ReceiveTurbine<NewsViewModel.UiState>.awaitUntil(predicate: (NewsViewModel.UiState) -> Boolean): NewsViewModel.UiState {
        var state = awaitItem()
        while (!predicate(state)) state = awaitItem()
        return state
    }

    @Test
    fun loadingWhileTheFirstSyncRunsWithNothingStored() = runTest {
        val started = CompletableDeferred<Unit>()
        graph.env.handler = { started.complete(Unit); awaitCancellation() }

        viewModel.state.test {
            val sync = launch { graph.refreshAllData() }
            started.await()
            val state = awaitUntil { it.loading }
            assertTrue(state.news.isEmpty())
            assertNull(state.error)
            sync.cancelAndJoin()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun storedNewsIsListedNewestFirst() = runTest {
        graph.refreshAllData()

        viewModel.state.test {
            val state = awaitUntil { it.news.isNotEmpty() }
            assertEquals("96", state.news.first().id)
            assertFalse(state.loading)
            assertFalse(state.isEmpty)
            assertEquals("Madrid", state.nodeName)
        }
    }

    @Test
    fun emptyStateWhenTheNodeHasNoNews() = runTest {
        graph.env.handler = { request ->
            if (request.url.encodedPath.endsWith("/nodes/")) respondJson(NODES_JSON) else respondJson("[]")
        }
        graph.refreshAllData()

        viewModel.state.test {
            val state = awaitUntil { !it.loading }
            assertTrue(state.isEmpty)
            assertNull(state.error)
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
    fun errorWithRetryWhenTheFirstSyncFails() = runTest {
        graph.env.handler = { respondJson("{}", HttpStatusCode.NotFound) }
        graph.refreshAllData()

        viewModel.state.test {
            val failed = awaitUntil { it.error != null }
            assertNotNull(failed.error)
            assertFalse(failed.isEmpty)

            graph.env.handler = { request ->
                if (request.url.encodedPath.endsWith("/nodes/")) respondJson(NODES_JSON) else respondJson(NEWS_JSON)
            }
            viewModel.onRetry()
            val state = awaitUntil { it.news.isNotEmpty() }
            assertNull(state.error)
        }
    }

    @Test
    fun storedNewsStaysWhenALaterSyncFails() = runTest {
        graph.refreshAllData()
        graph.env.handler = { respondJson("{}", HttpStatusCode.NotFound) }
        graph.refreshAllData()

        viewModel.state.test {
            val state = awaitUntil { it.news.isNotEmpty() }
            assertNull(state.error)
            assertEquals(7, state.news.size)
        }
    }
}
