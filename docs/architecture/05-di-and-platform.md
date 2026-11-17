# 05 — Dependency injection & platform code

## Koin modules (`di.kt`)

```kotlin
val appModule = module {
    // app-wide config values
}

val dataModule = module {
    single<Settings> { Settings() }
    singleOf(::SessionHolder)
    single<HttpClient> { createHttpClient(sessionHolder = get(), languageProvider = get()) }
    singleOf(::ApiEndpoint)

    // --- products ---
    single<ProductsDao> { get<AppDatabase>().productsDao() }
    singleOf(::ProductsRemoteDS)
    singleOf(::ProductsRepository)

    // --- use cases ---
    singleOf(::RefreshAllDataUseCase)
}

val viewModelsModule = module {
    viewModelOf(::ProductsViewModel)
    viewModelOf(::ProductDetailViewModel)
}

expect val platformModule: Module

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(appModule, dataModule, viewModelsModule, platformModule)
    }
}
```

- Data sources, repositories and holders are `singleOf(::X)`. ViewModels are `viewModelOf(::X)`.
- Group registrations by feature with a `// --- feature ---` comment, in the same order as `features/`.
- When `di.kt` passes ~300 lines, split `dataModule` into per-feature `val productsModule = module { }`
  declared in `features/<feature>/di.kt` and included in `initKoin`.
- ViewModel runtime parameters: `koinViewModel(parameters = { parametersOf(id) })`. Koin matches
  them to the leading constructor parameters.
- Avoid `getKoin().get()` / `by inject()` inside classes. Use constructor injection only.

### `SessionHolder`

Holds per-session values that the `HttpClient` needs. It has no dependencies, which avoids the
`HttpClient → AuthRepository → AuthRemoteDS → HttpClient` cycle.

```kotlin
class SessionHolder {
    private val _authToken = MutableStateFlow<String?>(null)
    val authToken: StateFlow<String?> = _authToken.asStateFlow()
    fun setAuthToken(token: String?) = _authToken.update { token }
}
```

`AuthRepository` writes to it (and persists the token in a `CacheDS`). The client's
`DynamicHeaders` plugin reads `sessionHolder.authToken.value`.

---

## Platform code

### Platform services: interface + per-platform implementation

Anything that needs an Android `Context` or iOS API (connectivity, opening links or maps, app info,
update checks, and later scanners, printers and so on) is defined as an **interface in `commonMain`**,
implemented in each platform source set, and bound in `platformModule`:

```kotlin
// commonMain/util/ConnectivityChecker.kt
interface ConnectivityChecker {
    suspend fun isConnected(): Boolean
}

// androidMain/util/ConnectivityChecker.android.kt
class AndroidConnectivityChecker(private val context: Context) : ConnectivityChecker {
    override suspend fun isConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

// iosMain/util/ConnectivityChecker.ios.kt
class IosConnectivityChecker : ConnectivityChecker { /* NWPathMonitor */ }
```

```kotlin
// androidMain/di.android.kt
actual val platformModule = module {
    single<AppDatabase> { getAppDatabase(getDatabaseBuilder(context = get())) }
    single<ConnectivityChecker> { AndroidConnectivityChecker(androidContext()) }
    single<LinkOpener> { AndroidLinkOpener(androidContext()) }
}

// iosMain/di.ios.kt
actual val platformModule = module {
    single<AppDatabase> { getAppDatabase(getDatabaseBuilder()) }
    single<ConnectivityChecker> { IosConnectivityChecker() }
    single<LinkOpener> { IosLinkOpener() }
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
  or platform-specific composables such as a map view.

Don't use `expect object` with a `lateinit` Context that is initialized from `Application` (see doc 08).

---

## Entry points

### Android (`:androidApp`)

```kotlin
class MesApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Napier.base(DebugAntilog())          // only in debug builds
        initKoin {
            androidLogger(Level.DEBUG)
            androidContext(this@MesApp)
        }
        // optional: NotifierManager.initialize(...), Measure.init(...)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }
}
```

### iOS (`iosMain/MainViewController.kt`)

```kotlin
fun MainViewController() = ComposeUIViewController { App() }

fun initKoinIos() = initKoin()      // called once from iOSApp.swift init()
```

Napier is initialized in `initKoinIos()` (or in Swift), and never inside the composable lambda.
