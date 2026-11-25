package net.mercadosocial.moneda.features.highlighted.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.features.highlighted.domain.HighlightedItem
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.features.offers.domain.Offer
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.news1
import net.mercadosocial.moneda.util.preview_demo_data.offer1
import net.mercadosocial.moneda.util.preview_demo_data.offerMinimal
import androidx.compose.ui.test.assertIsDisplayed
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import net.mercadosocial.moneda.theme.MesColors
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier

/** The Highlighted list's UI over hand-built states (Spanish texts: the default resources). */
@OptIn(ExperimentalTestApi::class)
class HighlightedContentUiTest {

    private fun ComposeUiTest.show(
        state: HighlightedViewModel.UiState,
        onNewsClick: (News) -> Unit = {},
        onOfferClick: (Offer) -> Unit = {},
    ) = setContent {
        AppTheme {
            // On the home screen's content background, as in the app.
            HighlightedContent(
                state = state,
                onRetry = {},
                onNewsClick = onNewsClick,
                onOfferClick = onOfferClick,
                modifier = Modifier.background(MesColors.GreyInfo),
            )
        }
    }

    private fun listed(vararg items: HighlightedItem) = HighlightedViewModel.UiState(items = items.toList())

    @Test
    fun offerRowShowsTitleEntityAndValidityWithoutALabel() = runComposeUiTest {
        show(listed(HighlightedItem.OfferItem(offer1)))

        onAllNodesWithText("Oferta").assertCountEquals(0)                       // legacy row: no label
        onNodeWithText("Descubre la cosmética natural de JABONES MAMI").assertExists()
        onNodeWithText("Jabones Mami").assertExists()
        onNodeWithText("Válida hasta: 20/11/2027").assertExists()
    }

    @Test
    fun offerWithoutTitleShowsTheEntityOnceAndTheDefaultImage() = runComposeUiTest {
        show(listed(HighlightedItem.OfferItem(offerMinimal)))

        onAllNodesWithText("KUADERNOtaller").assertCountEquals(1)
        onAllNodesWithText("Válida hasta", substring = true).assertCountEquals(0)          // no end date
        onAllNodesWithContentDescription("Imagen de la oferta o noticia").assertCountEquals(1)   // the default image
    }

    @Test
    fun newsRowShowsTitleAndPublicationDateWithoutTheShortDescription() = runComposeUiTest {
        show(listed(HighlightedItem.NewsItem(news1)))

        onNodeWithText("MESticio de invierno: reserva el 10 de diciembre").assertExists()
        onNodeWithText("Publicada: 19/11/2026").assertExists()
        onAllNodesWithText(news1.shortDescription).assertCountEquals(0)
        onAllNodesWithText("Oferta").assertCountEquals(0)
    }

    /** Spec `highlighted`: news rows are told apart by their background, offers have none. */
    @Test
    fun newsRowsHaveTheHighlightedBackground() = runComposeUiTest {
        show(listed(HighlightedItem.OfferItem(offer1), HighlightedItem.NewsItem(news1)))

        val screen = onRoot().captureToImage().toPixelMap()
        fun rowBackground(title: String): Color {
            val row = onNode(hasClickAction() and hasText(title, substring = true)).getBoundsInRoot()
            val x = with(density) { ((row.left + row.right) / 2).toPx() }.toInt()
            val y = with(density) { row.bottom.toPx() }.toInt() - 2              // inside the 5 dp bottom padding
            return screen[x, y]
        }
        assertEquals(MesColors.PurpleExtraLight, rowBackground("MESticio de invierno: reserva el 10 de diciembre"))
        assertEquals(MesColors.GreyInfo, rowBackground("Descubre la cosmética natural de JABONES MAMI"))   // the list shows through
    }

    @Test
    fun emptyStateSaysThereAreNoNewsOrOffers() = runComposeUiTest {
        show(HighlightedViewModel.UiState())

        onNodeWithText("De momento no hay noticias y ofertas.", substring = true).assertExists()
    }

    @Test
    fun itemClicksAreForwarded() = runComposeUiTest {
        val opened = mutableListOf<String>()
        show(
            listed(HighlightedItem.OfferItem(offer1), HighlightedItem.NewsItem(news1)),
            onNewsClick = { opened += "news:${it.id}" },
            onOfferClick = { opened += "offer:${it.id}" },
        )

        onNodeWithText("Jabones Mami").performClick()
        onNodeWithText("MESticio de invierno: reserva el 10 de diciembre").performClick()

        assertEquals(listOf("offer:${offer1.id}", "news:${news1.id}"), opened)
    }

    /** Spec `push-notifications`, "Asked again after a denial": the legacy explanation and its buttons. */
    @Test
    fun theNotificationExplanationHasTheLegacyTextsAndButtons() = runComposeUiTest {
        var accepted = 0
        var cancelled = 0
        setContent { AppTheme { NotificationRationaleDialog(onAccept = { accepted++ }, onCancel = { cancelled++ }) } }

        onNodeWithText("Permiso de notificaciones").assertIsDisplayed()
        onNodeWithText("acepta el permiso ;)", substring = true).assertIsDisplayed()
        onNodeWithText("ACEPTAR").performClick()
        onNodeWithText("CANCELAR").performClick()
        assertEquals(1, accepted)
        assertEquals(1, cancelled)
    }
}

