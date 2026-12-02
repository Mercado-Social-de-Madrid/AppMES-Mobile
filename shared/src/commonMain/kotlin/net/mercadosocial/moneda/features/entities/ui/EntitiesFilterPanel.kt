package net.mercadosocial.moneda.features.entities.ui

import androidx.compose.animation.AnimatedVisibility
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.animation.core.animate
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.Json
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.apply_filters
import mes_mobile_app.shared.generated.resources.categories
import mes_mobile_app.shared.generated.resources.close_filter
import mes_mobile_app.shared.generated.resources.dialog_back
import mes_mobile_app.shared.generated.resources.ic_legacy_info
import mes_mobile_app.shared.generated.resources.ic_remove_filter
import mes_mobile_app.shared.generated.resources.remove_filter
import mes_mobile_app.shared.generated.resources.search
import mes_mobile_app.shared.generated.resources.semantic_search
import mes_mobile_app.shared.generated.resources.semantic_search_info
import mes_mobile_app.shared.generated.resources.with_badge
import mes_mobile_app.shared.generated.resources.with_benefits
import net.mercadosocial.moneda.features.categories.domain.Category
import net.mercadosocial.moneda.features.entities.domain.EntitiesFilter
import net.mercadosocial.moneda.shared.ui.AppBackHandler
import net.mercadosocial.moneda.shared.ui.legacy.LegacySwitch
import net.mercadosocial.moneda.shared.ui.legacy.MesAlertDialog
import net.mercadosocial.moneda.shared.ui.legacy.MesButton
import net.mercadosocial.moneda.shared.ui.legacy.UnderlinedTextField
import net.mercadosocial.moneda.shared.ui.SubmitFocusSink
import net.mercadosocial.moneda.shared.ui.rememberSubmitAction
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.theme.MesColors
import net.mercadosocial.moneda.util.preview_demo_data.previewCategories
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource


/** The panel's draft survives rotation and process death as JSON. */
private val FilterSaver = Saver<EntitiesFilter, String>(
    save = { Json.encodeToString(EntitiesFilter.serializer(), it) },
    restore = { Json.decodeFromString(EntitiesFilter.serializer(), it) },
)

/**
 * The filter panel (legacy end-side drawer `FilterEntitiesFragment`, design D5 of `ui-legacy-parity`): a white panel
 * that slides in from the right, 94 dp from the left edge (the legacy 30 dp margin plus `DrawerLayout`'s 64 dp), over a
 * scrim. The home screen draws it below the toolbar
 * and over the bottom bar. Back, a scrim tap, the search action again and a swipe to the right close it. It edits a draft of [applied]; nothing changes until
 * "Aplicar filtros", and a reopened panel starts again from [applied].
 */
@Composable
fun FilterPanel(
    visible: Boolean,
    applied: EntitiesFilter,
    categories: List<Category>,
    onApply: (EntitiesFilter) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppBackHandler(enabled = visible, onBack = onDismiss)
    // Swipe to close: the panel follows the finger to the right and closes past a third of its width or on a fling;
    // otherwise it springs back.
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var panelWidth by remember { mutableIntStateOf(0) }
    val flingVelocity = with(LocalDensity.current) { SWIPE_CLOSE_VELOCITY.toPx() }
    LaunchedEffect(visible) { if (visible) dragOffset = 0f }
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
            val closeLabel = stringResource(Res.string.close_filter)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))   // DrawerLayout's default scrim
                    .testTag(FILTER_SCRIM_TAG)
                    .clickable(interactionSource = null, indication = null, onClickLabel = closeLabel, onClick = onDismiss),
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
            // Legacy: a 30 dp margin plus DrawerLayout's 64 dp minimum drawer margin.
            modifier = Modifier.align(Alignment.CenterEnd).padding(start = 94.dp),
        ) {
            FilterPanelContent(
                applied = applied,
                categories = categories,
                onApply = onApply,
                onRemove = onRemove,
                modifier = Modifier
                    .onSizeChanged { panelWidth = it.width }
                    .testTag(FILTER_PANEL_TAG)
                    .draggable(
                        orientation = Orientation.Horizontal,
                        state = rememberDraggableState { delta -> dragOffset = (dragOffset + delta).coerceAtLeast(0f) },
                        onDragStopped = { velocity ->
                            if (dragOffset > panelWidth / 3f || velocity > flingVelocity) {
                                onDismiss()
                            } else {
                                animate(dragOffset, 0f) { value, _ -> dragOffset = value }
                            }
                        },
                    )
                    .offset { IntOffset(dragOffset.roundToInt(), 0) }
                    .fillMaxSize()
                    .background(Color.White)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.End))
                    .imePadding(),
            )
        }
    }
}

/** Legacy `fragment_filter_entities`: the scrolling filters, then "Aplicar filtros" and the remove icon. */
@Composable
fun FilterPanelContent(
    applied: EntitiesFilter,
    categories: List<Category>,
    onApply: (EntitiesFilter) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by rememberSaveable(applied, stateSaver = FilterSaver) { mutableStateOf(applied) }
    var infoOpen by rememberSaveable { mutableStateOf(false) }
    // Applying or removing closes the software keyboard first (spec `entities-list`, "Keyboard closes on submit").
    val focusSink = remember { FocusRequester() }
    val apply = rememberSubmitAction(focusSink) { onApply(draft) }
    val remove = rememberSubmitAction(focusSink, onRemove)

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        SubmitFocusSink(focusSink)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(15.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UnderlinedTextField(
                    value = draft.text,
                    onValueChange = { draft = draft.copy(text = it) },
                    placeholder = stringResource(Res.string.search),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { apply() }),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { infoOpen = true }) {
                    Icon(
                        painterResource(Res.drawable.ic_legacy_info),
                        contentDescription = stringResource(Res.string.semantic_search),
                        tint = Color.Black,
                    )
                }
            }
            // 5 dp, not the legacy 10: the row is 48 dp high for the info button's target, taller than the legacy field.
            HorizontalDivider(modifier = Modifier.padding(top = 5.dp, bottom = 10.dp), color = MesColors.Separator)
            SwitchRow(
                text = stringResource(Res.string.with_benefits),
                checked = draft.withBenefits,
                onCheckedChange = { draft = draft.copy(withBenefits = it) },
            )
            SwitchRow(
                text = stringResource(Res.string.with_badge),
                checked = draft.withBadge,
                onCheckedChange = { draft = draft.copy(withBadge = it) },
            )
            if (categories.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(bottom = 10.dp), color = MesColors.Separator)
                Text(stringResource(Res.string.categories), style = MaterialTheme.typography.bodyMedium)     // TextBase
                Spacer(Modifier.height(10.dp))
                categories.forEach { category ->
                    CheckboxRow(
                        text = category.name,
                        checked = category.id in draft.categoryIds,
                        onCheckedChange = { checked ->
                            draft = draft.copy(categoryIds = if (checked) draft.categoryIds + category.id else draft.categoryIds - category.id)
                        },
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
            MesButton(stringResource(Res.string.apply_filters), onClick = apply, green = true, minWidth = 0.dp, modifier = Modifier.padding(10.dp))
            IconButton(onClick = remove, modifier = Modifier.padding(start = 10.dp).size(48.dp)) {
                Image(
                    painterResource(Res.drawable.ic_remove_filter),
                    contentDescription = stringResource(Res.string.remove_filter),
                    modifier = Modifier.width(40.dp),
                    contentScale = ContentScale.FillWidth,
                )
            }
        }
    }

    if (infoOpen) {
        MesAlertDialog(
            onDismissRequest = { infoOpen = false },
            title = stringResource(Res.string.semantic_search),
            text = { Text(stringResource(Res.string.semantic_search_info), style = MaterialTheme.typography.bodyMedium) },
            dismissText = stringResource(Res.string.dialog_back),
        )
    }
}

/**
 * Legacy `SwitchCompat` rows: the label in the system font at 14 sp (AppCompat's compound-button text), the small
 * switch at the end; 27 dp high plus the legacy 10 dp bottom margin, which is part of the target (37 dp).
 */
@Composable
private fun SwitchRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(top = 1.5.dp, bottom = 11.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontFamily = FontFamily.Default, fontSize = 14.sp, color = Color.Black, modifier = Modifier.weight(1f))
        LegacySwitch(checked = checked)
    }
}

/**
 * Legacy `row_filter_category`: an AppCompat checkbox (its 32 dp drawable: the box 7 dp in, the text at 33 dp) with
 * its label in the system font at 14 sp, rows 32 dp high as the legacy list (the whole row is the target, above
 * the WCAG 24 px minimum).
 */
@Composable
private fun CheckboxRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(checkedColor = MesColors.Purple, uncheckedColor = Color.Black.copy(alpha = 0.87f)),
                modifier = Modifier.padding(start = 5.dp),
            )
        }
        Text(text, fontFamily = FontFamily.Default, fontSize = 14.sp, color = Color.Black, modifier = Modifier.padding(start = 4.dp))
    }
}

/** The scrim behind the open filter panel (UI tests tap it). */
const val FILTER_SCRIM_TAG = "filter_scrim"

/** Test tag of the filter panel itself (the swipe-to-close area). */
const val FILTER_PANEL_TAG = "filter_panel"

/** A fling to the right faster than this closes the panel whatever the distance. */
private val SWIPE_CLOSE_VELOCITY = 400.dp

@Preview
@Composable
private fun FilterPanelPreview() {
    AppTheme {
        FilterPanelContent(
            applied = EntitiesFilter(withBadge = true, categoryIds = setOf(previewCategories.first().id)),
            categories = previewCategories,
            onApply = {},
            onRemove = {},
        )
    }
}
