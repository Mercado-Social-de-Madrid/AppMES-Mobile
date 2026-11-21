package net.mercadosocial.moneda.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.UriHandler
import platform.Foundation.NSURL
import platform.SafariServices.SFSafariViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

@Composable
actual fun rememberAppUriHandler(): UriHandler = remember { IosAppUriHandler() }

class IosAppUriHandler : UriHandler {

    override fun openUri(uri: String) {
        val url = NSURL.URLWithString(uri) ?: throw IllegalArgumentException("Invalid URL: $uri")
        val presenter = topViewController()
        if (isWebLink(uri) && presenter != null) {
            presenter.presentViewController(SFSafariViewController(uRL = url), animated = true, completion = null)
            return
        }
        val application = UIApplication.sharedApplication
        // Schemes other than http(s) must be listed in LSApplicationQueriesSchemes (Info.plist) for canOpenURL.
        if (!application.canOpenURL(url)) throw IllegalArgumentException("No app can open $uri")
        application.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }

    private fun topViewController(): UIViewController? {
        @Suppress("DEPRECATION")
        var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (controller?.presentedViewController != null) controller = controller.presentedViewController
        return controller
    }
}
