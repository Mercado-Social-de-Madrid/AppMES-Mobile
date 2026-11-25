package net.mercadosocial.moneda.features.home.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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
import net.mercadosocial.moneda.features.appupdate.domain.AppUpdateBanner
import net.mercadosocial.moneda.features.appupdate.ui.AppUpdateBannerContent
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

    /** Spec `app-update`, "Update banner on the home screen": scenarios "Update available" and "Drawer over the banner". */
    @Test
    fun theUpdateBannerSitsBetweenTheToolbarAndTheTabAndTheDrawerCoversIt() = runComposeUiTest {
        setContent {
            AppTheme {
                HomeLayout(
                    drawerState = rememberDrawerState(DrawerValue.Closed),
                    tab = HomeTabSpec(Res.string.entities),
                    drawerContent = { ModalDrawerSheet(Modifier.testTag("sheet")) { Text("Mercado Social: Madrid") } },
                    bottomBar = { Text("Barra inferior") },
                    updateBanner = {
                        AppUpdateBannerContent(AppUpdateBanner.Available("1010"), onUpdate = {}, onRestart = {}, onClose = {})
                    },
                ) { Box(Modifier.testTag("tab")) { Text("Contenido") } }
            }
        }
        val area = onNodeWithTag(HOME_DRAWER_AREA_TAG).getBoundsInRoot()
        val message = onNodeWithText("¡Nueva versión disponible!").assertIsDisplayed().getBoundsInRoot()
        val tab = onNodeWithTag("tab").getBoundsInRoot()
        assertTrue(message.top >= area.top && message.bottom <= tab.top, "the banner is below the toolbar and above the tab")
        assertEquals((area.top + 50.dp).value, tab.top.value, 0.5f, "the tab starts right below the 50 dp banner")

        onNodeWithContentDescription("Abrir menú").performClick()
        waitForIdle()

        val sheet = onNodeWithTag("sheet").getBoundsInRoot()
        assertEquals(area.top, sheet.top, "the drawer starts at the banner's top, below the toolbar")
        assertTrue(sheet.right > message.left && sheet.bottom > message.bottom, "the open drawer covers the banner")
        onNodeWithText("Entidades").assertIsDisplayed()                         // the toolbar stays visible
    }

    /** Spec `app-update`, scenario "No update": nothing between the toolbar and the tab. */
    @Test
    fun withoutAnUpdateTheTabStartsRightBelowTheToolbar() = runComposeUiTest {
        setContent {
            AppTheme {
                HomeLayout(
                    drawerState = rememberDrawerState(DrawerValue.Closed),
                    tab = HomeTabSpec(Res.string.entities),
                    drawerContent = { ModalDrawerSheet { } },
                    bottomBar = { Text("Barra inferior") },
                    updateBanner = {
                        AppUpdateBannerContent(AppUpdateBanner.Hidden, onUpdate = {}, onRestart = {}, onClose = {})
                    },
                ) { Box(Modifier.testTag("tab")) { Text("Contenido") } }
            }
        }

        val areaTop = onNodeWithTag(HOME_DRAWER_AREA_TAG).getBoundsInRoot().top
        assertEquals(areaTop.value, onNodeWithTag("tab").getBoundsInRoot().top.value, 0.5f, "the tab starts right below the toolbar")
        onNodeWithText("¡Nueva versión disponible!").assertDoesNotExist()
    }
}
