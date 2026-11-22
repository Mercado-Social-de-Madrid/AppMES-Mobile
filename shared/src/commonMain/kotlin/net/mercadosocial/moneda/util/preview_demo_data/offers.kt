package net.mercadosocial.moneda.util.preview_demo_data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import net.mercadosocial.moneda.features.offers.domain.Offer

val offer1 = Offer(
    id = "2b221c9c",
    title = "Descubre la cosmética natural de JABONES MAMI",
    descriptionHtml = "<p>10% de descuento en todas las compras. En la web, con el c&oacute;digo <strong>MERCADOSOCIAL</strong>.</p>" +
        "<p>M&aacute;s en <a href=\"https://example.org/jabones\">nuestra web</a>.</p>",
    bannerUrl = "https://example.org/offers/jabones.jpg",
    providerId = "3a08c7ee",
    providerName = "Jabones Mami",
    discountPercent = 10.0,
    discountedPrice = 12.5,
    endDate = LocalDate(2027, 11, 20),
    publishedAt = LocalDateTime(2026, 11, 20, 10, 9),
    active = true,
)

/** No title, banner, end date or discount (live cases: `KUADERNOtaller`). */
val offerMinimal = Offer(
    id = "ad597142",
    title = null,
    descriptionHtml = null,
    bannerUrl = null,
    providerId = "c9b0355c",
    providerName = "KUADERNOtaller",
    discountPercent = 0.0,
    discountedPrice = null,
    endDate = null,
    publishedAt = LocalDateTime(2021, 5, 15, 9, 0),
    active = true,
)
