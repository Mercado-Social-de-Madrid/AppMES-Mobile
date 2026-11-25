package net.mercadosocial.moneda.features.appupdate.ui

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import net.mercadosocial.moneda.features.appupdate.domain.AppUpdateBanner
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Spec `app-update`: banner look and accessibility (Spanish texts, as the other UI tests). */
@OptIn(ExperimentalTestApi::class)
class AppUpdateBannerUiTest {

    private val calls = mutableListOf<String>()

    private fun content(banner: AppUpdateBanner, modifier: Modifier = Modifier): @Composable () -> Unit = {
        AppTheme {
            AppUpdateBannerContent(
                banner = banner,
                onUpdate = { calls += "update" },
                onRestart = { calls += "restart" },
                onClose = { calls += "close" },
                modifier = modifier,
            )
        }
    }

    /** Compose Multiplatform's ui-test has no `assertTouchHeightIsAtLeast`: the same check on the touch bounds. */
    private fun ComposeUiTest.assertTouchTargetIsAtLeast48Dp(node: SemanticsNodeInteraction) {
        val bounds = node.fetchSemanticsNode().touchBoundsInRoot
        val min = with(density) { 48.dp.toPx() }
        assertTrue(bounds.width >= min - 0.5f && bounds.height >= min - 0.5f, "touch target ${bounds.size} < 48 dp")
    }

    /** The banner row: the only polite live region. */
    private fun ComposeUiTest.banner() =
        onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))

    @Test
    fun theUpdateBannerShowsTheLegacyTextsAndUpdates() = runComposeUiTest {
        setContent(content(AppUpdateBanner.Available("1010")))

        onNodeWithText("¡Nueva versión disponible!").assertIsDisplayed()
        onNodeWithText("ACTUALIZAR").assertIsDisplayed().performClick()
        assertEquals(listOf("update"), calls)
    }

    @Test
    fun theCloseIconHasALabel() = runComposeUiTest {
        setContent(content(AppUpdateBanner.Available("1010")))

        onNodeWithContentDescription("Cerrar el aviso de nueva versión").assertIsDisplayed().performClick()
        assertEquals(listOf("close"), calls)
    }

    @Test
    fun theMessageThenTheButtonThenTheCloseIcon() = runComposeUiTest {
        setContent(content(AppUpdateBanner.Available("1010")))

        val message = onNodeWithText("¡Nueva versión disponible!").getBoundsInRoot()
        val button = onNodeWithText("ACTUALIZAR").getBoundsInRoot()
        val close = onNodeWithContentDescription("Cerrar el aviso de nueva versión").getBoundsInRoot()
        assertTrue(message.right <= button.left, "the message comes before the button")
        assertTrue(button.right < close.left, "the button comes before the close icon")
    }

    @Test
    fun bothActionsAre48DpTargetsInTheLegacyHeight() = runComposeUiTest {
        setContent(content(AppUpdateBanner.Available("1010")))

        assertTouchTargetIsAtLeast48Dp(onNodeWithText("ACTUALIZAR"))
        assertTouchTargetIsAtLeast48Dp(onNodeWithContentDescription("Cerrar el aviso de nueva versión"))
        banner().assertHeightIsEqualTo(50.dp)                                   // the legacy row: 10 + 30 + 10 dp
    }

    @Test
    fun theBannerIsAPoliteLiveRegion() = runComposeUiTest {
        setContent(content(AppUpdateBanner.Available("1010")))

        banner().assertExists()
    }

    @Test
    fun theDownloadedBannerRestarts() = runComposeUiTest {
        setContent(content(AppUpdateBanner.Downloaded))

        onNodeWithText("Actualización descargada").assertIsDisplayed()
        onNodeWithText("REINICIAR").assertIsDisplayed().performClick()
        onNodeWithContentDescription("Cerrar el aviso de nueva versión").assertIsDisplayed()
        assertEquals(listOf("restart"), calls)
    }

    @Test
    fun hiddenDrawsNothing() = runComposeUiTest {
        setContent(content(AppUpdateBanner.Hidden))

        banner().assertDoesNotExist()
        onNodeWithText("ACTUALIZAR").assertDoesNotExist()
    }

    /**
     * "Long texts": a large font on a narrow phone wraps the message and keeps both actions on screen. (A common UI
     * test cannot switch the resources to Basque; the Basque banner is checked in the visual comparison, task 6.5.)
     */
    @Test
    fun aLongMessageWrapsAndKeepsTheActions() = runComposeUiTest {
        setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                content(AppUpdateBanner.Available("1010"), Modifier.width(320.dp))()
            }
        }

        val message = onNodeWithText("¡Nueva versión disponible!").getBoundsInRoot()
        assertTrue(message.bottom - message.top > 40.dp, "the message wraps onto more lines")
        onNodeWithText("ACTUALIZAR").assertIsDisplayed()
        val close = onNodeWithContentDescription("Cerrar el aviso de nueva versión").assertIsDisplayed().getBoundsInRoot()
        assertTrue(close.right <= 320.dp, "the close icon stays inside the row")
    }
}
