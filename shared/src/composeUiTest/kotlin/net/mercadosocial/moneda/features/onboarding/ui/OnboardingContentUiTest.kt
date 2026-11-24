package net.mercadosocial.moneda.features.onboarding.ui

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.features.nodes.ui.NodeSelectionViewModel
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.node1
import net.mercadosocial.moneda.util.preview_demo_data.node2
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `onboarding` (Spanish texts): pages, navigation, accessibility and the last page. node2 is Madrid. */
@OptIn(ExperimentalTestApi::class)
class OnboardingContentUiTest {

    private val next = "Siguiente pantalla de introducción"
    private val logo = "Logo del mercado social"

    @Test
    fun firstSlideHasItsTextsAndNoLogo() = runComposeUiTest {
        setContent { AppTheme { content() } }

        onNodeWithText("¡Hola!").assertIsDisplayed()
        onNodeWithText("Bienvenida a la app del Mercado Social").assertIsDisplayed()
        onNodeWithContentDescription(logo).assertDoesNotExist()
        onNodeWithContentDescription(next).assertIsDisplayed()
    }

    @Test
    fun nextShowsTheSecondSlideWithTheLogo() = runComposeUiTest {
        setContent { AppTheme { content() } }

        onNodeWithContentDescription(next).performClick()
        waitForIdle()

        onNodeWithText("Somos").assertIsDisplayed()
        onNodeWithText("una red que promueve la economía social y solidaria").assertIsDisplayed()
        onNodeWithContentDescription(logo).assertIsDisplayed()
    }

    @Test
    fun sixNextsReachTheNodePageWithoutNextOrLogo() = runComposeUiTest {
        setContent { AppTheme { content() } }

        repeat(5) {
            onNodeWithContentDescription(next).performClick()
            waitForIdle()
        }
        onNodeWithText("Para beneficiarte").assertIsDisplayed()
        onNodeWithContentDescription(logo).assertIsDisplayed()       // the sixth slide still has the logo

        onNodeWithContentDescription(next).performClick()
        waitForIdle()

        onNodeWithText("¿Comenzamos?").assertIsDisplayed()
        onNodeWithText("¡Comenzar!").assertIsDisplayed()
        onNodeWithContentDescription(next).assertDoesNotExist()
        onNodeWithContentDescription(logo).assertDoesNotExist()
    }

    @Test
    fun slideImagesAreDecorative() = runComposeUiTest {
        setContent { AppTheme { content() } }

        // The only described images are the "next" button (and, from the second slide, the logo).
        assertEquals(
            listOf(next),
            onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription))
                .fetchSemanticsNodes()
                .flatMap { it.config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription] },
        )
    }

    @Test
    fun startOnTheNodePageIsForwarded() = runComposeUiTest {
        var starts = 0
        val tapped = mutableListOf<String>()
        setContent {
            AppTheme {
                content(
                    initialPage = ONBOARDING_PAGE_COUNT - 1,
                    nodeState = NodeSelectionViewModel.UiState(nodes = listOf(node1, node2), selectedNodeId = node2.id),
                    onNodeTapped = { tapped += it.name },
                    onStartClick = { starts++ },
                )
            }
        }

        onNodeWithText("NAVARRA").performClick()
        onNodeWithText("¡Comenzar!").performClick()

        assertEquals(listOf("Navarra"), tapped)
        assertEquals(1, starts)
    }

    @Composable
    private fun content(
        initialPage: Int = 0,
        nodeState: NodeSelectionViewModel.UiState = NodeSelectionViewModel.UiState(nodes = listOf(node1, node2)),
        onNodeTapped: (Node) -> Unit = {},
        onStartClick: () -> Unit = {},
        pagerState: PagerState = rememberPagerState(initialPage = initialPage) { ONBOARDING_PAGE_COUNT },
    ) = OnboardingContent(
        pagerState = pagerState,
        nodeState = nodeState,
        onNodeTapped = onNodeTapped,
        onStartClick = onStartClick,
        onRetry = {},
        onMessageShown = {},
    )
}
