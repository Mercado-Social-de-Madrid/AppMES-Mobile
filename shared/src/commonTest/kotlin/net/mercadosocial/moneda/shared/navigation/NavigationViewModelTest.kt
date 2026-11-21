package net.mercadosocial.moneda.shared.navigation

import app.cash.turbine.test
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.ViewModelTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavigationViewModelTest : ViewModelTest() {

    private val graph = AppGraph()
    private val deepLinkHolder = DeepLinkHolder()

    private fun viewModel() = NavigationViewModel(graph.nodesRepository, graph.refreshAllData, graph.changeNode, graph.env.sessionHolder, deepLinkHolder, graph.env.languageProvider)

    @Test
    fun firstLaunchStartsOnNodeSelectionWithoutSyncing() = runTest {
        val viewModel = viewModel()

        assertEquals(Routes.NodeSelection, viewModel.startRoute)
        assertTrue(graph.env.requests.isEmpty())
    }

    @Test
    fun launchWithASelectedNodeStartsOnHomeAndSyncs() = runTest {
        graph.nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))

        val viewModel = viewModel()

        assertEquals(Routes.Home, viewModel.startRoute)
        assertEquals(7, graph.newsDao.rows.first { it.isNotEmpty() }.size)   // the start sync stored the news
    }

    @Test
    fun selectingANodeSyncsItInTheAppScope() = runTest {
        val viewModel = viewModel()

        viewModel.onNodeSelected(Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu")))

        assertEquals(3, graph.nodesRepository.getSelectedNodeId())
        assertEquals(7, graph.newsDao.rows.first { it.isNotEmpty() }.size)
    }

    @Test
    fun appLanguageChangeWhileRunningResyncsInTheNewLanguage() = runTest {
        val navarra = Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu"))
        graph.nodesRepository.selectNode(navarra)
        val viewModel = viewModel()
        graph.newsDao.rows.first { it.isNotEmpty() }
        val requestsAfterStart = graph.env.requests.size

        viewModel.onResumed()                                  // same language: nothing to do
        assertEquals(requestsAfterStart, graph.env.requests.size)

        val euNewsRequested = CompletableDeferred<Unit>()
        val startHandler = graph.env.handler
        graph.env.handler = { request ->
            if (request.url.encodedPath.contains("/news/") && request.headers[HttpHeaders.AcceptLanguage] == "eu") {
                euNewsRequested.complete(Unit)
            }
            startHandler(this, request)
        }
        graph.env.languageProvider.language = "eu"
        viewModel.onResumed()

        euNewsRequested.await()                                // resynced, asking for Basque content
    }

    @Test
    fun appLanguageChangeBeforeANodeIsSelectedDoesNotSync() = runTest {
        val viewModel = viewModel()

        graph.env.languageProvider.language = "eu"
        viewModel.onResumed()

        assertTrue(graph.env.requests.isEmpty())
    }

    @Test
    fun sessionExpiryBecomesANavigationAction() = runTest {
        val viewModel = viewModel()

        viewModel.action.test {
            assertEquals(NavigationViewModel.UiAction.None, awaitItem())
            graph.env.sessionHolder.setAuthToken("abc")
            graph.env.sessionHolder.onSessionExpired()
            val action = awaitItem()
            assertEquals(NavigationViewModel.UiAction.SessionExpired, action)
            viewModel.onActionDone(action)
            assertEquals(NavigationViewModel.UiAction.None, awaitItem())
        }
    }

    @Test
    fun actionDoneDoesNotEraseANewerAction() = runTest {
        val viewModel = viewModel()
        graph.env.sessionHolder.onSessionExpired()

        viewModel.onActionDone(NavigationViewModel.UiAction.OpenDeepLink(listOf(Routes.Home)))

        assertEquals(NavigationViewModel.UiAction.SessionExpired, viewModel.action.value)
    }

    @Test
    fun unknownDeepLinksAreConsumedAndIgnored() = runTest {
        val viewModel = viewModel()

        deepLinkHolder.onDeepLink("https://example.org/unknown")

        assertEquals(NavigationViewModel.UiAction.None, viewModel.action.value)
        assertNull(deepLinkHolder.pending.value)
        assertNull(parseDeepLink("https://example.org/unknown"))
    }
}
