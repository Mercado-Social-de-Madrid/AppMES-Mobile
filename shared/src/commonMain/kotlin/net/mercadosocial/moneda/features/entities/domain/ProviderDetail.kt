package net.mercadosocial.moneda.features.entities.domain

import kotlinx.datetime.LocalDate
import net.mercadosocial.moneda.features.categories.domain.Category
import net.mercadosocial.moneda.features.nodes.domain.SocialProfile

/**
 * Everything the detail shows about one stored entity (spec `entity-detail`). Image URLs are absolute; the
 * contact fields are already validated ([websiteUrl], [validEmail], [dialNumber]), so null means "hidden".
 */
data class ProviderDetail(
    val id: String,
    val name: String,
    val categories: List<Category>,
    val logoUrl: String?,
    /** Gallery photos in API order; empty → the default banner. */
    val photoUrls: List<String>,
    val shortDescription: String?,
    val descriptionHtml: String?,
    val servicesHtml: String?,
    val website: String?,
    val email: String?,
    val phone: String?,
    val location: GeoPoint?,
    val balanceUrl: String?,
    val socialProfiles: List<SocialProfile>,
    val benefit: BenefitInfo,
    /** Every offer the API sent, in its order; the screen shows [currentOffers]. */
    val offers: List<ProviderOffer>,
) {
    val categoriesText: String get() = categories.joinToString(", ") { it.name }

    /** False for a row stored by version 2 until the next sync: the benefit and offers are unknown, not empty. */
    val detailsLoaded: Boolean get() = benefit != BenefitInfo.NotLoaded
}

data class GeoPoint(val latitude: Double, val longitude: Double)

sealed interface BenefitInfo {
    /** Stored by version 2, before the detail was stored: the section is hidden until the next sync. */
    data object NotLoaded : BenefitInfo

    /** No benefit, or an inactive one. */
    data object None : BenefitInfo

    data class Active(
        val texts: BenefitTexts,
        val inPerson: Boolean,
        val online: Boolean,
        val includesIntercoopMembers: Boolean,
        val discountCode: String?,
        /** The buttons' label; the API sets it on every benefit. */
        val linkText: String?,
        /** Raw links ([classifyBenefitLink] runs on tap), each shown under the text it belongs to. */
        val membersLink: String?,
        /** Only when it differs from [membersLink], so the same link never gets two buttons. */
        val entitiesLink: String?,
    ) : BenefitInfo
}

/** HTML texts; the entities one only when it differs from the members one ([benefitTexts]). */
data class BenefitTexts(val forMembersHtml: String?, val forEntitiesHtml: String?)

/** One of the entity's offers as the detail lists it. U6 brings the full `Offer`. */
data class ProviderOffer(
    val id: String,
    val title: String,
    val imageUrl: String?,
    /** Null when the offer has no end date (or an unreadable one). */
    val endDate: LocalDate?,
    val active: Boolean,
)
