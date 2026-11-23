# 06 — Conventions

## Naming

| Element | Pattern | Example |
|---|---|---|
| Feature folder | lowercase, plural noun or area | `products`, `auth`, `pro/professionals` |
| Remote data source | `<Plural>RemoteDS` | `ProductsRemoteDS` |
| Response / request DTO | `<X>Response` / `<X>Request` | `ProductResponse` |
| DAO / entity | `<Plural>Dao` / `<X>Entity` | `ProductsDao`, `ProductEntity` |
| Settings storage | `<X>CacheDS` (server data) / `<X>LocalDS` (local-only) | `ProfileCacheDS` |
| Repository | `<Plural>Repository` | `ProductsRepository` |
| Use case | `<Verb><Noun>UseCase` | `RefreshAllDataUseCase` |
| Domain model | `<X>` | `Product` |
| Mapper functions | `toDbX`, `toDomainX`, `toCacheX`, `toRequest` | `toDomainProduct()` |
| Mapper file | `data_mappers.kt` | |
| ViewModel | `<Plural>ViewModel` (list), `<X>DetailViewModel` | `ProductDetailViewModel` |
| Screen | `<Plural>Screen`, `<X>DetailScreen` | `ProductsScreen` |
| Stateless sub-views file | `<X>Views.kt` or `views/` | `ProductDetailViews.kt` |
| Nested state / actions | `UiState`, `UiAction`, `FilterState` | |
| User message | `UserMessage` in `UiState.messages` | |
| Route | `Routes.<Screen>` | `Routes.ProductDetail(id)` |
| Feature navigation entries | `<feature>Entries(backStack)` in `ui/navigation.kt` | `productsEntries` |
| Platform impl | `Android<X>` / `Ios<X>` in `X.android.kt` / `X.ios.kt` | |
| Top-level helper files | lowercase snake_case | `data_mappers.kt`, `converters.kt`, `extensions.kt` |

Package name must equal folder path.


## Error handling summary

| Layer | Contract |
|---|---|
| RemoteDS | Returns `ApiResult<T>` via `safeRequest`. Never throws, except `CancellationException`, which is always rethrown. |
| DAO / CacheDS | Throws only on programming errors. A CacheDS value that no longer decodes is treated as absent. |
| Repository | `sync*()` → `ApiResult<Unit>`, mutations → `ApiResult<Domain>`. Logs failures with Kermit. No `runCatching` that hides errors. |
| Use case | Aggregates `ApiResult`s and returns the failures; resets shared state in `finally`. |
| ViewModel | Converts with `result.toUiError()` into `UiState.error` or a `UserMessage`. Never lets exceptions escape `viewModelScope.launch`. |
| Screen | Renders `state.error?.asString()` and shows `state.messages` one at a time. |

`ApiResult.Failure` has three cases: `Error` (the server answered non-2xx), `NetworkError` (no answer)
and `UnexpectedError` (unreadable 2xx body). Don't check connectivity before requests:
`safeRequest` already reports offline failures as `NetworkError`. `ConnectivityChecker.isOnline` is for
the UI only.

A `401` on an authenticated request expires the session (doc 02, doc 05).

## Coroutines & Flow

- Use `suspend` for one-shot operations and `Flow` for observed data. Avoid callbacks in shared code.
- Coroutines are launched only in `viewModelScope` (UI) or inside `coroutineScope { }` in use cases.
  Don't use `GlobalScope`.
- Never catch `CancellationException` without rethrowing it, and don't use `runCatching` around
  suspending calls (it catches cancellation).
- Room handles its own threading (`setQueryCoroutineContext(Dispatchers.IO)`), and so does Ktor, so don't add `withContext(IO)`
  around them.
- `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)` for derived UI state.

## Logging

Use Kermit only (`Logger.d { }`, `Logger.w(e) { }`, `Logger.e { }`, `Logger.withTag("X")`). Never use
`println`. The minimum severity is `Debug` in debug builds and `Warn` in release builds (doc 05). Don't
log tokens or personal data; the HTTP logger hides the `Authorization` header and is off in release.

## Amounts

Amounts are `Double` (euros). Binary floating point cannot store most decimals exactly (`0.1` is really
`0.1000000000000000055…`), which is harmless for amounts that are only received and displayed. Therefore:

- Format amounts for display in one shared helper, always with 2 decimals (`12.5` → `12,50 €`).
- Never compare amounts with `==`; compare after rounding to cents.
- If the app ever adds up or discounts amounts, round to cents after each operation.

## Code style

- `kotlin.code.style=official`.
- Use named arguments when calling constructors and mappers with more than 2 parameters.
- Use trailing commas in multi-line parameter lists.
- Don't commit commented-out code. Delete it, because git keeps history.
- Use `// TODO(<name>):` for pending work.

## Testing

Festiverso has no tests; MES tests the real code against fake infrastructure:

- **Data layer**: real RemoteDS and repositories over Ktor's `MockEngine` (built with the real
  `createHttpClient(engine = …)`). DAOs are interfaces, so repositories use an in-memory fake DAO backed by a
  `MutableStateFlow` (see doc 07). Settings use `MapSettings`. DAO queries themselves are tested against an
  in-memory Room database where the platform allows it without a `Context` (iOS simulator tests).
- **ViewModels**: real repositories over those fakes, `Dispatchers.setMain(StandardTestDispatcher())`,
  and Turbine for `StateFlow`s.
- Introduce an interface for a repository only when a ViewModel test needs to control it precisely.
- Always covered: `ApiWrapper.kt` (each `ApiResult` case, error-body parsing, cancellation), mappers, use
  cases, `parseDeepLink`, and characterization tests for behavior ported from the legacy Java app.
- Classes are `final`: never make a class `open` just to fake it.
- Never hardcode the server host in tests: build URLs from `TEST_HOST` / `TEST_BASE_URL` / `TEST_PUBLIC_URL`
  (`testutil/TestHttp.kt`; `testApiEndpoint` uses them), so the instance's URLs appear in one place only.

### Architecture checks (`androidHostTest`)

- **Koin**: a test calls `verify()` on every module, so a missing binding fails the build.
- **Konsist**: no `android.*` / `java.*` / `platform.*` imports in `commonMain`; package == folder; files in
  `ui/` don't import `*Response`, `*Request` or `*Entity`; no `androidx.compose.material.` (Material 2)
  imports; naming of `*RemoteDS`, `*Dao`, `*Repository`, `*UseCase`, `*ViewModel`; no `isSystemInDarkTheme` or
  `darkColorScheme` in `commonMain` (light theme only, doc 09).
- **Strings**: `StringResourcesTest` fails when a key exists in `values/strings.xml` but not in `values-eu/` (or the
  other way round).
- **detekt** with the Compose rules set runs in CI once it exists.

### Device tests (`androidDeviceTest`)

Platform implementations that need a real Android runtime (the Keystore behind `AndroidSecureStorage`,
`LocaleManager`/`AppCompatDelegate` behind `AndroidLanguageProvider`, the package manager behind `AndroidAppInfo`) are tested with AndroidX Test on an
emulator: `./gradlew :shared:connectedAndroidDeviceTest`. The source set is in the `test` tree, so
`commonTest` also runs on the device. Run version-dependent code on an emulator from each side of the
API split (for the language provider: one below 33 and one at 33+).

### Compose UI tests (`src/composeUiTest`)

Compose UI tests use `runComposeUiTest` (`org.jetbrains.compose.ui:ui-test`). They need a real UI runtime,
which the JVM host test lacks without Robolectric (not approved), so they live in their own folder,
`shared/src/composeUiTest/kotlin`. `shared/build.gradle.kts` adds that folder to the `androidDeviceTest`
and `iosTest` source sets (`kotlin.srcDir`), not to `commonTest`, so `testAndroidHostTest` never sees them.

- Run them with the device tests: `./gradlew :shared:connectedAndroidDeviceTest` (set `ANDROID_SERIAL`
  to an emulator), and on macOS with `./gradlew :shared:iosSimulatorArm64Test`.
- Test stateless composables (`XContent(state, actions)`) with a hand-built state: no Koin, no ViewModel.
- Name the classes `<X>UiTest`. Find nodes by the visible text or a content description, as a user would; use a
  `testTag` (a `const val` next to the composable) only for a node nothing visible identifies, such as a badge dot.

## New-feature checklist

1. `features/<feature>/domain/<X>.kt` with the domain model (and `emptyX()` for previews).
2. `data/<X>RemoteDS.kt` + `<X>Response` (all fields `@SerialName`; node-scoped calls take `nodeId`).
3. `data/<X>Dao.kt` + `<X>Entity` with `observeX`, `replaceAll` and `deleteAll`. Register the entity and DAO in `AppDatabase`, bump the version and add an `AutoMigration`.
4. `data/data_mappers.kt` with `toDbX`, `toDomainX`.
5. `data/<X>Repository.kt` with the `Flow`s, `sync` (`ApiResult<Unit>`) and `deleteAll` functions.
6. Register the DAO, RemoteDS and Repository in `dataModule`. If the data is node content, call `sync` and `deleteAll` from `RefreshAllDataUseCase`.
7. `ui/.../<X>ViewModel.kt` with `UiState` (`messages` and `UiAction` if needed). Register it in `viewModelsModule`.
8. `ui/.../<X>Screen.kt` with stateless sub-views and previews with demo data, replicating the legacy XML layout
   with the tokens and `shared/ui/legacy/` components (doc 09); compare screenshots with the legacy screen.
9. `ui/navigation.kt` with `<feature>Entries(backStack)`; add the routes to `Routes` and `navSavedStateConfiguration`, and call the entries from `Navigation.kt`.
10. Strings in `strings.xml` for every locale.
11. Tests in `commonTest` (repository over `MockEngine` + fake DAO, ViewModel).
