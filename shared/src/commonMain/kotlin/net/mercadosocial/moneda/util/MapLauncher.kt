package net.mercadosocial.moneda.util

/**
 * Opens a location in a maps app of the user's choice (inventory 7.2, spec `entity-detail`): on Android a `geo:`
 * link, so every installed maps app is offered and the system default is respected; on iOS a picker with Apple
 * Maps and the supported apps that are installed.
 */
interface MapLauncher {
    /** False when no app can open the location; the caller then opens [openStreetMapUrl] in the in-app browser. */
    fun open(latitude: Double, longitude: Double, label: String): Boolean
}
