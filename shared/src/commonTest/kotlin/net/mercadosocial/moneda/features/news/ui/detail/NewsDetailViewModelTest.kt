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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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
}
