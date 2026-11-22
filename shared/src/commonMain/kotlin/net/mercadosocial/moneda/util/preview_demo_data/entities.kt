package net.mercadosocial.moneda.util.preview_demo_data

import kotlinx.datetime.LocalDate
import net.mercadosocial.moneda.features.categories.domain.Category
import net.mercadosocial.moneda.features.entities.domain.BenefitInfo
import net.mercadosocial.moneda.features.entities.domain.BenefitTexts
import net.mercadosocial.moneda.features.entities.domain.GeoPoint
import net.mercadosocial.moneda.features.entities.domain.ProviderDetail
import net.mercadosocial.moneda.features.entities.domain.ProviderOffer
import net.mercadosocial.moneda.features.entities.domain.Provider
import net.mercadosocial.moneda.features.entities.domain.SearchMatch
import net.mercadosocial.moneda.features.entities.domain.SimilarityLevel
import net.mercadosocial.moneda.features.nodes.domain.SocialProfile

val previewCategories = listOf(
    Category(id = "food", name = "Alimentación / Bebidas", color = "#65f1e3"),
    Category(id = "community", name = "Desarrollo Comunitario", color = "#c28b32"),
    Category(id = "it", name = "Informática / Electrónica", color = "#4593e8"),
)

val previewProviders = listOf(
    Provider(
        id = "1",
        name = "3 Letras PAN",
        categories = previewCategories.take(1),
        hasActiveBenefit = true,
    ),
    Provider(
        id = "2",
        name = "Biolibere Supermercado Cooperativo",
        categories = previewCategories.take(2),
        hasActiveBenefit = true,
        balanceUrl = "https://example.org/balance/2",
    ),
    Provider(id = "3", name = "ASOCIACIÓN EMPATIA"),
)

val previewSearchResults = listOf(
    Provider(
        id = "4",
        name = "Librecoop",
        categories = previewCategories.drop(2),
        searchMatch = SearchMatch(exact = true, level = SimilarityLevel.Low),
    ),
    Provider(
        id = "5",
        name = "Sirem Wild",
        searchMatch = SearchMatch(exact = false, level = SimilarityLevel.Medium),
    ),
)

/** A full detail, as the live "Biolibere" entity (benefit not for intercoop members) with an offer. */
val previewProviderDetail = ProviderDetail(
    id = "2",
    name = "Biolibere Supermercado Cooperativo",
    categories = previewCategories.take(2),
    logoUrl = null,
    photoUrls = emptyList(),
    shortDescription = "Supermercado cooperativo de productos ecológicos",
    descriptionHtml = "<p>Facilitamos el consumo de productos <strong>ecológicos</strong>, locales y de comercio justo.</p>",
    servicesHtml = "<p>Alimentación, droguería e higiene.</p>",
    website = "http://www.biolibere.es",
    email = "info@biolibere.es",
    phone = "619991900",
    location = GeoPoint(40.3253237635526, -3.76770615577698),
    balanceUrl = "https://example.org/balance/1",
    socialProfiles = listOf(SocialProfile("Facebook", "https://facebook.com/x", null), SocialProfile("Instagram", "https://instagram.com/x", null)),
    benefit = BenefitInfo.Active(
        texts = BenefitTexts("<p>7% de descuento sin necesidad de pagar el capital social.</p>", "<p>10% para entidades.</p>"),
        inPerson = false,
        online = true,
        includesIntercoopMembers = false,
        discountCode = "MES7",
        linkText = "Solicitar descuento",
        membersLink = "info@biolibere.es",
        entitiesLink = null,
    ),
    offers = listOf(ProviderOffer("o1", "El jabón más antiguo del mundo", null, LocalDate(2099, 12, 31), active = true)),
)

/** No benefit, no offers, no contact data. */
val previewProviderDetailMinimal = previewProviderDetail.copy(
    shortDescription = null,
    servicesHtml = null,
    website = null,
    email = null,
    phone = null,
    location = null,
    balanceUrl = null,
    socialProfiles = emptyList(),
    benefit = BenefitInfo.None,
    offers = emptyList(),
)
