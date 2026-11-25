package net.mercadosocial.moneda.features.appupdate.domain

/** What the home screen's update banner shows. */
sealed interface AppUpdateBanner {
    data object Hidden : AppUpdateBanner

    /** "¡Nueva versión disponible!" with "ACTUALIZAR"; closing it dismisses [version]. */
    data class Available(val version: String) : AppUpdateBanner

    /** "Actualización descargada" with "REINICIAR" (Android flexible update). */
    data object Downloaded : AppUpdateBanner
}

/**
 * The banner rules of design D2, in order:
 * 1. while a flexible update downloads, nothing;
 * 2. a finished download (this run or an earlier one) shows [AppUpdateBanner.Downloaded], whatever was dismissed,
 *    until it is closed in this run;
 * 3. an update whose version is not the [dismissedVersion] shows [AppUpdateBanner.Available], until closed in this run
 *    (a failed download falls through to here);
 * 4. otherwise nothing.
 *
 * "Comes back only for a newer version" is "a different version": stores only move forward.
 */
fun appUpdateBanner(
    update: StoreUpdate?,
    dismissedVersion: String?,
    download: DownloadStatus,
    closedThisRun: Boolean,
): AppUpdateBanner = when {
    download == DownloadStatus.Downloading -> AppUpdateBanner.Hidden
    closedThisRun -> AppUpdateBanner.Hidden
    download == DownloadStatus.Downloaded || update?.downloaded == true -> AppUpdateBanner.Downloaded
    update != null && update.version != dismissedVersion -> AppUpdateBanner.Available(update.version)
    else -> AppUpdateBanner.Hidden
}
