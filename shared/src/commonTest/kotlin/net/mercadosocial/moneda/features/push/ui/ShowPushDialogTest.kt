package net.mercadosocial.moneda.features.push.ui

import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.features.push.domain.PushType
import net.mercadosocial.moneda.shared.navigation.Routes
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `push-notifications`, "Push received with the app open": over the current screen; a new push replaces it. */
class ShowPushDialogTest {

    private val news = Routes.PushDialog(PushType.News, "96", "Feria de la ESS", "El sábado en Matadero", null)
    private val offer = Routes.PushDialog(PushType.Offer, "42", "2x1 en pan", "Solo este mes", "La Panadera")

    @Test
    fun aPushDialogOpensOverTheCurrentScreen() {
        val backStack = mutableListOf<NavKey>(Routes.Home, Routes.NewsDetail("81"))

        backStack.showPushDialog(news)

        assertEquals<List<NavKey>>(listOf(Routes.Home, Routes.NewsDetail("81"), news), backStack)
    }

    @Test
    fun aPushWhileAPushDialogIsShownReplacesIt() {
        val backStack = mutableListOf<NavKey>(Routes.Home, news)

        backStack.showPushDialog(offer)

        assertEquals<List<NavKey>>(listOf(Routes.Home, offer), backStack, "back from the new dialog returns home, not to the old one")
    }

    @Test
    fun aPushDialogUnderTheTopIsLeftAlone() {
        val backStack = mutableListOf<NavKey>(Routes.Home, news, Routes.OfferDetail("7"))

        backStack.showPushDialog(offer)

        assertEquals<List<NavKey>>(listOf(Routes.Home, news, Routes.OfferDetail("7"), offer), backStack)
    }
}
