package net.mercadosocial.moneda.features.appupdate.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Spec `app-update`, "iOS update availability". Festiverso dropped the dots, so it took 2.0 (20) for older than 1.9.9 (199). */
class StoreVersionsTest {

    @Test
    fun aNewerMajorVersionWinsOverMoreParts() {
        assertTrue(compareVersions("2.0", "1.9.9") > 0)
        assertTrue(compareVersions("1.9.9", "2.0") < 0)
    }

    @Test
    fun aMissingPartCountsAsZero() {
        assertEquals(0, compareVersions("2.0", "2.0.0"))
        assertEquals(0, compareVersions("2", "2.0.0.0"))
    }

    @Test
    fun partsCompareAsNumbersNotText() {
        assertTrue(compareVersions("1.10", "1.9") > 0)
        assertTrue(compareVersions("2026.11.17", "2026.2.3") > 0)
    }

    @Test
    fun aNonNumericPartSortsAsZero() {
        assertEquals(0, compareVersions("1.beta", "1.0"))
        assertTrue(compareVersions("1.1", "1.x") > 0)
        assertEquals(0, compareVersions("", "0"))
        assertEquals(0, compareVersions(" 2.0 ", "2.0"))
    }

    private val release = AppStoreRelease(version = "2.0", storeUrl = "https://apps.apple.com/app/id1", minimumOsVersion = "15.0")

    @Test
    fun anUpdateIsAvailableForANewerStoreVersion() {
        assertTrue(isUpdateAvailable(release, installedVersion = "1.9.9", osVersion = "17.2"))
    }

    @Test
    fun noUpdateForTheSameVersion() {
        assertFalse(isUpdateAvailable(release, installedVersion = "2.0.0", osVersion = "17.2"))
        assertFalse(isUpdateAvailable(release, installedVersion = "2.1", osVersion = "17.2"))
    }

    @Test
    fun noUpdateWhenTheStoreVersionNeedsANewerIos() {
        assertFalse(isUpdateAvailable(release, installedVersion = "1.0", osVersion = "14.8.1"))
        assertTrue(isUpdateAvailable(release, installedVersion = "1.0", osVersion = "15"))           // exactly the minimum
        assertTrue(isUpdateAvailable(release.copy(minimumOsVersion = null), installedVersion = "1.0", osVersion = "9"))
    }

    @Test
    fun noUpdateWithoutAStoreResult() {
        assertFalse(isUpdateAvailable(null, installedVersion = "1.0", osVersion = "17.2"))
    }
}
