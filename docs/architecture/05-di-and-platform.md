# 05 — Dependency injection & platform code

## Koin modules (`di.kt`)

```kotlin
data class AppConfig(val isDebug: Boolean)

fun appModule(appConfig: AppConfig) = module {
    single { appConfig }
    single { ApiEndpoint(baseUrl = InstanceConfig.BASE_URL) }          // doc 08, row 14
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

fun initKoin(appConfig: AppConfig, config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(appModule(appConfig), dataModule, viewModelsModule, platformModule)
    }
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
- The module graph is checked by a test (doc 06), so a missing binding fails the build, not the app.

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

`AuthRepository` calls `setAuthToken` on login and logout. `NavigationViewModel` observes
`sessionExpired` (doc 04). The legacy app keeps the session JSON (with `api_key`) in plain
SharedPreferences (`shared_user_data`); the auth feature migrates the key into `SecureStorage` once and
deletes the old value (`custom-specboot/docs/data-model.md`, invariant 4).

---

## Platform code

### Platform services: interface + per-platform implementation

Anything that needs an Android `Context` or an iOS API (secure storage, connectivity, language, opening
maps, app info, update checks, and later scanners, printers and so on) is defined as an **interface in
`commonMain`**, implemented in each platform source set, and bound in `platformModule`. Check first
whether Compose already offers it in common code (e.g. `LocalUriHandler` opens web links).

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
}
```

Implementations:

| Interface | Android (`X.android.kt`) | iOS (`X.ios.kt`) |
|---|---|---|
| `SecureStorage` | `AndroidSecureStorage(context)`: AES-GCM key in the Android Keystore, ciphertext in a dedicated SharedPreferences file. If a value cannot be decrypted (e.g. after a restore to another device), it is deleted and `null` is returned, which simply means "log in again". | `IosSecureStorage`: wraps `KeychainSettings` from multiplatform-settings. |
| `ConnectivityChecker` | `AndroidConnectivityChecker(context)`: `callbackFlow` over `ConnectivityManager.registerDefaultNetworkCallback` | `IosConnectivityChecker`: `callbackFlow` over `NWPathMonitor` |
| `LanguageProvider` | `AndroidLanguageProvider(context)` | `IosLanguageProvider` |

The secure-storage SharedPreferences file is excluded from Android backups
(`dataExtractionRules` / `fullBackupContent` in the manifest), because Keystore keys are never backed up.

```kotlin
// androidMain/di.android.kt
actual val platformModule = module {
    single<AppDatabase> { getAppDatabase(getDatabaseBuilder(context = get())) }
    single<HttpClientEngine> { OkHttp.create() }
    single<ObservableSettings> {
        SharedPreferencesSettings(androidContext().getSharedPreferences("mes_settings", Context.MODE_PRIVATE))
    }
    single<SecureStorage> { AndroidSecureStorage(androidContext()) }
    single<ConnectivityChecker> { AndroidConnectivityChecker(androidContext()) }
    single<LanguageProvider> { AndroidLanguageProvider(androidContext()) }
}

// iosMain/di.ios.kt
actual val platformModule = module {
    single<AppDatabase> { getAppDatabase(getDatabaseBuilder()) }
    single<HttpClientEngine> { Darwin.create() }
    single<ObservableSettings> { NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults) }
    single<SecureStorage> { IosSecureStorage() }
    single<ConnectivityChecker> { IosConnectivityChecker() }
    single<LanguageProvider> { IosLanguageProvider() }
}
```

- File naming: `X.kt` in common, `X.android.kt` / `X.ios.kt` for implementations.
- Implementation naming: `Android<X>` / `Ios<X>`.
- Services that need the current `Activity` (in-app updates, permission dialogs) take it through
  a holder that is set from `MainActivity`, or use a library that handles it (moko-permissions).

### When `expect`/`actual` is still used

- `expect object AppDatabaseConstructor`, because Room generates the actuals.
- `expect val platformModule`.
- `expect fun getPlatform(): Platform`.
- **Composable** platform functions, e.g. `@Composable expect fun AppBackHandler(enabled: Boolean, onBack: () -> Unit)`,
  or platform-specific composables such as a map view. (A common back-handling API from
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
        initKoin(AppConfig(isDebug = isDebug)) {
            androidLogger(if (isDebug) Level.DEBUG else Level.ERROR)
            androidContext(this@MesApp)
        }
        // optional: NotifierManager.initialize(...), Measure.init(...)
    }
}

class MainActivity : ComponentActivity() {

    private val deepLinkHolder: DeepLinkHolder by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        intent?.dataString?.let(deepLinkHolder::onDeepLink)
        setContent { App() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.dataString?.let(deepLinkHolder::onDeepLink)
    }
}
```

### iOS (`iosMain/MainViewController.kt`)

```kotlin
fun MainViewController() = ComposeUIViewController { App() }

@OptIn(ExperimentalNativeApi::class)
fun initKoinIos() {                                   // called once from iOSApp.swift init()
    val isDebug = Platform.isDebugBinary
    Logger.setMinSeverity(if (isDebug) Severity.Debug else Severity.Warn)
    initKoin(AppConfig(isDebug = isDebug))
}

fun handleDeepLink(url: String) {                     // called from SwiftUI .onOpenURL
    KoinPlatform.getKoin().get<DeepLinkHolder>().onDeepLink(url)
}
```

Kermit and Koin are initialized in `initKoinIos()`, never inside the composable lambda.
