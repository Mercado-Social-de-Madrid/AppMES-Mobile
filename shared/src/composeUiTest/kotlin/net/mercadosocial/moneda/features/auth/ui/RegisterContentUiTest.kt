package net.mercadosocial.moneda.features.auth.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.features.auth.ui.register.RegisterContent
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `registration` (Spanish texts: the default resources). */
@OptIn(ExperimentalTestApi::class)
class RegisterContentUiTest {

    @Test
    fun bothLinksAndATapOpensItsUrl() = runComposeUiTest {
        val opened = mutableListOf<String>()
        setContent { AppTheme { RegisterContent("https://example.org/c", "https://example.org/p", onOpenLink = { opened += it }) } }

        onNodeWithText("Selecciona tu perfil").assertExists()
        onNodeWithText("Entidad").performClick()
        onNodeWithText("Consumidora").performClick()

        assertEquals(listOf("https://example.org/p", "https://example.org/c"), opened)
    }

    @Test
    fun onlyTheConsumerLink() = runComposeUiTest {
        setContent { AppTheme { RegisterContent("https://example.org/c", null, onOpenLink = {}) } }

        onNodeWithText("Consumidora").assertExists()
        onAllNodesWithText("Entidad").assertCountEquals(0)
    }
}
