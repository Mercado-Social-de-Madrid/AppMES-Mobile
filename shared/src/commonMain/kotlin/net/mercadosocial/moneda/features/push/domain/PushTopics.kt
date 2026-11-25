package net.mercadosocial.moneda.features.push.domain

import net.mercadosocial.moneda.util.SUPPORTED_LANGUAGES

/** The server's push prefixes (`helpers/fcm.py`): one topic per prefix, node and language. */
private val PUSH_PREFIXES = listOf("news", "offers")

/**
 * The topics the device listens to (spec `push-notifications`): `<shortname>_news_<language>` and
 * `<shortname>_offers_<language>`, in lower case as the server names them. [language] is the content language
 * (`ContentLanguageProvider`). No node → none.
 */
fun pushTopics(shortname: String?, language: String): Set<String> {
    val sn = shortname?.lowercase()?.takeIf { it.isNotBlank() } ?: return emptySet()
    return PUSH_PREFIXES.map { "${sn}_${it}_$language" }.toSet()
}

/**
 * The node's topics a legacy install may still be subscribed to, unsubscribed once (spec "Legacy subscriptions are
 * cleaned up once"): the pre-multilanguage `<shortname>_news` / `<shortname>_offers`, and both topics in every
 * supported language other than [language]. The legacy app's own cleanup flag (`multilang_topics_updated`) is dropped,
 * so this does not rely on it.
 */
fun cleanupTopics(shortname: String?, language: String): Set<String> {
    val sn = shortname?.lowercase()?.takeIf { it.isNotBlank() } ?: return emptySet()
    val legacy = PUSH_PREFIXES.map { "${sn}_$it" }
    val otherLanguages = SUPPORTED_LANGUAGES.filter { it != language }.flatMap { pushTopics(sn, it) }
    return (legacy + otherLanguages).toSet()
}
