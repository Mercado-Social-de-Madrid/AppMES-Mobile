package net.mercadosocial.moneda.features.membercheck.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `member-check`, "Check a typed member id" and "Keyboard closes on submit" (run on Android 8.1 and 15). */
@OptIn(ExperimentalTestApi::class)
class MemberIdDialogUiTest {

    @Test
    fun blankIdIsNotSent() = runComposeUiTest {
        val checked = mutableListOf<String>()
        setContent { AppTheme { MemberIdDialog(onCheck = { checked += it }, onCancel = {}) } }

        onNodeWithText("Introduce número de socia").assertIsDisplayed()
        onNode(hasSetTextAction()).performTextInput("   ")
        onNodeWithText("COMPROBAR").performClick()
        onNodeWithText("Campo obligatorio").assertIsDisplayed()
        assertEquals(emptyList(), checked)
    }

    @Test
    fun comprobarSendsTheTrimmedIdAndClosesTheKeyboard() = runComposeUiTest {
        val checked = mutableListOf<String>()
        setContent { AppTheme { MemberIdDialog(onCheck = { checked += it }, onCancel = {}) } }

        onNode(hasSetTextAction()).performTextInput(" 1234 ")
        onNodeWithText("COMPROBAR").performClick()
        onNode(hasSetTextAction()).assertIsNotFocused()
        assertEquals(listOf("1234"), checked)
    }

    @Test
    fun keyboardActionSendsTheIdAndClosesTheKeyboard() = runComposeUiTest {
        val checked = mutableListOf<String>()
        setContent { AppTheme { MemberIdDialog(onCheck = { checked += it }, onCancel = {}) } }

        onNode(hasSetTextAction()).performTextInput("1234")
        onNode(hasSetTextAction()).performImeAction()
        onNode(hasSetTextAction()).assertIsNotFocused()
        assertEquals(listOf("1234"), checked)
    }

    @Test
    fun cancel() = runComposeUiTest {
        var cancelled = 0
        setContent { AppTheme { MemberIdDialog(onCheck = {}, onCancel = { cancelled++ }) } }
        onNodeWithText("CANCELAR").performClick()
        assertEquals(1, cancelled)
    }
}
