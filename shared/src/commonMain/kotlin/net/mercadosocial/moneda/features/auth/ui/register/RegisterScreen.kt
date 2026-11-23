package net.mercadosocial.moneda.features.auth.ui.register

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import net.mercadosocial.moneda.shared.ui.legacy.showMesSnackbar
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import mes_mobile_app.shared.generated.resources.ic_register_person
import mes_mobile_app.shared.generated.resources.ic_tab_entities
import net.mercadosocial.moneda.shared.ui.legacy.FramedCard
import net.mercadosocial.moneda.shared.ui.legacy.greenGradientBackground
import net.mercadosocial.moneda.theme.MesColors
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** "New registration" (legacy `RegisterWebActivity`): the node's web registration, in the in-app browser. */
@Composable
fun RegisterScreen(viewModel: RegisterViewModel = koinViewModel(), onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }

    state.messages.firstOrNull()?.let { message ->
        val text = message.text.asString()
        LaunchedEffect(message.id) {
            snackbarHostState.showMesSnackbar(text, message.kind)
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
    // Legacy `activity_register_web` (design D7): "Selecciona tu perfil", then a framed card per profile.
    Column(modifier = modifier.greenGradientBackground(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(Res.string.select_profile), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))   // TextBase
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            consumerUrl?.let { url ->
                ProfileCard(Res.drawable.ic_register_person, stringResource(Res.string.customer)) { onOpenLink(url) }
            }
            providerUrl?.let { url ->
                ProfileCard(Res.drawable.ic_tab_entities, stringResource(Res.string.entity)) { onOpenLink(url) }
            }
        }
    }
}

/** Legacy `btn_register_*`: a black frame, the 30 dp purple icon and the 17 sp purple label. */
@Composable
private fun ProfileCard(icon: DrawableResource, label: String, onClick: () -> Unit) {
    FramedCard(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(10.dp)) {
        Image(
            painterResource(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(MesColors.Purple),
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.width(30.dp),
        )
        Text(label, style = MaterialTheme.typography.titleMedium, color = MesColors.Purple, modifier = Modifier.padding(top = 5.dp))
    }
}

@Preview
@Composable
private fun RegisterPreview() {
    AppTheme { RegisterContent(consumerUrl = "https://example.org/c", providerUrl = "https://example.org/p", onOpenLink = {}) }
}
