package net.mercadosocial.moneda.features.home.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.change_language
import mes_mobile_app.shared.generated.resources.language_name_es
import mes_mobile_app.shared.generated.resources.language_name_eu
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.theme.MesColors
import net.mercadosocial.moneda.util.SUPPORTED_LANGUAGES
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** AppCompat's primary text on a light dialog (`abc_primary_text_material_light`, 87 % black). */
private val ListItemText = Color(0xFF212121)

/**
 * The legacy language picker (`MainActivity.showChangeLanguagePicker`: an AppCompat single-choice list with no title
 * and no buttons; measured in U16 task 2.1). One row per [SUPPORTED_LANGUAGES] code with [selected] checked; a tap
 * calls [onSelected] with the row's code (the current one included: the caller ignores it). Back or a tap outside
 * calls [onDismiss]. Screen readers hear "Cambiar idioma" and radio buttons (the legacy dialog had no title).
 */
@Composable
fun LanguageDialog(selected: String, onSelected: (String) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        LanguageDialogPanel(selected = selected, onSelected = onSelected)
    }
}

/** The dialog's content, without its window. */
@Composable
internal fun LanguageDialogPanel(selected: String, onSelected: (String) -> Unit, modifier: Modifier = Modifier) {
    val title = stringResource(Res.string.change_language)
    Surface(
        shape = RoundedCornerShape(2.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        modifier = modifier.padding(horizontal = 26.dp).fillMaxWidth().semantics { paneTitle = title },
    ) {
        Column(Modifier.padding(vertical = 8.dp).selectableGroup()) {
            SUPPORTED_LANGUAGES.forEach { code ->
                LanguageRow(
                    name = stringResource(languageName(code)),
                    selected = code == selected,
                    onClick = { onSelected(code) },
                )
            }
        }
    }
}

/** AppCompat's `select_dialog_singlechoice_material`: 48 dp, the radio 24 dp in, the name 24 dp after it, 18 sp. */
@Composable
private fun LanguageRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(start = 24.dp, end = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,                                    // the row is the radio button
            colors = RadioButtonDefaults.colors(selectedColor = MesColors.Purple, unselectedColor = MesColors.Purple),
        )
        Spacer(Modifier.width(24.dp))
        Text(name, fontFamily = FontFamily.Default, fontSize = 18.sp, color = ListItemText)
    }
}

private fun languageName(code: String): StringResource = when (code) {
    "eu" -> Res.string.language_name_eu
    else -> Res.string.language_name_es
}

@Preview
@Composable
private fun LanguageDialogPanelPreview() {
    AppTheme { LanguageDialogPanel(selected = "es", onSelected = {}) }
}
