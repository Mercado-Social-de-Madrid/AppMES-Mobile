package net.mercadosocial.moneda.features.onboarding.data

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OnboardingLocalDSTest {

    @Test
    fun notCompletedUntilMarked() {
        val settings = MapSettings()
        val localDS = OnboardingLocalDS(settings)
        assertFalse(localDS.isCompleted())

        localDS.setCompleted()
        assertTrue(localDS.isCompleted())
        assertTrue(OnboardingLocalDS(settings).isCompleted())                    // kept in Settings
        assertTrue(settings.getBoolean(OnboardingLocalDS.COMPLETED, false))
    }
}
