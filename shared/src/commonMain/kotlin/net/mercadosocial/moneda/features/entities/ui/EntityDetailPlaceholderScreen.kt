package net.mercadosocial.moneda.features.entities.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.coming_soon
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Stands in for the entity detail until U4 migrates it (spec `entities-list`, "Open an entity"). */
@Composable
fun EntityDetailPlaceholderScreen(name: String, onBack: () -> Unit) {
    AppScaffold(title = { TopBarTitle(name) }, onBack = onBack) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(Res.string.coming_soon), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
    }
}

@Preview
@Composable
private fun EntityDetailPlaceholderScreenPreview() {
    AppTheme { EntityDetailPlaceholderScreen(name = "3 Letras PAN", onBack = {}) }
}
