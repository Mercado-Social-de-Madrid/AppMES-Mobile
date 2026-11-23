package net.mercadosocial.moneda.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import mes_mobile_app.shared.generated.resources.retry
import net.mercadosocial.moneda.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import net.mercadosocial.moneda.shared.ui.legacy.MesButton
import net.mercadosocial.moneda.theme.MesColors

/** Centred message (error or empty state) in the legacy style: grey `TextBase` text, and a `MesButton` to retry. */
@Composable
fun UnknownErrorView(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyMedium, color = MesColors.GreyReadable, textAlign = TextAlign.Center)
        if (onRetry != null) {
            MesButton(text = stringResource(Res.string.retry), onClick = onRetry, modifier = Modifier.padding(top = 15.dp))
        }
    }
}

@Preview
@Composable
private fun UnknownErrorViewPreview() {
    AppTheme { UnknownErrorView(message = "No hay conexión a Internet", onRetry = {}) }
}
