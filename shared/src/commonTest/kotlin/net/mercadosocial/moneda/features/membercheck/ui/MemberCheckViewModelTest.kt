package net.mercadosocial.moneda.features.membercheck.ui

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.error_no_connection
import mes_mobile_app.shared.generated.resources.error_unexpected
import mes_mobile_app.shared.generated.resources.member_id_not_found
import net.mercadosocial.moneda.features.auth.data.LoginResponse
import net.mercadosocial.moneda.features.auth.data.toStoredAccount
import net.mercadosocial.moneda.features.membercheck.data.MemberCheckRemoteDS
import net.mercadosocial.moneda.features.membercheck.data.MemberCheckRepository
import net.mercadosocial.moneda.features.membercheck.ui.MemberCheckViewModel.UiState
import net.mercadosocial.moneda.fixtures.LOGIN_ENTITY_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_PERSON_JSON
import net.mercadosocial.moneda.fixtures.MEMBER_STATUS_ACTIVE_JSON
import net.mercadosocial.moneda.fixtures.MEMBER_STATUS_INACTIVE_JSON
import net.mercadosocial.moneda.fixtures.MEMBER_STATUS_NOT_FOUND_HTML
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.respondJson
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Spec `member-check`: the check, its results and errors, and who may check (design D2). */
class MemberCheckViewModelTest : ViewModelTest() {

    private val graph = AppGraph()
    private val repository = MemberCheckRepository(MemberCheckRemoteDS(graph.env.client))

    private fun logIn(json: String) {
        val stored = testJson.decodeFromString<LoginResponse>(json).data!!.toStoredAccount("cuenta@example.org")!!
        graph.authRepository.storeSession("TEST_API_KEY", stored)
    }

    private fun viewModel(city: String = "mad", memberId: String = "1234") =
        MemberCheckViewModel(city, memberId, graph.authRepository, repository)

    private fun memberStatusRequests() = graph.env.requests.count { "member_status" in it.url.encodedPath }

    private suspend fun ReceiveTurbine<UiState>.awaitUntil(predicate: (UiState) -> Boolean): UiState {
        var state = awaitItem()
        while (!predicate(state)) state = awaitItem()
        return state
    }

    @Test
    fun loggedOutIsNotAllowedAndSendsNothing() = runTest {
        viewModel().state.test { assertEquals(UiState.NotAllowed, awaitUntil { it !is UiState.Checking }) }
        assertEquals(0, memberStatusRequests())
    }

    @Test
    fun aPersonIsNotAllowed() = runTest {
        logIn(LOGIN_PERSON_JSON)
        viewModel().state.test { assertEquals(UiState.NotAllowed, awaitUntil { it !is UiState.Checking }) }
        assertEquals(0, memberStatusRequests())
    }

    @Test
    fun anInvalidLinkSaysSo() = runTest {
        logIn(LOGIN_ENTITY_JSON)
        viewModel(city = "mad", memberId = "").state.test { assertEquals(UiState.InvalidLink, awaitUntil { it !is UiState.Checking }) }
        viewModel(city = " ", memberId = "1234").state.test { assertEquals(UiState.InvalidLink, awaitUntil { it !is UiState.Checking }) }
        assertEquals(0, memberStatusRequests())
    }

    @Test
    fun anEntityChecksAnActiveMember() = runTest {
        logIn(LOGIN_ENTITY_JSON)
        graph.env.handler = { respondJson(MEMBER_STATUS_ACTIVE_JSON) }
        // The request may already be answered here (seen on a device), so the "checking" state is not asserted: the
        // dialog's UI test covers how it looks.
        viewModel().state.test { assertEquals(UiState.Result(memberId = "1234", isActive = true), awaitUntil { it is UiState.Result }) }
    }

    @Test
    fun anEntityChecksAnInactiveMember() = runTest {
        logIn(LOGIN_ENTITY_JSON)
        graph.env.handler = { respondJson(MEMBER_STATUS_INACTIVE_JSON) }
        viewModel().state.test { assertEquals(UiState.Result(memberId = "1234", isActive = false), awaitUntil { it is UiState.Result }) }
    }

    @Test
    fun unknownMemberOfflineAndOtherFailures() = runTest {
        logIn(LOGIN_ENTITY_JSON)

        graph.env.handler = { respond(MEMBER_STATUS_NOT_FOUND_HTML, HttpStatusCode.NotFound) }
        viewModel().state.test {
            assertEquals(UiState.Failed(UiError.Resource(Res.string.member_id_not_found)), awaitUntil { it is UiState.Failed })
        }

        graph.env.handler = { throw IllegalStateException("offline") }
        viewModel().state.test {
            assertEquals(UiState.Failed(UiError.Resource(Res.string.error_no_connection)), awaitUntil { it is UiState.Failed })
        }

        graph.env.handler = { respond("<html>Internal Server Error</html>", HttpStatusCode.InternalServerError) }
        viewModel().state.test {
            assertEquals(UiState.Failed(UiError.Resource(Res.string.error_unexpected)), awaitUntil { it is UiState.Failed })
        }
    }

    @Test
    fun theRequestGoesOutOnceWhateverTheCollectors() = runTest {
        logIn(LOGIN_ENTITY_JSON)
        graph.env.handler = { respondJson(MEMBER_STATUS_ACTIVE_JSON) }
        val viewModel = viewModel()

        viewModel.state.test { awaitUntil { it is UiState.Result } }
        viewModel.state.test { assertTrue(awaitItem() is UiState.Result) }        // a recomposition collects again
        assertEquals(1, memberStatusRequests())
    }
}
