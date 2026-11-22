package net.mercadosocial.moneda.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import co.touchlab.kermit.Logger

/** `ACTION_VIEW` on a `geo:` link. It does not resolve a handler first, so no manifest `<queries>` entry is needed. */
class AndroidMapLauncher(private val context: Context) : MapLauncher {

    override fun open(latitude: Double, longitude: Double, label: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, geoUri(latitude, longitude, label).toUri())
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Logger.i(e) { "No maps app installed" }
            false
        }
    }
}
