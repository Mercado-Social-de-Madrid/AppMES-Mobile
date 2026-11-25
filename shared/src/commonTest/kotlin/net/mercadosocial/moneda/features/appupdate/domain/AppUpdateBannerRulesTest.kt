package net.mercadosocial.moneda.features.appupdate.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** The banner rules of design D2, one test per rule (spec `app-update`: dismiss per version, flexible download). */
class AppUpdateBannerRulesTest {

    private val update = StoreUpdate(version = "1010")

    @Test
    fun rule1_hiddenWhileDownloading() {
        assertEquals(AppUpdateBanner.Hidden, appUpdateBanner(update, null, DownloadStatus.Downloading, closedThisRun = false))
        assertEquals(
            AppUpdateBanner.Hidden,
            appUpdateBanner(update.copy(downloaded = true), null, DownloadStatus.Downloading, closedThisRun = false),
        )
    }

    @Test
    fun rule2_downloadedShowsTheRestartBannerEvenWhenDismissed() {
        assertEquals(AppUpdateBanner.Downloaded, appUpdateBanner(update, null, DownloadStatus.Downloaded, closedThisRun = false))
        assertEquals(AppUpdateBanner.Downloaded, appUpdateBanner(update, "1010", DownloadStatus.Downloaded, closedThisRun = false))
        // Downloaded in an earlier run: the check itself reports it.
        assertEquals(
            AppUpdateBanner.Downloaded,
            appUpdateBanner(update.copy(downloaded = true), "1010", DownloadStatus.None, closedThisRun = false),
        )
    }

    @Test
    fun rule2_aClosedDownloadedBannerStaysHiddenForTheRun() {
        assertEquals(AppUpdateBanner.Hidden, appUpdateBanner(update, null, DownloadStatus.Downloaded, closedThisRun = true))
        assertEquals(
            AppUpdateBanner.Hidden,
            appUpdateBanner(update.copy(downloaded = true), null, DownloadStatus.None, closedThisRun = true),
        )
    }

    @Test
    fun rule3_anUpdateNotDismissedIsAvailable() {
        assertEquals(AppUpdateBanner.Available("1010"), appUpdateBanner(update, null, DownloadStatus.None, closedThisRun = false))
        assertEquals(AppUpdateBanner.Available("1010"), appUpdateBanner(update, "1009", DownloadStatus.None, closedThisRun = false))
    }

    @Test
    fun rule3_aFailedDownloadShowsTheUpdateBannerAgain() {
        assertEquals(AppUpdateBanner.Available("1010"), appUpdateBanner(update, null, DownloadStatus.Failed, closedThisRun = false))
    }

    @Test
    fun rule4_otherwiseHidden() {
        assertEquals(AppUpdateBanner.Hidden, appUpdateBanner(null, null, DownloadStatus.None, closedThisRun = false))
        assertEquals(AppUpdateBanner.Hidden, appUpdateBanner(update, "1010", DownloadStatus.None, closedThisRun = false))
        assertEquals(AppUpdateBanner.Hidden, appUpdateBanner(update, "1010", DownloadStatus.Failed, closedThisRun = false))
        assertEquals(AppUpdateBanner.Hidden, appUpdateBanner(update, null, DownloadStatus.None, closedThisRun = true))
    }
}
