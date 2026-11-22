package net.mercadosocial.moneda.features.offers.data

import net.mercadosocial.moneda.features.offers.domain.Offer
import net.mercadosocial.moneda.util.parseApiDate
import net.mercadosocial.moneda.util.parseApiLocalDate

fun OfferResponse.toDbOffer(): OfferEntity = OfferEntity(
    id = id,
    active = active != false,
    title = title.orNullIfBlank(),
    descriptionHtml = description.orNullIfBlank(),
    bannerImage = bannerImage.orNullIfBlank(),
    providerId = provider?.id,
    providerName = provider?.name.orNullIfBlank(),
    discountPercent = discountPercent,
    discountedPrice = discountedPrice,
    endDate = endDate.orNullIfBlank(),
    publishedDate = publishedDate.orNullIfBlank(),
)

fun OfferEntity.toDomainOffer(mediaUrl: String): Offer = Offer(
    id = id,
    title = title,
    descriptionHtml = descriptionHtml,
    bannerUrl = bannerImage?.let { if (it.startsWith("http")) it else mediaUrl + it },
    providerId = providerId,
    providerName = providerName,
    discountPercent = discountPercent,
    discountedPrice = discountedPrice,
    endDate = endDate?.let(::parseApiLocalDate),         // unreadable → null → "no end date" (spec `offers`)
    publishedAt = publishedDate?.let(::parseApiDate),
    active = active,
)

private fun String?.orNullIfBlank(): String? = this?.takeIf { it.isNotBlank() }
