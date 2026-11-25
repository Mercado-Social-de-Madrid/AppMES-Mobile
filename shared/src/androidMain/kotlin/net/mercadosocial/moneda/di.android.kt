package net.mercadosocial.moneda

import android.content.Context
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import net.mercadosocial.moneda.features.appupdate.data.AndroidAppUpdateChecker
import net.mercadosocial.moneda.features.appupdate.data.packageManagerInstallerSource
import net.mercadosocial.moneda.features.appupdate.domain.AppUpdateChecker
import net.mercadosocial.moneda.util.CurrentActivityHolder
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.SharedPreferencesSettings
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import net.mercadosocial.moneda.database.AppDatabase
import net.mercadosocial.moneda.database.getAppDatabase
import net.mercadosocial.moneda.database.getDatabaseBuilder
import net.mercadosocial.moneda.migration.LegacyDataMigration
import net.mercadosocial.moneda.util.AndroidLanguageProvider
import net.mercadosocial.moneda.util.AndroidSecureStorage
import net.mercadosocial.moneda.util.AndroidAppInfo
import net.mercadosocial.moneda.util.AppInfo
import net.mercadosocial.moneda.util.AndroidMapLauncher
import net.mercadosocial.moneda.util.LanguageProvider
import net.mercadosocial.moneda.util.MailAppLauncher
import net.mercadosocial.moneda.util.MapLauncher
import net.mercadosocial.moneda.util.AndroidMailAppLauncher
import net.mercadosocial.moneda.util.SecureStorage
import org.koin.android.ext.koin.androidContext
import net.mercadosocial.moneda.features.profile.domain.AndroidImageProcessor
import net.mercadosocial.moneda.features.profile.domain.ImageProcessor
import net.mercadosocial.moneda.features.push.data.AndroidPushSetup
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

const val SETTINGS_FILE_NAME = "mes_settings"

actual val platformModule: Module = module {
    single<AppDatabase> { getAppDatabase(getDatabaseBuilder(context = androidContext())) }
    single<HttpClientEngine> { OkHttp.create() }
    single<ObservableSettings> {
        SharedPreferencesSettings(androidContext().getSharedPreferences(SETTINGS_FILE_NAME, Context.MODE_PRIVATE))
    }
    single<SecureStorage> { AndroidSecureStorage(androidContext()) }
    single<LanguageProvider> { AndroidLanguageProvider(androidContext()) }
    single<AppInfo> { AndroidAppInfo(androidContext()) }
    single<MapLauncher> { AndroidMapLauncher(androidContext()) }
    single<MailAppLauncher> { AndroidMailAppLauncher(androidContext()) }
    single<ImageProcessor> { AndroidImageProcessor() }
    // In-app updates (U18): MesApp registers the holder; device tests pass a FakeAppUpdateManager to the checker.
    singleOf(::CurrentActivityHolder)
    single<AppUpdateManager> { AppUpdateManagerFactory.create(androidContext()) }
    single<AppUpdateChecker> {
        AndroidAppUpdateChecker(
            appUpdateManager = get(),
            activityHolder = get(),
            installerSource = packageManagerInstallerSource(androidContext()),
            context = androidContext(),
        )
    }
    // Push notifications (U17): run by MesApp after Koin, with the app's notification icon and colour.
    single { AndroidPushSetup(context = androidContext(), pushService = get(), appConfig = get()) }
    single {
        val legacyPrefsName = "${androidContext().packageName}_preferences"   // legacy default SharedPreferences
        LegacyDataMigration(
            legacyPrefs = SharedPreferencesSettings(androidContext().getSharedPreferences(legacyPrefsName, Context.MODE_PRIVATE)),
            nodeCacheDS = get(),
            json = get(),
            apiEndpoint = get(),
            authRepository = get(),
            memberCardLocalDS = get(),
            onboardingLocalDS = get(),
        )
    }
}
