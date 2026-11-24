package net.mercadosocial.moneda.features.home.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import mes_mobile_app.shared.generated.resources.welcome
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.auth.domain.Account
import net.mercadosocial.moneda.features.auth.domain.AccountType
import net.mercadosocial.moneda.features.home.domain.WhatsNewUseCase
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.features.nodes.domain.SocialProfile
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.UserMessage
import net.mercadosocial.moneda.util.AppInfo
import net.mercadosocial.moneda.util.LanguageProvider
import net.mercadosocial.moneda.shared.ui.MessageKind

/** Bottom-bar tabs, in the legacy order. */
enum class HomeTab { MemberCard, Entities, Highlighted }

/** What the drawer shows for the selected node (spec `app-shell`). */
data class DrawerModel(
    val nodeName: String,
    val showAccountHeader: Boolean,
    val infoPageUrl: String?,
    val contactEmail: String?,
    val webpageLink: String?,
    val socialProfiles: List<SocialProfile>,
    val appVersion: String,
    /** The logged-in account (spec `session`); null when logged out. Shown only with [showAccountHeader]. */
    val account: Account? = null,
) {
    val showContact: Boolean get() = contactEmail != null || webpageLink != null
}

sealed interface WhatsNewDialog {
    /** Shown once after an update to a version with notes. */
    data class CurrentVersion(val notes: VersionNotes) : WhatsNewDialog
    /** Opened from the drawer. */
    data class AllVersions(val notes: List<VersionNotes>) : WhatsNewDialog
}

/** The drawer's language dialog (spec `app-language`), with the app language checked. */
data class LanguageDialog(val selected: String)

/**
 * The home screen's tabs and drawer, driven by the selected node. The selected tab is kept in
 * [SavedStateHandle], so it survives process death.
 */
class HomeViewModel(
    nodesRepository: NodesRepository,
    private val whatsNew: WhatsNewUseCase,
    appInfo: AppInfo,
    private val savedState: SavedStateHandle,
    private val authRepository: AuthRepository,
    private val languageProvider: LanguageProvider,
) : ViewModel() {

    companion object {
        private const val SELECTED_TAB = "selected_tab"
    }

    private val selectedTab = savedState.getStateFlow(SELECTED_TAB, HomeTab.Entities.name)
    private val whatsNewDialog = MutableStateFlow<WhatsNewDialog?>(null)
    private val messages = MutableStateFlow<List<UserMessage>>(emptyList())
    private val languageDialog = MutableStateFlow<LanguageDialog?>(null)

    data class UiState(
        val tabs: List<HomeTab> = listOf(HomeTab.Entities, HomeTab.Highlighted),
        val selectedTab: HomeTab = HomeTab.Entities,
        /** The selected node; the screen keys the tabs' saved state on it. */
        val nodeId: Long? = null,
        /** Null until a node is stored. */
        val drawer: DrawerModel? = null,
        val whatsNew: WhatsNewDialog? = null,
        val languageDialog: LanguageDialog? = null,
        val messages: List<UserMessage> = emptyList(),
        /** An entity is logged in: the card tab shows the member check buttons (spec `member-check`). */
        val canCheckMembers: Boolean = false,
        /** The selected node's shortname: the node a typed member id is checked in. */
        val nodeShortname: String? = null,
    )

    val state: StateFlow<UiState> =
        combine(nodesRepository.selectedNode, selectedTab, whatsNewDialog, messages, authRepository.account) { node, tabName, dialog, messages, account ->
            val tabs = tabsFor(node)
            UiState(
                tabs = tabs,
                selectedTab = HomeTab.entries.firstOrNull { it.name == tabName && it in tabs } ?: HomeTab.Entities,
                nodeId = node?.id,
                drawer = node?.let { drawerFor(it, appInfo.versionName).copy(account = account) },
                whatsNew = dialog,
                messages = messages,
                canCheckMembers = account?.type == AccountType.Entity,
                nodeShortname = node?.shortname,
            )
        }.combine(languageDialog) { state, dialog -> state.copy(languageDialog = dialog) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState())

    init {
        // The login screen has left the back stack: greet here (design D3).
        viewModelScope.launch {
            authRepository.justLoggedIn.collect { justLoggedIn ->
                if (justLoggedIn) {
                    messages.update { it + UserMessage(UiError.Resource(Res.string.welcome), kind = MessageKind.Success) }
                    authRepository.onWelcomeShown()
                }
            }
        }
        whatsNew.pendingVersion(versionNotes.map { it.versionCode })?.let { code ->
            whatsNew.markSeen(code)
            whatsNewDialog.value = WhatsNewDialog.CurrentVersion(versionNotes.first { it.versionCode == code })
        }
        // Back to Entities when another node is chosen (legacy: node change → entities tab), and when the
        // selected tab disappears (the node disabled the member card), for good, as the legacy app did.
        // The home entry is kept across a node change (same route), so this ViewModel sees it.
        viewModelScope.launch {
            var lastNodeId: Long? = null
            nodesRepository.selectedNode.collect { node ->
                val nodeChanged = lastNodeId != null && node?.id != lastNodeId
                lastNodeId = node?.id
                if (nodeChanged || selectedTab.value !in tabsFor(node).map { it.name }) {
                    savedState[SELECTED_TAB] = HomeTab.Entities.name
                }
            }
        }
    }

    fun onTabSelected(tab: HomeTab) {
        savedState[SELECTED_TAB] = tab.name
    }

    fun onWhatsNewClick() {
        whatsNewDialog.value = WhatsNewDialog.AllVersions(versionNotes)
    }

    fun onWhatsNewDismissed() {
        whatsNewDialog.value = null
    }

    /** "Cambiar idioma" in the drawer: the language is read now, so a change made in the system settings shows. */
    fun onChangeLanguageClick() {
        languageDialog.value = LanguageDialog(selected = languageProvider.currentLanguage())
    }

    /** The dialog was dismissed, or a language was tapped (the screen forwards it to `NavigationViewModel`). */
    fun onLanguageDialogDismissed() {
        languageDialog.value = null
    }

    /** The screen could not open a drawer link (no app handles it). */
    fun onLinkNotOpened() {
        messages.update { it + UserMessage(UiError.Resource(Res.string.no_app_to_open_link)) }
    }

    fun onMessageShown(id: Long) = messages.update { list -> list.filterNot { it.id == id } }

    private fun tabsFor(node: Node?): List<HomeTab> = buildList {
        if (node?.memberCardEnabled == true) add(HomeTab.MemberCard)
        add(HomeTab.Entities)
        add(HomeTab.Highlighted)
    }

    private fun drawerFor(node: Node, appVersion: String) = DrawerModel(
        nodeName = node.name,
        showAccountHeader = node.selfRegisterAllowed,
        infoPageUrl = node.infoPageUrl,
        contactEmail = node.contactEmail,
        webpageLink = node.webpageLink,
        socialProfiles = node.socialProfiles,
        appVersion = appVersion,
    )
}
