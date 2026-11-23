package net.mercadosocial.moneda.features.auth.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.back
import mes_mobile_app.shared.generated.resources.cancel
import mes_mobile_app.shared.generated.resources.email
import mes_mobile_app.shared.generated.resources.enter
import mes_mobile_app.shared.generated.resources.field_required
import mes_mobile_app.shared.generated.resources.go_to_email
import mes_mobile_app.shared.generated.resources.login_title
import mes_mobile_app.shared.generated.resources.not_account_yet_register
import mes_mobile_app.shared.generated.resources.password
import mes_mobile_app.shared.generated.resources.remember_password
import mes_mobile_app.shared.generated.resources.remember_password_success_message
import mes_mobile_app.shared.generated.resources.send_to_email
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import net.mercadosocial.moneda.shared.ui.rememberSubmitAction

/** What the user can do on the login screen. */
data class LoginActions(
    val onEmailChange: (String) -> Unit = {},
    val onPasswordChange: (String) -> Unit = {},
    val onLoginClick: () -> Unit = {},
    val onRememberPasswordClick: () -> Unit = {},
    val onRegisterClick: () -> Unit = {},
    val onResetEmailChange: (String) -> Unit = {},
    val onSendReset: () -> Unit = {},
    val onGoToEmail: () -> Unit = {},
    val onResetDialogDismissed: () -> Unit = {},
)

/** The login screen (legacy `LoginActivity`, spec `session`). */
@Composable
fun LoginScreen(
    viewModel: LoginViewModel = koinViewModel(),
    onBack: (() -> Unit)?,
    onLoggedIn: () -> Unit,
    onRegisterClick: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(action) {
        val handled = action
        when (handled) {
            LoginViewModel.UiAction.LoggedIn -> onLoggedIn()
            LoginViewModel.UiAction.None -> return@LaunchedEffect
        }
        viewModel.onActionDone(handled)
    }

    state.messages.firstOrNull()?.let { message ->
        val text = message.text.asString()
        LaunchedEffect(message.id) {
            snackbarHostState.showSnackbar(text)
            viewModel.onMessageShown(message.id)
        }
    }

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.login_title)) },
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { padding ->
        LoginContent(
            state = state,
            actions = LoginActions(
                onEmailChange = viewModel::onEmailChange,
                onPasswordChange = viewModel::onPasswordChange,
                onLoginClick = viewModel::onLoginClick,
                onRememberPasswordClick = viewModel::onRememberPasswordClick,
                onRegisterClick = onRegisterClick,
                onResetEmailChange = viewModel::onResetEmailChange,
                onSendReset = viewModel::onSendReset,
                onGoToEmail = viewModel::onGoToEmail,
                onResetDialogDismissed = viewModel::onResetDialogDismissed,
            ),
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }
}

/** Stateless: the form (legacy `activity_login.xml`) and the two password-reset dialogs. */
@Composable
fun LoginContent(state: LoginViewModel.UiState, actions: LoginActions, modifier: Modifier = Modifier) {
    // Every submit closes the software keyboard first (spec `session`, "Keyboard closes on submit").
    val login = rememberSubmitAction(actions.onLoginClick)
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val required = stringResource(Res.string.field_required)
        OutlinedTextField(
            value = state.email,
            onValueChange = actions.onEmailChange,
            label = { Text(stringResource(Res.string.email)) },
            isError = state.emailMissing,
            supportingText = if (state.emailMissing) ({ Text(required) }) else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.password,
            onValueChange = actions.onPasswordChange,
            label = { Text(stringResource(Res.string.password)) },
            isError = state.passwordMissing,
            supportingText = if (state.passwordMissing) ({ Text(required) }) else null,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { login() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = login, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) {
            Box(contentAlignment = Alignment.Center) {
                if (state.loading) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                else Text(stringResource(Res.string.enter))
            }
        }
        TextButton(onClick = actions.onRememberPasswordClick, enabled = !state.loading) {
            Text(stringResource(Res.string.remember_password))
        }
        TextButton(onClick = actions.onRegisterClick) {
            Text(stringResource(Res.string.not_account_yet_register), textAlign = TextAlign.Center)
        }
    }

    when (state.resetDialog) {
        LoginViewModel.ResetDialog.AskEmail -> AlertDialog(
            onDismissRequest = actions.onResetDialogDismissed,
            title = { Text(stringResource(Res.string.remember_password)) },
            text = {
                // The field takes focus when the dialog opens, so the e-mail can be typed at once.
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                // Built inside the dialog: it has its own window, focus and keyboard.
                val sendReset = rememberSubmitAction(actions.onSendReset)
                OutlinedTextField(
                    value = state.resetEmail,
                    onValueChange = actions.onResetEmailChange,
                    label = { Text(stringResource(Res.string.email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendReset() }),
                    modifier = Modifier.focusRequester(focus),
                )
            },
            confirmButton = {
                val sendReset = rememberSubmitAction(actions.onSendReset)
                TextButton(onClick = sendReset, enabled = state.resetEmail.isNotBlank()) {
                    Text(stringResource(Res.string.send_to_email))
                }
            },
            dismissButton = { TextButton(onClick = actions.onResetDialogDismissed) { Text(stringResource(Res.string.cancel)) } },
        )
        LoginViewModel.ResetDialog.Sent -> AlertDialog(
            onDismissRequest = actions.onResetDialogDismissed,
            title = { Text(stringResource(Res.string.remember_password)) },
            text = { Text(stringResource(Res.string.remember_password_success_message), style = MaterialTheme.typography.bodyLarge) },
            confirmButton = { TextButton(onClick = actions.onGoToEmail) { Text(stringResource(Res.string.go_to_email)) } },
            dismissButton = { TextButton(onClick = actions.onResetDialogDismissed) { Text(stringResource(Res.string.back)) } },
        )
        null -> Unit
    }
}

@Preview
@Composable
private fun LoginPreview() {
    AppTheme { LoginContent(state = LoginViewModel.UiState(email = "persona@example.org"), actions = LoginActions()) }
}

@Preview
@Composable
private fun LoginMissingFieldsPreview() {
    AppTheme { LoginContent(state = LoginViewModel.UiState(emailMissing = true, passwordMissing = true), actions = LoginActions()) }
}

@Preview
@Composable
private fun LoginResetSentPreview() {
    AppTheme { LoginContent(state = LoginViewModel.UiState(resetDialog = LoginViewModel.ResetDialog.Sent), actions = LoginActions()) }
}
