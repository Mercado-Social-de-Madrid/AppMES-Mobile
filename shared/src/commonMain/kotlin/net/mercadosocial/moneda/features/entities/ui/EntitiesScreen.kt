package net.mercadosocial.moneda.features.entities.ui

import net.mercadosocial.moneda.features.push.ui.NotificationPermissionPrompt
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import net.mercadosocial.moneda.shared.ui.LoadingIndicator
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
import androidx.compose.foundation.layout.Box
import mes_mobile_app.shared.generated.resources.ic_toolbar_search
import mes_mobile_app.shared.generated.resources.ic_toolbar_list
import mes_mobile_app.shared.generated.resources.ic_toolbar_map
import mes_mobile_app.shared.generated.resources.map_list
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import mes_mobile_app.shared.generated.resources.ic_entity_not_found
import net.mercadosocial.moneda.theme.MesColors
import net.mercadosocial.moneda.theme.MesFonts
import mes_mobile_app.shared.generated.resources.dialog_back
import net.mercadosocial.moneda.shared.ui.legacy.MesAlertDialog
import androidx.compose.foundation.layout.size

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
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The first screen after the intro: the notification permission is asked here (spec `push-notifications`).
    NotificationPermissionPrompt()
    EntitiesContent(
        state = state,
        actions = EntitiesActions(
            onEntityClick = onEntityClick,
            onApplyFilter = viewModel::onApplyFilter,
            onRemoveFilter = viewModel::onRemoveFilter,
            onRetry = viewModel::onRetry,
        ),
        modifier = modifier,
    )
}

/**
 * The tab's filter panel, drawn by the home screen below its toolbar and over the bottom bar (design D5). It reads
 * the same [EntitiesViewModel] as the tab (same navigation entry).
 */
@Composable
fun EntitiesFilterOverlay(open: Boolean, onOpenChange: (Boolean) -> Unit, viewModel: EntitiesViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FilterPanel(
        visible = open,
        applied = state.filter,
        categories = state.categories,
        onApply = { filter ->
            onOpenChange(false)
            viewModel.onApplyFilter(filter)
        },
        onRemove = {
            onOpenChange(false)
            viewModel.onRemoveFilter()
        },
        onDismiss = { onOpenChange(false) },
    )
}

/**
 * The tab's actions in the home toolbar (design D3): the map/list toggle (U5) and the search icon that opens the
 * filter panel, with a badge while a filter is applied. It reads the same [EntitiesViewModel] as the tab (same
 * navigation entry).
 */
@Composable
fun EntitiesTopBarActions(onSearchClick: () -> Unit, viewModel: EntitiesViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EntitiesMapListAction(view = state.view, onClick = viewModel::onToggleView)
    EntitiesSearchAction(filterActive = state.filter.isActive, onClick = onSearchClick)
}

/**
 * Stateless map/list toggle of [EntitiesTopBarActions] (legacy `menuItem_show_map_list`, before the search action):
 * the map icon on the list, the list icon on the map, both white, announced as "Mapa - Lista".
 */
@Composable
fun EntitiesMapListAction(view: EntitiesViewModel.EntitiesView, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        when (view) {
            // Legacy `mipmap-xhdpi/ic_map` (57 px, 28.5 dp). Both icons are purple in the file and tinted by the
            // toolbar (`items_over_toolbar`, white), as `ic_search`.
            EntitiesViewModel.EntitiesView.List -> Icon(
                painterResource(Res.drawable.ic_toolbar_map),
                contentDescription = stringResource(Res.string.map_list),
                modifier = Modifier.size(28.5.dp),
            )
            // Legacy `mipmap-xhdpi/ic_list` (48 px, 24 dp).
            EntitiesViewModel.EntitiesView.Map -> Icon(
                painterResource(Res.drawable.ic_toolbar_list),
                contentDescription = stringResource(Res.string.map_list),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** Stateless search icon of [EntitiesTopBarActions]. */
@Composable
fun EntitiesSearchAction(filterActive: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        BadgedBox(badge = { if (filterActive) Badge(modifier = Modifier.testTag(ACTIVE_FILTER_BADGE_TAG)) }) {
            // Legacy `mipmap-xhdpi/ic_search` (57 px), drawn at its own 28.5 dp by the action menu.
            Icon(
                painterResource(Res.drawable.ic_toolbar_search),
                contentDescription = stringResource(Res.string.search),
                modifier = Modifier.size(28.5.dp),
            )
        }
    }
}

/**
 * Stateless except for screen-local UI state: the search-match dialog (and, on the map, the tapped marker and the
 * camera). The filter panel is [EntitiesFilterOverlay].
 */
@Composable
fun EntitiesContent(
    state: EntitiesViewModel.UiState,
    actions: EntitiesActions,
    modifier: Modifier = Modifier,
) {
    var markerEntityId by rememberSaveable { mutableStateOf<String?>(null) }
    // Kept above the `when`, so the scroll position survives the loading state of a retry.
    val listState = rememberLazyListState()
    ScrollToTopOnNewFilter(filter = state.filter, listState = listState)

    Box(modifier = modifier) {
        val error = state.error
        val contentModifier = Modifier.fillMaxSize()
        if (state.view == EntitiesViewModel.EntitiesView.Map) {
            // The map stays composed through a search's loading and error, so its camera stays where it was (spec
            // "Camera fitted to the markers"); they are drawn over it. No entity with coordinates is a map with no
            // markers (spec "Map states").
            EntitiesMap(
                entities = state.entities,
                mapStyleUrl = state.mapStyleUrl,
                onEntityClick = actions.onEntityClick,
                modifier = contentModifier,
                loading = state.loading,
            )
            when {
                state.loading -> LoadingIndicator(enabled = true, modifier = contentModifier)
                error != null -> UnknownErrorView(
                    message = error.asString(),
                    modifier = contentModifier.background(MaterialTheme.colorScheme.background),
                    onRetry = actions.onRetry,
                )
            }
            return@Box
        }
        when {
            state.loading -> LoadingIndicator(enabled = true, modifier = contentModifier)
            error != null -> UnknownErrorView(message = error.asString(), modifier = contentModifier, onRetry = actions.onRetry)
            state.isEmpty -> EntitiesEmptyView(modifier = contentModifier)
            else -> EntitiesList(
                entities = state.entities,
                listState = listState,
                onEntityClick = actions.onEntityClick,
                onMarkerClick = { markerEntityId = it.id },
                modifier = contentModifier,
            )
        }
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
        // Legacy rows touch each other, edge to edge.
    ) {
        items(entities, key = { it.id }) { entity ->
            EntityItem(entity = entity, onClick = { onEntityClick(entity) }, onMarkerClick = { onMarkerClick(entity) })
        }
    }
}

/**
 * Legacy `row_entity`: the photo fills a 230 dp row; at the bottom a translucent black band (min 78 dp) with the
 * name in Comfortaa Bold 20 sp (2 lines), the categories (1 line) and, for a search result, its white marker.
 * The favourites star waits for U10.
 */
@Composable
fun EntityItem(entity: Provider, onClick: () -> Unit, onMarkerClick: () -> Unit, modifier: Modifier = Modifier) {
    val banner = painterResource(Res.drawable.img_default_banner)
    Box(modifier = modifier.fillMaxWidth().height(230.dp).background(Color.White).clickable(role = Role.Button, onClick = onClick)) {
        AsyncImage(
            model = entity.coverImageUrl,
            contentDescription = stringResource(Res.string.entity_image),
            placeholder = banner,
            error = banner,
            fallback = banner,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(min = 78.dp)
                .background(MesColors.TransBlackEntities)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entity.name,
                    color = Color.White,
                    fontFamily = MesFonts.comfortaa,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val categories = entity.categoriesText
                if (categories.isNotEmpty()) {
                    Text(
                        categories,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            entity.searchMatch?.let { match ->
                IconButton(onClick = onMarkerClick) {
                    Icon(
                        painter = painterResource(if (match.exact) Res.drawable.ic_exact_result else Res.drawable.ic_semantic_result),
                        contentDescription = stringResource(Res.string.search_result),
                        tint = Color.White,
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
    MesAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.search_result),
        text = { Text(text, style = MaterialTheme.typography.bodyMedium) },
        dismissText = stringResource(Res.string.dialog_back),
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
private fun EntitiesTopBarActionsOnTheListPreview() {
    AppTheme {
        Row(Modifier.background(MesColors.Purple)) {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                EntitiesMapListAction(view = EntitiesViewModel.EntitiesView.List, onClick = {})
                EntitiesSearchAction(filterActive = false, onClick = {})
            }
        }
    }
}

@Preview
@Composable
private fun EntitiesTopBarActionsOnTheMapPreview() {
    AppTheme {
        Row(Modifier.background(MesColors.Purple)) {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                EntitiesMapListAction(view = EntitiesViewModel.EntitiesView.Map, onClick = {})
                EntitiesSearchAction(filterActive = true, onClick = {})
            }
        }
    }
}

@Preview
@Composable
private fun SearchMatchDialogPreview() {
    AppTheme { SearchMatchDialog(match = SearchMatch(exact = false, level = SimilarityLevel.Medium), onDismiss = {}) }
}

/** Legacy `view_empty_list`: the `ic_entity_not_found` icon and the text below, grey (readable grey, design D9). */
@Composable
private fun EntitiesEmptyView(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(Res.drawable.ic_entity_not_found),
                contentDescription = null,
                colorFilter = ColorFilter.tint(MesColors.Grey),
                modifier = Modifier.size(85.dp),          // 256 px at xxhdpi: sized explicitly (see LoginScreen's logo)
            )
            Text(
                stringResource(Res.string.empty_state_text_entities),
                style = MaterialTheme.typography.bodyMedium,
                color = MesColors.GreyReadable,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 15.dp).width(200.dp),
            )
        }
    }
}

