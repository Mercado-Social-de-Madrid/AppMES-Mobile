package net.mercadosocial.moneda.features.nodes.data

import net.mercadosocial.moneda.util.DEFAULT_LANGUAGE
import net.mercadosocial.moneda.util.LanguageProvider

/**
 * Language of the content: the app language if the selected node enables it, otherwise "es".
 * Used for Accept-Language and for the content scope of `RefreshAllDataUseCase`.
 */
class ContentLanguageProvider(
    private val nodeCacheDS: NodeCacheDS,
    private val languageProvider: LanguageProvider,
) {
    fun current(): String {
        val appLanguage = languageProvider.currentLanguage()
        val node = nodeCacheDS.getSelectedNode() ?: return appLanguage
        return if (appLanguage in node.enabledLangs) appLanguage else DEFAULT_LANGUAGE
    }
}
