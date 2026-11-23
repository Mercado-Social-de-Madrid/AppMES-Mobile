package net.mercadosocial.moneda.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * Wraps a form's submit (its button and its keyboard action) so the software keyboard closes and the focused field
 * lets go before [submit] runs (every form spec, "Keyboard closes on submit"; `frontend-standards.md`).
 */
@Composable
fun rememberSubmitAction(submit: () -> Unit): () -> Unit {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val currentSubmit by rememberUpdatedState(submit)
    return remember(keyboard, focusManager) {
        {
            keyboard?.hide()
            focusManager.clearFocus()
            currentSubmit()
        }
    }
}
