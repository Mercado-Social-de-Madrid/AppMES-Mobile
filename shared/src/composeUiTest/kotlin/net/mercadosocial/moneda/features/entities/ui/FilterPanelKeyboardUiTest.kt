package net.mercadosocial.moneda.features.entities.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.features.entities.domain.EntitiesFilter
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.previewCategories
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `entities-list`, "Keyboard closes on submit": applying or removing the filter lets go of the search field. */
@OptIn(ExperimentalTestApi::class)
class FilterPanelKeyboardUiTest {

    @Test
    fun applyClosesTheKeyboard() = runComposeUiTest {
        val applied = mutableListOf<EntitiesFilter>()
        setContent { AppTheme { FilterPanelContent(EntitiesFilter(), previewCategories, onApply = { applied += it }, onRemove = {}) } }

        onNodeWithText("Buscar").performTextInput("pan")
        onNodeWithText("pan").assertIsFocused()
        onNodeWithText("Aplicar filtros").performClick()

        onNodeWithText("pan").assertIsNotFocused()
        assertEquals("pan", applied.single().text)
    }

    @Test
    fun theKeyboardSearchActionAppliesAndClosesIt() = runComposeUiTest {
        val applied = mutableListOf<EntitiesFilter>()
        setContent { AppTheme { FilterPanelContent(EntitiesFilter(), previewCategories, onApply = { applied += it }, onRemove = {}) } }

        onNodeWithText("Buscar").performTextInput("pan")
        onNodeWithText("pan").performImeAction()

        onNodeWithText("pan").assertIsNotFocused()
        assertEquals("pan", applied.single().text)
    }

    @Test
    fun removeClosesTheKeyboard() = runComposeUiTest {
        var removed = 0
        setContent { AppTheme { FilterPanelContent(EntitiesFilter(text = "pan"), previewCategories, onApply = {}, onRemove = { removed++ }) } }

        onNodeWithText("pan").performClick()
        onNodeWithText("pan").assertIsFocused()
        onNodeWithContentDescription("Borrar filtro").performClick()

        onNodeWithText("pan").assertIsNotFocused()
        assertEquals(1, removed)
    }
}
