package net.mercadosocial.moneda.features.membercheck.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.active
import mes_mobile_app.shared.generated.resources.checking_member
import mes_mobile_app.shared.generated.resources.dialog_back
import mes_mobile_app.shared.generated.resources.ic_benefit_no
import mes_mobile_app.shared.generated.resources.ic_benefit_yes
import mes_mobile_app.shared.generated.resources.inactive
import mes_mobile_app.shared.generated.resources.invalid_link
import mes_mobile_app.shared.generated.resources.member_id_not_found
import mes_mobile_app.shared.generated.resources.member_id_x
import mes_mobile_app.shared.generated.resources.member_status_x
import mes_mobile_app.shared.generated.resources.not_logged_member_check_message
import mes_mobile_app.shared.generated.resources.understood
import net.mercadosocial.moneda.features.membercheck.ui.MemberCheckViewModel.UiState
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.shared.ui.legacy.MesDialogButton
import net.mercadosocial.moneda.shared.ui.legacy.MesDialogPanel
import net.mercadosocial.moneda.shared.ui.legacy.MesProgress
import net.mercadosocial.moneda.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The member check dialog entry (`Routes.MemberCheck`, design D2). */
@Composable
fun MemberCheckDialog(viewModel: MemberCheckViewModel = koinViewModel(), onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MemberCheckDialogContent(state = state, onClose = onClose)
}

/**
 * Stateless (legacy `MemberCheckHelper` dialogs): the progress, then the green check or red cross with "Socia ACTIVA" /
 * "Socia INACTIVA" and the member number; errors, the invalid link and "only entities" in the same dialog.
 */
@Composable
fun MemberCheckDialogContent(state: UiState, onClose: () -> Unit) {
    val back: @Composable () -> Unit = { MesDialogButton(stringResource(Res.string.dialog_back), onClose) }
    when (state) {
        is UiState.Checking -> MesDialogPanel(title = null, buttons = {}) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MesProgress(size = 48.dp)
                Spacer(Modifier.width(16.dp))
                Text(stringResource(Res.string.checking_member, state.memberId), style = MaterialTheme.typography.bodyMedium)
            }
        }
        is UiState.Result -> MesDialogPanel(
            title = stringResource(Res.string.member_status_x, stringResource(if (state.isActive) Res.string.active else Res.string.inactive)),
            icon = {
                Image(
                    painterResource(if (state.isActive) Res.drawable.ic_benefit_yes else Res.drawable.ic_benefit_no),
                    contentDescription = null,                      // the title says it
                    modifier = Modifier.size(25.dp),                // legacy xhdpi 50 px
                )
            },
            buttons = { back() },
        ) {
            Text(stringResource(Res.string.member_id_x, state.memberId), style = MaterialTheme.typography.bodyMedium)
        }
        is UiState.Failed -> MessagePanel(state.error.asString(), back)
        UiState.InvalidLink -> MessagePanel(stringResource(Res.string.invalid_link), back)
        UiState.NotAllowed -> MessagePanel(stringResource(Res.string.not_logged_member_check_message)) {
            MesDialogButton(stringResource(Res.string.understood), onClose)
        }
    }
}

@Composable
private fun MessagePanel(text: String, button: @Composable () -> Unit) {
    // No title, as the legacy "only entities" dialog and the toasts the errors were.
    MesDialogPanel(title = null, buttons = { button() }) {
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview
@Composable
private fun MemberCheckActivePreview() {
    AppTheme { MemberCheckDialogContent(UiState.Result(memberId = "1234", isActive = true), onClose = {}) }
}

@Preview
@Composable
private fun MemberCheckInactivePreview() {
    AppTheme { MemberCheckDialogContent(UiState.Result(memberId = "1234", isActive = false), onClose = {}) }
}

@Preview
@Composable
private fun MemberCheckCheckingPreview() {
    AppTheme { MemberCheckDialogContent(UiState.Checking("1234"), onClose = {}) }
}

@Preview
@Composable
private fun MemberCheckNotFoundPreview() {
    AppTheme { MemberCheckDialogContent(UiState.Failed(UiError.Resource(Res.string.member_id_not_found)), onClose = {}) }
}

@Preview
@Composable
private fun MemberCheckNotAllowedPreview() {
    AppTheme { MemberCheckDialogContent(UiState.NotAllowed, onClose = {}) }
}
