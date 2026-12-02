package net.mercadosocial.moneda.features.home.ui

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.features.appupdate.ui.AppUpdateBanner
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.shared.navigation.Routes

/** The home screen hosts the tabs (the Highlighted and entities lists included); details and other screens are pushed above it. */
fun EntryProviderScope<NavKey>.homeEntries(
    backStack: NavBackStack<NavKey>,
    onNodeSelected: (Node) -> Unit,
    onLanguageSelected: (String) -> Unit,
) {
    entry<Routes.Home> {
        HomeScreen(
            onNewsClick = { backStack.add(Routes.NewsDetail(id = it.id)) },
            onOfferClick = { backStack.add(Routes.OfferDetail(id = it.id)) },
            onEntityClick = { backStack.add(Routes.EntityDetail(id = it.id)) },
            onLoginClick = { backStack.add(Routes.Login) },
            onRegisterClick = { backStack.add(Routes.Register) },
            onProfileClick = { backStack.add(Routes.Profile) },
            onScanMemberClick = { backStack.add(Routes.MemberScanner) },
            onMemberIdClick = { city -> backStack.add(Routes.MemberIdEntry(city)) },
            onNodeSelected = onNodeSelected,
            onLanguageSelected = onLanguageSelected,
            updateBanner = { AppUpdateBanner() },
        )
    }
}
