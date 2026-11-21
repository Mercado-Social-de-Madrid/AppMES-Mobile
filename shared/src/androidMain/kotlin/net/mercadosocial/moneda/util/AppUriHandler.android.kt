package net.mercadosocial.moneda.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.UriHandler
import androidx.core.net.toUri

@Composable
actual fun rememberAppUriHandler(): UriHandler {
    val context = LocalContext.current
    return remember(context) { AndroidAppUriHandler(context) }
}

class AndroidAppUriHandler(private val context: Context) : UriHandler {

    override fun openUri(uri: String) {
        val newTask = context !is Activity
        try {
            if (isWebLink(uri)) {
                val customTab = CustomTabsIntent.Builder().setShowTitle(true).build()
                if (newTask) customTab.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                customTab.launchUrl(context, uri.toUri())        // falls back to the browser without Custom Tabs support
            } else {
                val intent = Intent(Intent.ACTION_VIEW, uri.toUri())
                if (newTask) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
        } catch (e: ActivityNotFoundException) {
            throw IllegalArgumentException("No app can open $uri", e)
        }
    }
}
