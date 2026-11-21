package net.mercadosocial.moneda.util

import platform.Foundation.NSBundle

class IosAppInfo : AppInfo {

    private val info = NSBundle.mainBundle.infoDictionary

    override val versionName: String = info?.get("CFBundleShortVersionString") as? String ?: ""
    override val versionCode: Long = (info?.get("CFBundleVersion") as? String)?.toLongOrNull() ?: 0
}
