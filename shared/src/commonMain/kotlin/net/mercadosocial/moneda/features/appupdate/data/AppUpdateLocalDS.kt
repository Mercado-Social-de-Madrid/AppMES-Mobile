package net.mercadosocial.moneda.features.appupdate.data

import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.coroutines.getStringOrNullFlow
import kotlinx.coroutines.flow.Flow

/**
 * The store version whose update banner the user closed (spec `app-update`, "Dismiss per version"). Local only;
 * the legacy library's `pref_last_version_notified` is dropped, not migrated (inventory §5.1).
 */
@OptIn(ExperimentalSettingsApi::class)
class AppUpdateLocalDS(private val settings: ObservableSettings) {

    companion object {
        const val DISMISSED_VERSION = "app_update_dismissed_version"
    }

    val dismissedVersion: Flow<String?> = settings.getStringOrNullFlow(DISMISSED_VERSION)

    fun setDismissedVersion(version: String) = settings.putString(DISMISSED_VERSION, version)
}
