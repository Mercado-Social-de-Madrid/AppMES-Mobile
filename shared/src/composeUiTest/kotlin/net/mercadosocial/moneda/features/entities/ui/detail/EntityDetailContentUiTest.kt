package net.mercadosocial.moneda.features.entities.ui.detail

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.assertTextEquals
import net.mercadosocial.moneda.features.entities.domain.BenefitInfo
import net.mercadosocial.moneda.features.entities.domain.BenefitTexts
import net.mercadosocial.moneda.features.entities.domain.ProviderDetail
import net.mercadosocial.moneda.features.entities.domain.forVisitor
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.previewProviderDetail
import net.mercadosocial.moneda.util.preview_demo_data.previewProviderDetailMinimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The entity detail's UI over a hand-built detail (Spanish texts: the default resources). */
@OptIn(ExperimentalTestApi::class)
class EntityDetailContentUiTest {

    private fun androidx.compose.ui.test.ComposeUiTest.show(
        detail: ProviderDetail,
        actions: EntityDetailActions = EntityDetailActions(),
        badgeUrl: String? = null,
    ) = setContent { AppTheme { EntityDetailContent(detail = detail, balanceBadgeUrl = badgeUrl, actions = actions) } }

    @Test
    fun fullDetailShowsEverySection() = runComposeUiTest {
        show(previewProviderDetail)

        onNodeWithText("Biolibere Supermercado Cooperativo").assertExists()
        onNodeWithText("Productos y servicios").assertExists()
        onNodeWithText("Contacto").assertExists()
        onNodeWithContentDescription("Visitar página web").assertExists()
        onNodeWithContentDescription("Distintivo de balance/auditoría social").assertExists()
        onNodeWithText("Ventajas para soci@s").assertExists()
        onNodeWithText("Ventajas para entidades").assertExists()
        onNodeWithText("Código de ventaja/descuento: MES7").assertExists()
        onNodeWithText("Ventaja no disponible para socias de intercooperación").assertExists()
        onNodeWithText("El jabón más antiguo del mundo").assertExists()
        onNodeWithText("Válida hasta: 31/12/2099").assertExists()
    }

    @Test
    fun sectionsWithoutDataAreLeftOut() = runComposeUiTest {
        show(previewProviderDetailMinimal)

        onNodeWithText("Productos y servicios").assertDoesNotExist()
        onNodeWithText("Contacto").assertDoesNotExist()
        onNodeWithContentDescription("Distintivo de balance/auditoría social").assertDoesNotExist()
        onNodeWithText("Esta entidad no ofrece ventajas actualmente").assertExists()
        onNodeWithText("Ahora mismo esta entidad no tiene ofertas activas").assertExists()
    }

    @Test
    fun sameBenefitTextIsShownOnce() = runComposeUiTest {
        val benefit = (previewProviderDetail.benefit as BenefitInfo.Active).copy(texts = BenefitTexts("<p>7% de descuento</p>", null))
        show(previewProviderDetail.copy(benefit = benefit))

        onNodeWithText("7% de descuento").assertExists()
        onNodeWithText("Ventajas para entidades").assertDoesNotExist()
    }

    @Test
    fun detailsNotLoadedYetHideBenefitAndOffers() = runComposeUiTest {
        show(previewProviderDetail.copy(benefit = BenefitInfo.NotLoaded, offers = emptyList()))

        onNodeWithTag(BENEFIT_SECTION_TAG).assertDoesNotExist()
        onNodeWithText("Esta entidad no ofrece ventajas actualmente").assertDoesNotExist()
        onNodeWithText("Ofertas de la entidad").assertDoesNotExist()
        onNodeWithText("Ahora mismo esta entidad no tiene ofertas activas").assertDoesNotExist()
    }

    @Test
    fun mapActionIsForwarded() = runComposeUiTest {
        var mapClicks = 0
        show(previewProviderDetail, EntityDetailActions(onMapClick = { mapClicks++ }))

        onNodeWithContentDescription("Localización de la entidad en el mapa").performScrollTo().performClick()

        assertEquals(1, mapClicks)
    }

    @Test
    fun contactActionsOpenTheirLinks() = runComposeUiTest {
        val opened = mutableListOf<String>()
        show(previewProviderDetail, EntityDetailActions(onOpenLink = { opened += it }))

        onNodeWithContentDescription("Visitar página web").performScrollTo().performClick()
        onNodeWithContentDescription("Enviar email a la entidad").performClick()
        onNodeWithContentDescription("Marcar número de teléfono de la entidad").performClick()

        assertEquals(listOf("http://www.biolibere.es", "mailto:info@biolibere.es", "tel:619991900"), opened)
    }

    @Test
    fun badgeOpensTheBalance() = runComposeUiTest {
        val opened = mutableListOf<String>()
        show(previewProviderDetail, EntityDetailActions(onOpenLink = { opened += it }))

        onNodeWithContentDescription("Distintivo de balance/auditoría social").performScrollTo().performClick()

        assertEquals(listOf("https://example.org/balance/1"), opened)
    }

    @Test
    fun benefitLinkIsForwardedRaw() = runComposeUiTest {
        val links = mutableListOf<String>()
        show(previewProviderDetail, EntityDetailActions(onBenefitLinkClick = { links += it }))

        onNodeWithText("Solicitar descuento").performScrollTo().performClick()

        assertEquals(listOf("info@biolibere.es"), links)
    }

    @Test
    fun aDifferentEntitiesLinkGetsItsOwnHeadingAndButton() = runComposeUiTest {
        val links = mutableListOf<String>()
        val benefit = (previewProviderDetail.benefit as BenefitInfo.Active).copy(
            texts = BenefitTexts("<p>7% de descuento</p>", null),        // same text for both
            entitiesLink = "https://shop.example.org/entidades",
        )
        show(previewProviderDetail.copy(benefit = benefit), EntityDetailActions(onBenefitLinkClick = { links += it }))

        onNodeWithText("Ventajas para entidades").assertExists()
        val buttons = onAllNodesWithText("Solicitar descuento")
        buttons.assertCountEquals(2)
        buttons[1].performScrollTo().performClick()
        assertEquals(listOf("https://shop.example.org/entidades"), links)
    }

    @Test
    fun visitorBenefitShowsItsPublicPartOnly() = runComposeUiTest {
        show(previewProviderDetail.copy(benefit = previewProviderDetail.benefit.forVisitor()))

        onNodeWithText("7% de descuento sin necesidad de pagar el capital social.").assertExists()
        onNodeWithText("Ventajas para entidades").assertExists()
        onNodeWithText("10% para entidades.").assertExists()
        onNodeWithText("En persona").assertExists()
        onNodeWithText("Online").assertExists()
        onNodeWithText("Ventaja no disponible para socias de intercooperación").assertExists()
        onNodeWithText("Solicitar descuento").assertDoesNotExist()
        onNodeWithText("Código de ventaja/descuento: MES7").assertDoesNotExist()
    }

    @Test
    fun visitorWithAnEntitiesLinkOnlyGetsNoEntitiesHeading() = runComposeUiTest {
        val benefit = (previewProviderDetail.benefit as BenefitInfo.Active).copy(
            texts = BenefitTexts("<p>7% de descuento</p>", null),        // same text for both
            entitiesLink = "https://shop.example.org/entidades",
        )
        show(previewProviderDetail.copy(benefit = benefit.forVisitor()))

        onNodeWithText("7% de descuento").assertExists()
        onNodeWithText("Ventajas para entidades").assertDoesNotExist()
        onNodeWithText("Solicitar descuento").assertDoesNotExist()
    }

    @Test
    fun anOfferTapOpensItsDetail() = runComposeUiTest {
        val opened = mutableListOf<String>()
        show(previewProviderDetail, EntityDetailActions(onOfferClick = { opened += it }))
        val offer = previewProviderDetail.offers.first()

        onNodeWithText(offer.title).performScrollTo().performClick()

        assertEquals(listOf(offer.id), opened)
    }

    @Test
    fun galleryArrowsChangeThePageAndATapOpensIt() = runComposeUiTest {
        var openedPage: Int? = null
        show(
            previewProviderDetailMinimal.copy(photoUrls = listOf("https://example.org/1.jpg", "https://example.org/2.jpg", "https://example.org/3.jpg")),
            EntityDetailActions(onPhotoClick = { openedPage = it }),
        )

        onNodeWithTag(GALLERY_PAGE_LABEL_TAG).assertTextEquals("1 / 3")
        onNodeWithContentDescription("Foto anterior").assertDoesNotExist()               // first page
        onNodeWithContentDescription("Foto siguiente").performClick()
        waitForIdle()
        onNodeWithTag(GALLERY_PAGE_LABEL_TAG).assertTextEquals("2 / 3")
        onNodeWithContentDescription("Foto siguiente").performClick()
        waitForIdle()
        onNodeWithTag(GALLERY_PAGE_LABEL_TAG).assertTextEquals("3 / 3")
        onNodeWithContentDescription("Foto siguiente").assertDoesNotExist()              // last page

        onNodeWithContentDescription("Imagen de la entidad").performClick()
        assertEquals(2, openedPage)
    }

    @Test
    fun entityWithoutPhotosShowsTheBannerAndOpensNothing() = runComposeUiTest {
        var opened = false
        show(previewProviderDetailMinimal, EntityDetailActions(onPhotoClick = { opened = true }))

        onNodeWithTag(GALLERY_PAGE_LABEL_TAG).assertDoesNotExist()
        onNodeWithContentDescription("Imagen de la entidad").assertDoesNotExist()     // decorative: not announced
        onNodeWithTag(GALLERY_PLACEHOLDER_TAG).assertHasNoClickAction().performClick()
        assertTrue(!opened)
    }
}
