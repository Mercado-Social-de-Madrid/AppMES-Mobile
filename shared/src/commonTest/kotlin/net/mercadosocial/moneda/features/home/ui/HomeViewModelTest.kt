package net.mercadosocial.moneda.features.home.ui

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.home.data.WhatsNewCacheDS
import net.mercadosocial.moneda.features.home.domain.WhatsNewUseCase
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.fixtures.fixtureNode
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.FakeAppInfo
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.testJson
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.welcome
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.features.auth.data.LoginResponse
import net.mercadosocial.moneda.features.auth.data.toStoredAccount
import net.mercadosocial.moneda.fixtures.LOGIN_ENTITY_JSON
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeViewModelTest : ViewModelTest() {

    private val graph = AppGraph()
    private val whatsNewSettings = MapSettings()
    private val savedState = SavedStateHandle()

    /** A version without notes by default, so the update dialog stays out of the way. */
    private fun viewModel(appInfo: FakeAppInfo = FakeAppInfo(versionName = "5.0.0", versionCode = 2000)) =
        HomeViewModel(graph.nodesRepository, WhatsNewUseCase(WhatsNewCacheDS(whatsNewSettings), appInfo), appInfo, savedState, graph.authRepository, graph.env.languageProvider)

    private suspend fun ReceiveTurbine<HomeViewModel.UiState>.awaitUntil(predicate: (HomeViewModel.UiState) -> Boolean): HomeViewModel.UiState {
        var state = awaitItem()
        while (!predicate(state)) state = awaitItem()
        return state
    }

    private fun select(node: Node) = graph.nodesRepository.selectNode(node)

    @Test
    fun nodeWithMemberCardShowsThreeTabsOnEntities() = runTest {
        select(fixtureNode("mad"))

        viewModel().state.test {
            val state = awaitUntil { it.drawer != null }
            assertEquals(listOf(HomeTab.MemberCard, HomeTab.Entities, HomeTab.Highlighted), state.tabs)
            assertEquals(HomeTab.Entities, state.selectedTab)
        }
    }

    @Test
    fun nodeWithoutMemberCardHidesItsTab() = runTest {
        select(fixtureNode("nav"))

        viewModel().state.test {
            assertEquals(listOf(HomeTab.Entities, HomeTab.Highlighted), awaitUntil { it.drawer != null }.tabs)
        }
    }

    @Test
    fun memberCardDisabledWhileSelectedFallsBackToEntities() = runTest {
        val madrid = fixtureNode("mad")
        select(madrid)
        val viewModel = viewModel()

        viewModel.state.test {
            awaitUntil { it.drawer != null }
            viewModel.onTabSelected(HomeTab.MemberCard)
            awaitUntil { it.selectedTab == HomeTab.MemberCard }

            select(madrid.copy(memberCardEnabled = false))
            val state = awaitUntil { HomeTab.MemberCard !in it.tabs }
            assertEquals(HomeTab.Entities, state.selectedTab)

            select(madrid)                                    // enabled again: stays on Entities
            assertEquals(HomeTab.Entities, awaitUntil { HomeTab.MemberCard in it.tabs }.selectedTab)
        }
    }

    @Test
    fun selectedTabSurvivesARecreatedViewModel() = runTest {
        select(fixtureNode("mad"))
        viewModel().onTabSelected(HomeTab.Highlighted)

        viewModel().state.test {
            assertEquals(HomeTab.Highlighted, awaitUntil { it.drawer != null }.selectedTab)
        }
    }

    @Test
    fun changingTheNodeReturnsToEntities() = runTest {
        select(fixtureNode("mad"))
        val viewModel = viewModel()

        viewModel.state.test {
            awaitUntil { it.drawer != null }
            viewModel.onTabSelected(HomeTab.Highlighted)
            awaitUntil { it.selectedTab == HomeTab.Highlighted }

            select(fixtureNode("ara"))                         // another node, also with Highlighted

            val state = awaitUntil { it.nodeId == 1L }
            assertEquals(HomeTab.Entities, state.selectedTab)
        }
    }

    @Test
    fun aSyncRefreshOfTheSameNodeKeepsTheTab() = runTest {
        val madrid = fixtureNode("mad")
        select(madrid)
        val viewModel = viewModel()

        viewModel.state.test {
            awaitUntil { it.drawer != null }
            viewModel.onTabSelected(HomeTab.Highlighted)
            awaitUntil { it.selectedTab == HomeTab.Highlighted }

            select(madrid.copy(webpageLink = "https://example.org/new"))

            val state = awaitUntil { it.drawer?.webpageLink == "https://example.org/new" }
            assertEquals(HomeTab.Highlighted, state.selectedTab)
        }
    }

    @Test
    fun anUnknownSavedTabFallsBackToEntities() = runTest {
        select(fixtureNode("mad"))
        savedState["selected_tab"] = "RemovedTab"                     // saved by an older version

        viewModel().state.test {
            assertEquals(HomeTab.Entities, awaitUntil { it.drawer != null }.selectedTab)
        }
    }

    @Test
    fun drawerShowsTheNodesLinks() = runTest {
        select(fixtureNode("mad"))

        viewModel().state.test {
            val drawer = awaitUntil { it.drawer != null }.drawer!!
            assertEquals("Madrid", drawer.nodeName)
            assertTrue(drawer.showAccountHeader)
            assertEquals("${TEST_BASE_URL}2/info", drawer.infoPageUrl)
            assertEquals("comunicacion@mercadosocial.madrid", drawer.contactEmail)
            assertEquals("https://www.mercadosocial.madrid/", drawer.webpageLink)
            assertEquals(5, drawer.socialProfiles.size)
            assertEquals("5.0.0", drawer.appVersion)
        }
    }

    @Test
    fun drawerHidesWhatTheNodeDoesNotHave() = runTest {
        select(fixtureNode("mur"))

        viewModel().state.test {
            val drawer = awaitUntil { it.drawer != null }.drawer!!
            assertFalse(drawer.showAccountHeader)
            assertNull(drawer.webpageLink)
            assertTrue(drawer.socialProfiles.isEmpty())
            assertTrue(drawer.showContact)                     // it still has an e-mail
        }
    }

    @Test
    fun contactIsHiddenWithoutEmailOrWebsite() = runTest {
        select(Node(id = 9, name = "Test", shortname = "tst"))

        viewModel().state.test {
            assertFalse(awaitUntil { it.drawer != null }.drawer!!.showContact)
        }
    }

    @Test
    fun drawerFollowsANodeChange() = runTest {
        select(fixtureNode("mad"))
        viewModel().state.test {
            awaitUntil { it.drawer?.nodeName == "Madrid" }

            select(fixtureNode("nav"))

            val drawer = awaitUntil { it.drawer?.nodeName == "Navarra" }.drawer!!
            assertFalse(drawer.showAccountHeader)
            assertEquals("https://reasna.org/", drawer.webpageLink)
        }
    }

    @Test
    fun updateNotesAreShownOnceForAVersionWithNotes() = runTest {
        select(fixtureNode("mad"))
        val appInfo = FakeAppInfo(versionName = "4.8.0", versionCode = 1002)
        val viewModel = viewModel(appInfo)

        viewModel.state.test {
            val dialog = assertIs<WhatsNewDialog.CurrentVersion>(awaitUntil { it.whatsNew != null }.whatsNew)
            assertEquals("4.8.0", dialog.notes.versionName)
            viewModel.onWhatsNewDismissed()
            assertNull(awaitUntil { it.whatsNew == null }.whatsNew)
        }
        viewModel(appInfo).state.test {
            assertNull(awaitUntil { it.drawer != null }.whatsNew)           // not again on the next start
        }
    }

    /** Spec `app-language`, "Current language checked" and "Dismiss without choosing". */
    @Test
    fun languageDialogOpensWithTheCurrentLanguageAndCloses() = runTest {
        select(fixtureNode("mad"))
        graph.env.languageProvider.current = "eu"
        val viewModel = viewModel()

        viewModel.state.test {
            assertNull(awaitUntil { it.drawer != null }.languageDialog)
            viewModel.onChangeLanguageClick()
            assertEquals(LanguageDialog(selected = "eu"), awaitUntil { it.languageDialog != null }.languageDialog)
            viewModel.onLanguageDialogDismissed()
            assertNull(awaitUntil { it.languageDialog == null }.languageDialog)
        }
    }

    /** Spec `app-language`, "Language chosen in the system settings": the dialog reads the language when it opens. */
    @Test
    fun languageDialogShowsALanguageChangedOutsideTheApp() = runTest {
        select(fixtureNode("mad"))
        val viewModel = viewModel()

        viewModel.state.test {
            viewModel.onChangeLanguageClick()
            assertEquals(LanguageDialog(selected = "es"), awaitUntil { it.languageDialog != null }.languageDialog)
            viewModel.onLanguageDialogDismissed()
            awaitUntil { it.languageDialog == null }

            graph.env.languageProvider.current = "eu"
            viewModel.onChangeLanguageClick()
            assertEquals(LanguageDialog(selected = "eu"), awaitUntil { it.languageDialog != null }.languageDialog)
        }
    }

    @Test
    fun whatsNewFromTheDrawerListsEveryVersion() = runTest {
        select(fixtureNode("mad"))
        val viewModel = viewModel()

        viewModel.state.test {
            assertNull(awaitUntil { it.drawer != null }.whatsNew)
            viewModel.onWhatsNewClick()
            val dialog = assertIs<WhatsNewDialog.AllVersions>(awaitUntil { it.whatsNew != null }.whatsNew)
            assertEquals(listOf("4.8.0", "4.7.4"), dialog.notes.map { it.versionName })
        }
    }

    @Test
    fun aLinkNothingCanOpenQueuesAMessage() = runTest {
        select(fixtureNode("mad"))
        val viewModel = viewModel()

        viewModel.state.test {
            awaitUntil { it.drawer != null }
            viewModel.onLinkNotOpened()
            val message = awaitUntil { it.messages.isNotEmpty() }.messages.single()
            viewModel.onMessageShown(message.id)
            assertTrue(awaitUntil { it.messages.isEmpty() }.messages.isEmpty())
        }
    }

    @Test
    fun loggedInAccountIsInTheDrawerAndALogoutRemovesIt() = runTest {
        select(fixtureNode("mad"))
        val viewModel = viewModel()

        viewModel.state.test {
            assertNull(awaitUntil { it.drawer != null }.drawer!!.account)
            graph.authRepository.login("persona@example.org", "secret")
            assertEquals("Persona De Prueba", awaitUntil { it.drawer?.account != null }.drawer!!.account!!.displayName)

            graph.authRepository.logout()                                    // from the profile (U9)
            assertNull(awaitUntil { it.drawer?.account == null }.drawer!!.account)
        }
        assertNull(graph.env.sessionHolder.authToken.value)
    }

    @Test
    fun aFreshLoginIsGreetedOnce() = runTest {
        select(fixtureNode("mad"))
        graph.authRepository.login("persona@example.org", "secret")          // the login screen has left the stack

        viewModel().state.test {
            val state = awaitUntil { it.messages.isNotEmpty() }
            assertEquals(UiError.Resource(Res.string.welcome), state.messages.single().text)
        }
        assertEquals(false, graph.authRepository.justLoggedIn.value)
    }

    /** Spec `app-shell`, "Home screen tabs": the kept home entry shows the tab it was on after a login (U11). */
    @Test
    fun loginKeepsTheSelectedTab() = runTest {
        select(fixtureNode("mad"))
        val viewModel = viewModel()
        viewModel.onTabSelected(HomeTab.MemberCard)

        viewModel.state.test {
            assertEquals(HomeTab.MemberCard, awaitUntil { it.drawer != null }.selectedTab)
            graph.authRepository.login("persona@example.org", "secret")
            val loggedIn = awaitUntil { it.drawer?.account != null && it.messages.isNotEmpty() }
            assertEquals(HomeTab.MemberCard, loggedIn.selectedTab)
        }
    }

    /** Spec `member-check`, "Member check entry points" (U12). */
    @Test
    fun onlyAnEntityCanCheckMembers() = runTest {
        select(fixtureNode("mad"))
        val viewModel = viewModel()
        val entity = testJson.decodeFromString<LoginResponse>(LOGIN_ENTITY_JSON).data!!.toStoredAccount("entidad@example.org")!!

        viewModel.state.test {
            assertFalse(awaitUntil { it.drawer != null }.canCheckMembers)              // logged out
            graph.authRepository.login("persona@example.org", "secret")
            assertFalse(awaitUntil { it.drawer?.account != null }.canCheckMembers)    // a person
            graph.authRepository.logout()
            awaitUntil { it.drawer?.account == null }
            graph.authRepository.storeSession("TEST_API_KEY", entity)
            assertTrue(awaitUntil { it.canCheckMembers }.canCheckMembers)            // an entity
            graph.authRepository.logout()
            assertFalse(awaitUntil { !it.canCheckMembers }.canCheckMembers)          // follows a logout
        }
    }
}
