package net.mercadosocial.moneda

import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.ObservableSettings
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import net.mercadosocial.moneda.features.appupdate.data.AppStoreLookupRemoteDS
import net.mercadosocial.moneda.features.appupdate.data.IosAppUpdateChecker
import net.mercadosocial.moneda.features.appupdate.data.createAppStoreHttpClient
import net.mercadosocial.moneda.features.appupdate.domain.AppUpdateChecker
import net.mercadosocial.moneda.database.AppDatabase
import net.mercadosocial.moneda.database.getAppDatabase
import net.mercadosocial.moneda.database.getDatabaseBuilder
import net.mercadosocial.moneda.util.IosLanguageProvider
import net.mercadosocial.moneda.util.IosSecureStorage
import net.mercadosocial.moneda.util.IosAppInfo
import net.mercadosocial.moneda.util.AppInfo
import net.mercadosocial.moneda.util.IosMapLauncher
import net.mercadosocial.moneda.util.LanguageProvider
import net.mercadosocial.moneda.util.MailAppLauncher
import net.mercadosocial.moneda.util.MapLauncher
import net.mercadosocial.moneda.util.IosMailAppLauncher
import net.mercadosocial.moneda.util.SecureStorage
import net.mercadosocial.moneda.features.profile.domain.IosImageProcessor
import net.mercadosocial.moneda.features.profile.domain.ImageProcessor
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults

actual val platformModule: Module = module {
    single<AppDatabase> { getAppDatabase(getDatabaseBuilder()) }
    single<HttpClientEngine> { Darwin.create() }
    single<ObservableSettings> { NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults) }
    single<SecureStorage> { IosSecureStorage() }
    single { IosLanguageProvider() } bind LanguageProvider::class     // MainViewController observes its language
    single<AppInfo> { IosAppInfo() }
    single<MapLauncher> { IosMapLauncher() }
    single<MailAppLauncher> { IosMailAppLauncher() }
    single<ImageProcessor> { IosImageProcessor() }
    // In-app updates (U18): the App Store lookup over its own plain client (no MES API plugins), sharing the engine.
    single { AppStoreLookupRemoteDS(createAppStoreHttpClient(engine = get(), json = get())) }
    single<AppUpdateChecker> { IosAppUpdateChecker(remoteDS = get(), appInfo = get()) }
}
