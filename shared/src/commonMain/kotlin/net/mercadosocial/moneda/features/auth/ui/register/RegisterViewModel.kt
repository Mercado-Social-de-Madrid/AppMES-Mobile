package net.mercadosocial.moneda.features.auth.ui.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.UserMessage
import net.mercadosocial.moneda.util.toWebUrlOrNull

/** The selected node's web registration links (spec `registration`; legacy `RegisterWebActivity`). */
class RegisterViewModel(nodesRepository: NodesRepository) : ViewModel() {

    data class UiState(
        /** Null when the node has no valid consumer registration link: its button is hidden. */
        val consumerUrl: String? = null,
        val providerUrl: String? = null,
        val messages: List<UserMessage> = emptyList(),
    )

    private val messages = MutableStateFlow<List<UserMessage>>(emptyList())

    val state: StateFlow<UiState> =
        combine(nodesRepository.selectedNode, messages) { node, messages ->
            UiState(
                consumerUrl = toWebUrlOrNull(node?.registerConsumerUrl),          // legacy `WebUtils.isValidLink`
                providerUrl = toWebUrlOrNull(node?.registerProviderUrl),
                messages = messages,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState())

    fun onLinkNotOpened() = messages.update { it + UserMessage(UiError.Resource(Res.string.no_app_to_open_link)) }

    fun onMessageShown(id: Long) = messages.update { list -> list.filterNot { it.id == id } }
}
