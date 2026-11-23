package net.mercadosocial.moneda.features.auth.ui

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.access_data_incorrect
import mes_mobile_app.shared.generated.resources.error_no_connection
import mes_mobile_app.shared.generated.resources.error_unexpected
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import net.mercadosocial.moneda.features.auth.ui.login.LoginViewModel
import net.mercadosocial.moneda.fixtures.LOGIN_PERSON_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_UNKNOWN_USER_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_WRONG_PASSWORD_JSON
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.FakeMailAppLauncher
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.respondJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Spec `session`: "Login", "Login errors" and "Password reset". */
class LoginViewModelTest : ViewModelTest() {

    private val graph = AppGraph()
    private val mailApp = FakeMailAppLauncher()
    private val savedState = SavedStateHandle()
    private val viewModel = LoginViewModel(savedState, graph.authRepository, mailApp)

    private suspend fun ReceiveTurbine<LoginViewModel.UiState>.awaitUntil(
        predicate: (LoginViewModel.UiState) -> Boolean,
    ): LoginViewModel.UiState {
        var state = awaitItem()
        while (!predicate(state)) state = awaitItem()
        return state
    }

    private fun fill(email: String = "persona@example.org", password: String = "secret") {
        viewModel.onEmailChange(email)
        viewModel.onPasswordChange(password)
    }

    @Test
    fun blankFieldsAreMarkedAndNothingIsSent() = runTest {
        viewModel.state.test {
            viewModel.onPasswordChange("secret")
            viewModel.onLoginClick()

            val state = awaitUntil { it.emailMissing }
            assertFalse(state.passwordMissing)
            assertTrue(graph.env.requests.isEmpty())

            viewModel.onEmailChange("persona@example.org")
            assertFalse(awaitUntil { !it.emailMissing }.emailMissing)       // typing clears the mark
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun successStoresTheSessionAndLeaves() = runTest {
        graph.env.handler = { respondJson(LOGIN_PERSON_JSON) }
        fill()

        viewModel.action.test {
            assertEquals(LoginViewModel.UiAction.None, awaitItem())
            viewModel.onLoginClick()
            assertEquals(LoginViewModel.UiAction.LoggedIn, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertTrue(graph.authRepository.isLoggedIn())
        assertTrue(graph.authRepository.justLoggedIn.value)                     // the home screen greets
        viewModel.onActionDone(LoginViewModel.UiAction.LoggedIn)
        assertEquals(LoginViewModel.UiAction.None, viewModel.action.value)
    }

    @Test
    fun wrongPasswordShowsTheLegacyText() = runTest {
        graph.env.handler = { respondJson(LOGIN_WRONG_PASSWORD_JSON, HttpStatusCode.BadRequest) }
        fill(password = "wrong")

        viewModel.state.test {
            viewModel.onLoginClick()
            val state = awaitUntil { it.messages.isNotEmpty() }
            assertEquals(UiError.Resource(Res.string.access_data_incorrect), state.messages.single().text)
            assertEquals("persona@example.org", state.email)                     // the e-mail is kept
            assertFalse(state.loading)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(LoginViewModel.UiAction.None, viewModel.action.value)
        assertFalse(graph.authRepository.isLoggedIn())
    }

    @Test
    fun anotherServerMessageIsShownAsSent() = runTest {
        graph.env.handler = { respondJson(LOGIN_UNKNOWN_USER_JSON, HttpStatusCode.NotFound) }
        fill(email = "nadie@example.org")

        viewModel.state.test {
            viewModel.onLoginClick()
            assertEquals(UiError.Message("Usuario no encontrado."), awaitUntil { it.messages.isNotEmpty() }.messages.single().text)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun offlineShowsTheConnectionError() = runTest {
        graph.env.handler = { throw IllegalStateException("offline") }
        fill()

        viewModel.state.test {
            viewModel.onLoginClick()
            assertEquals(UiError.Resource(Res.string.error_no_connection), awaitUntil { it.messages.isNotEmpty() }.messages.single().text)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun loadingWhileTheRequestRunsAndASecondTapIsIgnored() = runTest {
        val answer = CompletableDeferred<Unit>()
        graph.env.handler = { answer.await(); respondJson(LOGIN_PERSON_JSON) }
        fill()

        viewModel.state.test {
            viewModel.onLoginClick()
            assertTrue(awaitUntil { it.loading }.loading)
            viewModel.onLoginClick()                                              // ignored
            answer.complete(Unit)
            assertFalse(awaitUntil { !it.loading }.loading)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, graph.env.requests.count { it.url.encodedPath.endsWith("/login/") })
    }

    @Test
    fun passwordIsNeverSavedInTheSavedState() = runTest {
        fill(password = "secret")

        assertNull(savedState.keys().firstOrNull { savedState.get<Any>(it) == "secret" })
    }

    @Test
    fun resetAsksForTheEmailThenSaysItWasSent() = runTest {
        graph.env.handler = { respondJson("{}") }
        viewModel.onEmailChange("persona@example.org")

        viewModel.state.test {
            viewModel.onRememberPasswordClick()
            val asking = awaitUntil { it.resetDialog == LoginViewModel.ResetDialog.AskEmail }
            assertEquals("persona@example.org", asking.resetEmail)              // pre-filled

            viewModel.onSendReset()
            awaitUntil { it.resetDialog == LoginViewModel.ResetDialog.Sent }

            viewModel.onGoToEmail()
            assertNull(awaitUntil { it.resetDialog == null }.resetDialog)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, mailApp.requests)
    }

    @Test
    fun resetForAnUnknownEmailShowsTheGenericError() = runTest {
        graph.env.handler = { respond("", HttpStatusCode.NotFound) }
        viewModel.onRememberPasswordClick()
        viewModel.onResetEmailChange("nadie@example.org")

        viewModel.state.test {
            viewModel.onSendReset()
            val state = awaitUntil { it.messages.isNotEmpty() }
            assertEquals(UiError.Resource(Res.string.error_unexpected), state.messages.single().text)
            assertNull(state.resetDialog)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun goToEmailWithoutAMailAppSaysSo() = runTest {
        mailApp.opens = false

        viewModel.state.test {
            viewModel.onGoToEmail()
            assertEquals(UiError.Resource(Res.string.no_app_to_open_link), awaitUntil { it.messages.isNotEmpty() }.messages.single().text)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
