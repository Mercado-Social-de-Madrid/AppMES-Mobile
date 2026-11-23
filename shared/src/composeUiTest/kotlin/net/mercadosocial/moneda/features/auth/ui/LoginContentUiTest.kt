package net.mercadosocial.moneda.features.auth.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.features.auth.ui.login.LoginActions
import net.mercadosocial.moneda.features.auth.ui.login.LoginContent
import net.mercadosocial.moneda.features.auth.ui.login.LoginViewModel
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import androidx.compose.ui.test.onNodeWithContentDescription

/** The login screen's UI over hand-built states (Spanish texts: the default resources). */
@OptIn(ExperimentalTestApi::class)
class LoginContentUiTest {

    private fun ComposeUiTest.show(state: LoginViewModel.UiState, actions: LoginActions = LoginActions()) =
        setContent { AppTheme { LoginContent(state = state, actions = actions) } }

    @Test
    fun formShowsTheLegacyFieldsAndButtons() = runComposeUiTest {
        show(LoginViewModel.UiState())

        onNodeWithText("Email").assertExists()
        onNodeWithText("Contraseña").assertExists()
        onNodeWithText("Entrar").assertExists()
        onNodeWithText("Recordar\ncontraseña").assertExists()
        onNodeWithText("¿No tienes cuenta?\n¡Regístrate!").assertExists()
        onAllNodesWithText("Campo obligatorio").assertCountEquals(0)
    }

    @Test
    fun missingFieldsAreMarked() = runComposeUiTest {
        show(LoginViewModel.UiState(emailMissing = true, passwordMissing = true))

        onAllNodesWithText("Campo obligatorio").assertCountEquals(2)
    }

    @Test
    fun typingAndButtonsCallTheirActions() = runComposeUiTest {
        val calls = mutableListOf<String>()
        show(
            LoginViewModel.UiState(),
            LoginActions(
                onEmailChange = { calls += "email:$it" },
                onLoginClick = { calls += "login" },
                onRememberPasswordClick = { calls += "remember" },
                onRegisterClick = { calls += "register" },
            ),
        )

        onNodeWithText("Email").performTextInput("persona@example.org")
        onNodeWithText("Entrar").performClick()
        onNodeWithText("Recordar\ncontraseña").performClick()
        onNodeWithText("¿No tienes cuenta?\n¡Regístrate!").performClick()

        // The state is fixed here, so the field goes back to "" and some Android versions report that too.
        assertTrue("email:persona@example.org" in calls)
        assertEquals(listOf("login", "remember", "register"), calls.filterNot { it.startsWith("email:") })
    }

    @Test
    fun loadingDisablesEnter() = runComposeUiTest {
        show(LoginViewModel.UiState(email = "a@example.org", password = "x", loading = true))

        onAllNodesWithText("Entrar").assertCountEquals(0)                       // a progress indicator instead
        onNodeWithText("Recordar\ncontraseña").assertIsNotEnabled()
    }

    @Test
    fun resetDialogAsksForTheEmail() = runComposeUiTest {
        var sent = false
        show(
            LoginViewModel.UiState(resetDialog = LoginViewModel.ResetDialog.AskEmail, resetEmail = "persona@example.org"),
            LoginActions(onSendReset = { sent = true }),
        )

        onNodeWithText("persona@example.org").assertIsFocused()                 // ready to type
        onNodeWithText("ENVIAR AL CORREO").performClick()

        assertEquals(true, sent)
    }

    @Test
    fun sentDialogOffersTheMailApp() = runComposeUiTest {
        var opened = false
        show(LoginViewModel.UiState(resetDialog = LoginViewModel.ResetDialog.Sent), LoginActions(onGoToEmail = { opened = true }))

        onNodeWithText("Hemos enviado las instrucciones", substring = true).assertExists()
        onNodeWithText("ATRÁS").assertExists()                  // legacy dialog buttons: upper case
        onNodeWithText("IR AL CORREO").performClick()

        assertEquals(true, opened)
    }

    @Test
    fun enterClosesTheKeyboard() = runComposeUiTest {
        var logins = 0
        show(LoginViewModel.UiState(), LoginActions(onLoginClick = { logins++ }))

        onNodeWithText("Email").performClick()
        onNodeWithText("Email").assertIsFocused()
        onNodeWithText("Entrar").performClick()

        onNodeWithText("Email").assertIsNotFocused()                              // focus cleared, keyboard hidden
        assertEquals(1, logins)
    }

    @Test
    fun theKeyboardDoneActionSubmitsAndClosesIt() = runComposeUiTest {
        var logins = 0
        show(LoginViewModel.UiState(), LoginActions(onLoginClick = { logins++ }))

        onNodeWithText("Contraseña").performClick()
        onNodeWithText("Contraseña").performImeAction()

        onNodeWithText("Contraseña").assertIsNotFocused()
        assertEquals(1, logins)
    }

    @Test
    fun sendingTheResetClosesTheKeyboard() = runComposeUiTest {
        var sent = 0
        show(
            LoginViewModel.UiState(resetDialog = LoginViewModel.ResetDialog.AskEmail, resetEmail = "persona@example.org"),
            LoginActions(onSendReset = { sent++ }),
        )

        onNodeWithText("persona@example.org").assertIsFocused()
        onNodeWithText("ENVIAR AL CORREO").performClick()

        onNodeWithText("persona@example.org").assertIsNotFocused()
        assertEquals(1, sent)
    }

    /** Spec `session`, "Show the password": the legacy eye on the password field. */
    @Test
    fun theEyeShowsThePassword() = runComposeUiTest {
        show(LoginViewModel.UiState(email = "a@example.org", password = "secreto"))

        onNodeWithContentDescription("Mostrar contraseña").performClick()
        onNodeWithContentDescription("Ocultar contraseña").assertExists()
        onNodeWithContentDescription("Ocultar contraseña").performClick()
        onNodeWithContentDescription("Mostrar contraseña").assertExists()
    }
}
