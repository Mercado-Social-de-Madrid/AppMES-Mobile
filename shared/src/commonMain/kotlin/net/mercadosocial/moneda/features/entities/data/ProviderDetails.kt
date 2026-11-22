package net.mercadosocial.moneda.features.entities.data

import kotlinx.serialization.Serializable

/**
 * The detail fields of a stored provider, kept as one JSON column (`ProviderEntity.details`, design D1): they are
 * never queried, and a field added later is a data-class change, not a schema bump. Every field has a default so
 * a value written by an older version still decodes. Values are stored as the API sends them (blank → null);
 * the detail rules run when mapping to the domain.
 */
@Serializable
data class ProviderDetails(
    val profileImage: String? = null,
    /** Gallery photo paths in API order. */
    val photos: List<String> = emptyList(),
    val shortDescription: String? = null,
    val descriptionHtml: String? = null,
    val servicesHtml: String? = null,
    val website: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val socialProfiles: List<StoredSocialProfile> = emptyList(),
    val benefit: StoredBenefit? = null,
    val offers: List<StoredOffer> = emptyList(),
)

@Serializable
data class StoredSocialProfile(
    val name: String = "",
    val url: String? = null,
    val logo: String? = null,
)

@Serializable
data class StoredBenefit(
    val active: Boolean? = null,
    val forMembers: String? = null,
    val forEntities: String? = null,
    val inPerson: Boolean = false,
    val online: Boolean = false,
    /** The API's default is true; only an explicit `false` shows the "not for intercoop members" note. */
    val includesIntercoopMembers: Boolean = true,
    val discountCode: String? = null,
    val linkMembers: String? = null,
    val linkEntities: String? = null,
    val linkText: String? = null,
)

@Serializable
data class StoredOffer(
    val id: String = "",
    val active: Boolean? = null,
    val title: String = "",
    val bannerImage: String? = null,
    /** `yyyy-MM-dd` as the API sends it. */
    val endDate: String? = null,
)
