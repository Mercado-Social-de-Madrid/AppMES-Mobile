package net.mercadosocial.moneda.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import net.mercadosocial.moneda.shared.ui.legacy.MesProgress

@Composable
fun LoadingIndicator(enabled: Boolean, modifier: Modifier = Modifier) {
    if (enabled) {
        // Legacy `ProgressMES`: the turning MES logo.
        MesProgress(modifier = modifier)
    }
}
