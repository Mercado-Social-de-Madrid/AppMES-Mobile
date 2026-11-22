package net.mercadosocial.moneda.testutil

import net.mercadosocial.moneda.util.MapLauncher

/** Records each request; [opens] decides whether a maps app "was found". */
class FakeMapLauncher(var opens: Boolean = true) : MapLauncher {
    data class Request(val latitude: Double, val longitude: Double, val label: String)

    val requests = mutableListOf<Request>()

    override fun open(latitude: Double, longitude: Double, label: String): Boolean {
        requests += Request(latitude, longitude, label)
        return opens
    }
}
