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
| Route | `Routes.<Screen>` | `Routes.ProductDetail(id)` |
| Platform impl | `Android<X>` / `Ios<X>` in `X.android.kt` / `X.ios.kt` | |
| Top-level helper files | lowercase snake_case | `data_mappers.kt`, `converters.kt`, `extensions.kt` |

Package name must equal folder path.

## Error handling summary

| Layer | Contract |
|---|---|
| RemoteDS | Returns `ApiResult<T>` via `safeRequest`. Never throws. |
| DAO / CacheDS | Throws only on programming errors. |
| Repository | `sync*()` → `ApiResult<Unit>`, mutations → `ApiResult<Domain>`. Logs failures with Napier. No `runCatching` that hides errors. |
| Use case | Propagates or aggregates `ApiResult`s. |
| ViewModel | Converts with `result.toUiError()` into `UiState.error`. Never lets exceptions escape `viewModelScope.launch`. |
| Screen | Renders `state.error?.asString()`. |

Check connectivity with the injected `ConnectivityChecker` before syncs. `safeRequest` already
reports offline failures as `NetworkError`.

## Coroutines & Flow

- Use `suspend` for one-shot operations and `Flow` for observed data. Avoid callbacks in shared code.
- Coroutines are launched only in `viewModelScope` (UI) or inside `coroutineScope { }` in use cases.
  Don't use `GlobalScope`.
- Room handles its own threading (`setQueryCoroutineContext(Dispatchers.IO)`), and so does Ktor, so don't add `withContext(IO)`
  around them.
- `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)` for derived UI state.

## Logging

Use Napier only (`Napier.d/i/e`). Never use `println`. Don't log tokens or personal data in release builds.

## Code style

- `kotlin.code.style=official`.
- Use named arguments when calling constructors and mappers with more than 2 parameters.
- Use trailing commas in multi-line parameter lists.
- Don't commit commented-out code. Delete it, because git keeps history.
- Use `// TODO(<name>):` for pending work.

## Testing

Festiverso has no tests, so this is the minimum baseline for MES, pending a decision on extending it:

- Use `commonTest` with `kotlin-test` for mappers, `ApiWrapper` error parsing, use cases and ViewModels.
- Use hand-written fakes for data sources (classes are concrete, so fakes subclass or replace them in Koin).
- Use characterization tests for behavior ported from the legacy Java app (see migration docs).

## New-feature checklist

1. `features/<feature>/domain/<X>.kt` with the domain model and `emptyX()`.
2. `data/<X>RemoteDS.kt` + `<X>Response` (all fields `@SerialName`).
3. `data/<X>Dao.kt` + `<X>Entity`. Register the entity and DAO in `AppDatabase`, bump the version and add an `AutoMigration`.
4. `data/data_mappers.kt` with `toDbX`, `toDomainX`.
5. `data/<X>Repository.kt` with the `Flow`, `get`, `sync` (`ApiResult<Unit>`) and `deleteAll` functions.
6. Register the DAO, RemoteDS and Repository in `dataModule`, and call `sync` from `RefreshAllDataUseCase` if needed.
7. `ui/.../<X>ViewModel.kt` with `UiState` (and `UiAction` if needed). Register it in `viewModelsModule`.
8. `ui/.../<X>Screen.kt` with stateless sub-views and previews with demo data.
9. Add a `Routes.<X>` and a `composable<Routes.<X>>` in `Navigation.kt`.
10. Strings in `strings.xml` for every locale.
11. Tests in `commonTest`.
