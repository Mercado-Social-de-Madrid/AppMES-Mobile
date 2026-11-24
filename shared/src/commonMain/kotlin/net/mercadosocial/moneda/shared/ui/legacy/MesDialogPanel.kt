package net.mercadosocial.moneda.shared.ui.legacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * [MesAlertDialog]'s look without a window of its own, for back-stack entries shown as dialogs (Navigation 3's
 * `DialogSceneStrategy`, whose scene already is a dialog window): white, 2 dp corners, the screen width less 26 dp each
 * side, Material 3's alert-dialog spacing (24 dp padding, 16 dp under the title, 24 dp above the buttons). An optional
 * [icon] sits before the title, as an AppCompat dialog's `setIcon`.
 */
@Composable
fun MesDialogPanel(
    title: String?,
    buttons: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    text: @Composable () -> Unit = {},
) {
    Surface(
        shape = RoundedCornerShape(2.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        modifier = modifier.padding(horizontal = 26.dp).fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp)) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        icon()
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Color.Black)
                }
                Spacer(Modifier.height(16.dp))
            }
            CompositionLocalProvider(LocalContentColor provides Color.Black) { text() }
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.align(Alignment.End),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = buttons,
            )
        }
    }
}
