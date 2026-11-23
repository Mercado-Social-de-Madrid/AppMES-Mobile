package net.mercadosocial.moneda.features.nodes.domain

import kotlinx.serialization.Serializable
import net.mercadosocial.moneda.util.DEFAULT_LANGUAGE

/**
 * A territorial Social Market. It scopes all the content the app shows. Persisted as the selected node, so
 * every field added later needs a default (a node stored by an older version must still decode).
 */
@Serializable
data class Node(
    val id: Long,
    val name: String,
    val shortname: String,
    val enabledLangs: List<String> = listOf(DEFAULT_LANGUAGE),
    val contactEmail: String? = null,
    val webpageLink: String? = null,
    /** The node's "The Social Market" information page. */
    val infoPageUrl: String? = null,
    val selfRegisterAllowed: Boolean = false,
    val memberCardEnabled: Boolean = true,
    val socialProfiles: List<SocialProfile> = emptyList(),
    /** The social-balance badge image the entity detail shows (absolute); null → the app's default badge. */
    val balanceBadgeUrl: String? = null,
    /** Web registration for a consumer (legacy `RegisterWebActivity`); opened only when it is a web address. */
    val registerConsumerUrl: String? = null,
    /** Web registration for an entity. */
    val registerProviderUrl: String? = null,
)

/** One of the node's social network profiles. [logoUrl] is absolute (resolved against the media URL). */
@Serializable
data class SocialProfile(
    val name: String,
    val url: String,
    val logoUrl: String?,
)
