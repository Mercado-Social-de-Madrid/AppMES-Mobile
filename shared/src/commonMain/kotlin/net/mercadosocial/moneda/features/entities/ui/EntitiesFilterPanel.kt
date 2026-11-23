package net.mercadosocial.moneda.features.entities.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.Json
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.apply_filters
import mes_mobile_app.shared.generated.resources.back
import mes_mobile_app.shared.generated.resources.categories
import mes_mobile_app.shared.generated.resources.remove_filter
import mes_mobile_app.shared.generated.resources.search
import mes_mobile_app.shared.generated.resources.semantic_search
import mes_mobile_app.shared.generated.resources.semantic_search_info
import mes_mobile_app.shared.generated.resources.with_badge
import mes_mobile_app.shared.generated.resources.with_benefits
import net.mercadosocial.moneda.features.categories.domain.Category
import net.mercadosocial.moneda.features.entities.domain.EntitiesFilter
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.previewCategories
import org.jetbrains.compose.resources.stringResource
import net.mercadosocial.moneda.shared.ui.rememberSubmitAction

/** The panel's draft survives rotation and process death as JSON. */
private val FilterSaver = Saver<EntitiesFilter, String>(
    save = { Json.encodeToString(EntitiesFilter.serializer(), it) },
    restore = { Json.decodeFromString(EntitiesFilter.serializer(), it) },
)

/**
 * The filter panel (legacy end-side drawer `FilterEntitiesFragment`), as a bottom sheet: Material 3 has no
 * end-side modal drawer (design D6). It edits a draft of [applied]; nothing changes until "Apply filters".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterPanel(
    applied: EntitiesFilter,
    categories: List<Category>,
    onApply: (EntitiesFilter) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        FilterPanelContent(applied = applied, categories = categories, onApply = onApply, onRemove = onRemove)
    }
}

@Composable
fun FilterPanelContent(
    applied: EntitiesFilter,
    categories: List<Category>,
    onApply: (EntitiesFilter) -> Unit,
    onRemove: () -> Unit,
) {
    var draft by rememberSaveable(applied, stateSaver = FilterSaver) { mutableStateOf(applied) }
    var infoOpen by rememberSaveable { mutableStateOf(false) }
    // Applying or removing closes the software keyboard first (spec `entities-list`, "Keyboard closes on submit").
    val apply = rememberSubmitAction { onApply(draft) }
    val remove = rememberSubmitAction(onRemove)

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draft.text,
                    onValueChange = { draft = draft.copy(text = it) },
                    label = { Text(stringResource(Res.string.search)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { apply() }),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { infoOpen = true }) {
                    Icon(Icons.Filled.Info, contentDescription = stringResource(Res.string.semantic_search))
                }
            }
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
                Text(
                    stringResource(Res.string.categories),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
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
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = remove, modifier = Modifier.weight(1f)) { Text(stringResource(Res.string.remove_filter)) }
            Button(onClick = apply, modifier = Modifier.weight(1f)) { Text(stringResource(Res.string.apply_filters)) }
        }
    }

    if (infoOpen) {
        AlertDialog(
            onDismissRequest = { infoOpen = false },
            title = { Text(stringResource(Res.string.semantic_search)) },
            text = { Text(stringResource(Res.string.semantic_search_info)) },
            confirmButton = { TextButton(onClick = { infoOpen = false }) { Text(stringResource(Res.string.back)) } },
        )
    }
}

@Composable
private fun SwitchRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun CheckboxRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
    }
}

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
