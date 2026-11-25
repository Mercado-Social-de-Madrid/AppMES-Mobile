package net.mercadosocial.moneda.features.appupdate.data

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.AppConfig
import net.mercadosocial.moneda.features.appupdate.domain.AppUpdateBanner
import net.mercadosocial.moneda.features.appupdate.domain.DownloadStatus
import net.mercadosocial.moneda.features.appupdate.domain.FakeAppUpdateChecker
import net.mercadosocial.moneda.features.appupdate.domain.StoreUpdate
import kotlin.test.Test
import kotlin.test.assertEquals

/** Design D2: one check per process, the dismissed version, the downloaded state (spec `app-update`). */
class AppUpdateRepositoryTest {

    private val settings = MapSettings()
    private val checker = FakeAppUpdateChecker(StoreUpdate("1010"))

    private fun repository(isDebug: Boolean = false) =
        AppUpdateRepository(checker, AppUpdateLocalDS(settings), AppConfig(isDebug = isDebug))

    @Test
    fun twoChecksAskTheStoreOnce() = runTest {
        val repository = repository()

        repository.checkOnce()
        repository.checkOnce()

        assertEquals(1, checker.checkCalls)
        assertEquals(AppUpdateBanner.Available("1010"), repository.banner.first())
    }

    @Test
    fun aCancelledCheckRunsAgain() = runTest {
        val repository = repository()
        checker.gate = CompletableDeferred()
        val job = launch { repository.checkOnce() }
        runCurrent()
        job.cancel()                                     // the ViewModel went away mid-check
        runCurrent()
        checker.gate = null

        repository.checkOnce()

        assertEquals(2, checker.checkCalls)
        assertEquals(AppUpdateBanner.Available("1010"), repository.banner.first())
    }

    @Test
    fun aDebugBuildNeverAsks() = runTest {
        val repository = repository(isDebug = true)

        repository.checkOnce()

        assertEquals(0, checker.checkCalls)
        assertEquals(AppUpdateBanner.Hidden, repository.banner.first())
    }

    @Test
    fun aFailedCheckShowsNothingAndIsNotRepeated() = runTest {
        checker.result = null
        val repository = repository()

        repository.checkOnce()
        repository.checkOnce()

        assertEquals(1, checker.checkCalls)
        assertEquals(AppUpdateBanner.Hidden, repository.banner.first())
    }

    @Test
    fun aDismissedVersionStaysHiddenAndADifferentOneShows() = runTest {
        val first = repository()
        first.checkOnce()
        first.dismiss("1010")
        assertEquals(AppUpdateBanner.Hidden, first.banner.first())

        // Next start, same store version: still hidden.
        val sameVersion = repository()
        sameVersion.checkOnce()
        assertEquals(AppUpdateBanner.Hidden, sameVersion.banner.first())

        // Next start, a newer store version: shown.
        checker.result = StoreUpdate("1011")
        val newer = repository()
        newer.checkOnce()
        assertEquals(AppUpdateBanner.Available("1011"), newer.banner.first())
    }

    @Test
    fun downloadedIgnoresTheDismissal() = runTest {
        settings.putString(AppUpdateLocalDS.DISMISSED_VERSION, "1010")
        checker.result = StoreUpdate("1010", downloaded = true)        // finished in an earlier run
        val repository = repository()

        repository.checkOnce()

        assertEquals(AppUpdateBanner.Downloaded, repository.banner.first())
    }

    @Test
    fun closingTheDownloadedBannerLastsOnlyForTheRun() = runTest {
        val repository = repository()
        repository.checkOnce()
        checker.status.value = DownloadStatus.Downloading
        assertEquals(AppUpdateBanner.Hidden, repository.banner.first())
        checker.status.value = DownloadStatus.Downloaded
        assertEquals(AppUpdateBanner.Downloaded, repository.banner.first())

        repository.closeForThisRun()
        assertEquals(AppUpdateBanner.Hidden, repository.banner.first())
        assertEquals(null, settings.getStringOrNull(AppUpdateLocalDS.DISMISSED_VERSION))    // nothing stored

        // Next start: Play reports the finished download again.
        checker.result = StoreUpdate("1010", downloaded = true)
        checker.status.value = DownloadStatus.None
        val nextRun = repository()
        nextRun.checkOnce()
        assertEquals(AppUpdateBanner.Downloaded, nextRun.banner.first())
    }

    @Test
    fun theActionsReachTheChecker() = runTest {
        val repository = repository()
        repository.startUpdate()                                         // nothing checked yet: nothing to start
        assertEquals(emptyList(), checker.started)

        repository.checkOnce()
        repository.startUpdate()
        repository.completeUpdate()
        repository.onResumed()

        assertEquals(listOf(StoreUpdate("1010")), checker.started)
        assertEquals(1, checker.completeCalls)
        assertEquals(1, checker.resumedCalls)
    }
}
