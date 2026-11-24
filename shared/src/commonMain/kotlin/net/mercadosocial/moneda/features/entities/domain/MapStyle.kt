package net.mercadosocial.moneda.features.entities.domain

/**
 * The instance's map style (design D2): an https URL of a MapLibre style JSON, from `InstanceConfig.MAP_STYLE_URL`.
 * The style brings the vector tiles, fonts, sprites and the attribution they require; no API key is involved.
 */
class MapStyle(val url: String) {
    init {
        // Fail at startup on a misconfigured instance, as ApiEndpoint does. The message never prints the value.
        val host = url.removePrefix("https://").substringBefore('/')
        require(url.startsWith("https://") && host.isNotEmpty() && url.none { it.isWhitespace() }) {
            "InstanceConfig.MAP_STYLE_URL must be an https URL of a MapLibre style JSON"
        }
    }
}
