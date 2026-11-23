package net.mercadosocial.moneda.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import co.touchlab.kermit.Logger

/** `ACTION_MAIN` + `CATEGORY_APP_EMAIL`, as the legacy app. No handler check first, so no manifest `<queries>` entry. */
class AndroidMailAppLauncher(private val context: Context) : MailAppLauncher {

    override fun open(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_EMAIL)
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Logger.i(e) { "No mail app installed" }
            false
        }
    }
}
