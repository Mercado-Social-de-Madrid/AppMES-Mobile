package net.mercadosocial.moneda.features.home.domain

import net.mercadosocial.moneda.features.home.data.WhatsNewCacheDS
import net.mercadosocial.moneda.util.AppInfo

/**
 * Decides whether the installed version's notes are shown after an update (legacy `VersionChangesUtil`):
 * only when this version has notes and no notes of this or a later version were shown on this device.
 */
class WhatsNewUseCase(
    private val cacheDS: WhatsNewCacheDS,
    private val appInfo: AppInfo,
) {
    /** The installed version code if its notes are pending, else null. */
    fun pendingVersion(notedVersionCodes: Collection<Long>): Long? =
        appInfo.versionCode.takeIf { it in notedVersionCodes && it > cacheDS.getSeenVersionCode() }

    fun markSeen(versionCode: Long) = cacheDS.setSeenVersionCode(versionCode)
}
