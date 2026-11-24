package net.mercadosocial.moneda.features.nodes.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.select_market
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.shared.ui.MessageKind
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.UserMessage
import net.mercadosocial.moneda.shared.ui.toUiError

/**
 * Lists the visible nodes (stored, refreshed when the screen starts).
 *
 * - **Drawer dialog**: a tap is reported to the caller at once (`ChangeNodeDialog`).
 * - **First launch** (the onboarding's last page, or `NodeSelectionScreen` alone; U15 design D3): a tap only
 *   highlights a node ([onNodeTapped]), and "¡Comenzar!" ([onStartClick]) confirms it through [UiAction.Confirmed],
 *   or queues the legacy "select a market" message when nothing is highlighted. The stored node starts highlighted.
 *
 * Either way the caller runs `ChangeNodeUseCase` in an app-wide scope (NavigationViewModel), because this screen's
 * ViewModel is cleared as soon as it navigates away.
 */
class NodeSelectionViewModel(
    private val nodesRepository: NodesRepository,
) : ViewModel() {

    private val _loading = MutableStateFlow(false)
    private val _loadError = MutableStateFlow<UiError?>(null)
    private val _choice = MutableStateFlow(Choice())

    /** The user's highlighted node (null: none yet) and the message queue. */
    private data class Choice(val pendingNodeId: Long? = null, val messages: List<UserMessage> = emptyList())

    val state: StateFlow<UiState> =
        combine(nodesRepository.nodes, nodesRepository.selectedNode, _loading, _loadError, _choice) { nodes, selected, loading, error, choice ->
            UiState(
                loading = loading && nodes.isEmpty(),
                nodes = nodes,
                selectedNodeId = choice.pendingNodeId ?: selected?.id,
                error = error.takeIf { nodes.isEmpty() },
                messages = choice.messages,
            )
        }
            .onStart { load() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    private val _action = MutableStateFlow<UiAction>(UiAction.None)
    val action: StateFlow<UiAction> = _action.asStateFlow()

    data class UiState(
        val loading: Boolean = false,
        val nodes: List<Node> = emptyList(),
        /** The highlighted node: the user's tap on the first-launch page, otherwise the stored node. */
        val selectedNodeId: Long? = null,
        val error: UiError? = null,
        val messages: List<UserMessage> = emptyList(),
    )

    sealed interface UiAction {
        data object None : UiAction
        /** "¡Comenzar!" with [node] highlighted: the caller stores it and leaves the page. */
        data class Confirmed(val node: Node) : UiAction
    }

    fun onRetry() = load()

    fun onNodeTapped(node: Node) = _choice.update { it.copy(pendingNodeId = node.id) }

    fun onStartClick() {
        val current = state.value
        val node = current.nodes.firstOrNull { it.id == current.selectedNodeId }
        if (node == null) {
            val message = UserMessage(UiError.Resource(Res.string.select_market), kind = MessageKind.Neutral)
            _choice.update { it.copy(messages = it.messages + message) }
        } else {
            _action.value = UiAction.Confirmed(node)
        }
    }

    fun onMessageShown(id: Long) = _choice.update { it.copy(messages = it.messages.filterNot { m -> m.id == id }) }

    fun onActionDone(handled: UiAction) {
        _action.compareAndSet(handled, UiAction.None)
    }

    private fun load() {
        viewModelScope.launch {
            _loading.value = true
            _loadError.value = null
            _loadError.value = nodesRepository.syncNodes().toUiError()
            _loading.value = false
        }
    }
}
