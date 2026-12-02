package net.mercadosocial.moneda.features.entities.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.features.entities.domain.EntitiesFilter
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.previewCategories
import net.mercadosocial.moneda.util.preview_demo_data.previewProviders
import net.mercadosocial.moneda.util.preview_demo_data.previewSearchResults
import kotlin.test.Test
import kotlin.test.assertEquals

/** The entities tab's UI over a hand-built state (Spanish texts: the default resources). */
@OptIn(ExperimentalTestApi::class)
class EntitiesContentUiTest {

    @Test
    fun listShowsNamesAndCategories() = runComposeUiTest {
        setContent {
            AppTheme { EntitiesTab(state = EntitiesViewModel.UiState(entities = previewProviders), actions = EntitiesActions()) }
        }

        onNodeWithText("3 Letras PAN").assertIsDisplayed()
        onNodeWithText("Alimentación / Bebidas, Desarrollo Comunitario").assertIsDisplayed()
        onNodeWithText("ASOCIACIÓN EMPATIA").assertIsDisplayed()
        onNodeWithContentDescription("Resultado de la búsqueda").assertDoesNotExist()      // no markers unfiltered
    }

    @Test
    fun tappingAnEntityOpensIt() = runComposeUiTest {
        var opened: String? = null
        setContent {
            AppTheme {
                EntitiesTab(
                    state = EntitiesViewModel.UiState(entities = previewProviders),
                    actions = EntitiesActions(onEntityClick = { opened = it.id }),
                )
            }
        }

        onNodeWithText("ASOCIACIÓN EMPATIA").performClick()

        assertEquals("3", opened)
    }

    @Test
    fun markerExplainsASemanticResult() = runComposeUiTest {
        setContent {
            AppTheme {
                EntitiesTab(
                    state = EntitiesViewModel.UiState(entities = previewSearchResults, filter = EntitiesFilter(text = "pan")),
                    actions = EntitiesActions(),
                )
            }
        }

        onAllNodesWithContentDescription("Resultado de la búsqueda")[1].performClick()

        onNodeWithText("Resultado por similitud semántica. Grado de aproximación: Medio").assertIsDisplayed()
    }

    @Test
    fun markerExplainsAnExactResult() = runComposeUiTest {
        setContent {
            AppTheme {
                EntitiesTab(
                    state = EntitiesViewModel.UiState(entities = previewSearchResults, filter = EntitiesFilter(text = "pan")),
                    actions = EntitiesActions(),
                )
            }
        }

        onAllNodesWithContentDescription("Resultado de la búsqueda")[0].performClick()

        onNodeWithText(
            "Resultado por coincidencia exacta de la palabra buscada en el nombre, descripción o productos/servicios de la entidad",
        ).assertIsDisplayed()
    }

    @Test
    fun applyingAFilterShowsTheBadgeAndRemovingItClearsIt() = runComposeUiTest {
        var state by mutableStateOf(EntitiesViewModel.UiState(entities = previewProviders, categories = previewCategories))
        var applied: EntitiesFilter? = null
        setContent {
            AppTheme {
                EntitiesTab(
                    state = state,
                    actions = EntitiesActions(
                        onApplyFilter = { applied = it; state = state.copy(filter = it) },
                        onRemoveFilter = { state = state.copy(filter = EntitiesFilter()) },
                    ),
                )
            }
        }
        onNodeWithTag(ACTIVE_FILTER_BADGE_TAG).assertDoesNotExist()

        onNodeWithContentDescription("Buscar").performClick()
        // Let the sheet settle first: on Android 8.1 the keyboard opens with it and moves the rows (flaky in U4).
        waitForIdle()
        onNodeWithText("Con distintivo").performScrollTo().performClick()
        onNodeWithText("Informática / Electrónica").performScrollTo().performClick()
        waitForIdle()
        onNodeWithText("Aplicar filtros").performClick()
        waitForIdle()

        assertEquals(EntitiesFilter(withBadge = true, categoryIds = setOf("it")), applied)
        onNodeWithTag(ACTIVE_FILTER_BADGE_TAG, useUnmergedTree = true).assertExists()
        onNodeWithText("Aplicar filtros").assertDoesNotExist()                                // the panel closed

        onNodeWithContentDescription("Buscar").performClick()
        onNodeWithContentDescription("Borrar filtro").performClick()
        waitForIdle()

        onNodeWithTag(ACTIVE_FILTER_BADGE_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun aScrimTapClosesThePanelWithoutApplying() = runComposeUiTest {
        var applied = 0
        setContent {
            AppTheme {
                EntitiesTab(
                    state = EntitiesViewModel.UiState(entities = previewProviders, categories = previewCategories),
                    actions = EntitiesActions(onApplyFilter = { applied++ }),
                )
            }
        }

        onNodeWithContentDescription("Buscar").performClick()
        waitForIdle()
        onNodeWithText("Aplicar filtros").assertIsDisplayed()
        onNodeWithTag(FILTER_SCRIM_TAG).performTouchInput { click(centerLeft + Offset(10f, 0f)) }   // the strip left of the panel
        waitForIdle()

        onNodeWithText("Aplicar filtros").assertDoesNotExist()
        assertEquals(0, applied)
    }

    @Test
    fun theSearchActionAgainClosesThePanel() = runComposeUiTest {
        setContent {
            AppTheme {
                EntitiesTab(
                    state = EntitiesViewModel.UiState(entities = previewProviders, categories = previewCategories),
                    actions = EntitiesActions(),
                )
            }
        }

        onNodeWithContentDescription("Buscar").performClick()
        waitForIdle()
        onNodeWithText("Aplicar filtros").assertIsDisplayed()
        onNodeWithContentDescription("Buscar").performClick()
        waitForIdle()

        onNodeWithText("Aplicar filtros").assertDoesNotExist()
    }

    @Test
    fun aSwipeToTheRightClosesThePanelWithoutApplying() = runComposeUiTest {
        var applied = 0
        setContent {
            AppTheme {
                EntitiesTab(
                    state = EntitiesViewModel.UiState(entities = previewProviders, categories = previewCategories),
                    actions = EntitiesActions(onApplyFilter = { applied++ }),
                )
            }
        }

        onNodeWithContentDescription("Buscar").performClick()
        waitForIdle()
        onNodeWithTag(FILTER_PANEL_TAG).performTouchInput { swipeRight(startX = left + 10f, endX = right) }
        waitForIdle()

        onNodeWithText("Aplicar filtros").assertDoesNotExist()
        assertEquals(0, applied)
    }

    @Test
    fun aShortSlowDragKeepsThePanelOpen() = runComposeUiTest {
        setContent {
            AppTheme {
                EntitiesTab(
                    state = EntitiesViewModel.UiState(entities = previewProviders, categories = previewCategories),
                    actions = EntitiesActions(),
                )
            }
        }

        onNodeWithContentDescription("Buscar").performClick()
        waitForIdle()
        onNodeWithTag(FILTER_PANEL_TAG).performTouchInput {
            swipeRight(startX = left + 10f, endX = left + 10f + width / 10f, durationMillis = 1000)
        }
        waitForIdle()

        onNodeWithText("Aplicar filtros").assertIsDisplayed()
    }

    @Test
    fun semanticSearchInfoIsExplained() = runComposeUiTest {
        setContent {
            AppTheme { EntitiesTab(state = EntitiesViewModel.UiState(entities = previewProviders), actions = EntitiesActions()) }
        }

        onNodeWithContentDescription("Buscar").performClick()
        onNodeWithContentDescription("Búsqueda semántica").performClick()

        onNodeWithText("Esta función mejora notablemente", substring = true).assertIsDisplayed()
    }

    @Test
    fun emptyState() = runComposeUiTest {
        setContent {
            AppTheme { EntitiesTab(state = EntitiesViewModel.UiState(filter = EntitiesFilter(withBadge = true)), actions = EntitiesActions()) }
        }

        onNodeWithText("No se ha encontrado ninguna entidad con esos criterios de búsqueda…").assertIsDisplayed()
    }

    @Test
    fun errorStateRetries() = runComposeUiTest {
        var retried = 0
        setContent {
            AppTheme {
                EntitiesTab(
                    state = EntitiesViewModel.UiState(error = UiError.Message("Sin conexión")),
                    actions = EntitiesActions(onRetry = { retried++ }),
                )
            }
        }

        onNodeWithText("Sin conexión").assertIsDisplayed()
        onNodeWithText("Reintentar").performClick()

        assertEquals(1, retried)
    }
}

/** The tab as the home screen shows it: the toolbar's search action (design D3), the content and the side panel. */
@Composable
private fun EntitiesTab(state: EntitiesViewModel.UiState, actions: EntitiesActions) {
    var panelOpen by remember { mutableStateOf(false) }
    Column {
        EntitiesSearchAction(filterActive = state.filter.isActive, onClick = { panelOpen = !panelOpen })
        Box(modifier = Modifier.weight(1f)) {
            EntitiesContent(state = state, actions = actions)
            FilterPanel(
                visible = panelOpen,
                applied = state.filter,
                categories = state.categories,
                onApply = { panelOpen = false; actions.onApplyFilter(it) },
                onRemove = { panelOpen = false; actions.onRemoveFilter() },
                onDismiss = { panelOpen = false },
            )
        }
    }
}
