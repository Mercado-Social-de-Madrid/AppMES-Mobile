package net.mercadosocial.moneda.features.appupdate.domain

/** The app as the App Store lookup knows it in one country (design D6). */
data class AppStoreRelease(
    val version: String,
    /** The app's App Store page (the lookup's `trackViewUrl`). */
    val storeUrl: String,
    /** The lowest iOS version the store release installs on, if known. */
    val minimumOsVersion: String?,
)

/**
 * Compares dot-separated versions part by part as numbers: `2.0` > `1.9.9`, `2.0` == `2.0.0`, `1.10` > `1.9`.
 * A missing part counts as 0, and so does a part that is not a number.
 */
fun compareVersions(a: String, b: String): Int {
    val left = a.versionParts()
    val right = b.versionParts()
    for (i in 0 until maxOf(left.size, right.size)) {
        val diff = left.getOrElse(i) { 0L }.compareTo(right.getOrElse(i) { 0L })
        if (diff != 0) return diff
    }
    return 0
}

private fun String.versionParts(): List<Long> = trim().split('.').map { it.trim().toLongOrNull() ?: 0L }

/**
 * Spec `app-update`, "iOS update availability": a store [release] newer than [installedVersion] that installs on
 * [osVersion].
 */
fun isUpdateAvailable(release: AppStoreRelease?, installedVersion: String, osVersion: String): Boolean {
    if (release == null || compareVersions(release.version, installedVersion) <= 0) return false
    val minimum = release.minimumOsVersion ?: return true
    return compareVersions(osVersion, minimum) >= 0
}
