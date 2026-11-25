package net.mercadosocial.moneda.features.appupdate.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.appupdate.domain.AppUpdateChecker
import net.mercadosocial.moneda.features.appupdate.domain.DownloadStatus
import net.mercadosocial.moneda.features.appupdate.domain.StoreUpdate
import net.mercadosocial.moneda.features.appupdate.domain.isUpdateAvailable
import net.mercadosocial.moneda.util.AppInfo
import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.NSURL
import platform.Foundation.countryCode
import platform.Foundation.currentLocale
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice

/**
 * The App Store lookup (design D6, spec `app-update`, "iOS update availability"): the app's bundle id in the store of
 * the device's region, compared with the installed version by [isUpdateAvailable]. "ACTUALIZAR" opens the lookup's
 * store page, which iOS hands to the App Store app. No download of its own: [downloadStatus] stays `None`.
 */
class IosAppUpdateChecker(
    private val remoteDS: AppStoreLookupRemoteDS,
    private val appInfo: AppInfo,
) : AppUpdateChecker {

    private val log = Logger.withTag("AppUpdate")
    private var storeUrl: String? = null

    override val downloadStatus: Flow<DownloadStatus> = flowOf(DownloadStatus.None)

    override suspend fun check(): StoreUpdate? {
        val bundleId = NSBundle.mainBundle.bundleIdentifier ?: return null
        val country = NSLocale.currentLocale.countryCode?.lowercase()
        val release = when (val result = remoteDS.lookup(bundleId, country)) {
            is ApiResult.Success -> result.data.toDomainRelease()
            is ApiResult.Failure -> {
                log.w { "App Store lookup failed: $result" }
                null
            }
        }
        if (!isUpdateAvailable(release, appInfo.versionName, UIDevice.currentDevice.systemVersion)) return null
        storeUrl = release?.storeUrl
        return release?.let { StoreUpdate(it.version) }
    }

    override fun startUpdate(update: StoreUpdate) {
        val url = storeUrl?.let { NSURL.URLWithString(it) } ?: return
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }

    override fun completeUpdate() = Unit

    override fun onResumed() = Unit
}
