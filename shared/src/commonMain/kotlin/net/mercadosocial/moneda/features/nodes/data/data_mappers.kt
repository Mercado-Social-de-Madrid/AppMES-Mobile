package net.mercadosocial.moneda.features.nodes.data

import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.features.nodes.domain.SocialProfile
import net.mercadosocial.moneda.util.DEFAULT_LANGUAGE

/** [mediaUrl] resolves relative image paths (social-profile logos, the balance badge), as for news banners. */
fun NodeResponse.toDomainNode(mediaUrl: String): Node = Node(
    id = id,
    name = name,
    shortname = shortname,
    enabledLangs = enabledLangs?.takeIf { it.isNotEmpty() } ?: listOf(DEFAULT_LANGUAGE),
    contactEmail = contactEmail.orNullIfBlank(),
    webpageLink = webpageLink.orNullIfBlank(),
    infoPageUrl = infoPageUrl.orNullIfBlank(),
    selfRegisterAllowed = selfRegisterAllowed,
    memberCardEnabled = memberCardEnabled,
    socialProfiles = socialProfiles.orEmpty().mapNotNull { it.toDomainSocialProfile(mediaUrl) },
    balanceBadgeUrl = balanceBadge.orNullIfBlank()?.let { if (it.startsWith("http")) it else mediaUrl + it },
    registerConsumerUrl = registerConsumerUrl.orNullIfBlank(),
    registerProviderUrl = registerProviderUrl.orNullIfBlank(),
)

/** Shared with the entities' profiles. A profile without a URL is dropped; a relative logo gets [mediaUrl]. */
fun SocialProfileResponse.toDomainSocialProfile(mediaUrl: String): SocialProfile? {
    val url = url.orNullIfBlank() ?: return null
    return SocialProfile(
        name = name,
        url = url,
        logoUrl = logo.orNullIfBlank()?.let { if (it.startsWith("http")) it else mediaUrl + it },
    )
}

private fun String?.orNullIfBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
