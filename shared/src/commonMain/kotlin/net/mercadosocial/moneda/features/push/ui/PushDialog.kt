package net.mercadosocial.moneda.features.push.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.close
import net.mercadosocial.moneda.features.push.domain.PushMessage
import net.mercadosocial.moneda.shared.ui.legacy.MesDialogButton
import net.mercadosocial.moneda.shared.ui.legacy.MesDialogPanel
import org.jetbrains.compose.resources.stringResource

/**
 * The legacy push dialog (spec "Push received with the app open"): an AppCompat alert with "Cerrar" as its neutral
 * button at the start of the row and "Ver … completa" at the end. A back-stack entry (`pushEntries`), so a panel.
 * Stateless: everything comes from the route.
 */
@Composable
fun PushDialog(push: PushMessage, onSeeFull: () -> Unit, onClose: () -> Unit) {
    val texts = pushDialogTexts(push)
    val title = texts.titleArg?.let { stringResource(texts.title, it) } ?: stringResource(texts.title)
    MesDialogPanel(
        title = title,
        text = { Text(texts.message, style = MaterialTheme.typography.bodyMedium) },
        neutralButton = { MesDialogButton(stringResource(Res.string.close), onClose) },
        buttons = { MesDialogButton(stringResource(texts.seeFull), onSeeFull) },
    )
}
