package net.mercadosocial.moneda.features.offers.ui

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.features.offers.ui.detail.OfferDetailScreen
import net.mercadosocial.moneda.shared.navigation.Routes
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The offers list is the home "Highlighted" tab (`homeEntries`); the offer detail is pushed above it. */
fun EntryProviderScope<NavKey>.offersEntries(backStack: NavBackStack<NavKey>) {
    entry<Routes.OfferDetail> { route ->
        OfferDetailScreen(
            viewModel = koinViewModel(parameters = { parametersOf(route.id) }),
            onBack = { backStack.removeLastOrNull() },
            onOpenBanner = { url -> backStack.add(Routes.EntityGallery(photoUrls = listOf(url), page = 0)) },
            onOpenEntity = { providerId -> backStack.add(Routes.EntityDetail(id = providerId)) },
        )
    }
}
