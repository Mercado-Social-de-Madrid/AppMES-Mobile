package net.mercadosocial.moneda.features.membercheck.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.runtime.LaunchedEffect
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.cancel
import mes_mobile_app.shared.generated.resources.check
import mes_mobile_app.shared.generated.resources.enter_member_id
import mes_mobile_app.shared.generated.resources.field_required
import net.mercadosocial.moneda.shared.ui.SubmitFocusSink
import net.mercadosocial.moneda.shared.ui.legacy.BoxedTextField
import net.mercadosocial.moneda.shared.ui.legacy.MesDialogButton
import net.mercadosocial.moneda.shared.ui.legacy.MesDialogPanel
import net.mercadosocial.moneda.shared.ui.rememberSubmitAction
import net.mercadosocial.moneda.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/**
 * "Introduce número de socia" (legacy `EditTextDialog`; design D6). A blank id is not sent (the server fails with 500
 * on it): the field is marked as required. Its submits close the keyboard (frontend standards, "Forms"); the focus
 * sink is inside the dialog, which has its own window.
 */
@Composable
fun MemberIdDialog(onCheck: (memberId: String) -> Unit, onCancel: () -> Unit) {
    var memberId by rememberSaveable { mutableStateOf("") }
    var showRequired by rememberSaveable { mutableStateOf(false) }
    val field = remember { FocusRequester() }
    val sink = remember { FocusRequester() }
    val submit = rememberSubmitAction(sink) {
        val id = memberId.trim()
        if (id.isEmpty()) {
            showRequired = true
            runCatching { field.requestFocus() }             // back to the field to type the id
        } else {
            onCheck(id)
        }
    }
    LaunchedEffect(Unit) { runCatching { field.requestFocus() } }

    MesDialogPanel(
        title = stringResource(Res.string.enter_member_id),
        buttons = {
            MesDialogButton(stringResource(Res.string.cancel), onCancel)
            MesDialogButton(stringResource(Res.string.check), submit)
        },
    ) {
        Column {
            SubmitFocusSink(sink)
            BoxedTextField(
                value = memberId,
                onValueChange = {
                    memberId = it
                    showRequired = false
                },
                placeholder = "",
                isError = showRequired,
                supportingText = if (showRequired) stringResource(Res.string.field_required) else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),     // any text, as the legacy field (ids need not be digits)
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.focusRequester(field).testTag(MEMBER_ID_FIELD_TAG),
            )
        }
    }
}

/** UI tests find the field by this tag (it has no label of its own, as the legacy one). */
const val MEMBER_ID_FIELD_TAG = "member_id_field"

@Preview
@Composable
private fun MemberIdDialogPreview() {
    AppTheme { MemberIdDialog(onCheck = {}, onCancel = {}) }
}
