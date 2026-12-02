package net.mercadosocial.moneda.features.home.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The drawer's language dialog (spec `app-language`, "Language dialog"; Spanish texts). */
@OptIn(ExperimentalTestApi::class)
class LanguageDialogUiTest {

    private val isRadioButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

    @Test
    fun listsBothLanguagesWithTheCurrentOneChecked() = runComposeUiTest {
        setContent { AppTheme { LanguageDialogPanel(selected = "eu", onSelected = {}) } }

        onNodeWithText("Castellano").assertIsNotSelected().assert(isRadioButton)
        onNodeWithText("Euskara").assertIsSelected().assert(isRadioButton)
    }

    @Test
    fun aTapReportsTheRowsLanguageTheCurrentOneIncluded() = runComposeUiTest {
        val selected = mutableListOf<String>()
        setContent { AppTheme { LanguageDialogPanel(selected = "es", onSelected = { selected += it }) } }

        onNodeWithText("Euskara").performClick()
        onNodeWithText("Castellano").performClick()

        assertEquals(listOf("eu", "es"), selected)
    }

    @Test
    fun announcedAsChangeLanguage() = runComposeUiTest {
        setContent { AppTheme { LanguageDialogPanel(selected = "es", onSelected = {}) } }

        onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Cambiar idioma")).assertExists()
    }

    @Test
    fun theDialogShowsThePanel() = runComposeUiTest {
        setContent { AppTheme { LanguageDialog(selected = "es", onSelected = {}, onDismiss = {}) } }

        onNodeWithText("Castellano").assertIsSelected()
    }
}
