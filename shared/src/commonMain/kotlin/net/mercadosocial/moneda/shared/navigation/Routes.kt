package net.mercadosocial.moneda.shared.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Serializable
sealed interface Routes : NavKey {
    @Serializable data object NodeSelection : Routes
    @Serializable data object Login : Routes
    @Serializable data object News : Routes
    @Serializable data class NewsDetail(val id: String) : Routes
}

/** On iOS route objects cannot be saved by reflection, so every route is registered here. */
val navSavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Routes.NodeSelection::class, Routes.NodeSelection.serializer())
            subclass(Routes.Login::class, Routes.Login.serializer())
            subclass(Routes.News::class, Routes.News.serializer())
            subclass(Routes.NewsDetail::class, Routes.NewsDetail.serializer())
        }
    }
}

/** Replaces the whole back stack without ever leaving it empty (`NavDisplay` needs one entry). */
fun NavBackStack<NavKey>.replaceAll(routes: List<NavKey>) {
    addAll(routes)
    subList(0, size - routes.size).clear()
}
