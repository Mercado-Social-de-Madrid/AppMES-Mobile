package net.mercadosocial.moneda.features.appupdate.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import co.touchlab.kermit.Logger
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.requestAppUpdateInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.mercadosocial.moneda.features.appupdate.domain.AppUpdateChecker
import net.mercadosocial.moneda.features.appupdate.domain.DownloadStatus
import net.mercadosocial.moneda.features.appupdate.domain.StoreUpdate
import net.mercadosocial.moneda.features.appupdate.domain.UpdateFlow
import net.mercadosocial.moneda.features.appupdate.domain.chooseUpdateFlow
import net.mercadosocial.moneda.util.CurrentActivityHolder

/** The package that installed this app (Google Play is `com.android.vending`). Injected, so device tests can fake it. */
fun interface InstallerSource {
    fun installerPackageName(): String?
}

/** The installer as the package manager reports it: null for adb installs and under instrumentation. */
fun packageManagerInstallerSource(context: Context) = InstallerSource {
    val packageManager = context.packageManager
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            packageManager.getInstallSourceInfo(context.packageName).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            packageManager.getInstallerPackageName(context.packageName)
        }
    } catch (e: PackageManager.NameNotFoundException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }
}

/**
 * Google Play in-app updates (design D5, spec `app-update`): one `requestAppUpdateInfo()` per check, only for installs
 * from Play; the flow chosen by [chooseUpdateFlow]; the flexible download followed through an
 * [InstallStateUpdatedListener]. `startUpdateFlow` needs only an `Activity` ([CurrentActivityHolder]) and is
 * fire-and-forget: the banner follows the install status, not the dialog's result.
 */
class AndroidAppUpdateChecker(
    private val appUpdateManager: AppUpdateManager,
    private val activityHolder: CurrentActivityHolder,
    private val installerSource: InstallerSource,
    private val context: Context,
) : AppUpdateChecker {

    companion object {
        const val PLAY_STORE_PACKAGE = "com.android.vending"
    }

    private val log = Logger.withTag("AppUpdate")

    /** The last check's answer, for the first [startUpdate]: Play lets one `AppUpdateInfo` start one flow only. */
    private var pendingInfo: AppUpdateInfo? = null
    private var immediateStarted = false

    // A listener registered once for the process (the checker is a single), so a download that finishes while the
    // home screen is not shown is not missed; a per-collector callbackFlow would only see changes while observed.
    private val status = MutableStateFlow(DownloadStatus.None)
    override val downloadStatus: StateFlow<DownloadStatus> = status.asStateFlow()

    private val installListener = InstallStateUpdatedListener { state ->
        state.installStatus().toDownloadStatus()?.let { status.value = it }
    }

    init {
        appUpdateManager.registerListener(installListener)
    }

    override suspend fun check(): StoreUpdate? {
        val installer = installerSource.installerPackageName()
        if (installer != PLAY_STORE_PACKAGE) {
            log.d { "Not installed from Google Play ($installer): no update check" }
            return null
        }
        return try {
            val info = appUpdateManager.requestAppUpdateInfo()
            pendingInfo = info
            val version = info.availableVersionCode().toString()
            when {
                info.installStatus() == InstallStatus.DOWNLOADED -> StoreUpdate(version, downloaded = true)
                info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE -> StoreUpdate(version)
                else -> null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.w(e) { "Play update check failed" }
            null
        }
    }

    override fun startUpdate(update: StoreUpdate) {
        val info = pendingInfo
        pendingInfo = null
        if (info != null) {
            start(info)
        } else {
            appUpdateManager.appUpdateInfo
                .addOnSuccessListener(::start)
                .addOnFailureListener { log.w(it) { "Play update info failed" } }
        }
    }

    private fun start(info: AppUpdateInfo) {
        val flow = chooseUpdateFlow(
            priority = info.updatePriority(),
            flexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE),
            immediateAllowed = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE),
        )
        when (flow) {
            UpdateFlow.Immediate -> if (startFlow(info, AppUpdateType.IMMEDIATE)) immediateStarted = true
            UpdateFlow.Flexible -> startFlow(info, AppUpdateType.FLEXIBLE)
            UpdateFlow.StorePage -> openStorePage()
        }
    }

    private fun startFlow(info: AppUpdateInfo, type: Int): Boolean {
        val activity = activityHolder.current
        if (activity == null) {
            log.w { "No activity to start the Play update flow" }
            return false
        }
        appUpdateManager.startUpdateFlow(info, activity, AppUpdateOptions.defaultOptions(type))
            .addOnFailureListener { log.w(it) { "Play update flow failed" } }
        return true
    }

    /** The legacy fallback: the Play app's page, else Play's web page. Not the in-app browser: it is not a web page. */
    private fun openStorePage() {
        val id = context.packageName
        try {
            context.startActivity(viewIntent("market://details?id=$id"))
        } catch (e: ActivityNotFoundException) {
            try {
                context.startActivity(viewIntent("https://play.google.com/store/apps/details?id=$id"))
            } catch (e: ActivityNotFoundException) {
                log.w(e) { "Nothing can open the store page" }
            }
        }
    }

    private fun viewIntent(uri: String) = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    override fun completeUpdate() {
        appUpdateManager.completeUpdate().addOnFailureListener { log.w(it) { "Play update install failed" } }
    }

    /** As the legacy view on `ON_RESUME`: an immediate update this run started and left is shown again. */
    override fun onResumed() {
        if (!immediateStarted) return
        appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                startFlow(info, AppUpdateType.IMMEDIATE)
            }
        }
    }
}

private fun Int.toDownloadStatus(): DownloadStatus? = when (this) {
    InstallStatus.PENDING, InstallStatus.DOWNLOADING -> DownloadStatus.Downloading
    InstallStatus.DOWNLOADED -> DownloadStatus.Downloaded
    InstallStatus.FAILED, InstallStatus.CANCELED -> DownloadStatus.Failed
    else -> null
}
