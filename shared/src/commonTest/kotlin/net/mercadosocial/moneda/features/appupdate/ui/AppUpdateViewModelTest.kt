package net.mercadosocial.moneda.features.appupdate.ui

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.AppConfig
import net.mercadosocial.moneda.features.appupdate.data.AppUpdateLocalDS
import net.mercadosocial.moneda.features.appupdate.data.AppUpdateRepository
import net.mercadosocial.moneda.features.appupdate.domain.AppUpdateBanner
import net.mercadosocial.moneda.features.appupdate.domain.DownloadStatus
import net.mercadosocial.moneda.features.appupdate.domain.FakeAppUpdateChecker
import net.mercadosocial.moneda.features.appupdate.domain.StoreUpdate
import net.mercadosocial.moneda.testutil.ViewModelTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppUpdateViewModelTest : ViewModelTest() {

    private val settings = MapSettings()
    private val checker = FakeAppUpdateChecker(StoreUpdate("1010"))
    private val repository = AppUpdateRepository(checker, AppUpdateLocalDS(settings), AppConfig(isDebug = false))

    @Test
    fun theStateFollowsTheRepository() = runTest {
        val viewModel = AppUpdateViewModel(repository)

        viewModel.state.test {
            assertEquals(AppUpdateBanner.Available("1010"), awaitItemAfterHidden())
            checker.status.value = DownloadStatus.Downloading
            assertEquals(AppUpdateBanner.Hidden, awaitItem().banner)
            checker.status.value = DownloadStatus.Downloaded
            assertEquals(AppUpdateBanner.Downloaded, awaitItem().banner)
        }
        assertEquals(1, checker.checkCalls)
    }

    @Test
    fun aSecondViewModelDoesNotAskAgain() = runTest {
        AppUpdateViewModel(repository).state.test { awaitItemAfterHidden() }
        AppUpdateViewModel(repository).state.test { assertEquals(AppUpdateBanner.Available("1010"), awaitItemAfterHidden()) }

        assertEquals(1, checker.checkCalls)
    }

    @Test
    fun closingTheUpdateBannerStoresItsVersion() = runTest {
        val viewModel = AppUpdateViewModel(repository)

        viewModel.state.test {
            awaitItemAfterHidden()
            viewModel.onClose()
            assertEquals(AppUpdateBanner.Hidden, awaitItem().banner)
        }
        assertEquals("1010", settings.getStringOrNull(AppUpdateLocalDS.DISMISSED_VERSION))
    }

    @Test
    fun closingTheDownloadedBannerStoresNothing() = runTest {
        checker.result = StoreUpdate("1010", downloaded = true)
        val viewModel = AppUpdateViewModel(repository)

        viewModel.state.test {
            assertEquals(AppUpdateBanner.Downloaded, awaitItemAfterHidden())
            viewModel.onClose()
            assertEquals(AppUpdateBanner.Hidden, awaitItem().banner)
        }
        assertNull(settings.getStringOrNull(AppUpdateLocalDS.DISMISSED_VERSION))
    }

    @Test
    fun updateRestartAndResumeReachTheChecker() = runTest {
        val viewModel = AppUpdateViewModel(repository)
        viewModel.state.test { awaitItemAfterHidden() }

        viewModel.onUpdate()
        viewModel.onRestart()
        viewModel.onResumed()

        assertEquals(listOf(StoreUpdate("1010")), checker.started)
        assertEquals(1, checker.completeCalls)
        assertEquals(1, checker.resumedCalls)
    }

    /** The initial `Hidden` may or may not be seen before the check's answer, depending on timing. */
    private suspend fun ReceiveTurbine<AppUpdateViewModel.UiState>.awaitItemAfterHidden(): AppUpdateBanner {
        var banner = awaitItem().banner
        if (banner == AppUpdateBanner.Hidden) banner = awaitItem().banner
        return banner
    }
}
