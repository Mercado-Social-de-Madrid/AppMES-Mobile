package net.mercadosocial.moneda.util

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat

class AndroidAppInfo(context: Context) : AppInfo {

    private val packageInfo: PackageInfo = context.packageManager.let { pm ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION") pm.getPackageInfo(context.packageName, 0)
        }
    }

    override val versionName: String = packageInfo.versionName.orEmpty()
    override val versionCode: Long = PackageInfoCompat.getLongVersionCode(packageInfo)
}
