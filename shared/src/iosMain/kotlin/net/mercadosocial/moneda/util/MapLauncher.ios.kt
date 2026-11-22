package net.mercadosocial.moneda.util

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.cancel
import mes_mobile_app.shared.generated.resources.entity_map_location
import org.jetbrains.compose.resources.getString
import platform.Foundation.NSURL
import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyleCancel
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyleActionSheet
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

/**
 * iOS has no system handler for `geo:` and no default maps app, so the app shows its own picker: Apple Maps
 * (always installed) plus each supported app that `canOpenURL` finds. Their schemes are listed in
 * `LSApplicationQueriesSchemes` (`iosApp/iosApp/Info.plist`). The third-party URL formats follow each app's
 * documentation and are still to be verified on a device (design D4).
 */
@OptIn(ExperimentalForeignApi::class)
class IosMapLauncher : MapLauncher {

    private val scope = MainScope()

    override fun open(latitude: Double, longitude: Double, label: String): Boolean {
        val apps = buildList {
            add("Apple Maps" to appleMapsUrl(latitude, longitude, label))
            add("Organic Maps" to organicMapsUrl(latitude, longitude, label))
            add("OsmAnd" to osmAndUrl(latitude, longitude, label))
            add("Google Maps" to googleMapsAppUrl(latitude, longitude))
        }.mapNotNull { (name, link) -> NSURL.URLWithString(link)?.let { name to it } }
            .filter { (_, url) -> url.scheme == "https" || UIApplication.sharedApplication.canOpenURL(url) }

        scope.launch {
            val presenter = topViewController() ?: return@launch
            val sheet = UIAlertController.alertControllerWithTitle(
                title = getString(Res.string.entity_map_location),
                message = label,
                preferredStyle = UIAlertControllerStyleActionSheet,
            )
            apps.forEach { (name, url) ->
                sheet.addAction(
                    UIAlertAction.actionWithTitle(name, UIAlertActionStyleDefault) { _ ->
                        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
                    },
                )
            }
            sheet.addAction(UIAlertAction.actionWithTitle(getString(Res.string.cancel), UIAlertActionStyleCancel, null))
            // On iPad an action sheet is a popover and needs an anchor.
            sheet.popoverPresentationController?.sourceView = presenter.view
            sheet.popoverPresentationController?.sourceRect = presenter.view.bounds
            presenter.presentViewController(sheet, animated = true, completion = null)
        }
        return true
    }

    private fun topViewController(): UIViewController? {
        @Suppress("DEPRECATION")
        var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (controller?.presentedViewController != null) controller = controller.presentedViewController
        return controller
    }
}
