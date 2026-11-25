package net.mercadosocial.moneda.shared.ui.legacy

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import net.mercadosocial.moneda.shared.ui.MessageKind
import net.mercadosocial.moneda.theme.AppTheme
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The legacy components of `shared/ui/legacy` (design D2 of `ui-legacy-parity`). */
@OptIn(ExperimentalTestApi::class)
class LegacyComponentsUiTest {

    @Test
    fun pillButtonClicksAndCanBeDisabled() = runComposeUiTest {
        var clicks = 0
        setContent {
            AppTheme {
                androidx.compose.foundation.layout.Column {
                    MesButton("Entrar", onClick = { clicks++ })
                    MesButton("Aplicar filtros", onClick = { clicks++ }, green = true, enabled = false)
                }
            }
        }

        onNodeWithText("Entrar").performClick()
        onNodeWithText("Aplicar filtros").assertIsNotEnabled()
        assertEquals(1, clicks)
    }

    @Test
    fun titleBandShowsItsText() = runComposeUiTest {
        setContent { AppTheme { MesTitleBand("Espacio Afro") } }

        onNodeWithText("Espacio Afro").assertExists()
    }

    @Test
    fun theEyeShowsAndHidesThePassword() = runComposeUiTest {
        setContent {
            AppTheme {
                var value by mutableStateOf("secret")
                BoxedTextField(value = value, onValueChange = { value = it }, placeholder = "Contraseña", isPassword = true)
            }
        }

        // The field's semantics keep the raw text and the Password flag either way; the eye's state shows which
        // transformation is applied (masked: "Mostrar", clear text: "Ocultar").
        onNodeWithContentDescription("Mostrar contraseña").performClick()
        onNodeWithContentDescription("Ocultar contraseña").assertExists()
        onNodeWithContentDescription("Mostrar contraseña").assertDoesNotExist()
        onNodeWithContentDescription("Ocultar contraseña").performClick()
        onNodeWithContentDescription("Mostrar contraseña").assertExists()
    }

    @Test
    fun nodeButtonShowsItsSelectedState() = runComposeUiTest {
        var tapped = ""
        setContent {
            AppTheme {
                androidx.compose.foundation.layout.Column {
                    NodeButton("Madrid", onClick = { tapped = "mad" }, selected = true)
                    NodeButton("Navarra", onClick = { tapped = "nav" })
                }
            }
        }

        onNodeWithText("MADRID").assertIsSelected()
        onNodeWithText("NAVARRA").assertIsNotSelected().performClick()
        assertEquals("nav", tapped)
    }

    @Test
    fun messagesAreDrawnByKind() = runComposeUiTest {
        val state = androidx.compose.material3.SnackbarHostState()
        setContent { AppTheme { MesSnackbarHost(state) } }

        val scope = kotlinx.coroutines.MainScope()
        scope.launch { state.showMesSnackbar("Datos de acceso incorrectos", MessageKind.Error) }
        waitUntil { onAllNodes(hasTestTag(mesSnackbarTag(MessageKind.Error))).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Datos de acceso incorrectos").assertExists()
        state.currentSnackbarData?.dismiss()

        scope.launch { state.showMesSnackbar("¡Bienvenid@!", MessageKind.Success) }
        waitUntil { onAllNodes(hasTestTag(mesSnackbarTag(MessageKind.Success))).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("¡Bienvenid@!").assertExists()
        scope.cancel()
    }

    /** AppCompat's neutral button (U17's push dialog): at the start of the row, the others at its end. */
    @Test
    fun theDialogPanelsNeutralButtonSitsAtTheStartOfTheRow() = runComposeUiTest {
        var closed = 0
        var seen = 0
        setContent {
            AppTheme {
                MesDialogPanel(
                    title = "Noticia del MES",
                    text = { androidx.compose.material3.Text("Feria de la ESS") },
                    neutralButton = { MesDialogButton("Cerrar", onClick = { closed++ }) },
                    buttons = { MesDialogButton("Ver noticia completa", onClick = { seen++ }) },
                )
            }
        }

        val neutral = onNodeWithText("CERRAR").getBoundsInRoot()
        val positive = onNodeWithText("VER NOTICIA COMPLETA").getBoundsInRoot()
        val title = onNodeWithText("Noticia del MES").getBoundsInRoot()
        assertTrue(neutral.right < positive.left, "neutral first")
        assertTrue(neutral.left <= title.left + 1.dp, "at the start of the row, under the title")
        val neutralMiddle = (neutral.top + neutral.bottom) / 2
        val positiveMiddle = (positive.top + positive.bottom) / 2
        assertTrue((neutralMiddle - positiveMiddle).value in -2f..2f, "same row: $neutralMiddle vs $positiveMiddle")

        onNodeWithText("CERRAR").performClick()
        onNodeWithText("VER NOTICIA COMPLETA").performClick()
        assertEquals(1, closed)
        assertEquals(1, seen)
    }
}

