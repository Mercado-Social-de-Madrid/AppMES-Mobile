package net.mercadosocial.moneda.features.home.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.entities
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The home frame (spec `app-shell`, "Navigation drawer", scenario "Drawer below the toolbar"; Spanish texts). */
@OptIn(ExperimentalTestApi::class)
class HomeLayoutUiTest {

    @Test
    fun theDrawerOpensBelowTheToolbarAndTheArrowClosesIt() = runComposeUiTest {
        setContent {
            AppTheme {
                HomeLayout(
                    drawerState = rememberDrawerState(DrawerValue.Closed),
                    tab = HomeTabSpec(Res.string.entities),
                    drawerContent = { ModalDrawerSheet(Modifier.testTag("sheet")) { Text("Mercado Social: Madrid") } },
                    bottomBar = { Text("Barra inferior") },
                ) { Box { Text("Contenido") } }
            }
        }
        onNodeWithText("Mercado Social: Madrid").assertIsNotDisplayed()

        onNodeWithContentDescription("Abrir menú").performClick()
        waitForIdle()

        onNodeWithText("Mercado Social: Madrid").assertIsDisplayed()
        val title = onNodeWithText("Entidades").getBoundsInRoot()
        val area = onNodeWithTag(HOME_DRAWER_AREA_TAG).getBoundsInRoot()
        val sheet = onNodeWithTag("sheet").getBoundsInRoot()
        assertTrue(sheet.top >= title.bottom, "the drawer starts below the toolbar title")
        assertEquals(area.top, sheet.top, "the drawer starts where the area below the toolbar does")
        assertEquals(area.bottom, sheet.bottom, "the drawer covers down to the bottom bar's bottom")

        onNodeWithContentDescription("Abrir menú").assertDoesNotExist()           // the menu icon turned into an arrow
        onNodeWithContentDescription("Volver").performClick()
        waitForIdle()

        onNodeWithText("Mercado Social: Madrid").assertIsNotDisplayed()
        onNodeWithContentDescription("Abrir menú").assertExists()
    }
}
