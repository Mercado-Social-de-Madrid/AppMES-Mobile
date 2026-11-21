package net.mercadosocial.moneda.util.preview_demo_data

import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.features.nodes.domain.SocialProfile

val node1 = Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu"))
val node2 = Node(
    id = 2,
    name = "Madrid",
    shortname = "mad",
    enabledLangs = listOf("es"),
    contactEmail = "info@example.org",
    webpageLink = "https://example.org/",
    infoPageUrl = "https://example.org/info",
    selfRegisterAllowed = true,
    memberCardEnabled = true,
    socialProfiles = listOf(
        SocialProfile(name = "Youtube", url = "https://example.org/youtube", logoUrl = null),
        SocialProfile(name = "Instagram", url = "https://example.org/instagram", logoUrl = null),
    ),
)
