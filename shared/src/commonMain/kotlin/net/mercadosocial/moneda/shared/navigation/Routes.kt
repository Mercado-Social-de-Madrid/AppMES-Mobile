package net.mercadosocial.moneda.shared.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import net.mercadosocial.moneda.features.push.domain.PushMessage
import net.mercadosocial.moneda.features.push.domain.PushTarget
import net.mercadosocial.moneda.features.push.domain.PushType

@Serializable
sealed interface Routes : NavKey {
    /** First-launch onboarding (U15): six slides, then the node choice. */
    @Serializable data object Onboarding : Routes
    /** The onboarding's last page alone: the onboarding was completed but no node is stored. */
    @Serializable data object NodeSelection : Routes
    @Serializable data object Login : Routes
    /** The node's web registration links (U8). */
    @Serializable data object Register : Routes
    /** "My profile": a placeholder until the profile unit (U9). */
    @Serializable data object Profile : Routes
    @Serializable data object Home : Routes
    @Serializable data class NewsDetail(val id: String) : Routes
    /** The detail reads the stored entity by [id] (spec `entity-detail`). */
    @Serializable data class EntityDetail(val id: String) : Routes
    /** Carries its photos (at most a few dozen URLs), so the full-screen gallery needs no ViewModel. */
    @Serializable data class EntityGallery(val photoUrls: List<String>, val page: Int) : Routes
    /** The detail reads the stored offer by [id] (spec `offers`). */
    @Serializable data class OfferDetail(val id: String) : Routes
    /** Member check (U12): the full-screen camera scanner. */
    @Serializable data object MemberScanner : Routes
    /** Member check: the "type a member id" dialog; [city] is the selected node's shortname. */
    @Serializable data class MemberIdEntry(val city: String) : Routes
    /** Member check dialog over the screen below; null or blank values come from an invalid link ("not valid"). */
    @Serializable data class MemberCheck(val city: String?, val memberId: String?) : Routes
    /** A push received with the app open (U17): the legacy dialog over the screen below. Saved, so it survives rotation. */
    @Serializable data class PushDialog(
        val type: PushType,
        val id: String,
        val title: String?,
        val message: String?,
        val entityName: String?,
    ) : Routes {
        constructor(push: PushMessage) : this(push.target.type, push.target.id, push.title, push.message, push.entityName)

        val push: PushMessage get() = PushMessage(PushTarget(type, id), title, message, entityName)
    }
}

/** On iOS route objects cannot be saved by reflection, so every route is registered here. */
val navSavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Routes.Onboarding::class, Routes.Onboarding.serializer())
            subclass(Routes.NodeSelection::class, Routes.NodeSelection.serializer())
            subclass(Routes.Login::class, Routes.Login.serializer())
            subclass(Routes.Register::class, Routes.Register.serializer())
            subclass(Routes.Profile::class, Routes.Profile.serializer())
            subclass(Routes.Home::class, Routes.Home.serializer())
            subclass(Routes.NewsDetail::class, Routes.NewsDetail.serializer())
            subclass(Routes.EntityDetail::class, Routes.EntityDetail.serializer())
            subclass(Routes.EntityGallery::class, Routes.EntityGallery.serializer())
            subclass(Routes.OfferDetail::class, Routes.OfferDetail.serializer())
            subclass(Routes.MemberScanner::class, Routes.MemberScanner.serializer())
            subclass(Routes.MemberIdEntry::class, Routes.MemberIdEntry.serializer())
            subclass(Routes.MemberCheck::class, Routes.MemberCheck.serializer())
            subclass(Routes.PushDialog::class, Routes.PushDialog.serializer())
        }
    }
}

/** Replaces the whole back stack without ever leaving it empty (`NavDisplay` needs one entry). */
fun NavBackStack<NavKey>.replaceAll(routes: List<NavKey>) {
    addAll(routes)
    subList(0, size - routes.size).clear()
}
