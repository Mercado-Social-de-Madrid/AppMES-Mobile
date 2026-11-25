package net.mercadosocial.moneda.features.appupdate.data

import android.app.Application
import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.ComponentActivity
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.tasks.Task
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.appupdate.testing.FakeAppUpdateManager
import com.google.android.play.core.install.model.AppUpdateType
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.appupdate.domain.DownloadStatus
import net.mercadosocial.moneda.features.appupdate.domain.StoreUpdate
import net.mercadosocial.moneda.util.CurrentActivityHolder
import org.junit.runner.RunWith
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The Play side of spec `app-update` with Play's own `FakeAppUpdateManager` (design D7): the real dialogs need a
 * Play release on the internal testing track (plan, Phase 2). The installer is injected: under instrumentation it is
 * null, as for an adb install.
 */
@RunWith(AndroidJUnit4::class)
class AndroidAppUpdateCheckerTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val application = context.applicationContext as Application
    private val fake = FakeAppUpdateManager(context)
    private val holder = CurrentActivityHolder().also { it.register(application) }
    private var scenario: ActivityScenario<ComponentActivity>? = null
    private var monitor: Instrumentation.ActivityMonitor? = null

    private fun checker(
        installer: String? = AndroidAppUpdateChecker.PLAY_STORE_PACKAGE,
        manager: AppUpdateManager = fake,
    ) = AndroidAppUpdateChecker(
        appUpdateManager = manager,
        activityHolder = holder,
        installerSource = { installer },
        context = context,
    )

    /** `startUpdateFlow` needs an activity, as `MainActivity` in the app. */
    private fun launchActivity() {
        scenario = ActivityScenario.launch(ComponentActivity::class.java)
    }

    /** Fake listeners and task callbacks run on the main thread. */
    private fun idle() = instrumentation.waitForIdleSync()

    @AfterTest
    fun tearDown() {
        scenario?.close()
        monitor?.let(instrumentation::removeMonitor)
        application.unregisterActivityLifecycleCallbacks(holder)
    }

    @Test
    fun anAvailableUpdateIsReportedWithItsVersionCode() = runTest {
        fake.setUpdateAvailable(1010)

        assertEquals(StoreUpdate("1010"), checker().check())
    }

    @Test
    fun noUpdateIsNull() = runTest {
        fake.setUpdateNotAvailable()

        assertNull(checker().check())
    }

    @Test
    fun anInstallNotFromPlayIsNeverChecked() = runTest {
        fake.setUpdateAvailable(1010)

        assertNull(checker(installer = null).check())
        assertNull(checker(installer = "com.example.otherstore").check())
    }

    @Test
    fun aHighPriorityReleaseStartsTheImmediateFlow() = runTest {
        launchActivity()
        fake.setUpdateAvailable(1010)
        fake.setUpdatePriority(4)
        val checker = checker()

        checker.startUpdate(checker.check()!!)
        idle()

        assertTrue(fake.isImmediateFlowVisible)
        assertFalse(fake.isConfirmationDialogVisible)
    }

    @Test
    fun aNormalReleaseStartsTheFlexibleFlow() = runTest {
        launchActivity()
        fake.setUpdateAvailable(1010)
        val checker = checker()

        checker.startUpdate(checker.check()!!)
        idle()

        assertTrue(fake.isConfirmationDialogVisible)
        assertFalse(fake.isImmediateFlowVisible)
    }

    @Test
    fun withoutTheFlexibleFlowTheImmediateOneStarts() = runTest {
        launchActivity()
        fake.setUpdateAvailable(1010, AppUpdateType.IMMEDIATE)
        val checker = checker()

        checker.startUpdate(checker.check()!!)
        idle()

        assertTrue(fake.isImmediateFlowVisible)
    }

    @Test
    fun withNeitherFlowTheStorePageOpens() = runTest {
        val storeIntents = IntentFilter(Intent.ACTION_VIEW).apply { addDataScheme("market") }
        val monitor = instrumentation.addMonitor(storeIntents, null, true).also { monitor = it }   // blocks the launch
        fake.setUpdateAvailable(1010, NO_FLOW_ALLOWED)
        val checker = checker()

        checker.startUpdate(checker.check()!!)
        idle()

        assertEquals(1, monitor.hits)
        assertFalse(fake.isConfirmationDialogVisible)
        assertFalse(fake.isImmediateFlowVisible)
    }

    @Test
    fun aSecondTapStartsTheFlowAgain() = runTest {
        launchActivity()
        fake.setUpdateAvailable(1010)
        val checker = checker()
        val update = checker.check()!!
        checker.startUpdate(update)
        idle()
        fake.userRejectsUpdate()                                    // "Consent declined": the banner stays
        idle()
        assertFalse(fake.isConfirmationDialogVisible)

        checker.startUpdate(update)                                 // a fresh AppUpdateInfo is asked for
        idle()

        assertTrue(fake.isConfirmationDialogVisible)
    }

    @Test
    fun theFlexibleDownloadIsFollowedAndCompleted() = runTest {
        launchActivity()
        fake.setUpdateAvailable(1010)
        val checker = checker()
        checker.startUpdate(checker.check()!!)
        idle()

        fake.userAcceptsUpdate()
        fake.downloadStarts()
        idle()
        assertEquals(DownloadStatus.Downloading, checker.downloadStatus.value)

        fake.downloadCompletes()
        idle()
        assertEquals(DownloadStatus.Downloaded, checker.downloadStatus.value)
        assertEquals(StoreUpdate("1010", downloaded = true), checker.check())    // as on the next start

        checker.completeUpdate()
        idle()
        assertTrue(fake.isInstallSplashScreenVisible)
    }

    @Test
    fun aFailedDownloadIsReported() = runTest {
        launchActivity()
        fake.setUpdateAvailable(1010)
        val checker = checker()
        checker.startUpdate(checker.check()!!)
        idle()
        fake.userAcceptsUpdate()
        fake.downloadStarts()
        idle()

        fake.downloadFails()
        idle()

        assertEquals(DownloadStatus.Failed, checker.downloadStatus.value)
    }

    /** Spec "Android interrupted immediate update": the immediate flow is started again on resume (legacy `ON_RESUME`). */
    @Test
    fun anInterruptedImmediateUpdateResumes() = runTest {
        launchActivity()
        fake.setUpdateAvailable(1010)
        fake.setUpdatePriority(4)
        val manager = CountingAppUpdateManager(fake)
        val checker = checker(manager = manager)
        checker.startUpdate(checker.check()!!)
        idle()
        fake.userAcceptsUpdate()                                   // in progress: Play reports DEVELOPER_TRIGGERED_…
        idle()
        assertEquals(listOf(AppUpdateType.IMMEDIATE), manager.startedTypes)

        checker.onResumed()                                        // back from leaving the full-screen flow
        idle()

        assertEquals(listOf(AppUpdateType.IMMEDIATE, AppUpdateType.IMMEDIATE), manager.startedTypes)
    }

    @Test
    fun resumingWithoutAnImmediateUpdateDoesNothing() = runTest {
        launchActivity()
        fake.setUpdateAvailable(1010)
        val manager = CountingAppUpdateManager(fake)
        val checker = checker(manager = manager)
        checker.check()

        checker.onResumed()
        idle()

        assertEquals(emptyList(), manager.startedTypes)
    }

    private companion object {
        /** An update type Play does not have: the fake then allows neither the flexible nor the immediate flow. */
        const val NO_FLOW_ALLOWED = 99
    }
}

/** The fake, recording the type of every flow started (its own `startUpdateFlow` is final). */
private class CountingAppUpdateManager(private val fake: FakeAppUpdateManager) : AppUpdateManager by fake {
    val startedTypes = mutableListOf<Int>()

    override fun startUpdateFlow(info: AppUpdateInfo, activity: android.app.Activity, options: AppUpdateOptions): Task<Int> {
        startedTypes += options.appUpdateType()
        return fake.startUpdateFlow(info, activity, options)
    }
}
