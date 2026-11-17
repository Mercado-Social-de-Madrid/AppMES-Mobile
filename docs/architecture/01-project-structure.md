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
| `commonTest` / `androidHostTest` / `iosTest` | Tests (see doc 06) |

## Package layout

Root package: `net.mercadosocial.moneda` (mirrors Festiverso's `coop.simbiotica.festiverso`).

```
net/mercadosocial/moneda/
├── App.kt                      # @Composable App() { AppTheme { Navigation() } }
├── di.kt                       # Koin modules + initKoin()
├── Platform.kt
├── api/
│   ├── ApiEndpoint.kt          # base URL + path builder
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
│           ├── list/  <X>Screen.kt, <X>ViewModel.kt
│           └── detail/ <X>DetailScreen.kt, <X>DetailViewModel.kt, <X>DetailViews.kt
├── shared/
│   ├── navigation/             # Routes, Navigation (NavHost), menu items
│   └── ui/                     # AppScaffold, AppButton, AppDialog, LoadingIndicator, error views, icons/
├── theme/                      # Color.kt, Typography.kt, Dimens.kt, Theme.kt (AppTheme)
└── util/
    ├── <PlatformService>.kt    # interfaces implemented per platform (doc 05)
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
| UI | Compose Multiplatform + **Material 3** (`compose.material3`), `material-icons-extended` |
| Resources | Compose Multiplatform resources (`composeResources/values*/strings.xml`, `drawable/`, `font/`) |
| ViewModel / lifecycle | `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel`, `lifecycle-runtime-compose` |
| Navigation | `org.jetbrains.androidx.navigation:navigation-compose` (type-safe `@Serializable` routes) |
| DI | Koin (BOM) — `koin-core`, `koin-compose`, `koin-compose-viewmodel`, `koin-android` |
| HTTP | Ktor client — `core`, `content-negotiation`, `logging`, `serialization-kotlinx-json`; engines `okhttp` (Android), `darwin` (iOS) |
| Serialization | `kotlinx-serialization-json` |
| Database | Room 3 (`androidx.room3`) + `sqlite-bundled`, KSP compiler for every target |
| Key-value storage | `multiplatform-settings` (+ `-no-arg`, `-serialization`) |
| Date/time | `kotlinx-datetime` |
| Logging | Napier |
| Images | Coil 3 (`coil-compose`, `coil-network-ktor3`, `coil-svg` if needed) |

### Approved when needed (add only when a feature requires it)

| Need | Library (as used in Festiverso) |
|---|---|
| Runtime permissions | moko-permissions (+ `-compose`, `-location`) |
| Geolocation | moko-geo (+ `-compose`) |
| Push notifications | KMPNotifier (`io.github.mirzemehdi:kmpnotifier`, exported to iOS framework) |
| Analytics | Umami (`dev.appoutlet:umami`) behind an `AnalyticsManager` |
| Crash/perf monitoring | Measure (`sh.measure:measure-kmp`) |
| File picking | FileKit (`core`, `dialogs`, `dialogs-compose`) |
| Image cropping | Krop |
| Share sheet | Calf (`calf-share`) |
| QR generation | QRose |
| Tiled maps | MapCompose MP |
| HTML → AnnotatedString | `be.digitalia.compose.htmlconverter` |
| In-app browser (Android) | `androidx.browser` |
| In-app updates (Android) | Play `app-update` / `app-update-ktx` |
| Sticky list headers | `me.gingerninja.lazy:sticky-headers` |

Anything not in these tables must be discussed before being added.

## Build configuration notes

- `jvmTarget = 11`, Java source/target compatibility 11 (as in Festiverso and the MES template).
- Room: apply the `room3` and `ksp` plugins to `:shared`, set `room3 { schemaDirectory("$projectDir/schemas") }`
  and add the compiler for each target: `kspAndroid`, `kspIosArm64`, `kspIosSimulatorArm64`.
  Commit the `schemas/` folder.
- Configuration cache and build cache stay enabled (MES template defaults).
- Supported locales are declared via `androidResources.localeFilters` in the app module.
