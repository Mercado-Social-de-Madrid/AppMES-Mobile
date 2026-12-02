package net.mercadosocial.moneda.features.home.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.back
import mes_mobile_app.shared.generated.resources.contact_email_subject
import mes_mobile_app.shared.generated.resources.entities
import mes_mobile_app.shared.generated.resources.highlighted
import mes_mobile_app.shared.generated.resources.member_card
import mes_mobile_app.shared.generated.resources.version_x
import mes_mobile_app.shared.generated.resources.whats_new_current_version
import mes_mobile_app.shared.generated.resources.whats_new_last_versions
import net.mercadosocial.moneda.features.entities.domain.Provider
import net.mercadosocial.moneda.features.entities.ui.EntitiesScreen
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.features.offers.domain.Offer
import net.mercadosocial.moneda.features.highlighted.ui.HighlightedScreen
import net.mercadosocial.moneda.features.membercard.ui.MemberCardScreen
import net.mercadosocial.moneda.features.membercheck.ui.MemberCheckTopBarActions
import net.mercadosocial.moneda.shared.ui.AppBackHandler
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.mailtoUri
import net.mercadosocial.moneda.util.tryOpenUri
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import net.mercadosocial.moneda.shared.ui.legacy.showMesSnackbar
import net.mercadosocial.moneda.shared.ui.legacy.MesSnackbarHost
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import net.mercadosocial.moneda.features.entities.ui.EntitiesFilterOverlay
import net.mercadosocial.moneda.features.entities.ui.EntitiesTopBarActions
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.features.nodes.ui.ChangeNodeDialog
import net.mercadosocial.moneda.shared.ui.legacy.MesTopBar
import net.mercadosocial.moneda.shared.ui.legacy.TopBarNavigation
import net.mercadosocial.moneda.theme.MesColors
import androidx.compose.material3.DrawerState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import mes_mobile_app.shared.generated.resources.ic_tab_entities
import mes_mobile_app.shared.generated.resources.ic_tab_highlighted
import mes_mobile_app.shared.generated.resources.ic_tab_member_card
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import mes_mobile_app.shared.generated.resources.dialog_back
import net.mercadosocial.moneda.shared.ui.legacy.MesAlertDialog

/**
 * What the single home toolbar shows for the selected tab (design D3 of `ui-legacy-parity`): its title and its
 * actions. The tabs have no toolbar of their own.
 */
data class HomeTabSpec(
    val title: StringResource,
    val actions: @Composable RowScope.() -> Unit = {},
    /** While set (a tab panel is open), the toolbar shows a back arrow that runs it, as the legacy drawer toggle. */
    val onBack: (() -> Unit)? = null,
    /** Drawn below the toolbar over the tabs and the bottom bar (the entities filter panel). */
    val overlay: @Composable () -> Unit = {},
)

/** The app's main frame (legacy `MainActivity`): node drawer + bottom bar + the selected tab. */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = koinViewModel(),
    onNewsClick: (News) -> Unit,
    onOfferClick: (Offer) -> Unit,
    onEntityClick: (Provider) -> Unit,
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onProfileClick: () -> Unit,
    /** Member check (an entity on the card tab): the scanner, and the typed member id for the selected node. */
    onScanMemberClick: () -> Unit,
    onMemberIdClick: (city: String) -> Unit,
    /** A node chosen in the drawer's dialog; the caller changes it in an app-wide scope. */
    onNodeSelected: (Node) -> Unit,
    /** A language chosen in the drawer's language dialog; the caller changes it in an app-wide scope (design D4). */
    onLanguageSelected: (String) -> Unit,
    /** The store's update banner (U18), between the toolbar and the tab; empty disables it. */
    updateBanner: @Composable () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }
    // The entities filter panel is opened from the toolbar, so its state lives here; a new node starts closed.
    var entitiesPanelOpen by rememberSaveable(state.nodeId) { mutableStateOf(false) }
    var nodeDialogOpen by rememberSaveable { mutableStateOf(false) }

    state.messages.firstOrNull()?.let { message ->
        val text = message.text.asString()
        LaunchedEffect(message.id) {
            snackbarHostState.showMesSnackbar(text, message.kind)
            viewModel.onMessageShown(message.id)
        }
    }

    fun open(uri: String) {
        if (!uriHandler.tryOpenUri(uri)) viewModel.onLinkNotOpened()
    }

    /** Every drawer item closes the drawer first, as the legacy menu did. */
    fun closingDrawer(action: () -> Unit): () -> Unit = {
        scope.launch { drawerState.close() }
        action()
    }

    val actions = DrawerActions(
        onLoginClick = closingDrawer(onLoginClick),
        onRegisterClick = closingDrawer(onRegisterClick),
        onProfileClick = closingDrawer(onProfileClick),
        onOpenLink = { url -> closingDrawer { open(url) }() },
        onEmailClick = { email ->
            closingDrawer { scope.launch { open(mailtoUri(email, getString(Res.string.contact_email_subject))) } }()
        },
        onChangeNodeClick = closingDrawer { nodeDialogOpen = true },
        onChangeLanguageClick = closingDrawer(viewModel::onChangeLanguageClick),
        onWhatsNewClick = closingDrawer(viewModel::onWhatsNewClick),
    )

    val tab = when (state.selectedTab) {
        HomeTab.Entities -> HomeTabSpec(
            title = Res.string.entities,
            // The search action toggles the panel: tapping it again closes it.
            actions = { EntitiesTopBarActions(onSearchClick = { entitiesPanelOpen = !entitiesPanelOpen }) },
            onBack = if (entitiesPanelOpen) ({ entitiesPanelOpen = false }) else null,
            overlay = { EntitiesFilterOverlay(open = entitiesPanelOpen, onOpenChange = { entitiesPanelOpen = it }) },
        )
        HomeTab.Highlighted -> HomeTabSpec(Res.string.highlighted)
        HomeTab.MemberCard -> HomeTabSpec(
            title = Res.string.member_card,
            actions = {
                val city = state.nodeShortname
                if (state.canCheckMembers && city != null) {
                    MemberCheckTopBarActions(onScanClick = onScanMemberClick, onMemberIdClick = { onMemberIdClick(city) })
                }
            },
        )
    }
    HomeLayout(
        drawerState = drawerState,
        tab = tab,
        drawerContent = {
            // Always a full-width sheet: an empty one measures 0 wide, and the drawer then starts on screen.
            val drawer = state.drawer
            if (drawer != null) AppDrawer(model = drawer, actions = actions) else ModalDrawerSheet { }
        },
        bottomBar = { HomeBottomBar(tabs = state.tabs, selected = state.selectedTab, onSelect = viewModel::onTabSelected) },
        snackbarHost = { MesSnackbarHost(snackbarHostState) },
        updateBanner = updateBanner,
    ) {
        val tabStates = rememberSaveableStateHolder()
        tabStates.SaveableStateProvider("${state.nodeId}:${state.selectedTab.name}") {   // a new node starts fresh
            when (state.selectedTab) {
                HomeTab.Highlighted -> HighlightedScreen(
                    onNewsClick = onNewsClick,
                    onOfferClick = onOfferClick,
                    modifier = Modifier.fillMaxSize(),
                )
                HomeTab.Entities -> EntitiesScreen(
                    onEntityClick = onEntityClick,
                    modifier = Modifier.fillMaxSize(),
                )
                HomeTab.MemberCard -> MemberCardScreen(
                    onLoginClick = onLoginClick,
                    onRegisterClick = onRegisterClick,
                    onProfileClick = onProfileClick,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    if (nodeDialogOpen) {
        ChangeNodeDialog(
            onNodeSelected = { node ->
                nodeDialogOpen = false
                onNodeSelected(node)
            },
            onDismiss = { nodeDialogOpen = false },
        )
    }

    state.whatsNew?.let { WhatsNewAlert(dialog = it, onDismiss = viewModel::onWhatsNewDismissed) }

    state.languageDialog?.let { dialog ->
        LanguageDialog(
            selected = dialog.selected,
            onSelected = { language ->
                viewModel.onLanguageDialogDismissed()
                onLanguageSelected(language)
            },
            onDismiss = viewModel::onLanguageDialogDismissed,
        )
    }
}

/**
 * The home frame, stateless (legacy `activity_main`): one toolbar on top, and below it the drawer, which covers the
 * tab content and the bottom bar. As the legacy `ActionBarDrawerToggle`, the menu icon turns into a back arrow while
 * the drawer is open; the arrow and the system back close it.
 */
@Composable
fun HomeLayout(
    drawerState: DrawerState,
    tab: HomeTabSpec,
    drawerContent: @Composable () -> Unit,
    bottomBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit = {},
    /** Drawn below the toolbar above the tab, inside the drawer's content so the open drawer covers it (legacy). */
    updateBanner: @Composable () -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val drawerOpening = drawerState.targetValue == DrawerValue.Open

    AppBackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }

    Column(modifier = Modifier.fillMaxSize()) {
        val tabBack = tab.onBack
        MesTopBar(
            title = stringResource(tab.title),
            navigation = if (drawerOpening || tabBack != null) TopBarNavigation.Back else TopBarNavigation.Menu,
            onNavigation = {
                when {
                    tabBack != null -> tabBack()
                    drawerOpening -> scope.launch { drawerState.close() }
                    else -> scope.launch { drawerState.open() }
                }
            },
            actions = tab.actions,
        )
        Box(modifier = Modifier.weight(1f)) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                modifier = Modifier.fillMaxSize().testTag(HOME_DRAWER_AREA_TAG),
                drawerContent = drawerContent,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    updateBanner()
                    Scaffold(
                        modifier = Modifier.weight(1f),
                        bottomBar = bottomBar,
                        snackbarHost = snackbarHost,
                        containerColor = MesColors.GreyInfo,
                        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal),   // the toolbar has the top
                    ) { padding ->
                        Box(modifier = Modifier.fillMaxSize().padding(padding), content = content)
                    }
                }
            }
            tab.overlay()
        }
    }
}

/**
 * Legacy `BottomNavigationView` (`activity_main`): green_light, 56 dp, no indicator; the icon and the label purple
 * when selected (label 14 sp bold), otherwise 12 sp in `TabUnselectedReadable` (design D9: the legacy
 * `purple_light_design` had 3.69:1). The member-card icon is always purple, as the legacy `app:iconTint`.
 */
@Composable
fun HomeBottomBar(tabs: List<HomeTab>, selected: HomeTab, onSelect: (HomeTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MesColors.GreenLight)
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .height(56.dp)
            .selectableGroup(),
    ) {
        tabs.forEach { tab ->
            val isSelected = tab == selected
            val color = if (isSelected) MesColors.Purple else MesColors.TabUnselectedReadable
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    painter = painterResource(tab.icon),
                    contentDescription = null,
                    tint = if (tab == HomeTab.MemberCard) MesColors.Purple else color,
                    modifier = Modifier.size(26.dp),
                )
                Text(
                    text = stringResource(tab.title),
                    color = color,
                    fontFamily = FontFamily.Default,
                    fontSize = if (isSelected) 14.sp else 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}

private val HomeTab.title: StringResource
    get() = when (this) {
        HomeTab.MemberCard -> Res.string.member_card
        HomeTab.Entities -> Res.string.entities
        HomeTab.Highlighted -> Res.string.highlighted
    }

private val HomeTab.icon: DrawableResource
    get() = when (this) {
        HomeTab.MemberCard -> Res.drawable.ic_tab_member_card
        HomeTab.Entities -> Res.drawable.ic_tab_entities
        HomeTab.Highlighted -> Res.drawable.ic_tab_highlighted
    }

/** The area below the home toolbar that the drawer covers (UI tests check the drawer opens there). */
const val HOME_DRAWER_AREA_TAG = "home_drawer_area"

@Composable
private fun WhatsNewAlert(dialog: WhatsNewDialog, onDismiss: () -> Unit) {
    val (title, notes) = when (dialog) {
        is WhatsNewDialog.CurrentVersion -> Res.string.whats_new_current_version to listOf(dialog.notes)
        is WhatsNewDialog.AllVersions -> Res.string.whats_new_last_versions to dialog.notes
    }
    MesAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(title),
        text = {
            Text(
                text = notes.map { "${stringResource(Res.string.version_x, it.versionName)}\n\n${stringResource(it.notes)}" }
                    .joinToString("\n\n\n"),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
        dismissText = stringResource(Res.string.dialog_back),
    )
}

@Preview
@Composable
private fun HomeBottomBarPreview() {
    AppTheme { HomeBottomBar(tabs = HomeTab.entries, selected = HomeTab.Entities, onSelect = {}) }
}

@Preview
@Composable
private fun WhatsNewAlertPreview() {
    AppTheme { WhatsNewAlert(dialog = WhatsNewDialog.AllVersions(versionNotes), onDismiss = {}) }
}
