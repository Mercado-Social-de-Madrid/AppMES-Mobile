package net.mercadosocial.moneda.features.push.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import net.mercadosocial.moneda.features.push.domain.PushMessage
import net.mercadosocial.moneda.features.push.domain.PushTarget
import net.mercadosocial.moneda.features.push.domain.PushType
import net.mercadosocial.moneda.shared.navigation.Routes
import net.mercadosocial.moneda.shared.navigation.navSavedStateConfiguration
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `push-notifications`, "Push received with the app open" (Spanish texts: the default resources). */
@OptIn(ExperimentalTestApi::class)
class PushDialogUiTest {

    private val news = PushMessage(PushTarget(PushType.News, "96"), "Feria de la ESS", "El sábado en Matadero", null)
    private val offer = PushMessage(PushTarget(PushType.Offer, "42"), "2x1 en pan", "Solo este mes", "La Panadera")

    @Test
    fun aNewsPushDialog() = runComposeUiTest {
        setContent { AppTheme { PushDialog(news, onSeeFull = {}, onClose = {}) } }

        onNodeWithText("Noticia del MES").assertIsDisplayed()
        onNodeWithText("Feria de la ESS\n\nEl sábado en Matadero").assertIsDisplayed()
        onNodeWithText("VER NOTICIA COMPLETA").assertIsDisplayed()
        onNodeWithText("CERRAR").assertIsDisplayed()
    }

    @Test
    fun anOfferPushDialogNamesTheEntity() = runComposeUiTest {
        setContent { AppTheme { PushDialog(offer, onSeeFull = {}, onClose = {}) } }

        onNodeWithText("Nueva oferta de La Panadera").assertIsDisplayed()
        onNodeWithText("2x1 en pan\n\nSolo este mes").assertIsDisplayed()
        onNodeWithText("VER OFERTA COMPLETA").assertIsDisplayed()
    }

    /** The real entry over a screen, in a `NavDisplay` as `Navigation` draws it. */
    private fun androidx.compose.ui.test.ComposeUiTest.showOverHome(push: PushMessage): () -> NavBackStack<NavKey> {
        lateinit var backStack: NavBackStack<NavKey>
        setContent {
            AppTheme {
                backStack = rememberNavBackStack(navSavedStateConfiguration, Routes.Home, Routes.PushDialog(push))
                NavDisplay(
                    backStack = backStack,
                    onBack = { backStack.removeLastOrNull() },
                    sceneStrategies = listOf(DialogSceneStrategy()),
                    entryProvider = entryProvider {
                        entry<Routes.Home> { Text("Home") }
                        entry<Routes.NewsDetail> { Text("Detail ${it.id}") }
                        entry<Routes.OfferDetail> { Text("Detail ${it.id}") }
                        pushEntries(backStack)
                    },
                )
            }
        }
        return { backStack }
    }

    @Test
    fun seeTheFullOfferReplacesTheDialogWithTheDetail() = runComposeUiTest {
        val backStack = showOverHome(offer)

        onNodeWithText("VER OFERTA COMPLETA").performClick()

        onNodeWithText("Detail 42").assertIsDisplayed()
        onNodeWithText("Nueva oferta de La Panadera").assertDoesNotExist()
        assertEquals(listOf(Routes.Home, Routes.OfferDetail("42")), backStack().toList(), "back returns home")
    }

    @Test
    fun closeShowsTheScreenBelowAgain() = runComposeUiTest {
        val backStack = showOverHome(news)

        onNodeWithText("CERRAR").performClick()

        onNodeWithText("Noticia del MES").assertDoesNotExist()
        onNodeWithText("Home").assertIsDisplayed()
        assertEquals(listOf<NavKey>(Routes.Home), backStack().toList())
    }
}
