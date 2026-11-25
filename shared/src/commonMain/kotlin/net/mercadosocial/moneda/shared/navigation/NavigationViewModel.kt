package net.mercadosocial.moneda.shared.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import net.mercadosocial.moneda.api.ApiEndpoint
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.api.SessionHolder
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.nodes.domain.ChangeNodeUseCase
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.features.onboarding.data.OnboardingLocalDS
import net.mercadosocial.moneda.features.push.ui.detailRoute
import net.mercadosocial.moneda.shared.push.PushEventsHolder
import net.mercadosocial.moneda.features.sync.domain.RefreshAllDataUseCase
import net.mercadosocial.moneda.util.LanguageProvider

class NavigationViewModel(
    private val nodesRepository: NodesRepository,
    private val refreshAllData: RefreshAllDataUseCase,
    private val changeNode: ChangeNodeUseCase,
    sessionHolder: SessionHolder,
    private val authRepository: AuthRepository,
    deepLinkHolder: DeepLinkHolder,
    private val languageProvider: LanguageProvider,
    private val apiEndpoint: ApiEndpoint,
    private val onboardingLocalDS: OnboardingLocalDS,
    private val pushEventsHolder: PushEventsHolder,
) : ViewModel() {

    /**
     * The onboarding until it is completed once (U15), then node selection while no node is stored, then the home
     * screen (design D2). Settings reads are synchronous.
     */
    val startRoute: Routes = baseRoute()

    /** App language of the last sync trigger: set by [onLanguageSelected], or noticed on resume (see [onResumed]). */
    private var appLanguage = languageProvider.currentLanguage()

    private val _action = MutableStateFlow<UiAction>(UiAction.None)
    val action: StateFlow<UiAction> = _action.asStateFlow()

    sealed interface UiAction {
        data object None : UiAction
        data object SessionExpired : UiAction
        data class OpenDeepLink(val routes: List<Routes>) : UiAction
        /** A push received with the app open (U17): its dialog over the current screen, replacing a push dialog. */
        data class ShowPushDialog(val route: Routes.PushDialog) : UiAction
        /** A tapped notification (U17): the item's detail over the current screen, as the legacy app opened it. */
        data class OpenOnTop(val route: Routes) : UiAction
    }

    init {
        // An account without its token (restored from a backup) is logged out (spec `session`).
        authRepository.clearOrphanAccount()
        if (startRoute == Routes.Home) {
            viewModelScope.launch { refreshAllData() }
        }
        if (authRepository.isLoggedIn()) {
            viewModelScope.launch { authRepository.refreshAccount() }       // legacy `updateProfileStatus`
        }
        viewModelScope.launch {
            sessionHolder.sessionExpired.filter { it }.collect {
                authRepository.clearAccount()                                // the client already removed the token
                _action.value = UiAction.SessionExpired
            }
        }
        viewModelScope.launch {
            deepLinkHolder.pending.filterNotNull().collect { url ->
                parseDeepLink(url, publicUrl = apiEndpoint.publicUrl, base = baseRoute())
                    ?.let { _action.value = UiAction.OpenDeepLink(it) }
                deepLinkHolder.consume(url)
            }
        }
        // Pushes need a node: during the onboarding or node selection they are only consumed (spec `push-notifications`).
        viewModelScope.launch {
            pushEventsHolder.foreground.filterNotNull().collect { push ->
                if (baseRoute() == Routes.Home) _action.value = UiAction.ShowPushDialog(Routes.PushDialog(push))
                pushEventsHolder.consumeForeground(push)
            }
        }
        viewModelScope.launch {
            pushEventsHolder.opened.filterNotNull().collect { target ->
                if (baseRoute() == Routes.Home) _action.value = UiAction.OpenOnTop(target.detailRoute())
                pushEventsHolder.consumeOpened(target)
            }
        }
    }

    /** From `Navigation`'s `LifecycleStartEffect`: a push received while the UI is stopped is a notification (D5). */
    fun onUiStarted(started: Boolean) {
        pushEventsHolder.uiStarted = started
    }

    /** Lives as long as the app's navigation, so the sync outlives the node-selection screen. */
    fun onNodeSelected(node: Node) {
        viewModelScope.launch { changeNode(node) }
    }

    /**
     * "¡Comenzar!" on the onboarding's last page: marked completed first (synchronous, so a kill during the sync
     * does not show the onboarding again), then the node change as [onNodeSelected]. Reselecting the stored node
     * keeps the session and resyncs (the legacy cache clear and reload).
     */
    fun onIntroDone(node: Node) {
        onboardingLocalDS.setCompleted()
        onNodeSelected(node)
    }

    /** The screen under everything else right now: what [startRoute] would be, and the base of a deep link. */
    private fun baseRoute(): Routes = when {
        !onboardingLocalDS.isCompleted() -> Routes.Onboarding
        nodesRepository.getSelectedNodeId() == null -> Routes.NodeSelection
        else -> Routes.Home
    }

    /**
     * Called on every resume. Changing the app language outside the app (Android 13+'s per-app language setting)
     * recreates the activity but keeps this ViewModel, so the start sync does not run again: resync here, and the
     * sync replaces the content stored in the previous language (spec `content-sync`). The in-app dialog syncs in
     * [onLanguageSelected] instead.
     */
    fun onResumed() {
        val language = languageProvider.currentLanguage()
        if (language == appLanguage) return
        appLanguage = language
        if (nodesRepository.getSelectedNodeId() != null) viewModelScope.launch { refreshAllData() }
    }

    /**
     * A language chosen in the home screen's language dialog (spec `app-language`). The current one changes nothing.
     * Another one is stored by the platform and the content is resynced at once, in this app-wide scope: Android
     * then recreates the activity and iOS rebuilds the UI, and both keep this ViewModel. [appLanguage] is updated
     * first, so the [onResumed] that follows Android's recreation does not sync a second time.
     */
    fun onLanguageSelected(language: String) {
        if (language == languageProvider.currentLanguage()) return
        languageProvider.setLanguage(language)
        appLanguage = languageProvider.currentLanguage()
        if (nodesRepository.getSelectedNodeId() != null) viewModelScope.launch { refreshAllData() }
    }

    fun onActionDone(handled: UiAction) {
        _action.compareAndSet(handled, UiAction.None)
    }
}
