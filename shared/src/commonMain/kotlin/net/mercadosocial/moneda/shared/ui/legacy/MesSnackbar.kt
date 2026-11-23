package net.mercadosocial.moneda.shared.ui.legacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import net.mercadosocial.moneda.shared.ui.MessageKind
import net.mercadosocial.moneda.theme.MesColors

/** Test tag of a shown message, by its kind. */
fun mesSnackbarTag(kind: MessageKind) = "mes_snackbar_${kind.name.lowercase()}"

/** A snackbar that remembers its [kind], so [MesSnackbarHost] can draw it as the legacy Toasty would. */
data class MesSnackbarVisuals(
    override val message: String,
    val kind: MessageKind,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    override val duration: SnackbarDuration = SnackbarDuration.Short,
) : SnackbarVisuals

suspend fun SnackbarHostState.showMesSnackbar(message: String, kind: MessageKind) =
    showSnackbar(MesSnackbarVisuals(message, kind))

/** The legacy Toasty look: rounded, green (success), red (error) or the legacy toast colour (info), white icon and text. */
@Composable
fun MesSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data ->
        val kind = (data.visuals as? MesSnackbarVisuals)?.kind ?: MessageKind.Neutral
        val (background, icon) = when (kind) {
            MessageKind.Success -> MesColors.ToastSuccess to Icons.Filled.Check
            MessageKind.Error -> MesColors.ToastError to Icons.Filled.Warning
            MessageKind.Neutral -> MesColors.GreyToast to Icons.Filled.Info
        }
        Snackbar(
            modifier = Modifier.padding(16.dp).testTag(mesSnackbarTag(kind)),
            shape = RoundedCornerShape(24.dp),
            containerColor = background,
            contentColor = Color.White,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(icon, contentDescription = null, tint = Color.White)
                Text(data.visuals.message, style = MaterialTheme.typography.bodyLarge, color = Color.White)
            }
        }
    }
}
