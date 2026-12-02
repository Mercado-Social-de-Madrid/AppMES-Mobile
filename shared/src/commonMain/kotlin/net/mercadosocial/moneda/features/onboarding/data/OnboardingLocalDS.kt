package net.mercadosocial.moneda.features.onboarding.data

import com.russhwolf.settings.ObservableSettings

/**
 * Whether the first-launch onboarding was completed on this device (spec `onboarding`; legacy
 * `shared_intro_seen_3`, migrated by `LegacyDataMigration` on Android).
 */
class OnboardingLocalDS(private val settings: ObservableSettings) {
    companion object {
        const val COMPLETED = "onboarding_completed"
    }

    fun isCompleted(): Boolean = settings.getBoolean(COMPLETED, false)

    fun setCompleted() = settings.putBoolean(COMPLETED, true)
}
