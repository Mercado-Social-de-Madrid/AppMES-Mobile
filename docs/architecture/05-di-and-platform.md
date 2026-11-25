# 05 — Dependency injection & platform code

## Koin modules (`di.kt`)

```kotlin
data class AppConfig(val isDebug: Boolean)

fun appModule(appConfig: AppConfig) = module {
    single { appConfig }
    single { ApiEndpoint(baseUrl = InstanceConfig.BASE_URL, publicUrl = InstanceConfig.PUBLIC_URL) }   // doc 08, row 14
    single { MapStyle(InstanceConfig.MAP_STYLE_URL) }
    single<Clock> { Clock.System }       // kotlin.time.Clock: "today" for date rules; tests pass a fixed clock
}

val dataModule = module {
    single<Json> {
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            coerceInputValues = true
        }
    }
    singleOf(::SessionHolder)
    singleOf(::DeepLinkHolder)
    single<HttpClient> {
        createHttpClient(
            engine = get(),
            json = get(),
            apiEndpoint = get(),
            sessionHolder = get(),
            contentLanguage = get(),
            appConfig = get(),
        )
    }

    // --- nodes ---
    singleOf(::NodeCacheDS)
    singleOf(::ContentLanguageProvider)
    singleOf(::NodesRemoteDS)
    singleOf(::NodesRepository)

    // --- products ---
    single<ProductsDao> { get<AppDatabase>().productsDao() }
    singleOf(::ProductsRemoteDS)
    singleOf(::ProductsRepository)

    // --- use cases ---
    singleOf(::SyncCacheDS)
    singleOf(::RefreshAllDataUseCase)
    factoryOf(::ChangeNodeUseCase)
}

val viewModelsModule = module {
    viewModelOf(::NavigationViewModel)
    viewModelOf(::ProductsViewModel)
    viewModelOf(::ProductDetailViewModel)
}

expect val platformModule: Module

fun initKoin(appConfig: AppConfig, config: KoinAppDeclaration? = null): KoinApplication =
    startKoin {
        config?.invoke(this)
        modules(appModule(appConfig), dataModule, viewModelsModule, platformModule)
    }
```

- Data sources, repositories and holders are `singleOf(::X)`. ViewModels are `viewModelOf(::X)`.
- Group registrations by feature with a `// --- feature ---` comment, in the same order as `features/`.
- When `di.kt` passes ~300 lines, split `dataModule` into per-feature `val productsModule = module { }`
  declared in `features/<feature>/di.kt` and included in `initKoin`.
- ViewModel runtime parameters: `koinViewModel(parameters = { parametersOf(id) })`, called from the
  feature's navigation entries (doc 04). Koin matches them to the leading constructor parameters.
- Avoid `getKoin().get()` / `by inject()` inside classes. Use constructor injection only. The platform
  entry points (`MainActivity`, `MainViewController.kt`) are the only exception.
- The module graph is checked by a test (doc 06), so a missing binding fails the build, not the app:

```kotlin
// androidHostTest
module { includes(appModule(AppConfig(isDebug = true)), dataModule, viewModelsModule, platformModule) }
    .verify(
        extraTypes = listOf(Context::class),                 // provided by androidContext()
        injections = injectedParameters(                     // values passed explicitly in these lambdas only
            definition<AppConfig>(Boolean::class),
            definition<LegacyDataMigration>(Settings::class),
        ),
    )
```

  Exempt a value passed explicitly to a lambda definition with `injectedParameters(definition<T>(...))`,
  never with a global `extraTypes` entry, which would also hide a missing binding of that type elsewhere.
  `verify` always accepts `String` (e.g. `ApiEndpoint(baseUrl)`).

### Instance configuration

The instance's URLs live in the git-ignored `instance.properties` at the repository root (committed template
`instance.properties.template`): `baseUrl` (the server the app talks to, http(s)), `publicUrl` (the instance's
public site: an https site root with no path, since member links are `<publicUrl>socia/…`, the path the App Link
filter and the scanner expect) and `mapStyleUrl` (U5: an https URL of the entities map's MapLibre style JSON; it
needs no key). Nothing versioned holds a URL, so a fork configures its own.

- `:shared:generateInstanceConfig` reads the file (`providers.fileContents`, configuration-cache safe), checks both
  values and writes `object InstanceConfig { BASE_URL; PUBLIC_URL; MAP_STYLE_URL }` into `build/generated/instanceConfig`, a
  `commonMain` source directory, so Android and iOS compile the same values. A missing file or key, or a malformed
  value, fails the build with a message naming the key, never the value.
- `androidApp/build.gradle.kts` reads the same file and sets `manifestPlaceholders["publicHost"]`, the host of
  `MainActivity`'s `/socia` App Link filter.
- `ApiEndpoint` checks both values again at startup (doc 02), and `MapStyle` (`features/entities/domain`, bound in
  `appModule`) checks the map style (https, a host); the entities ViewModel reads the style from it, never from
  `InstanceConfig`.
- The map library needs nothing in `iosApp`: MapLibre Compose's iOS klibs bundle its static library and link system
  frameworks only (U5; linking is checked on a Mac).
- In a build script, `java.util…` resolves to the `java` extension: import `java.util.Properties` and friends.

### `SessionHolder`

Holds the session values the `HttpClient` needs. It depends only on `SecureStorage`, which avoids the
`HttpClient → AuthRepository → AuthRemoteDS → HttpClient` cycle. It reads the stored token when it is
created, so the very first request after a cold start is already authenticated.

```kotlin
class SessionHolder(private val secureStorage: SecureStorage) {

    companion object {
        const val AUTH_TOKEN = "auth_token"
    }

    private val _authToken = MutableStateFlow(secureStorage.getString(AUTH_TOKEN))
    val authToken: StateFlow<String?> = _authToken.asStateFlow()

    private val _sessionExpired = MutableStateFlow(false)
    val sessionExpired: StateFlow<Boolean> = _sessionExpired.asStateFlow()

    fun setAuthToken(token: String?) {
        if (token == null) secureStorage.remove(AUTH_TOKEN) else secureStorage.putString(AUTH_TOKEN, token)
        _authToken.value = token
        if (token != null) _sessionExpired.value = false
    }

    /** Called by the HttpClient on a 401 to an authenticated request. The API has no refresh tokens. */
    fun onSessionExpired() {
        setAuthToken(null)
        _sessionExpired.value = true
    }
}
```

`AuthRepository` (`features/auth`) calls `setAuthToken` on login and logout, and keeps the account (name,
member id, avatar…) in Settings (`SessionCacheDS`). The token is the source of truth: `AuthRepository.account` is
null without it, whatever Settings hold. `NavigationViewModel` clears an account stored without its token on
start (a backup restore), refreshes the account when logged in, and on `sessionExpired` clears the account and
opens the login screen (doc 04). Every way out (logout, expiry, a node change in `ChangeNodeUseCase`) clears both.
The legacy app keeps the session JSON (with `api_key`) in plain SharedPreferences (`shared_user_data`);
`LegacyDataMigration` moves it into `SecureStorage` and Settings once through `AuthRepository.storeSession`, and
deletes the old value (`custom-specboot/docs/data-model.md`, invariant 4).

---

## Platform code

### Platform services: interface + per-platform implementation

Anything that needs an Android `Context` or an iOS API (secure storage, connectivity, language, opening
maps, app info, update checks, and later scanners, printers and so on) is defined as an **interface in
`commonMain`**, implemented in each platform source set, and bound in `platformModule`. Check first
whether Compose already offers it in common code (e.g. `LocalUriHandler` opens web links).

Links: screens always call `LocalUriHandler.current`. `App()` provides the app's own handler,
`rememberAppUriHandler()` (a composable `expect`, `util/AppUriHandler.kt`): web links open in an in-app browser
(Custom Tabs on Android with `androidx.browser`, `SFSafariViewController` on iOS) and other schemes (`mailto:`)
go to the system. It throws `IllegalArgumentException` when nothing can open the link, like Compose's default;
callers use `tryOpenUri(uri)`, which returns `false` instead, and queue a `UserMessage`. On iOS every non-web
scheme the app opens must be listed in `LSApplicationQueriesSchemes` (`Info.plist`) for `canOpenURL`
(currently `mailto`, `tel`, the maps apps' `om`, `osmandmaps`, `comgooglemaps`, and Apple Mail's `message`). Link builders that are
plain strings (`mailtoUri`, `geoUri`, `openStreetMapUrl`…, `util/MapUris.kt`) live in common code and are
unit-tested; only the launching is per platform.

```kotlin
// commonMain/util/SecureStorage.kt
/** Encrypted key-value storage for secrets (session token, member-card credentials). */
interface SecureStorage {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

// commonMain/util/ConnectivityChecker.kt
interface ConnectivityChecker {
    /** For UI only (offline banner, retry when back online). Never used to gate requests. */
    val isOnline: Flow<Boolean>
}

// commonMain/util/LanguageProvider.kt
interface LanguageProvider {
    /** The app's current language code: "es" or "eu". `ContentLanguageProvider` (doc 02) applies the node's fallback. */
    fun currentLanguage(): String
    /** Makes it the app language and stores it (U16); read back at once. Main thread. */
    fun setLanguage(language: String)
}
```

Implementations:

| Interface | Android (`X.android.kt`) | iOS (`X.ios.kt`) |
|---|---|---|
| `SecureStorage` | `AndroidSecureStorage(context)`: AES-GCM key in the Android Keystore, ciphertext in a dedicated SharedPreferences file. If a value cannot be decrypted (e.g. after a restore to another device), it is deleted and `null` is returned, which simply means "log in again". | `IosSecureStorage`: wraps `KeychainSettings` from multiplatform-settings. |
| `ConnectivityChecker` | `AndroidConnectivityChecker(context)`: `callbackFlow` over `ConnectivityManager.registerDefaultNetworkCallback` | `IosConnectivityChecker`: `callbackFlow` over `NWPathMonitor` |
| `LanguageProvider` | `AndroidLanguageProvider(context)`: per-app locale, else the system's (`Resources.getSystem()`), through the common `resolveAppLanguage` (unsupported → `es`; the legacy `LangUtils` gave `es` with no per-app locale). Android 13+: read and set through `LocaleManager` (AppCompat's getter is empty and its setter does nothing without a live `AppCompatActivity`); below 13: AppCompat, whose `autoStoreLocales` file (the legacy app's too) `MainActivity`, an `AppCompatActivity`, reads back | `IosLanguageProvider`: first entry of the `AppleLanguages` user default (read back at once after a write; `NSLocale.preferredLanguages` as the fallback); `setLanguage` writes the app's `AppleLanguages` (as iOS Settings' per-app language) and updates its iOS-only `language` flow, which `MainViewController` observes |
| `AppInfo` | `AndroidAppInfo(context)`: `versionName` and `PackageInfoCompat.getLongVersionCode` from the package manager | `IosAppInfo`: `CFBundleShortVersionString` / `CFBundleVersion` |
| `MapLauncher` | `AndroidMapLauncher(context)`: `ACTION_VIEW` on a `geo:` link (every maps app is offered, the default respected); `false` on `ActivityNotFoundException`, and the caller opens `openStreetMapUrl` in the in-app browser. No `<queries>` entry: it does not resolve a handler first | `IosMapLauncher`: an action sheet with Apple Maps plus Organic Maps / OsmAnd / Google Maps when `canOpenURL` finds them (schemes in `LSApplicationQueriesSchemes`); anchored to the top view controller's view for iPad |
| `MailAppLauncher` | `AndroidMailAppLauncher(context)`: `ACTION_MAIN` + `CATEGORY_APP_EMAIL` (the mail app's inbox, after a password reset); `false` on `ActivityNotFoundException`, and the caller shows "no app can open the link". No `<queries>` entry | `IosMailAppLauncher`: `message://` (Apple Mail) after `canOpenURL` (`message` in `LSApplicationQueriesSchemes`) |
| `AppUpdateChecker` (`features/appupdate/domain`; implementations in its `data`, U18) | `AndroidAppUpdateChecker(appUpdateManager, activityHolder, installerSource, context)`: Play in-app updates, only for installs from Play (`InstallerSource`); one `requestAppUpdateInfo()` per check; the flow from the common `chooseUpdateFlow` started with `startUpdateFlow` on the `CurrentActivityHolder`'s activity, the `market://` page when Play allows none; `downloadStatus` from an `InstallStateUpdatedListener` registered once. `platformModule` binds `AppUpdateManagerFactory.create`, device tests pass a `FakeAppUpdateManager` | `IosAppUpdateChecker(remoteDS, appInfo)`: the App Store lookup (`AppStoreLookupRemoteDS` over `createAppStoreHttpClient`, a plain client sharing the engine, without the API client's plugins) for the bundle id in the device's region, `isUpdateAvailable` (versions part by part, the minimum iOS), `openURL(trackViewUrl)`; no download (`DownloadStatus.None`) |
| `ImageProcessor` (`features/profile/domain`) | `AndroidImageProcessor`: EXIF orientation (`android.media.ExifInterface`), a subsampled decode (`inSampleSize`), scale, `Matrix` turn and flips, JPEG 100 | `IosImageProcessor`: `UIImage` (already oriented) drawn into a `UIGraphicsImageRenderer` at the target size, `UIImageJPEGRepresentation(…, 1.0)`. Both take the size from the common `profileImageSize` rule, so it is tested once on the JVM |

The secure-storage SharedPreferences file is excluded from Android backups
(`dataExtractionRules` / `fullBackupContent` in the manifest), because Keystore keys are never backed up.

```kotlin
// androidMain/di.android.kt
actual val platformModule = module {
    single<AppDatabase> { getAppDatabase(getDatabaseBuilder(context = get())) }
    single<HttpClientEngine> { OkHttp.create() }
    single<ObservableSettings> {
        SharedPreferencesSettings(androidContext().getSharedPreferences(SETTINGS_FILE_NAME, Context.MODE_PRIVATE))
    }
    single<SecureStorage> { AndroidSecureStorage(androidContext()) }
    single<ConnectivityChecker> { AndroidConnectivityChecker(androidContext()) }
    single<LanguageProvider> { AndroidLanguageProvider(androidContext()) }
    single<AppInfo> { AndroidAppInfo(androidContext()) }
    single<MapLauncher> { AndroidMapLauncher(androidContext()) }
    single<MailAppLauncher> { AndroidMailAppLauncher(androidContext()) }
    single<ImageProcessor> { AndroidImageProcessor() }
    singleOf(::CurrentActivityHolder)                               // registered by MesApp (U18)
    single<AppUpdateManager> { AppUpdateManagerFactory.create(androidContext()) }
    single<AppUpdateChecker> { AndroidAppUpdateChecker(get(), get(), packageManagerInstallerSource(androidContext()), androidContext()) }
}

// iosMain/di.ios.kt
actual val platformModule = module {
    single<AppDatabase> { getAppDatabase(getDatabaseBuilder()) }
    single<HttpClientEngine> { Darwin.create() }
    single<ObservableSettings> { NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults) }
    single<SecureStorage> { IosSecureStorage() }
    single<ConnectivityChecker> { IosConnectivityChecker() }
    single { IosLanguageProvider() } bind LanguageProvider::class     // MainViewController observes its language
    single<AppInfo> { IosAppInfo() }
    single<MapLauncher> { IosMapLauncher() }
    single<MailAppLauncher> { IosMailAppLauncher() }
    single<ImageProcessor> { IosImageProcessor() }
    single { AppStoreLookupRemoteDS(createAppStoreHttpClient(engine = get(), json = get())) }   // its own plain client
    single<AppUpdateChecker> { IosAppUpdateChecker(remoteDS = get(), appInfo = get()) }
}
```

- File naming: `X.kt` in common, `X.android.kt` / `X.ios.kt` for implementations.
- Implementation naming: `Android<X>` / `Ios<X>`.
- Services that need the current `Activity` (in-app updates, permission dialogs) take it from
  `CurrentActivityHolder` (`androidMain/util`, U18): `Application.ActivityLifecycleCallbacks` registered by `MesApp`,
  keeping a weak reference to the last resumed `ComponentActivity` (plain `Activity`s such as Play's dialog wrapper
  are ignored) and forgetting it when destroyed. Without an activity the service does nothing and logs a warning. Or
  they use a library that handles it (moko-permissions).
- **Runtime permissions** (U9): moko-permissions in the screen, the decisions in the ViewModel. The screen creates
  the controller (`rememberPermissionsControllerFactory`, `BindEffect`), reads the state when the user acts and passes
  it to the ViewModel (`ProfileViewModel.onChangeImageClick(CameraPermission)`); the ViewModel answers with a
  `UiAction` (ask, open the gallery…) or a dialog (the explanation after a refusal), and the screen reports the
  system's answer back. Android cannot tell "never asked" from "refused for good" (`NotGranted`): treat it as "ask";
  a permanently refused request fails at once (`DeniedAlwaysException`) without a prompt. Every branch is a plain
  ViewModel test.
- A feature's own platform service lives in its feature (`features/profile/domain/ImageProcessor.kt`,
  `ImageProcessor.android.kt` / `.ios.kt`), bound in both `platformModule`s like the app-wide ones.

### A library with a common API: push notifications (U17)

When a platform library already exposes a common Kotlin API (KMPNotifier), the domain interface (`PushService`) is
implemented once in `commonMain` (`features/push/data/KmpNotifierPushService`), bound in `dataModule`, and only the
library's **initialisation** is per platform, run by the entry points: `AndroidPushSetup` (androidMain, bound in the
Android `platformModule`, started by `MesApp`: the notification channel, then `KMPNotifier.initialize`, then the
service's listeners) and `initPush()` (iosMain, called from the Swift `AppDelegate`). The implementation must fail
softly before initialisation (tests and iOS run without it). Its events go to a holder (`PushEventsHolder`, like
`DeepLinkHolder`) consumed by `NavigationViewModel` with compare-and-clear. Work that must never block a sync and may
wait a long time offline (Firebase topic calls) runs in an injected app-wide `CoroutineScope`
(`SupervisorJob() + Dispatchers.Default`, a lambda definition exempted in `KoinGraphTest` with
`definition<PushTopicsSync>(CoroutineScope::class)`), one call at a time behind a `Mutex`.

### When `expect`/`actual` is still used

- `expect object AppDatabaseConstructor`, because Room generates the actuals.
- `expect val platformModule`.
- `expect fun getPlatform(): Platform`.
- **Composable** platform functions, e.g. `@Composable expect fun AppBackHandler(enabled: Boolean, onBack: () -> Unit)`,
  `@Composable expect fun rememberAppUriHandler(): UriHandler` (it needs the current `Context` / view
  controller), or platform-specific composables such as a map view. (A common back-handling API from
  `navigationevent-compose` may replace `AppBackHandler` later; it is kept for now.)

Don't use `expect object` with a `lateinit` Context that is initialized from `Application` (see doc 08).

---

## Entry points

Logging uses Kermit. Debug builds log from `Debug` up; release builds log only warnings and errors.

### Android (`:androidApp`)

```kotlin
class MesApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        Logger.setMinSeverity(if (isDebug) Severity.Debug else Severity.Warn)
        val koin = initKoin(AppConfig(isDebug = isDebug)) {
            androidLogger(if (isDebug) Level.DEBUG else Level.ERROR)
            androidContext(this@MesApp)
        }.koin
        koin.get<LegacyDataMigration>().migrate()      // before any screen reads migrated values
        koin.get<CurrentActivityHolder>().register(this)   // the Activity for Play's in-app update flows (U18)
        koin.get<AndroidPushSetup>().start(R.drawable.ic_notification, R.color.notification_color)   // push (U17)
        // optional: Measure.init(...)
    }
}

class MainActivity : AppCompatActivity() {               // AppCompat applies the per-app language below 13 (U16)

    private val deepLinkHolder: DeepLinkHolder by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {                                       // not again on rotation
            intent?.dataString?.let(deepLinkHolder::onDeepLink)
            KMPNotifier.onCreateOrOnNewIntent(intent)                          // a tapped notification (U17)
        }
        setContent { App() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.dataString?.let(deepLinkHolder::onDeepLink)
        KMPNotifier.onCreateOrOnNewIntent(intent)
    }
}
```

### Legacy data migration (Android)

The KMP Android app installs as an update of the legacy Java app (same `applicationId`). Legacy values
live in the default SharedPreferences (`<package>_preferences`). `migration/LegacyDataMigration`
(androidMain, bound in `platformModule` over a `SharedPreferencesSettings` of that file) migrates them
once from `MesApp`, before the UI starts, and removes each migrated key. It currently handles
`current_node`; each feature that replaces a legacy key adds its own step there and documents it
(`custom-specboot/docs/data-model.md`, invariant 4).

### iOS (`iosMain/MainViewController.kt`)

```kotlin
fun MainViewController() = ComposeUIViewController {
    // An in-app language change rebuilds the composition, so the resources are read in the new language (U16).
    // ViewModels live in the view controller's store, outside `key`, so NavigationViewModel's sync survives.
    val languageProvider = remember { KoinPlatform.getKoin().get<IosLanguageProvider>() }
    val language by languageProvider.language.collectAsState()
    key(language) { App() }
}

@OptIn(ExperimentalNativeApi::class)
fun initKoinIos() {                                   // called once from iOSApp.swift init()
    val isDebug = kotlin.native.Platform.isDebugBinary   // qualified: the template's own `Platform` interface shadows it
    Logger.setMinSeverity(if (isDebug) Severity.Debug else Severity.Warn)
    initKoin(AppConfig(isDebug = isDebug))
}

fun handleDeepLink(url: String) {                     // called from SwiftUI .onOpenURL
    KoinPlatform.getKoin().get<DeepLinkHolder>().onDeepLink(url)
}
```

Kermit and Koin are initialized in `initKoinIos()`, never inside the composable lambda. Swift:

```swift
@main
struct iOSApp: App {
    init() { MainViewControllerKt.initKoinIos() }
    var body: some Scene {
        WindowGroup {
            ContentView().onOpenURL { url in MainViewControllerKt.handleDeepLink(url: url.absoluteString) }
        }
    }
}
```

`MainActivity` uses `android:launchMode="singleTop"` so a link opened while the app runs arrives in
`onNewIntent`. On Linux the iOS sources compile (`compileKotlinIos*`), but linking the framework and
running iOS tests need macOS/Xcode.
