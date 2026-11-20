package net.mercadosocial.moneda.features.nodes.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.toUiError

/**
 * Lists the visible nodes (stored, refreshed when the screen starts). Selecting one is reported to the
 * caller, which runs `ChangeNodeUseCase` in an app-wide scope (NavigationViewModel), because this
 * screen's ViewModel is cleared as soon as it navigates away.
 */
class NodeSelectionViewModel(
    private val nodesRepository: NodesRepository,
) : ViewModel() {

    private val _loading = MutableStateFlow(false)
    private val _loadError = MutableStateFlow<UiError?>(null)

    val state: StateFlow<UiState> =
        combine(nodesRepository.nodes, nodesRepository.selectedNode, _loading, _loadError) { nodes, selected, loading, error ->
            UiState(
                loading = loading && nodes.isEmpty(),
                nodes = nodes,
                selectedNodeId = selected?.id,
                error = error.takeIf { nodes.isEmpty() },
            )
        }
            .onStart { load() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    data class UiState(
        val loading: Boolean = false,
        val nodes: List<Node> = emptyList(),
        val selectedNodeId: Long? = null,
        val error: UiError? = null,
    )

    fun onRetry() = load()

    private fun load() {
        viewModelScope.launch {
            _loading.value = true
            _loadError.value = null
            _loadError.value = nodesRepository.syncNodes().toUiError()
            _loading.value = false
        }
    }
}
