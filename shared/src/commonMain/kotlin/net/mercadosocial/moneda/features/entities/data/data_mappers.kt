package net.mercadosocial.moneda.features.entities.data

import co.touchlab.kermit.Logger
import kotlinx.datetime.LocalDate
import net.mercadosocial.moneda.features.categories.domain.Category
import net.mercadosocial.moneda.features.entities.domain.BenefitInfo
import net.mercadosocial.moneda.features.entities.domain.Provider
import net.mercadosocial.moneda.features.entities.domain.ProviderDetail
import net.mercadosocial.moneda.features.entities.domain.ProviderOffer
import net.mercadosocial.moneda.features.entities.domain.benefitTexts
import net.mercadosocial.moneda.features.entities.domain.dialNumber
import net.mercadosocial.moneda.features.entities.domain.geoPoint
import net.mercadosocial.moneda.features.entities.domain.validEmail
import net.mercadosocial.moneda.features.entities.domain.websiteUrl
import net.mercadosocial.moneda.features.nodes.data.SocialProfileResponse
import net.mercadosocial.moneda.features.nodes.data.toDomainSocialProfile
import net.mercadosocial.moneda.features.entities.domain.SearchMatch
import net.mercadosocial.moneda.features.entities.domain.SimilarityLevel

/** Inactive entities (`is_active: false`) are never stored nor shown (spec `entities-list`). */
val ProviderResponse.isListed: Boolean get() = isActive != false

fun List<ProviderResponse>.toDbProviders(): List<ProviderEntity> = filter { it.isListed }.map { it.toDbProvider() }

fun ProviderResponse.toDbProvider(): ProviderEntity = ProviderEntity(
    id = id,
    name = name,
    categoryIds = categories.orEmpty(),
    coverImage = gallery?.photos.orEmpty().firstNotNullOfOrNull { it.photo?.takeIf(String::isNotBlank) }
        ?: profileImage?.takeIf { it.isNotBlank() },
    hasActiveBenefit = benefit != null && benefit.active != false,     // a benefit without `active` counts (legacy rule)
    balanceUrl = balanceUrl?.takeIf { it.isNotBlank() },
    latitude = latitude,
    longitude = longitude,
    details = toProviderDetails(),
)

/** The detail fields as the API sends them; blank strings become null, the rules run at read time. */
fun ProviderResponse.toProviderDetails(): ProviderDetails = ProviderDetails(
    profileImage = profileImage.orNullIfBlank(),
    photos = gallery?.photos.orEmpty().mapNotNull { it.photo.orNullIfBlank() },
    shortDescription = shortDescription.orNullIfBlank(),
    descriptionHtml = description.orNullIfBlank(),
    servicesHtml = services.orNullIfBlank(),
    website = webpageLink.orNullIfBlank(),
    email = email.orNullIfBlank(),
    phone = phoneNumber.orNullIfBlank(),
    socialProfiles = socialProfiles.orEmpty().map { StoredSocialProfile(name = it.name, url = it.url, logo = it.logo) },
    benefit = benefit?.let {
        StoredBenefit(
            active = it.active,
            forMembers = it.benefitForMembers.orNullIfBlank(),
            forEntities = it.benefitForEntities.orNullIfBlank(),
            inPerson = it.inPerson == true,
            online = it.online == true,
            includesIntercoopMembers = it.includesIntercoopMembers != false,
            discountCode = it.discountCode.orNullIfBlank(),
            linkMembers = it.discountLinkMembers.orNullIfBlank(),
            linkEntities = it.discountLinkEntities.orNullIfBlank(),
            linkText = it.discountLinkText.orNullIfBlank(),
        )
    },
    offers = offers.orEmpty().map {
        StoredOffer(id = it.id, active = it.active, title = it.title.orEmpty(), bannerImage = it.bannerImage.orNullIfBlank(), endDate = it.endDate.orNullIfBlank())
    },
)

/** Set only when both `exact_match` and `similarity` are present (legacy `isSearchResult()`). */
fun ProviderResponse.toSearchMatch(): SearchMatch? =
    if (exactMatch != null && similarity != null) SearchMatch(exact = exactMatch, level = SimilarityLevel.fromApi(similarityLevel))
    else null

/** A search result, which is shown but never stored. */
fun ProviderResponse.toDomainProvider(categories: List<Category>, mediaUrl: String): Provider =
    toDbProvider().toDomainProvider(categories = categories, mediaUrl = mediaUrl, searchMatch = toSearchMatch())

/** Category ids that are not among [categories] are dropped. */
fun ProviderEntity.toDomainProvider(
    categories: List<Category>,
    mediaUrl: String,
    searchMatch: SearchMatch? = null,
): Provider {
    val byId = categories.associateBy { it.id }
    return Provider(
        id = id,
        name = name,
        categories = categoryIds.mapNotNull { byId[it] },
        coverImageUrl = coverImage?.absoluteUrl(mediaUrl),
        hasActiveBenefit = hasActiveBenefit,
        balanceUrl = balanceUrl,
        latitude = latitude,
        longitude = longitude,
        searchMatch = searchMatch,
    )
}

/**
 * The detail of a stored entity (spec `entity-detail`). Without [ProviderEntity.details] (a row stored by
 * version 2) only the list fields are known: the cover is the only photo and the benefit is [BenefitInfo.NotLoaded].
 */
fun ProviderEntity.toDomainProviderDetail(categories: List<Category>, mediaUrl: String): ProviderDetail {
    val byId = categories.associateBy { it.id }
    val details = details
    return ProviderDetail(
        id = id,
        name = name,
        categories = categoryIds.mapNotNull { byId[it] },
        logoUrl = details?.profileImage?.absoluteUrl(mediaUrl),
        photoUrls = details?.photos?.map { it.absoluteUrl(mediaUrl) } ?: listOfNotNull(coverImage?.absoluteUrl(mediaUrl)),
        shortDescription = details?.shortDescription,
        descriptionHtml = details?.descriptionHtml,
        servicesHtml = details?.servicesHtml,
        website = websiteUrl(details?.website),
        email = validEmail(details?.email),
        phone = dialNumber(details?.phone),
        location = geoPoint(latitude, longitude),
        balanceUrl = balanceUrl,
        socialProfiles = details?.socialProfiles.orEmpty().mapNotNull {
            SocialProfileResponse(name = it.name, url = it.url, logo = it.logo).toDomainSocialProfile(mediaUrl)
        },
        benefit = when {
            details == null -> BenefitInfo.NotLoaded
            else -> details.benefit?.toBenefitInfo() ?: BenefitInfo.None
        },
        offers = details?.offers.orEmpty().map { it.toProviderOffer(mediaUrl) },
    )
}

/** A benefit without `active` counts as active (legacy rule, as for the list's benefits filter). */
private fun StoredBenefit.toBenefitInfo(): BenefitInfo {
    if (active == false) return BenefitInfo.None
    val forMembersLink = linkMembers?.trim()?.takeIf { it.isNotEmpty() }
    return BenefitInfo.Active(
        texts = benefitTexts(forMembers, forEntities),
        inPerson = inPerson,
        online = online,
        includesIntercoopMembers = includesIntercoopMembers,
        discountCode = discountCode,
        linkText = linkText,
        membersLink = forMembersLink,
        entitiesLink = linkEntities?.trim()?.takeIf { it.isNotEmpty() && it != forMembersLink },
    )
}

private fun StoredOffer.toProviderOffer(mediaUrl: String) = ProviderOffer(
    id = id,
    title = title,
    imageUrl = bannerImage?.absoluteUrl(mediaUrl),
    endDate = endDate?.let(::parseOfferDate),
    active = active != false,
)

/** An unreadable end date counts as none (the offer stays listed), and is logged. */
private fun parseOfferDate(raw: String): LocalDate? = try {
    LocalDate.parse(raw)
} catch (e: IllegalArgumentException) {
    Logger.w(e) { "Unreadable offer end date: $raw" }
    null
}

private fun String.absoluteUrl(mediaUrl: String): String = if (startsWith("http")) this else mediaUrl + this

private fun String?.orNullIfBlank(): String? = this?.takeIf { it.isNotBlank() }
