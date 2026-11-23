package net.mercadosocial.moneda.shared.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Wraps a form's submit (its button and its keyboard action) so the software keyboard closes and the focused field
 * lets go before [submit] runs (every form spec, "Keyboard closes on submit"; `frontend-standards.md`).
 *
 * The focus moves to the form's [SubmitFocusSink] instead of being cleared: on Android 8.1 (API ≤ 27) clearing it
 * makes the view system give the focus straight back to the first field, which then looks selected again.
 * Without a placed sink it falls back to clearing the focus.
 */
@Composable
fun rememberSubmitAction(focusSink: FocusRequester, submit: () -> Unit): () -> Unit {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val currentSubmit by rememberUpdatedState(submit)
    return remember(keyboard, focusManager, focusSink) {
        {
            keyboard?.hide()
            val moved = runCatching { focusSink.requestFocus() }.getOrDefault(false)
            if (!moved) focusManager.clearFocus()
            currentSubmit()
        }
    }
}

/**
 * The invisible, non-text target that takes the focus on submit ([rememberSubmitAction]). Place one per form (per
 * window: a dialog needs its own). It has no size and is hidden from screen readers.
 */
@Composable
fun SubmitFocusSink(requester: FocusRequester, modifier: Modifier = Modifier) {
    Box(modifier.size(0.dp).semantics { hideFromAccessibility() }.focusRequester(requester).focusable())
}
