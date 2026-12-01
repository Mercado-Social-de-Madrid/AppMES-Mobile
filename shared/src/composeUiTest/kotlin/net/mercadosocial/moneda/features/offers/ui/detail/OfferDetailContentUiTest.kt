package net.mercadosocial.moneda.features.offers.ui.detail

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.features.offers.domain.Offer
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.offer1
import net.mercadosocial.moneda.util.preview_demo_data.offerMinimal
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.performScrollTo
import kotlin.test.assertTrue

/** The offer detail's UI over hand-built offers (Spanish texts: the default resources). */
@OptIn(ExperimentalTestApi::class)
class OfferDetailContentUiTest {

    private fun ComposeUiTest.show(offer: Offer?, actions: OfferDetailActions = OfferDetailActions()) = setContent {
        AppTheme { OfferDetailBody(state = OfferDetailViewModel.UiState(offer = offer), actions = actions) }
    }

    @Test
    fun fullOfferShowsEverySection() = runComposeUiTest {
        show(offer1)

        onNodeWithContentDescription("Imagen de la oferta o noticia").assertExists()
        onNodeWithText("Descubre la cosmética natural de JABONES MAMI").assertExists()
        onNodeWithText("Jabones Mami").assertExists()
        onNodeWithText("Válida hasta: 20/11/2027").assertExists()
        onNodeWithText("Descuento: 10%").assertExists()
        onNodeWithText("Precio con descuento: 12,50 €").assertExists()
        onNodeWithText("MERCADOSOCIAL", substring = true).assertExists()             // the formatted description
    }

    @Test
    fun offerWithoutBannerTitleOrDiscount() = runComposeUiTest {
        show(offerMinimal)

        onAllNodesWithContentDescription("Imagen de la oferta o noticia").assertCountEquals(0)
        onAllNodesWithText("KUADERNOtaller").assertCountEquals(2)                     // the title, and the entity button
        onAllNodesWithText("Descuento", substring = true).assertCountEquals(0)
        onAllNodesWithText("Precio con descuento", substring = true).assertCountEquals(0)
        onAllNodesWithText("Válida hasta", substring = true).assertCountEquals(0)
    }

    @Test
    fun percentageOnly() = runComposeUiTest {
        show(offer1.copy(discountPercent = 10.0, discountedPrice = 0.0))

        onNodeWithText("Descuento: 10%").assertExists()
        onAllNodesWithText("Precio con descuento", substring = true).assertCountEquals(0)
    }

    @Test
    fun percentageAndPrice() = runComposeUiTest {
        show(offer1.copy(discountPercent = 15.0, discountedPrice = 12.5))

        onNodeWithText("Descuento: 15%").assertExists()
        onNodeWithText("Precio con descuento: 12,50 €").assertExists()
    }

    @Test
    fun noDiscount() = runComposeUiTest {
        show(offer1.copy(discountPercent = null, discountedPrice = 0.0))

        onAllNodesWithText("Descuento", substring = true).assertCountEquals(0)
        onAllNodesWithText("Precio con descuento", substring = true).assertCountEquals(0)
    }

    @Test
    fun offerNotStoredIsNotAvailable() = runComposeUiTest {
        show(offer = null)

        onNodeWithText("Esta oferta ya no está disponible").assertExists()
    }

    @Test
    fun entityAndBannerTapsAreForwarded() = runComposeUiTest {
        val opened = mutableListOf<String>()
        show(offer1, OfferDetailActions(onBannerClick = { opened += "banner:$it" }, onEntityClick = { opened += "entity:$it" }))

        onNodeWithText("Jabones Mami").performScrollTo().performClick()
        onNodeWithContentDescription("Imagen de la oferta o noticia").performScrollTo().performClick()

        assertEquals(listOf("entity:${offer1.providerId}", "banner:${offer1.bannerUrl}"), opened)
    }

    /** Design D6 / D9: the title band comes first, and the entity is a link that opens it. */
    @Test
    fun titleBandFirstAndTheEntityIsALink() = runComposeUiTest {
        val opened = mutableListOf<String>()
        show(offer1, OfferDetailActions(onEntityClick = { opened += it }))

        // Unclipped positions, and a scroll before the tap: the iOS test window is a 1024 × 768 dp landscape one,
        // where the full-width banner pushes the entity below the window (clipped bounds there are empty).
        val band = onNodeWithText("Descubre la cosmética natural de JABONES MAMI").fetchSemanticsNode()
        val entity = onNodeWithText("Jabones Mami").assertHasClickAction().fetchSemanticsNode()
        assertTrue(band.positionInRoot.y + band.size.height <= entity.positionInRoot.y, "the title band is above the content")
        onNodeWithText("Jabones Mami").performScrollTo().performClick()

        assertEquals(listOf(offer1.providerId), opened)
    }
}
