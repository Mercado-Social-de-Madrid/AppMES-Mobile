package net.mercadosocial.moneda.features.appupdate.data

import app.cash.turbine.test
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppUpdateLocalDSTest {

    @Test
    fun theDismissedVersionIsObservedAndKept() = runTest {
        val settings = MapSettings()
        val localDS = AppUpdateLocalDS(settings)

        localDS.dismissedVersion.test {
            assertNull(awaitItem())
            localDS.setDismissedVersion("1010")
            assertEquals("1010", awaitItem())
            localDS.setDismissedVersion("1011")
            assertEquals("1011", awaitItem())
        }
        assertEquals("1011", settings.getStringOrNull(AppUpdateLocalDS.DISMISSED_VERSION))
    }
}
