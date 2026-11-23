package net.mercadosocial.moneda.features.membercard.ui

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.auth.data.LoginResponse
import net.mercadosocial.moneda.features.auth.data.StoredAccount
import net.mercadosocial.moneda.features.auth.data.toStoredAccount
import net.mercadosocial.moneda.features.membercard.data.MemberCardLocalDS
import net.mercadosocial.moneda.features.membercard.domain.MemberType
import net.mercadosocial.moneda.features.membercard.ui.MemberCardViewModel.Content
import net.mercadosocial.moneda.fixtures.LOGIN_PERSON_JSON
import net.mercadosocial.moneda.fixtures.fixtureNode
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.TEST_PUBLIC_URL
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MemberCardViewModelTest : ViewModelTest() {

    private val graph = AppGraph()
    private val localDS = MemberCardLocalDS(graph.env.settings)

    private val person: StoredAccount =
        testJson.decodeFromString<LoginResponse>(LOGIN_PERSON_JSON).data!!.toStoredAccount("persona@example.org")!!

    private fun viewModel() = MemberCardViewModel(graph.authRepository, graph.nodesRepository, testApiEndpoint, localDS)

    private fun logIn(account: StoredAccount = person) = graph.authRepository.storeSession("TEST_API_KEY", account)

    private suspend fun ReceiveTurbine<MemberCardViewModel.UiState>.awaitUntil(
        predicate: (MemberCardViewModel.UiState) -> Boolean,
    ): MemberCardViewModel.UiState {
        var state = awaitItem()
        while (!predicate(state)) state = awaitItem()
        return state
    }

    private suspend fun ReceiveTurbine<MemberCardViewModel.UiState>.awaitCard(): Content.Card =
        awaitUntil { it.content is Content.Card }.content as Content.Card

    @Test
    fun loggedOutShowsTheLoggedOutView() = runTest {
        graph.nodesRepository.selectNode(fixtureNode("mad"))

        viewModel().state.test {
            assertEquals(Content.LoggedOut, awaitUntil { it.content != Content.Loading }.content)
        }
    }

    @Test
    fun loggedInShowsTheCardOfTheSelectedNode() = runTest {
        graph.nodesRepository.selectNode(fixtureNode("mad"))
        logIn()

        viewModel().state.test {
            val card = awaitCard().card
            assertEquals("Persona De Prueba", card.name)
            assertEquals(MemberType.Consumer, card.type)
            assertEquals("1234", card.memberId)
            assertEquals("${TEST_PUBLIC_URL}socia/?city=mad&member_id=1234", card.qrText)
            assertTrue(card.isActive)
        }
    }

    @Test
    fun followsLoginRefreshAndLogout() = runTest {
        graph.nodesRepository.selectNode(fixtureNode("mad"))

        viewModel().state.test {
            assertEquals(Content.LoggedOut, awaitUntil { it.content != Content.Loading }.content)

            logIn()
            assertEquals("Persona De Prueba", awaitCard().card.name)

            graph.sessionCacheDS.setAccount(person.copy(name = "Persona Nueva", isActive = false))   // the start refresh
            val refreshed = awaitUntil { (it.content as? Content.Card)?.card?.name == "Persona Nueva De Prueba" }
            assertFalse((refreshed.content as Content.Card).card.isActive)

            graph.authRepository.logout()
            assertEquals(Content.LoggedOut, awaitUntil { it.content is Content.LoggedOut }.content)
        }
    }

    @Test
    fun nodeChangeUpdatesTheQrText() = runTest {
        graph.nodesRepository.selectNode(fixtureNode("mad"))
        logIn()

        viewModel().state.test {
            assertEquals("${TEST_PUBLIC_URL}socia/?city=mad&member_id=1234", awaitCard().card.qrText)

            graph.nodesRepository.selectNode(fixtureNode("ara"))
            awaitUntil { (it.content as? Content.Card)?.card?.qrText == "${TEST_PUBLIC_URL}socia/?city=ara&member_id=1234" }
        }
    }

    @Test
    fun introShownUntilDismissed() = runTest {
        graph.nodesRepository.selectNode(fixtureNode("mad"))
        val viewModel = viewModel()

        viewModel.state.test {
            assertTrue(awaitUntil { it.content != Content.Loading }.showIntro)   // logged out too

            viewModel.onIntroDismissed()
            assertFalse(awaitUntil { !it.showIntro }.showIntro)
        }
        assertTrue(localDS.isIntroSeen())
    }

    @Test
    fun introNotShownOnceSeen() = runTest {
        graph.nodesRepository.selectNode(fixtureNode("mad"))
        viewModel().onIntroDismissed()                                          // a first visit

        viewModel().state.test {                                                // a later visit (or launch)
            assertFalse(awaitUntil { it.content != Content.Loading }.showIntro)
        }
    }

    @Test
    fun introNotShownWhenMigratedFromTheLegacyApp() = runTest {
        graph.nodesRepository.selectNode(fixtureNode("mad"))
        localDS.setIntroSeen()

        viewModel().state.test {
            assertFalse(awaitUntil { it.content != Content.Loading }.showIntro)
        }
    }

    @Test
    fun withoutANodeItKeepsLoading() = runTest {
        logIn()

        viewModel().state.test {
            assertIs<Content.Loading>(awaitItem().content)
            expectNoEvents()
        }
    }
}
