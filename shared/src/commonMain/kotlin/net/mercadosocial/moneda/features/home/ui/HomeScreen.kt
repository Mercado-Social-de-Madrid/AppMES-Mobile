package net.mercadosocial.moneda.features.home.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.back
import mes_mobile_app.shared.generated.resources.coming_soon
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
import net.mercadosocial.moneda.shared.ui.AppBackHandler
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.mailtoUri
import net.mercadosocial.moneda.util.tryOpenUri
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Insets for a tab's own `AppScaffold`: the bottom side belongs to the home bottom bar. */
private val tabContentInsets: WindowInsets
    @Composable get() = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)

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
    onChangeNodeClick: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }

    AppBackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }

    state.messages.firstOrNull()?.let { message ->
        val text = message.text.asString()
        LaunchedEffect(message.id) {
            snackbarHostState.showSnackbar(text)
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
        onLogoutClick = closingDrawer(viewModel::onLogout),
        onOpenLink = { url -> closingDrawer { open(url) }() },
        onEmailClick = { email ->
            closingDrawer { scope.launch { open(mailtoUri(email, getString(Res.string.contact_email_subject))) } }()
        },
        onChangeNodeClick = closingDrawer(onChangeNodeClick),
        onWhatsNewClick = closingDrawer(viewModel::onWhatsNewClick),
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            // Always a full-width sheet: an empty one measures 0 wide, and the drawer then starts on screen.
            val drawer = state.drawer
            if (drawer != null) AppDrawer(model = drawer, actions = actions) else ModalDrawerSheet { }
        },
    ) {
        Scaffold(
            bottomBar = { HomeBottomBar(tabs = state.tabs, selected = state.selectedTab, onSelect = viewModel::onTabSelected) },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),      // each tab's top bar handles the status bar
        ) { padding ->
            val tabStates = rememberSaveableStateHolder()
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                tabStates.SaveableStateProvider("${state.nodeId}:${state.selectedTab.name}") {   // a new node starts fresh
                    when (state.selectedTab) {
                        HomeTab.Highlighted -> HighlightedScreen(
                            onNewsClick = onNewsClick,
                            onOfferClick = onOfferClick,
                            onMenu = openDrawer,
                            contentWindowInsets = tabContentInsets,
                        )
                        HomeTab.Entities -> EntitiesScreen(
                            onEntityClick = onEntityClick,
                            onMenu = openDrawer,
                            contentWindowInsets = tabContentInsets,
                        )
                        HomeTab.MemberCard -> ComingSoonTab(Res.string.member_card, onMenu = openDrawer)
                    }
                }
            }
        }
    }

    state.whatsNew?.let { WhatsNewAlert(dialog = it, onDismiss = viewModel::onWhatsNewDismissed) }
}

@Composable
fun HomeBottomBar(tabs: List<HomeTab>, selected: HomeTab, onSelect: (HomeTab) -> Unit) {
    NavigationBar {
        tabs.forEach { tab ->
            val label = stringResource(tab.title)
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(label) },
            )
        }
    }
}

private val HomeTab.title: StringResource
    get() = when (this) {
        HomeTab.MemberCard -> Res.string.member_card
        HomeTab.Entities -> Res.string.entities
        HomeTab.Highlighted -> Res.string.highlighted
    }

private val HomeTab.icon: ImageVector
    get() = when (this) {
        HomeTab.MemberCard -> Icons.Filled.AccountBox
        HomeTab.Entities -> Icons.AutoMirrored.Filled.List
        HomeTab.Highlighted -> Icons.Filled.Star
    }

/** Placeholder for the tabs whose unit is not migrated yet (U11 member card). */
@Composable
private fun ComingSoonTab(title: StringResource, onMenu: () -> Unit) {
    AppScaffold(
        title = { TopBarTitle(stringResource(title)) },
        onMenu = onMenu,
        contentWindowInsets = tabContentInsets,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(Res.string.coming_soon), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun WhatsNewAlert(dialog: WhatsNewDialog, onDismiss: () -> Unit) {
    val (title, notes) = when (dialog) {
        is WhatsNewDialog.CurrentVersion -> Res.string.whats_new_current_version to listOf(dialog.notes)
        is WhatsNewDialog.AllVersions -> Res.string.whats_new_last_versions to dialog.notes
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Text(
                text = notes.map { "${stringResource(Res.string.version_x, it.versionName)}\n\n${stringResource(it.notes)}" }
                    .joinToString("\n\n\n"),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.back)) } },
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
