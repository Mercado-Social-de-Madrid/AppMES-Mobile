package net.mercadosocial.moneda.util

import platform.Foundation.NSURL
import platform.UIKit.UIApplication

/** `message://` opens Apple Mail's inbox; its scheme is in `LSApplicationQueriesSchemes`, so `canOpenURL` can see it. */
class IosMailAppLauncher : MailAppLauncher {

    override fun open(): Boolean {
        val url = NSURL.URLWithString("message://") ?: return false
        if (!UIApplication.sharedApplication.canOpenURL(url)) return false
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
        return true
    }
}
