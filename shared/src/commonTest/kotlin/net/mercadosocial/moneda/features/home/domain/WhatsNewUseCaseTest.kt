package net.mercadosocial.moneda.features.home.domain

import com.russhwolf.settings.MapSettings
import net.mercadosocial.moneda.features.home.data.WhatsNewCacheDS
import net.mercadosocial.moneda.testutil.FakeAppInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WhatsNewUseCaseTest {

    private val settings = MapSettings()
    private val notedVersions = listOf(1002L, 474L)
    private fun useCase(versionCode: Long) = WhatsNewUseCase(WhatsNewCacheDS(settings), FakeAppInfo(versionCode = versionCode))

    @Test
    fun aVersionWithNotesIsPendingUntilMarkedSeen() {
        val useCase = useCase(versionCode = 1002)

        assertEquals(1002L, useCase.pendingVersion(notedVersions))
        useCase.markSeen(1002)
        assertNull(useCase.pendingVersion(notedVersions))
        assertNull(useCase(versionCode = 1002).pendingVersion(notedVersions))   // stored, not in memory
    }

    @Test
    fun aVersionWithoutNotesIsNeverPending() {
        assertNull(useCase(versionCode = 1003).pendingVersion(notedVersions))
    }

    @Test
    fun notesOfAnOlderVersionAreNotShownAgainAfterANewerOneWasSeen() {
        useCase(versionCode = 1002).markSeen(1002)

        assertNull(useCase(versionCode = 474).pendingVersion(notedVersions))
    }

    @Test
    fun theNextVersionWithNotesIsPendingAgain() {
        useCase(versionCode = 474).markSeen(474)

        assertEquals(1002L, useCase(versionCode = 1002).pendingVersion(notedVersions))
    }
}
