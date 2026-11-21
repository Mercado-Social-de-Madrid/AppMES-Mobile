package net.mercadosocial.moneda.shared.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class UnknownErrorViewUiTest {

    @Test
    fun showsTheMessage() = runComposeUiTest {
        setContent { UnknownErrorView(message = "Sin conexión") }

        onNodeWithText("Sin conexión").assertIsDisplayed()
    }
}
