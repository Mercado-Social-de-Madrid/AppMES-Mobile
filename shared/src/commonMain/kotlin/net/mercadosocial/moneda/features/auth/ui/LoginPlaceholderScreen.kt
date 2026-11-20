package net.mercadosocial.moneda.features.auth.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.login_not_available
import mes_mobile_app.shared.generated.resources.login_title
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.UnknownErrorView
import org.jetbrains.compose.resources.stringResource

/** Target of session expiry until the auth feature is migrated. */
@Composable
fun LoginPlaceholderScreen(onBack: (() -> Unit)?) {
    AppScaffold(title = { TopBarTitle(stringResource(Res.string.login_title)) }, onBack = onBack) { padding ->
        UnknownErrorView(
            message = stringResource(Res.string.login_not_available),
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }
}
