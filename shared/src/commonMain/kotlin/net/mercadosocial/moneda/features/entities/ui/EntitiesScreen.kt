package net.mercadosocial.moneda.features.entities.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.back
import mes_mobile_app.shared.generated.resources.empty_state_text_entities
import mes_mobile_app.shared.generated.resources.entities
import mes_mobile_app.shared.generated.resources.entity_image
import mes_mobile_app.shared.generated.resources.ic_exact_result
import mes_mobile_app.shared.generated.resources.ic_semantic_result
import mes_mobile_app.shared.generated.resources.img_default_banner
import mes_mobile_app.shared.generated.resources.search
import mes_mobile_app.shared.generated.resources.search_result
import mes_mobile_app.shared.generated.resources.search_result_exact_match
import mes_mobile_app.shared.generated.resources.search_result_similarity
import mes_mobile_app.shared.generated.resources.similarity_level_high
import mes_mobile_app.shared.generated.resources.similarity_level_low
import mes_mobile_app.shared.generated.resources.similarity_level_medium
import mes_mobile_app.shared.generated.resources.similarity_level_unknown
import net.mercadosocial.moneda.features.entities.domain.EntitiesFilter
import net.mercadosocial.moneda.features.entities.domain.Provider
import net.mercadosocial.moneda.features.entities.domain.SearchMatch
import net.mercadosocial.moneda.features.entities.domain.SimilarityLevel
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.LoadingIndicator
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.UnknownErrorView
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.previewCategories
import net.mercadosocial.moneda.util.preview_demo_data.previewProviders
import net.mercadosocial.moneda.util.preview_demo_data.previewSearchResults
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Test tag of the dot the search action shows while a filter is applied (it has no text of its own). */
const val ACTIVE_FILTER_BADGE_TAG = "active_filter_badge"

/** What the user can do on the entities tab. */
data class EntitiesActions(
    val onEntityClick: (Provider) -> Unit = {},
    val onApplyFilter: (EntitiesFilter) -> Unit = {},
    val onRemoveFilter: () -> Unit = {},
    val onRetry: () -> Unit = {},
)

/** The home screen's "Entities" tab (legacy `EntitiesFragment` + `FilterEntitiesFragment`). */
@Composable
fun EntitiesScreen(
    viewModel: EntitiesViewModel = koinViewModel(),
    onEntityClick: (Provider) -> Unit,
    onMenu: (() -> Unit)? = null,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EntitiesContent(
        state = state,
        actions = EntitiesActions(
            onEntityClick = onEntityClick,
            onApplyFilter = viewModel::onApplyFilter,
            onRemoveFilter = viewModel::onRemoveFilter,
            onRetry = viewModel::onRetry,
        ),
        onMenu = onMenu,
        contentWindowInsets = contentWindowInsets,
    )
}

/** Stateless except for screen-local UI state: the panel, its draft and the dialogs (design D5). */
@Composable
fun EntitiesContent(
    state: EntitiesViewModel.UiState,
    actions: EntitiesActions,
    onMenu: (() -> Unit)? = null,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
) {
    var panelOpen by rememberSaveable { mutableStateOf(false) }
    var markerEntityId by rememberSaveable { mutableStateOf<String?>(null) }
    // Kept above the `when`, so the scroll position survives the loading state of a retry.
    val listState = rememberLazyListState()
    ScrollToTopOnNewFilter(filter = state.filter, listState = listState)

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.entities)) },
        onMenu = onMenu,
        actions = {
            IconButton(onClick = { panelOpen = true }) {
                BadgedBox(
                    badge = { if (state.filter.isActive) Badge(modifier = Modifier.testTag(ACTIVE_FILTER_BADGE_TAG)) },
                ) {
                    Icon(Icons.Filled.Search, contentDescription = stringResource(Res.string.search))
                }
            }
        },
        contentWindowInsets = contentWindowInsets,
    ) { padding ->
        val error = state.error
        val contentModifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.loading -> LoadingIndicator(enabled = true, modifier = contentModifier)
            error != null -> UnknownErrorView(message = error.asString(), modifier = contentModifier, onRetry = actions.onRetry)
            state.isEmpty -> UnknownErrorView(message = stringResource(Res.string.empty_state_text_entities), modifier = contentModifier)
            else -> EntitiesList(
                entities = state.entities,
                listState = listState,
                onEntityClick = actions.onEntityClick,
                onMarkerClick = { markerEntityId = it.id },
                modifier = contentModifier,
            )
        }
    }

    if (panelOpen) {
        FilterPanel(
            applied = state.filter,
            categories = state.categories,
            onApply = { filter ->
                panelOpen = false
                actions.onApplyFilter(filter)
            },
            onRemove = {
                panelOpen = false
                actions.onRemoveFilter()
            },
            onDismiss = { panelOpen = false },
        )
    }

    state.entities.firstOrNull { it.id == markerEntityId }?.searchMatch?.let { match ->
        SearchMatchDialog(match = match, onDismiss = { markerEntityId = null })
    }
}

/** A newly applied filter shows its results from the top; coming back to the tab keeps the position. */
@Composable
private fun ScrollToTopOnNewFilter(filter: EntitiesFilter, listState: LazyListState) {
    var shownFilter by rememberSaveable { mutableStateOf(filter.toString()) }
    LaunchedEffect(filter) {
        val key = filter.toString()
        if (key != shownFilter) {
            shownFilter = key
            listState.requestScrollToItem(0)
        }
    }
}

@Composable
fun EntitiesList(
    entities: List<Provider>,
    onEntityClick: (Provider) -> Unit,
    onMarkerClick: (Provider) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(entities, key = { it.id }) { entity ->
            EntityItem(entity = entity, onClick = { onEntityClick(entity) }, onMarkerClick = { onMarkerClick(entity) })
        }
    }
}

@Composable
fun EntityItem(entity: Provider, onClick: () -> Unit, onMarkerClick: () -> Unit, modifier: Modifier = Modifier) {
    val banner = painterResource(Res.drawable.img_default_banner)
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        AsyncImage(
            model = entity.coverImageUrl,
            contentDescription = stringResource(Res.string.entity_image),
            placeholder = banner,
            error = banner,
            fallback = banner,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(140.dp),
        )
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(entity.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val categories = entity.categoriesText
                if (categories.isNotEmpty()) {
                    Text(
                        categories,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            entity.searchMatch?.let { match ->
                IconButton(onClick = onMarkerClick) {
                    Icon(
                        painter = painterResource(if (match.exact) Res.drawable.ic_exact_result else Res.drawable.ic_semantic_result),
                        contentDescription = stringResource(Res.string.search_result),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
fun SearchMatchDialog(match: SearchMatch, onDismiss: () -> Unit) {
    val text = if (match.exact) {
        stringResource(Res.string.search_result_exact_match)
    } else {
        stringResource(Res.string.search_result_similarity, stringResource(match.level.label))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.search_result)) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.back)) } },
    )
}

private val SimilarityLevel.label: StringResource
    get() = when (this) {
        SimilarityLevel.Low -> Res.string.similarity_level_low
        SimilarityLevel.Medium -> Res.string.similarity_level_medium
        SimilarityLevel.High -> Res.string.similarity_level_high
        SimilarityLevel.Unknown -> Res.string.similarity_level_unknown
    }

@Preview
@Composable
private fun EntitiesListPreview() {
    AppTheme { EntitiesContent(state = EntitiesViewModel.UiState(entities = previewProviders, categories = previewCategories), actions = EntitiesActions()) }
}

@Preview
@Composable
private fun EntitiesSearchResultPreview() {
    AppTheme {
        EntitiesContent(
            state = EntitiesViewModel.UiState(entities = previewSearchResults, filter = EntitiesFilter(text = "pan"), categories = previewCategories),
            actions = EntitiesActions(),
        )
    }
}

@Preview
@Composable
private fun SearchMatchDialogPreview() {
    AppTheme { SearchMatchDialog(match = SearchMatch(exact = false, level = SimilarityLevel.Medium), onDismiss = {}) }
}
