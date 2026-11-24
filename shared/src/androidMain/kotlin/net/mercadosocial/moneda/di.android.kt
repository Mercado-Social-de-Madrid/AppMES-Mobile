package net.mercadosocial.moneda

import android.content.Context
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
import org.koin.core.module.Module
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
