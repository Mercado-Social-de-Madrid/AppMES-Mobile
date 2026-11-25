# 01 — Project structure

## Gradle modules

MES keeps the modern AGP 9 KMP template (Festiverso uses an older single-module layout with
`androidTarget` and the `android.builtInKotlin=false` workaround — see doc 08).

| Module | Plugin | Contents |
|---|---|---|
| `:shared` | `kotlinMultiplatform` + `com.android.kotlin.multiplatform.library` + Compose | **All** app code: features, shared UI, theme, DI, database, API |
| `:androidApp` | `com.android.application` | `Application` class, `MainActivity`, manifest, launcher resources. Nothing else. |
| `iosApp/` | Xcode project | Swift entry point that calls `MainViewController()` |

Targets: `android`, `iosArm64`, `iosSimulatorArm64`. iOS framework: static, `baseName = "Shared"`.

All dependency versions go in `gradle/libs.versions.toml`; build files reference only `libs.*` aliases.

## Source sets (in `:shared`)

| Source set | What goes there |
|---|---|
| `commonMain` | Everything by default |
| `androidMain` | Android implementations of platform services, `getDatabaseBuilder(context)`, `actual val platformModule` |
| `iosMain` | iOS implementations of platform services, `getDatabaseBuilder()`, `actual val platformModule`, `MainViewController` |
| `commonTest` / `androidHostTest` / `androidDeviceTest` / `iosTest` | Tests (see doc 06) |

## Package layout

Root package: `net.mercadosocial.moneda` (mirrors Festiverso's `coop.simbiotica.festiverso`).

```
net/mercadosocial/moneda/
├── App.kt                      # @Composable App() { AppTheme { Navigation() } }
├── AppConfig.kt                # AppConfig(isDebug) passed in by each entry point
├── (InstanceConfig)            # generated into build/generated/instanceConfig from the root instance.properties (doc 05)
├── di.kt                       # Koin modules + initKoin()
├── Platform.kt
├── api/
│   ├── ApiEndpoint.kt          # base/API/media URLs + nodePath()
│   ├── HttpClientFactory.kt    # createHttpClient(): timeouts, retry, logging, session headers
│   ├── SessionHolder.kt        # auth token + session-expired flag (doc 05)
│   └── ApiWrapper.kt           # ApiResult, safeRequest, error parsing
├── database/
│   ├── AppDatabase.kt          # @Database, entities list, auto-migrations
│   ├── BaseDao.kt              # generic insert/update/delete
│   └── converters.kt           # @ColumnTypeConverter classes
├── features/
│   └── <feature>/
│       ├── data/
│       │   ├── <X>RemoteDS.kt  # + <X>Response DTOs
│       │   ├── <X>Dao.kt       # + <X>Entity   (or data/db/ when the feature has several DAOs)
│       │   ├── <X>CacheDS.kt   # Settings-backed storage, when needed
│       │   ├── <X>Repository.kt
│       │   └── data_mappers.kt
│       ├── domain/
│       │   ├── <X>.kt          # domain model(s)
│       │   └── <Verb><X>UseCase.kt   # only when needed (doc 03)
│       └── ui/
│           ├── navigation.kt   # <feature>Entries(backStack): the feature's Navigation 3 entries
│           ├── list/  <X>Screen.kt, <X>ViewModel.kt
│           └── detail/ <X>DetailScreen.kt, <X>DetailViewModel.kt, <X>DetailViews.kt
├── shared/
│   ├── navigation/             # Routes + navSavedStateConfiguration, Navigation (NavDisplay),
│   │                           # NavigationViewModel, DeepLinks, menu items
│   └── ui/                     # AppScaffold, LoadingIndicator, error views, UiError, UserMessage,
│                               # legacy/ (the legacy styles as components, doc 09), icons/
├── theme/                      # Color.kt, Typography.kt, Dimens.kt, Theme.kt (AppTheme)
└── util/
    ├── <PlatformService>.kt    # interfaces implemented per platform: SecureStorage, ConnectivityChecker,
    │                           # LanguageProvider, AppInfo… (doc 05)
    ├── AppUriHandler.kt        # rememberAppUriHandler (in-app browser, composable expect), tryOpenUri, mailtoUri
    ├── datetime/               # kotlinx-datetime helpers
    ├── preview_demo_data/      # sample domain objects for @Preview
    ├── exceptions.kt
    └── extensions.kt
```

- A feature with only one screen may put the screen and ViewModel directly in `ui/` (no `list/`/`detail/`).
- Sub-areas of a big feature nest as sub-features: `features/pro/professionals/{data,domain,ui}`.
- A feature may omit layers it does not need (e.g. `auth` has no `domain/`).

## Library catalog

### Core stack (mandatory — use these, not alternatives)

| Concern | Library |
|---|---|
| UI | Compose Multiplatform + **Material 3** (`compose.material3`), `material-icons-core` (add `-extended` only if an icon is missing: it is large) |
| Resources | Compose Multiplatform resources (`composeResources/values*/strings.xml`, `drawable/`, `font/`) |
| ViewModel / lifecycle | `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel`, `lifecycle-runtime-compose`, `lifecycle-viewmodel-navigation3` |
| Navigation | Navigation 3 — `org.jetbrains.androidx.navigation3:navigation3-ui` (`@Serializable` routes implementing `NavKey`, doc 04) |
| DI | Koin (BOM) — `koin-core`, `koin-compose`, `koin-compose-viewmodel`, `koin-android` |
| HTTP | Ktor client — `core`, `content-negotiation`, `logging`, `serialization-kotlinx-json`; engines `okhttp` (Android), `darwin` (iOS) |
| Serialization | `kotlinx-serialization-json` |
| Database | Room 3 (`androidx.room3`) + `sqlite-bundled`, KSP compiler for every target |
| Key-value storage | `multiplatform-settings` (+ `-coroutines`); `KeychainSettings` (same library) backs `SecureStorage` on iOS |
| Date/time | `kotlinx-datetime` |
| Logging | Kermit (`co.touchlab:kermit`) |
| Images | Coil 3 (`coil-compose`, `coil-network-ktor3`, `coil-svg` if needed) |

Version compatibility checked on 2026-11-19 against Maven Central metadata (to be confirmed by a real
build in Phase 0b): `navigation3-ui` 1.2.0 requires Compose Multiplatform ≥ 1.10, AndroidX lifecycle
≥ 2.10 and Kotlin stdlib ≥ 2.2.20, which the project's CMP 1.12.1, lifecycle 2.11.0 and Kotlin 2.4.20
satisfy; `lifecycle-viewmodel-navigation3` 2.11.0 matches the project's lifecycle version.

### Testing and tooling (test/build only)

| Need | Library |
|---|---|
| Test framework | `kotlin-test` |
| Coroutines in tests | `kotlinx-coroutines-test` |
| Testing `Flow`s | Turbine (`app.cash.turbine:turbine`) |
| HTTP fakes | `ktor-client-mock` (`MockEngine`) |
| Settings fakes | `multiplatform-settings-test` (`MapSettings`) |
| DI graph check | `koin-test` (`verify()`, JVM only → `androidHostTest`) |
| Architecture rules | Konsist (JVM only → `androidHostTest`) |
| Device tests | AndroidX Test (`androidx.test:runner`, `androidx.test.ext:junit`) → `androidDeviceTest` |
| Compose UI tests | `org.jetbrains.compose.ui:ui-test` (`runComposeUiTest`) + `androidx.compose.ui:ui-test-manifest` on Android (approved 2026-11-21) → `src/composeUiTest`, compiled into `androidDeviceTest` and `iosTest` |
| Room migration tests | `androidx.room3:room3-testing` (`MigrationTestHelper`, approved 2026-11-22) → `androidDeviceTest`: it reads the exported schemas from the test APK's assets |
| Static analysis | detekt + the Compose rules set (in CI once it exists) |

### Approved when needed (add only when a feature requires it)

| Need | Library (as used in Festiverso, unless noted in `docs/migration/inventory.md` §7) |
|---|---|
| Runtime permissions | moko-permissions (+ `-compose`, `-location`; in use since U9 with `-camera`, 0.20.1) |
| Geolocation | moko-geo (+ `-compose`) |
| Push notifications | KMPNotifier (`io.github.mirzemehdi:kmpnotifier`, exported to iOS framework) |
| Analytics | Umami (`dev.appoutlet:umami`) behind an `AnalyticsManager` |
| Crash/perf monitoring | Measure (`sh.measure:measure-kmp`), self-hosted backend; iOS only once measure-sh/measure#5009 is fixed |
| File picking | FileKit (`core`, `dialogs`, `dialogs-compose`; in use since U9, 0.16.0: 0.17 needs a newer Compose and Kotlin than the project's) for the camera and the photo picker. It sets itself up (an `androidx.startup` initializer and its own `FileProvider`); read the camera's photo from a `destinationFile` you pass and delete that file, because its `delete()` cannot remove the FileProvider URI it returns |
| Image cropping | Krop |
| Share sheet | Calf (`calf-share`) |
| QR generation | QRose (`io.github.alexzhirkevich:qrose`, in use since U11); it draws no quiet zone, so give the code a white margin (doc 09) |
| QR scanning | EasyQRScan (`io.github.kalinjul.easyqrscan:scanner`) behind a `QrScanner` composable (in use since U12; the bundled ML Kit model, no Play Services) |
| Maps | MapLibre Compose (`org.maplibre.compose:maplibre-compose`) with OpenFreeMap tiles (pre-1.0: pin the version, read release notes on each bump). In use since U5, 0.20.0, with `maplibre-compose-runtime-opengl-android` as `runtimeOnly` in `androidMain` (since 0.20 Android needs a renderer artifact; without one the map fails at runtime). The style URL is the instance setting `mapStyleUrl` (doc 05). It ships no 32-bit x86 native library |
| HTML → AnnotatedString | `be.digitalia.compose.htmlconverter` |
| In-app browser (Android) | `androidx.browser` |
| In-app updates (Android) | Play `app-update-ktx` (in use since U18, 2.1.0, `androidMain` only; its `FakeAppUpdateManager` drives the device tests) |
| Sticky list headers | `me.gingerninja.lazy:sticky-headers` |

Not used: `koin-compose-navigation3` (experimental API; plain `koinViewModel()` inside Navigation 3
entries is enough) and `androidx.security:security-crypto` (deprecated; see `SecureStorage`, doc 05).

Anything not in these tables must be discussed before being added.

## Build configuration notes

- `jvmTarget = 11`, Java source/target compatibility 11 (as in Festiverso and the MES template).
- Room: apply the `room3` and `ksp` plugins to `:shared`, set `room3 { schemaDirectory("$projectDir/schemas") }`
  and add the compiler for each target: `kspAndroid`, `kspIosArm64`, `kspIosSimulatorArm64`.
  Commit the `schemas/` folder.
- Configuration cache and build cache stay enabled (MES template defaults).
- Supported locales are declared via `androidResources.localeFilters` in the app module.
