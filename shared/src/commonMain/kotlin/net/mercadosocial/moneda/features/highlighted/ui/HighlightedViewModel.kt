package net.mercadosocial.moneda.features.highlighted.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import net.mercadosocial.moneda.features.highlighted.domain.HighlightedItem
import net.mercadosocial.moneda.features.highlighted.domain.mergeHighlighted
import net.mercadosocial.moneda.features.news.data.NewsRepository
import net.mercadosocial.moneda.features.offers.data.OffersRepository
import net.mercadosocial.moneda.features.sync.domain.RefreshAllDataUseCase
import net.mercadosocial.moneda.features.sync.domain.SyncedContent
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.toUiError
import kotlin.time.Clock

/** The notification permission as the screen reads it (moko-permissions; Android's `NotGranted` is "ask"). */
enum class NotificationPermission { Granted, NotDetermined, Denied, DeniedAlways }

/**
 * The "Highlighted" list (spec `highlighted`): stored news and current offers, newest first. Loading and error
 * are shown only while nothing is listed; listed items are always shown, whatever the last sync did. Opening the tab
 * also asks for the notification permission, as the legacy `NoveltiesFragment` did (spec `push-notifications`, D8).
 */
class HighlightedViewModel(
    newsRepository: NewsRepository,
    offersRepository: OffersRepository,
    private val refreshAllData: RefreshAllDataUseCase,
    private val clock: Clock,
) : ViewModel() {

    /** The legacy "Permiso de notificaciones" explanation, shown after one refusal. */
    private val rationaleShown = MutableStateFlow(false)

    val state: StateFlow<UiState> =
        combine(newsRepository.news, offersRepository.offers, refreshAllData.syncStateFlow, rationaleShown) { news, offers, sync, rationale ->
            val items = mergeHighlighted(news, offers, today = clock.todayIn(TimeZone.currentSystemDefault()))
            val nothingListed = items.isEmpty()
            val failure = sync.failures[SyncedContent.News] ?: sync.failures[SyncedContent.Offers]
            UiState(
                loading = nothingListed && sync.syncing,
                items = items,
                error = if (nothingListed && !sync.syncing) failure?.toUiError() else null,
                notificationRationale = rationale,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    data class UiState(
        val loading: Boolean = false,
        val items: List<HighlightedItem> = emptyList(),
        val error: UiError? = null,
        val notificationRationale: Boolean = false,
    ) {
        val isEmpty: Boolean get() = !loading && error == null && items.isEmpty()
    }

    private val _action = MutableStateFlow<UiAction>(UiAction.None)
    val action: StateFlow<UiAction> = _action.asStateFlow()

    sealed interface UiAction {
        data object None : UiAction
        data object RequestNotificationPermission : UiAction
    }

    fun onRetry() {
        viewModelScope.launch { refreshAllData() }
    }

    /**
     * The permission when the tab opens: never asked → ask; refused once → the legacy explanation first; granted
     * (always below Android 13) or refused for good → nothing. iOS reports a refusal as refused for good.
     */
    fun onPermissionState(permission: NotificationPermission) {
        when (permission) {
            NotificationPermission.NotDetermined -> _action.value = UiAction.RequestNotificationPermission
            NotificationPermission.Denied -> rationaleShown.value = true
            NotificationPermission.Granted, NotificationPermission.DeniedAlways -> Unit
        }
    }

    /** "Aceptar" in the explanation: ask the system again. */
    fun onRationaleAccepted() {
        rationaleShown.value = false
        _action.value = UiAction.RequestNotificationPermission
    }

    /** "Cancelar", or the explanation dismissed. */
    fun onRationaleCancelled() {
        rationaleShown.value = false
    }

    fun onActionDone(handled: UiAction) {
        _action.compareAndSet(handled, UiAction.None)
    }
}
