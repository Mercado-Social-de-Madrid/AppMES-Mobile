package net.mercadosocial.moneda.features.appupdate.domain

import kotlinx.coroutines.flow.Flow

/**
 * Asks the platform's store whether it has a newer version of the app, and starts the update (spec `app-update`).
 * Android: Google Play's in-app updates; iOS: the App Store lookup. A platform service (doc 05), bound in both
 * `platformModule`s. The platform keeps its own native handle (Play's `AppUpdateInfo`, the lookup's store URL)
 * between [check] and [startUpdate].
 */
interface AppUpdateChecker {
    /** The available update, or `null` when there is none, the check does not apply or it failed. Never throws, but cancellation. */
    suspend fun check(): StoreUpdate?

    /** Android's flexible download; iOS always [DownloadStatus.None]. */
    val downloadStatus: Flow<DownloadStatus>

    /** Starts the store's update flow for [update], the last result of [check]. */
    fun startUpdate(update: StoreUpdate)

    /** Android only: installs a downloaded flexible update, which restarts the app. */
    fun completeUpdate()

    /** Android only: resumes an immediate update this run started, when the app comes back to the foreground. */
    fun onResumed()
}

/**
 * An update the store offers. [version] is Play's `availableVersionCode` or the App Store version, compared only for
 * equality with the dismissed one (design D2). [downloaded]: a flexible download already finished (an earlier run).
 */
data class StoreUpdate(val version: String, val downloaded: Boolean = false)

enum class DownloadStatus { None, Downloading, Downloaded, Failed }
