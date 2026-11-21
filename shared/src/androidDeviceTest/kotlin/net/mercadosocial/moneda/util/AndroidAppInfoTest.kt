package net.mercadosocial.moneda.util

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.runner.RunWith
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Runs on a device: the package manager is not available on the JVM. */
@RunWith(AndroidJUnit4::class)
class AndroidAppInfoTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun versionComesFromThePackageManager() {
        @Suppress("DEPRECATION")
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)

        val appInfo = AndroidAppInfo(context)

        assertEquals(packageInfo.versionName.orEmpty(), appInfo.versionName)
        assertEquals(PackageInfoCompat.getLongVersionCode(packageInfo), appInfo.versionCode)
        assertTrue(appInfo.versionCode >= 0)
    }
}
