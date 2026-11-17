# 08 — Differences from Festiverso

Where Festiverso had several patterns for one concern, or a pattern that blocks testing, this
spec picks one. Each row shows the Festiverso code it comes from, so it can be checked or vetoed.

| # | Concern | Festiverso today | MES spec | Why |
|---|---|---|---|---|
| 1 | Module layout | Single `:festiversoApp` module, `androidTarget`, `android.builtInKotlin=false` / `android.newDsl=false` AGP 9 workarounds | `:shared` (KMP library plugin) + `:androidApp` + `iosApp` (current AGP 9 template) | The old setup is deprecated in AGP 9. Package layout inside `:shared` is unchanged. |
| 2 | API error handling | Three styles: `ApiResult` → thrown `ApiException` (`AuthRepository`), `ApiResult` → thrown `ApiError` (`ProfileRepository`), and raw `body()` + silent `runCatching` (`BandsRepository.syncBands`) | `safeRequest`/`ApiResult` in every RemoteDS. Repositories return `ApiResult`. ViewModels map it to `UiError` | One predictable contract, and sync failures stop being silently ignored. |
| 3 | Exception types | `ApiException` (api/) and `ApiError`/`AppException` (util/) overlap | `ApiResult.Error` / `NetworkError` only. `AppException` is kept for non-API domain errors | Removes the duplicate types. |
| 4 | UI error type | `UiState.error` is sometimes `String?` (`BandsViewModel`) and sometimes `StringResource?` (`BandDetailViewModel`) | `UiError` sealed type (`Message` / `Resource`) | Lets the UI show both server messages and localized messages. |
| 5 | One-shot events | `StateFlow<UiAction>` + `onActionDone()` (`NewsDetailViewModel`) **and** `MutableSharedFlow` (`EditProfileViewModel`) | Only `StateFlow<UiAction>` + `onActionDone()` | Keeps Festiverso's more common pattern, and it doesn't lose events when the UI isn't collecting. |
| 6 | Consuming actions | Handled directly in composition (`NewsDetailScreen`: `when(action) { ... LinkOpener.open...; onActionDone() }`) | Handled inside `LaunchedEffect(action)` | Running side effects during composition can repeat them on recomposition. |
| 7 | Auth token | `AuthRepository.companion var authToken` (global mutable), read by the `HttpClient` plugin | Injected `SessionHolder` with `StateFlow<String?>` | Removes global state and avoids a DI cycle. |
| 8 | Platform services | `expect object X` with `lateinit var appContext`, initialized from `Application.onCreate` (`ConnectivityChecker`, `LinkOpener`, `AppInfo`) | `interface X` in common, `AndroidX(context)` / `IosX()` bound in `platformModule` | Injectable, replaceable with fakes, and no init-order crashes. `expect/actual` is kept for composables, Room, and `platformModule`. |
| 9 | Use case dependencies | `RefreshAllDataUseCase` calls `ConnectivityChecker` (object) and writes `AuthRepository.authToken` directly | Dependencies are injected | Follows from 7 and 8. |
| 10 | Package vs folder | `features/menu/data/MenuRepository.kt` declares package `features.infoPages.data`. `MenusRemoteDS` lives in package `tags` | Package == folder path, enforced | These mismatches look accidental. |
| 11 | Material version | Mix of `androidx.compose.material.*` (M2: `TextField`, `IconButton`, `Surface`) and `material3` | Material 3 only | Avoids two theming systems. |
| 12 | Routes | Legacy `sealed class Screens(val route: String)` alongside type-safe `Routes` | Type-safe `Routes` only | The string routes are leftovers. |
| 13 | Theming | Server-driven dynamic theme (`prefsThemeState`, `ThemePreferencesProvider`, colors passed to every composable) | Static `AppTheme` with light/dark schemes | Festiverso-specific (per-festival branding). It can be reintroduced if MES needs per-tenant branding. |
| 14 | Instance config | `InstanceConfig.kt` (git-ignored, copied from `InstanceConfigTemplate.kt`) | Same approach is allowed for secrets/URLs. Prefer Gradle `buildConfig`-style generation if flavors are needed | Kept as-is. Noted for awareness. |
| 15 | Tests | None | Minimum baseline in `commonTest` (doc 06) | Needed to verify the Java → KMP port. |
| 16 | Commented-out code | Common (cocoapods block, demo-data branches, old headers) | Not committed | Readability. |

Patterns adopted **unchanged** from Festiverso: feature-package layout, RemoteDS/Dao/CacheDS/
Repository split, entity-in-DAO-file, `BaseDao`, `deleteAndInsertAll`, `data_mappers.kt` naming,
`emptyX()` factories, `combine().stateIn(WhileSubscribed(5000))`, nested `UiState`/`FilterState`,
`koinViewModel(parametersOf(id))`, the single `NavHost`, `AppScaffold`, Koin `appModule`/`dataModule`/
`viewModelsModule`/`platformModule`, `RefreshAllDataUseCase` sync orchestration, Room auto-migrations
with comments, Napier, multiplatform-settings with serialization, and `preview_demo_data`.
