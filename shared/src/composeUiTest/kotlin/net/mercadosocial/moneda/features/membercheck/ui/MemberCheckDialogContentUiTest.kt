package net.mercadosocial.moneda.features.membercheck.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.member_id_not_found
import net.mercadosocial.moneda.features.membercheck.ui.MemberCheckViewModel.UiState
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `member-check`: the check dialog's states (Spanish texts: the default resources). */
@OptIn(ExperimentalTestApi::class)
class MemberCheckDialogContentUiTest {

    @Test
    fun checking() = runComposeUiTest {
        setContent { AppTheme { MemberCheckDialogContent(UiState.Checking("1234"), onClose = {}) } }
        onNodeWithText("Comprobando socia: 1234").assertIsDisplayed()
    }

    @Test
    fun activeMemberAndBack() = runComposeUiTest {
        var closed = 0
        setContent { AppTheme { MemberCheckDialogContent(UiState.Result("1234", isActive = true), onClose = { closed++ }) } }
        onNodeWithText("Socia ACTIVA").assertIsDisplayed()
        onNodeWithText("Número de socia: 1234").assertIsDisplayed()
        onNodeWithText("ATRÁS").performClick()
        assertEquals(1, closed)
    }

    @Test
    fun inactiveMember() = runComposeUiTest {
        setContent { AppTheme { MemberCheckDialogContent(UiState.Result("1234", isActive = false), onClose = {}) } }
        onNodeWithText("Socia INACTIVA").assertIsDisplayed()
        onNodeWithText("Número de socia: 1234").assertIsDisplayed()
    }

    @Test
    fun notFoundAndInvalidLink() = runComposeUiTest {
        var state: UiState by mutableStateOf(UiState.Failed(UiError.Resource(Res.string.member_id_not_found)))
        setContent { AppTheme { MemberCheckDialogContent(state, onClose = {}) } }
        onNodeWithText("No se ha encontrado el número de socia").assertIsDisplayed()
        state = UiState.InvalidLink
        onNodeWithText("El enlace no es válido").assertIsDisplayed()
        onNodeWithText("ATRÁS").assertIsDisplayed()
    }

    @Test
    fun notAllowedSaysOnlyEntitiesCheck() = runComposeUiTest {
        var closed = 0
        setContent { AppTheme { MemberCheckDialogContent(UiState.NotAllowed, onClose = { closed++ }) } }
        onNodeWithText("Solo las entidades registradas en la app pueden comprobar el estado de una socia").assertIsDisplayed()
        onNodeWithText("ENTENDIDO").performClick()
        assertEquals(1, closed)
    }
}
