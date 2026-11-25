package net.mercadosocial.moneda.features.news.ui.detail

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.invalid_link
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.ViewModelTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class NewsDetailViewModelTest : ViewModelTest() {

    private val graph = AppGraph().apply {
        nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))
    }

    private fun viewModel(id: String) = NewsDetailViewModel(id, graph.newsRepository)

    private suspend fun ReceiveTurbine<NewsDetailViewModel.UiState>.awaitLoaded(): NewsDetailViewModel.UiState {
        var state = awaitItem()
        while (state.loading) state = awaitItem()
        return state
    }

    @Test
    fun showsTheStoredItem() = runTest {
        graph.refreshAllData()

        viewModel("96").state.test {
            assertEquals("MESticio de invierno: reserva el 10 de diciembre", awaitLoaded().news?.title)
        }
    }

    @Test
    fun itemRemovedBySyncShowsNotFound() = runTest {
        graph.refreshAllData()
        val viewModel = viewModel("96")

        viewModel.state.test {
            awaitLoaded()
            graph.newsRepository.deleteAll()
            assertTrue(awaitItem().notFound)
        }
    }

    @Test
    fun validMoreInfoOpensTheLink() = runTest {
        graph.refreshAllData()
        val viewModel = viewModel("81")                                   // more_info_url = "elarenero.org"

        viewModel.state.test {
            awaitLoaded()
            viewModel.onMoreInfoClick()
            val action = viewModel.action.value
            assertEquals(NewsDetailViewModel.UiAction.OpenLink("https://elarenero.org"), action)
            viewModel.onActionDone(action)
            assertEquals(NewsDetailViewModel.UiAction.None, viewModel.action.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun invalidMoreInfoShowsAMessageInsteadOfOpening() = runTest {
        graph.refreshAllData()
        val viewModel = viewModel("53")                                   // more_info_url = an email address

        viewModel.state.test {
            awaitLoaded()
            viewModel.onMoreInfoClick()
            viewModel.onMoreInfoClick()                                   // pressed twice → two messages
            var state = awaitItem()
            while (state.messages.size < 2) state = awaitItem()
            assertEquals(listOf(UiError.Resource(Res.string.invalid_link)), state.messages.map { it.text }.distinct())
            assertEquals(NewsDetailViewModel.UiAction.None, viewModel.action.value)

            viewModel.onMessageShown(state.messages.first().id)
            assertEquals(1, awaitItem().messages.size)
        }
    }

    @Test
    fun aLinkNoAppCanOpenShowsAMessage() = runTest {
        graph.refreshAllData()
        val viewModel = viewModel("96")

        viewModel.state.test {
            awaitLoaded()
            viewModel.onLinkNotOpened()
            var state = awaitItem()
            while (state.messages.isEmpty()) state = awaitItem()
            assertEquals(UiError.Resource(Res.string.no_app_to_open_link), state.messages.single().text)
        }
    }

    private fun itemRequests() = graph.env.requests.filter { it.url.encodedPath.matches(Regex(".*/news/[^/]+/")) }

    @Test
    fun anItemNotStoredIsFetchedWhileLoadingThenShown() = runTest {
        viewModel("96").state.test {
            assertTrue(awaitItem().loading)
            val state = awaitLoaded()
            assertEquals("MESticio de invierno: reserva el 10 de diciembre", state.news?.title)
        }
        assertEquals(listOf("/api/v2/nodes/2/news/96/"), itemRequests().map { it.url.encodedPath })
        assertEquals(listOf("96"), graph.newsDao.rows.value.map { it.id }, "now stored on the device")
    }

    @Test
    fun anItemTheServerDoesNotHaveIsNotFound() = runTest {
        viewModel("999").state.test {
            assertTrue(awaitLoaded().notFound)
        }
    }

    @Test
    fun anItemNotStoredWhileOfflineIsNotFound() = runTest {
        graph.env.handler = { throw IOException("offline") }

        viewModel("96").state.test {
            assertTrue(awaitLoaded().notFound)
        }
    }

    @Test
    fun aStoredItemIsNotFetched() = runTest {
        graph.refreshAllData()
        graph.env.requests.clear()

        viewModel("96").state.test { awaitLoaded() }

        assertTrue(itemRequests().isEmpty())
    }

    @Test
    fun aFetchedItemRemovedLaterBySyncIsNotFetchedAgain() = runTest {
        viewModel("96").state.test {
            awaitLoaded()
            graph.newsRepository.deleteAll()
            assertTrue(awaitItem().notFound)
            expectNoEvents()
        }
        assertEquals(1, itemRequests().size)
    }

    @Test
    fun aFetchedItemIsNeverShownAsNotFoundWhileItIsStored() = runTest {
        graph.newsDao.byIdDelay = 50.milliseconds              // the stored row shows a moment after the write

        viewModel("96").state.test {
            var state = awaitItem()
            while (state.news == null) {
                assertFalse(state.notFound, "no \"not found\" between the fetch and the stored row")
                state = awaitItem()
            }
        }
    }
}
