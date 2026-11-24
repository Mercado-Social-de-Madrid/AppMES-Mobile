package net.mercadosocial.moneda.features.membercheck.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.focus_qr_code_member
import mes_mobile_app.shared.generated.resources.mes_check_member
import net.mercadosocial.moneda.features.membercheck.domain.MemberLink
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.QrScanner
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.shared.ui.legacy.showMesSnackbar
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The full-screen scanner (legacy zxing `CaptureActivity` with the prompt "Enfoca al código QR de la socia"): the
 * camera with the prompt over its bottom, as the zxing screen had it, under the app's top bar with a back arrow.
 */
@Composable
fun MemberScannerScreen(
    viewModel: MemberScannerViewModel = koinViewModel(),
    onMemberFound: (MemberLink) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(action) {
        val handled = action
        if (handled is MemberScannerViewModel.UiAction.Check) onMemberFound(handled.link)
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
        title = { TopBarTitle(stringResource(Res.string.mes_check_member)) },
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).background(Color.Black)) {
            QrScanner(onCode = viewModel::onCode, modifier = Modifier.fillMaxSize())
            Text(
                stringResource(Res.string.focus_qr_code_member),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(16.dp),
            )
        }
    }
}
