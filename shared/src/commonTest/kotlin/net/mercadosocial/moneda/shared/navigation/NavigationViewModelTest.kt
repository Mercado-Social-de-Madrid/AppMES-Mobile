package net.mercadosocial.moneda.shared.navigation

import app.cash.turbine.test
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.auth.data.StoredAccount
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.features.onboarding.data.OnboardingLocalDS
import net.mercadosocial.moneda.features.push.domain.PushMessage
import net.mercadosocial.moneda.features.push.domain.PushTarget
import net.mercadosocial.moneda.features.push.domain.PushType
import net.mercadosocial.moneda.shared.push.PushEventsHolder
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.respondFixture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import net.mercadosocial.moneda.fixtures.PERSON_PROFILE_JSON
import net.mercadosocial.moneda.testutil.respondJson
import kotlin.test.assertFalse
import net.mercadosocial.moneda.testutil.TEST_PUBLIC_URL
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.fixtures.fixtureNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavigationViewModelTest : ViewModelTest() {

    private val graph = AppGraph()
    private val deepLinkHolder = DeepLinkHolder()
    private val pushEventsHolder = PushEventsHolder()

    private val onboardingLocalDS = OnboardingLocalDS(graph.env.settings)

    /** [onboardingCompleted]: most tests start after the onboarding (U15); its own tests start before it. */
    private fun viewModel(onboardingCompleted: Boolean = true): NavigationViewModel {
        if (onboardingCompleted) onboardingLocalDS.setCompleted()
        return NavigationViewModel(graph.nodesRepository, graph.refreshAllData, graph.changeNode, graph.env.sessionHolder, graph.authRepository, deepLinkHolder, graph.env.languageProvider, testApiEndpoint, onboardingLocalDS, pushEventsHolder)
    }

    @Test
    fun firstLaunchStartsOnTheOnboardingWithoutSyncing() = runTest {
        val viewModel = viewModel(onboardingCompleted = false)

        assertEquals(Routes.Onboarding, viewModel.startRoute)
        assertTrue(graph.env.requests.isEmpty())
    }

    /** Spec `node-selection`, "Update from the legacy app before its intro was completed". */
    @Test
    fun unfinishedOnboardingStartsOnItEvenWithAStoredNode() = runTest {
        graph.nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))

        val viewModel = viewModel(onboardingCompleted = false)

        assertEquals(Routes.Onboarding, viewModel.startRoute)
        assertTrue(graph.env.requests.isEmpty())
    }

    @Test
    fun completedOnboardingWithoutANodeStartsOnNodeSelectionWithoutSyncing() = runTest {
        val viewModel = viewModel()

        assertEquals(Routes.NodeSelection, viewModel.startRoute)
        assertTrue(graph.env.requests.isEmpty())
    }

    @Test
    fun completingTheOnboardingMarksItAndSelectsTheNode() = runTest {
        val viewModel = viewModel(onboardingCompleted = false)

        viewModel.onIntroDone(Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu")))

        assertTrue(onboardingLocalDS.isCompleted())             // synchronous, before the sync
        assertEquals(3, graph.nodesRepository.getSelectedNodeId())
        assertEquals(7, graph.newsDao.rows.first { it.isNotEmpty() }.size)
    }

    /** Spec `onboarding`, "Stored node highlighted": "¡Comenzar!" keeps the node, the session and resyncs. */
    @Test
    fun completingTheOnboardingWithTheStoredNodeKeepsTheSession() = runTest {
        val madrid = Node(id = 2, name = "Madrid", shortname = "mad")
        graph.nodesRepository.selectNode(madrid)
        graph.authRepository.login("persona@example.org", "secret")
        val viewModel = viewModel(onboardingCompleted = false)

        viewModel.onIntroDone(madrid)

        assertEquals(7, graph.newsDao.rows.first { it.isNotEmpty() }.size)
        assertTrue(graph.authRepository.isLoggedIn())
        assertTrue(onboardingLocalDS.isCompleted())
    }

    @Test
    fun completingTheOnboardingWithAnotherNodeLogsOut() = runTest {
        graph.nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))
        graph.authRepository.login("persona@example.org", "secret")
        val viewModel = viewModel(onboardingCompleted = false)

        viewModel.onIntroDone(Node(id = 3, name = "Navarra", shortname = "nav"))

        assertEquals(7, graph.newsDao.rows.first { it.isNotEmpty() }.size)
        assertFalse(graph.authRepository.isLoggedIn())
    }

    @Test
    fun memberLinkOnAFreshInstallOpensTheCheckOverTheOnboarding() = runTest {
        val viewModel = viewModel(onboardingCompleted = false)

        deepLinkHolder.onDeepLink(testApiEndpoint.memberCardUrl(city = "ara", memberId = "1234"))

        assertEquals(
            NavigationViewModel.UiAction.OpenDeepLink(listOf(Routes.Onboarding, Routes.MemberCheck(city = "ara", memberId = "1234"))),
            viewModel.action.value,
        )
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
        graph.refreshAllData.syncStateFlow.first { !it.syncing }  // the start sync's other requests are counted too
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
        graph.env.languageProvider.current = "eu"
        viewModel.onResumed()

        euNewsRequested.await()                                // resynced, asking for Basque content
    }

    /** Spec `app-language`, "Choose the current language". */
    @Test
    fun choosingTheCurrentLanguageChangesNothing() = runTest {
        graph.nodesRepository.selectNode(Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu")))
        val viewModel = viewModel()
        graph.newsDao.rows.first { it.isNotEmpty() }
        graph.refreshAllData.syncStateFlow.first { !it.syncing }
        val requestsAfterStart = graph.env.requests.size

        viewModel.onLanguageSelected("es")

        assertTrue(graph.env.languageProvider.setCalls.isEmpty())
        assertFalse(graph.refreshAllData.syncStateFlow.value.syncing)
        assertEquals(requestsAfterStart, graph.env.requests.size)
    }

    /** Specs `app-language`, "Content follows the chosen language", and `content-sync`, "Language changed from the in-app dialog". */
    @Test
    fun choosingAnotherLanguageSetsItAndResyncsOnceInIt() = runTest {
        graph.nodesRepository.selectNode(Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu")))
        val viewModel = viewModel()
        graph.newsDao.rows.first { it.isNotEmpty() }
        graph.refreshAllData.syncStateFlow.first { !it.syncing }

        var euNewsRequests = 0
        val euNewsRequested = CompletableDeferred<Unit>()
        val startHandler = graph.env.handler
        graph.env.handler = { request ->
            if (request.url.encodedPath.contains("/news/") && request.headers[HttpHeaders.AcceptLanguage] == "eu") {
                euNewsRequests++
                euNewsRequested.complete(Unit)
            }
            startHandler(this, request)
        }

        viewModel.onLanguageSelected("eu")

        assertEquals(listOf("eu"), graph.env.languageProvider.setCalls)
        euNewsRequested.await()                                // resynced at once, asking for Basque content
        graph.refreshAllData.syncStateFlow.first { !it.syncing }
        val requestsAfterSync = graph.env.requests.size

        viewModel.onResumed()                                  // Android recreates the activity: no second sync

        assertFalse(graph.refreshAllData.syncStateFlow.value.syncing)
        assertEquals(requestsAfterSync, graph.env.requests.size)
        assertEquals(1, euNewsRequests)
    }

    /** Spec `app-language`, "Switch to Basque": the same node and the same logged-in account. */
    @Test
    fun choosingALanguageKeepsTheNodeAndTheSession() = runTest {
        graph.nodesRepository.selectNode(Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu")))
        graph.authRepository.login("persona@example.org", "secret")
        val viewModel = viewModel()
        graph.newsDao.rows.first { it.isNotEmpty() }
        graph.refreshAllData.syncStateFlow.first { !it.syncing }

        val offersRequested = CompletableDeferred<Unit>()               // the sync's last request
        val startHandler = graph.env.handler
        graph.env.handler = { request ->
            if (request.url.encodedPath.contains("/offers/")) offersRequested.complete(Unit)
            startHandler(this, request)
        }

        viewModel.onLanguageSelected("eu")
        offersRequested.await()
        graph.refreshAllData.syncStateFlow.first { !it.syncing }

        assertEquals(3, graph.nodesRepository.getSelectedNodeId())
        assertTrue(graph.authRepository.isLoggedIn())
    }

    @Test
    fun choosingALanguageBeforeANodeIsSelectedSetsItWithoutSyncing() = runTest {
        val viewModel = viewModel()

        viewModel.onLanguageSelected("eu")

        assertEquals(listOf("eu"), graph.env.languageProvider.setCalls)
        assertTrue(graph.env.requests.isEmpty())
    }

    @Test
    fun appLanguageChangeBeforeANodeIsSelectedDoesNotSync() = runTest {
        val viewModel = viewModel()

        graph.env.languageProvider.current = "eu"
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
    fun anAccountWithoutItsTokenIsClearedOnStart() = runTest {
        graph.sessionCacheDS.setAccount(StoredAccount(name = "Restored from a backup"))

        viewModel()

        assertNull(graph.sessionCacheDS.getAccount())
    }

    @Test
    fun theAccountIsRefreshedOnStartOnlyWithASession() = runTest {
        // The refresh goes out on the client's thread: the fake server reports it instead of reading `requests`.
        var refresh = CompletableDeferred<String?>()
        graph.env.handler = { request ->
            if (request.url.encodedPath.endsWith("/consumer/")) {
                refresh.complete(request.headers[HttpHeaders.Authorization])
                respondJson(PERSON_PROFILE_JSON)
            } else {
                respondFixture(request)
            }
        }

        viewModel()
        graph.refreshAllData()                                  // waits for the start sync: no refresh without a session
        assertFalse(refresh.isCompleted)

        refresh = CompletableDeferred()
        graph.authRepository.login("persona@example.org", "secret")
        viewModel()

        val token = withContext(Dispatchers.Default) { withTimeout(5_000) { refresh.await() } }
        assertEquals("Token TEST_API_KEY", token)
    }

    @Test
    fun expiryAlsoClearsTheAccount() = runTest {
        graph.authRepository.login("persona@example.org", "secret")
        // The start refresh fails, so no refresh in flight can write the account back after the clear.
        graph.env.handler = { request ->
            if (request.url.encodedPath.endsWith("/consumer/")) throw IllegalStateException("offline") else respondFixture(request)
        }
        val viewModel = viewModel()

        viewModel.action.test {
            assertEquals(NavigationViewModel.UiAction.None, awaitItem())
            graph.env.sessionHolder.onSessionExpired()
            assertEquals(NavigationViewModel.UiAction.SessionExpired, awaitItem())
        }
        assertNull(graph.sessionCacheDS.getAccount())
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
        assertNull(parseDeepLink("https://example.org/unknown", TEST_PUBLIC_URL, base = Routes.NodeSelection))
    }

    /** Spec `member-check`, "Member card links open the app": a link while the app runs (U12). */
    @Test
    fun memberLinkOpensTheCheckOverTheHome() = runTest {
        graph.nodesRepository.selectNode(fixtureNode("mad"))
        val viewModel = viewModel()

        val url = testApiEndpoint.memberCardUrl(city = "ara", memberId = "1234")
        deepLinkHolder.onDeepLink(url)

        assertEquals(
            NavigationViewModel.UiAction.OpenDeepLink(listOf(Routes.Home, Routes.MemberCheck(city = "ara", memberId = "1234"))),
            viewModel.action.value,
        )
        assertNull(deepLinkHolder.pending.value)
    }

    private val newsPush = PushMessage(PushTarget(PushType.News, "96"), "Feria de la ESS", "El sábado", entityName = null)
    private val offerPush = PushMessage(PushTarget(PushType.Offer, "42"), "2x1 en pan", "Solo este mes", "La Panadera")

    private fun withNode() = graph.nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))

    @Test
    fun aForegroundPushShowsItsDialogAndIsConsumed() = runTest {
        withNode()
        val viewModel = viewModel()

        pushEventsHolder.onForeground(offerPush)

        val action = viewModel.action.first { it is NavigationViewModel.UiAction.ShowPushDialog }
        assertEquals(NavigationViewModel.UiAction.ShowPushDialog(Routes.PushDialog(offerPush)), action)
        assertEquals(offerPush, (action as NavigationViewModel.UiAction.ShowPushDialog).route.push)
        assertNull(pushEventsHolder.foreground.value)
        viewModel.onActionDone(action)
        assertEquals(NavigationViewModel.UiAction.None, viewModel.action.value)
    }

    @Test
    fun aSecondForegroundPushReplacesTheFirstDialogsAction() = runTest {
        withNode()
        val viewModel = viewModel()
        pushEventsHolder.onForeground(newsPush)
        val first = viewModel.action.first { it is NavigationViewModel.UiAction.ShowPushDialog }

        pushEventsHolder.onForeground(offerPush)                  // before or after `Navigation` handled the first

        assertEquals(
            NavigationViewModel.UiAction.ShowPushDialog(Routes.PushDialog(offerPush)),
            viewModel.action.first { it != first },
        )
    }

    @Test
    fun aTappedNotificationOpensTheDetailOnTop() = runTest {
        withNode()
        val viewModel = viewModel()

        pushEventsHolder.onOpened(PushTarget(PushType.Offer, "42"))

        assertEquals(
            NavigationViewModel.UiAction.OpenOnTop(Routes.OfferDetail("42")),
            viewModel.action.first { it is NavigationViewModel.UiAction.OpenOnTop },
        )
        assertNull(pushEventsHolder.opened.value)
        pushEventsHolder.onOpened(PushTarget(PushType.News, "96"))
        assertEquals(
            NavigationViewModel.UiAction.OpenOnTop(Routes.NewsDetail("96")),
            viewModel.action.first { it == NavigationViewModel.UiAction.OpenOnTop(Routes.NewsDetail("96")) },
        )
    }

    @Test
    fun withoutANodePushesAreOnlyConsumed() = runTest {
        val viewModel = viewModel()                                  // node selection

        pushEventsHolder.onForeground(newsPush)
        pushEventsHolder.onOpened(PushTarget(PushType.News, "96"))
        withTimeout(1000) {
            pushEventsHolder.foreground.first { it == null }
            pushEventsHolder.opened.first { it == null }
        }

        assertEquals(NavigationViewModel.UiAction.None, viewModel.action.value)
    }

    @Test
    fun aConsumedPushIsNotReplayedWhenANewViewModelCollects() = runTest {
        withNode()
        val first = viewModel()
        pushEventsHolder.onOpened(PushTarget(PushType.Offer, "42"))
        first.action.first { it is NavigationViewModel.UiAction.OpenOnTop }

        val recreated = viewModel()                                  // e.g. after the process' activity was recreated

        assertEquals(NavigationViewModel.UiAction.None, recreated.action.value)
    }

    @Test
    fun theUiStartedFlagReachesTheHolder() = runTest {
        val viewModel = viewModel()

        viewModel.onUiStarted(true)
        assertTrue(pushEventsHolder.uiStarted)
        viewModel.onUiStarted(false)
        assertFalse(pushEventsHolder.uiStarted)
    }
}
