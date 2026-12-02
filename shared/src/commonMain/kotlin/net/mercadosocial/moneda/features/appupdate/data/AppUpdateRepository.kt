package net.mercadosocial.moneda.features.appupdate.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import net.mercadosocial.moneda.AppConfig
import net.mercadosocial.moneda.features.appupdate.domain.AppUpdateBanner
import net.mercadosocial.moneda.features.appupdate.domain.AppUpdateChecker
import net.mercadosocial.moneda.features.appupdate.domain.StoreUpdate
import net.mercadosocial.moneda.features.appupdate.domain.appUpdateBanner

/**
 * The update notice for this run (design D2). A single, so the store is asked at most once per process even when the
 * home entry's ViewModel is recreated (an iOS language change, the onboarding creating the home later).
 */
class AppUpdateRepository(
    private val checker: AppUpdateChecker,
    private val localDS: AppUpdateLocalDS,
    private val appConfig: AppConfig,
) {
    private val update = MutableStateFlow<StoreUpdate?>(null)
    private val closedThisRun = MutableStateFlow(false)
    private val checkLock = Mutex()
    private var checked = false

    val banner: Flow<AppUpdateBanner> =
        combine(update, localDS.dismissedVersion, checker.downloadStatus, closedThisRun) { update, dismissed, download, closed ->
            appUpdateBanner(update, dismissed, download, closed)
        }.distinctUntilChanged()

    /**
     * Asks the store the first time only. Debug builds never ask (spec: "Debug builds … never show the banner"). A
     * check cancelled with its ViewModel is not counted, so the next one runs; a `null` (failed) result is.
     */
    suspend fun checkOnce() {
        if (appConfig.isDebug) return
        checkLock.withLock {
            if (checked) return
            update.value = checker.check()
            checked = true
        }
    }

    /** The user closed the update banner for [version]: not shown again until the store has another version. */
    fun dismiss(version: String) = localDS.setDismissedVersion(version)

    /** The user closed the "downloaded" banner: hidden until the next app start. */
    fun closeForThisRun() {
        closedThisRun.value = true
    }

    fun startUpdate() {
        update.value?.let(checker::startUpdate)
    }

    fun completeUpdate() = checker.completeUpdate()

    fun onResumed() = checker.onResumed()
}
