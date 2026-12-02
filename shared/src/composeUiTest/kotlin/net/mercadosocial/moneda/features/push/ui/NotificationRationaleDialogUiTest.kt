package net.mercadosocial.moneda.features.push.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class NotificationRationaleDialogUiTest {

    /** Spec `push-notifications`, "Asked again after a denial": the legacy explanation and its buttons. */
    @Test
    fun theNotificationExplanationHasTheLegacyTextsAndButtons() = runComposeUiTest {
        var accepted = 0
        var cancelled = 0
        setContent { AppTheme { NotificationRationaleDialog(onAccept = { accepted++ }, onCancel = { cancelled++ }) } }

        onNodeWithText("Permiso de notificaciones").assertIsDisplayed()
        onNodeWithText("acepta el permiso ;)", substring = true).assertIsDisplayed()
        onNodeWithText("ACEPTAR").performClick()
        onNodeWithText("CANCELAR").performClick()
        assertEquals(1, accepted)
        assertEquals(1, cancelled)
    }
}
