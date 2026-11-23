package net.mercadosocial.moneda.shared.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.coming_soon
import org.jetbrains.compose.resources.stringResource

/** A pushed screen whose unit is not migrated yet ("coming soon"). */
@Composable
fun ComingSoonScreen(title: String, onBack: () -> Unit) {
    AppScaffold(title = { TopBarTitle(title) }, onBack = onBack) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(Res.string.coming_soon), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}
