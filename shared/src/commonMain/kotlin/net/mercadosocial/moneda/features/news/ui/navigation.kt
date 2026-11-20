package net.mercadosocial.moneda.features.news.ui

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.features.news.ui.detail.NewsDetailScreen
import net.mercadosocial.moneda.features.news.ui.list.NewsScreen
import net.mercadosocial.moneda.shared.navigation.Routes
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun EntryProviderScope<NavKey>.newsEntries(backStack: NavBackStack<NavKey>) {
    entry<Routes.News> {
        NewsScreen(
            onNewsClick = { backStack.add(Routes.NewsDetail(id = it.id)) },
            onChangeNodeClick = { backStack.add(Routes.NodeSelection) },
        )
    }
    entry<Routes.NewsDetail> { route ->
        NewsDetailScreen(
            viewModel = koinViewModel(parameters = { parametersOf(route.id) }),
            onBack = { backStack.removeLastOrNull() },
        )
    }
}
