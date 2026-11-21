package net.mercadosocial.moneda.util

/** The installed app's version, as the stores know it. */
interface AppInfo {
    /** Shown to users, e.g. "5.0.0". */
    val versionName: String
    /** Monotonic build number (Android `versionCode`, iOS `CFBundleVersion`), 0 when unknown. */
    val versionCode: Long
}
