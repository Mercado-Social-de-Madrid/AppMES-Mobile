package net.mercadosocial.moneda.features.entities.ui

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.features.entities.ui.detail.EntityDetailScreen
import net.mercadosocial.moneda.features.entities.ui.detail.EntityGalleryScreen
import net.mercadosocial.moneda.shared.navigation.Routes
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The entities list is a home tab (`homeEntries`); its detail and gallery are pushed above the home screen. */
fun EntryProviderScope<NavKey>.entitiesEntries(backStack: NavBackStack<NavKey>) {
    entry<Routes.EntityDetail> { route ->
        EntityDetailScreen(
            viewModel = koinViewModel(parameters = { parametersOf(route.id) }),
            onBack = { backStack.removeLastOrNull() },
            onOpenGallery = { photoUrls, page -> backStack.add(Routes.EntityGallery(photoUrls, page)) },
            onOpenOffer = { offerId -> backStack.add(Routes.OfferDetail(id = offerId)) },
        )
    }
    entry<Routes.EntityGallery> { route ->
        EntityGalleryScreen(photoUrls = route.photoUrls, startPage = route.page, onBack = { backStack.removeLastOrNull() })
    }
}
