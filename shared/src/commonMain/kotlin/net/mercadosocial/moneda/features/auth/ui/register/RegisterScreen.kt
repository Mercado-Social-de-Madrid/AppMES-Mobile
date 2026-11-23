package net.mercadosocial.moneda.features.auth.ui.register

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.customer
import mes_mobile_app.shared.generated.resources.entity
import mes_mobile_app.shared.generated.resources.new_register
import mes_mobile_app.shared.generated.resources.select_profile
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.tryOpenUri
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** "New registration" (legacy `RegisterWebActivity`): the node's web registration, in the in-app browser. */
@Composable
fun RegisterScreen(viewModel: RegisterViewModel = koinViewModel(), onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }

    state.messages.firstOrNull()?.let { message ->
        val text = message.text.asString()
        LaunchedEffect(message.id) {
            snackbarHostState.showSnackbar(text)
            viewModel.onMessageShown(message.id)
        }
    }

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.new_register)) },
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { padding ->
        RegisterContent(
            consumerUrl = state.consumerUrl,
            providerUrl = state.providerUrl,
            onOpenLink = { url -> if (!uriHandler.tryOpenUri(url)) viewModel.onLinkNotOpened() },
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }
}

/** Stateless: one button per valid link (legacy `activity_register_web.xml`). */
@Composable
fun RegisterContent(
    consumerUrl: String?,
    providerUrl: String?,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(Res.string.select_profile), style = MaterialTheme.typography.titleLarge)
        consumerUrl?.let { url ->
            Button(onClick = { onOpenLink(url) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.customer)) }
        }
        providerUrl?.let { url ->
            OutlinedButton(onClick = { onOpenLink(url) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.entity)) }
        }
    }
}

@Preview
@Composable
private fun RegisterPreview() {
    AppTheme { RegisterContent(consumerUrl = "https://example.org/c", providerUrl = "https://example.org/p", onOpenLink = {}) }
}
