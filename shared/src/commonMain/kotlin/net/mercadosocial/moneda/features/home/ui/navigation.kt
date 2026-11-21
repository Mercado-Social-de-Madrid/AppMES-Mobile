package net.mercadosocial.moneda.features.home.ui

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.shared.navigation.Routes

/** The home screen hosts the tabs (news and entities lists included); details and other screens are pushed above it. */
fun EntryProviderScope<NavKey>.homeEntries(backStack: NavBackStack<NavKey>) {
    entry<Routes.Home> {
        HomeScreen(
            onNewsClick = { backStack.add(Routes.NewsDetail(id = it.id)) },
            onEntityClick = { backStack.add(Routes.EntityDetail(id = it.id, name = it.name)) },
            onLoginClick = { backStack.add(Routes.Login) },
            onChangeNodeClick = { backStack.add(Routes.NodeSelection) },
        )
    }
}
