package net.mercadosocial.moneda.features.entities.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
            AppTheme { EntitiesContent(state = EntitiesViewModel.UiState(entities = previewProviders), actions = EntitiesActions()) }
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
                EntitiesContent(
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
                EntitiesContent(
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
                EntitiesContent(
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
                EntitiesContent(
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
        onNodeWithText("Borrar filtro").performClick()
        waitForIdle()

        onNodeWithTag(ACTIVE_FILTER_BADGE_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun semanticSearchInfoIsExplained() = runComposeUiTest {
        setContent {
            AppTheme { EntitiesContent(state = EntitiesViewModel.UiState(entities = previewProviders), actions = EntitiesActions()) }
        }

        onNodeWithContentDescription("Buscar").performClick()
        onNodeWithContentDescription("Búsqueda semántica").performClick()

        onNodeWithText("Esta función mejora notablemente", substring = true).assertIsDisplayed()
    }

    @Test
    fun emptyState() = runComposeUiTest {
        setContent {
            AppTheme { EntitiesContent(state = EntitiesViewModel.UiState(filter = EntitiesFilter(withBadge = true)), actions = EntitiesActions()) }
        }

        onNodeWithText("No se ha encontrado ninguna entidad con esos criterios de búsqueda…").assertIsDisplayed()
    }

    @Test
    fun errorStateRetries() = runComposeUiTest {
        var retried = 0
        setContent {
            AppTheme {
                EntitiesContent(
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
