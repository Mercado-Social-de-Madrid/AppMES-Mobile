package net.mercadosocial.moneda.features.entities.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.previewProviders
import kotlin.test.Test
import kotlin.test.assertEquals

/** The map view's UI pieces (U5, spec `entities-map`). Map gestures and tiles are checked by hand (task 5.4). */
@OptIn(ExperimentalTestApi::class)
class EntitiesMapUiTest {

    private val isButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    @Test
    fun theMapListActionIsAnnouncedAsAButtonAndSwapsItsIcon() = runComposeUiTest {
        var view by mutableStateOf(EntitiesViewModel.EntitiesView.List)
        var toggles = 0
        setContent {
            AppTheme {
                EntitiesMapListAction(view = view, onClick = {
                    toggles++
                    view = if (view == EntitiesViewModel.EntitiesView.List) EntitiesViewModel.EntitiesView.Map else EntitiesViewModel.EntitiesView.List
                })
            }
        }

        onNodeWithContentDescription("Mapa - Lista").assert(isButton)
        // The map icon (legacy ic_map, 28.5 dp) on the list…
        onNodeWithContentDescription("Mapa - Lista", useUnmergedTree = true).assertWidthIsEqualTo(28.5.dp)

        onNodeWithContentDescription("Mapa - Lista").performClick()

        assertEquals(1, toggles)
        // …and the list icon (legacy ic_list, 24 dp) on the map.
        onNodeWithContentDescription("Mapa - Lista", useUnmergedTree = true).assertWidthIsEqualTo(24.dp)
    }

    /**
     * In inspection mode MapLibre draws a placeholder and never starts its engine: under `runComposeUiTest` the map's
     * effects run off the main thread, and the engine's style callbacks then fail its main-thread guard.
     */
    @Test
    fun onTheMapTheListIsNotShown() = runComposeUiTest {
        setContent { MapContent(EntitiesViewModel.UiState(entities = previewProviders)) }

        onNodeWithText("3 Letras PAN").assertDoesNotExist()
        onNodeWithText("ASOCIACIÓN EMPATIA").assertDoesNotExist()
    }

    /** Spec "Map states", scenario "Search in progress": the indicator is drawn over the map, which stays composed. */
    @Test
    fun aSearchInProgressShowsTheLoadingIndicatorOnTheMap() = runComposeUiTest {
        setContent { MapContent(EntitiesViewModel.UiState(loading = true)) }

        onNode(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate))
            .assertIsDisplayed()
    }

    /** Spec "Map states", scenario "Search fails": the error and its retry on the map view. */
    @Test
    fun aFailedSearchShowsTheErrorAndRetriesOnTheMap() = runComposeUiTest {
        var retried = 0
        setContent {
            MapContent(EntitiesViewModel.UiState(error = UiError.Message("Sin conexión")), EntitiesActions(onRetry = { retried++ }))
        }

        onNodeWithText("Sin conexión").assertIsDisplayed()
        onNodeWithText("Reintentar").performClick()

        assertEquals(1, retried)
    }

    @Test
    fun theBubbleShowsTheNameIsAButtonAndOpensTheEntity() = runComposeUiTest {
        var opened = 0
        setContent {
            AppTheme { MarkerBubble(name = "Panadería La Espiga", onClick = { opened++ }) }
        }

        onNodeWithText("Panadería La Espiga").assertIsDisplayed().assert(isButton)

        onNodeWithText("Panadería La Espiga").performClick()

        assertEquals(1, opened)
    }
}

/** [EntitiesContent] on the map view, in inspection mode (see [EntitiesMapUiTest.onTheMapTheListIsNotShown]). */
@Composable
private fun MapContent(state: EntitiesViewModel.UiState, actions: EntitiesActions = EntitiesActions()) {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        AppTheme {
            EntitiesContent(
                state = state.copy(view = EntitiesViewModel.EntitiesView.Map, mapStyleUrl = "https://tiles.example.org/styles/test.json"),
                actions = actions,
            )
        }
    }
}
