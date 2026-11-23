package net.mercadosocial.moneda.features.auth.ui.login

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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import mes_mobile_app.shared.generated.resources.remember_password_link
import mes_mobile_app.shared.generated.resources.remember_password_success_message
import mes_mobile_app.shared.generated.resources.send_to_email
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import net.mercadosocial.moneda.shared.ui.SubmitFocusSink
import net.mercadosocial.moneda.shared.ui.rememberSubmitAction
import net.mercadosocial.moneda.shared.ui.legacy.showMesSnackbar
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import mes_mobile_app.shared.generated.resources.dialog_back
import mes_mobile_app.shared.generated.resources.img_logo_mes
import net.mercadosocial.moneda.shared.ui.legacy.BoxedTextField
import net.mercadosocial.moneda.shared.ui.legacy.MesAlertDialog
import net.mercadosocial.moneda.shared.ui.legacy.MesButton
import net.mercadosocial.moneda.shared.ui.legacy.MesDialogButton
import net.mercadosocial.moneda.shared.ui.legacy.UnderlinedTextField
import net.mercadosocial.moneda.shared.ui.legacy.WhiteCard
import net.mercadosocial.moneda.shared.ui.legacy.greenGradientBackground
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.ContentScale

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
            snackbarHostState.showMesSnackbar(text, message.kind)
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
    val formFocusSink = remember { FocusRequester() }
    val login = rememberSubmitAction(formFocusSink, actions.onLoginClick)
    // Legacy `activity_login` (design D7 of `ui-legacy-parity`) inside the standard scaffold with a back arrow: the
    // logo, the fields in a white card, the "Entrar" pill and the two links, centred on the green gradient.
    Box(modifier = modifier.greenGradientBackground(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SubmitFocusSink(formFocusSink)
            // Legacy `img_logo` (xhdpi only, 576 × 199 px = 288 × 100 dp; a Basque variant under `eu`). Sized
            // explicitly: Compose Resources draws an unsized PNG at its pixel size, not at its density's dp size.
            Image(
                painterResource(Res.drawable.img_logo_mes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.width(288.dp).aspectRatio(576f / 199f),
            )
            val required = stringResource(Res.string.field_required)
            WhiteCard(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                BoxedTextField(
                    value = state.email,
                    onValueChange = actions.onEmailChange,
                    placeholder = stringResource(Res.string.email),
                    isError = state.emailMissing,
                    supportingText = if (state.emailMissing) required else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    modifier = Modifier.padding(top = 10.dp),        // legacy `EditTextAuth` margin: 30 dp from the card top
                )
                BoxedTextField(
                    value = state.password,
                    onValueChange = actions.onPasswordChange,
                    placeholder = stringResource(Res.string.password),
                    isPassword = true,
                    isError = state.passwordMissing,
                    supportingText = if (state.passwordMissing) required else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { login() }),
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            }
            MesButton(text = stringResource(Res.string.enter), onClick = login, enabled = !state.loading, modifier = Modifier.padding(top = 20.dp)) {
                if (state.loading) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                else Text(stringResource(Res.string.enter), style = MaterialTheme.typography.labelLarge)
            }
            // Legacy row: the two links wrap their text (the line breaks are in the strings), a spacer between them.
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp).padding(top = 30.dp), verticalAlignment = Alignment.CenterVertically) {
                LoginLink(stringResource(Res.string.remember_password_link), actions.onRememberPasswordClick, enabled = !state.loading)
                Spacer(Modifier.weight(1f).padding(horizontal = 5.dp))
                LoginLink(stringResource(Res.string.not_account_yet_register), actions.onRegisterClick, enabled = true)
            }
        }
    }
    when (state.resetDialog) {
        LoginViewModel.ResetDialog.AskEmail -> {
            // Built for the dialog: it has its own window, focus and keyboard.
            val dialogFocusSink = remember { FocusRequester() }
            MesAlertDialog(
                onDismissRequest = actions.onResetDialogDismissed,
                title = stringResource(Res.string.remember_password),
                dismissText = stringResource(Res.string.cancel),
                text = {
                    // The field takes focus when the dialog opens, so the e-mail can be typed at once.
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { focus.requestFocus() }
                    val sendReset = rememberSubmitAction(dialogFocusSink, actions.onSendReset)
                    SubmitFocusSink(dialogFocusSink)
                    // Legacy: a plain `EditText` with the e-mail hint (`LoginPresenter.onRememberPasswordClick`).
                    UnderlinedTextField(
                        value = state.resetEmail,
                        onValueChange = actions.onResetEmailChange,
                        placeholder = stringResource(Res.string.email),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendReset() }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                },
                confirmContent = {
                    val sendReset = rememberSubmitAction(dialogFocusSink, actions.onSendReset)
                    MesDialogButton(stringResource(Res.string.send_to_email), onClick = sendReset, enabled = state.resetEmail.isNotBlank())
                },
            )
        }
        LoginViewModel.ResetDialog.Sent -> MesAlertDialog(
            onDismissRequest = actions.onResetDialogDismissed,
            title = stringResource(Res.string.remember_password),
            text = { Text(stringResource(Res.string.remember_password_success_message), style = MaterialTheme.typography.bodyMedium) },
            confirmText = stringResource(Res.string.go_to_email),
            onConfirm = actions.onGoToEmail,
            dismissText = stringResource(Res.string.dialog_back),
        )
        null -> Unit
    }
}

/** Legacy `btn_remember_password` / `btn_register`: `TextBase`, centred, black. */
@Composable
private fun LoginLink(text: String, onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.Black,
        textAlign = TextAlign.Center,
        modifier = modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(vertical = 8.dp),
    )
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
