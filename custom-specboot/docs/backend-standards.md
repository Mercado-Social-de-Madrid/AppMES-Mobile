# Backend Standards — `:shared` data & domain layers

MES Mobile App has **no backend of its own**. It is a client of the Mercado Social
REST API (Django, `/api/v2/`).
In this harness "backend" means the **data and domain layers inside `:shared`**:
networking, persistence, repositories, use cases, DI and platform services.

> **Binding source:** `docs/architecture/` (project root). This file summarises it and adds
> MES-specific facts; when they disagree, `docs/architecture/` wins and this file must be fixed.
> Read `02-data-layer.md`, `03-domain-layer.md`, `05-di-and-platform.md` and `06-conventions.md`
> before writing data/domain code. Copy `07-golden-feature.md` when creating a feature.

## Stack

- Language: Kotlin 2.4 (Kotlin Multiplatform), targets `android`, `iosArm64`, `iosSimulatorArm64`
- Build: Gradle + AGP 9 (`com.android.kotlin.multiplatform.library`), versions only in `gradle/libs.versions.toml`
- HTTP: Ktor client (`okhttp` engine on Android, `darwin` on iOS) + `kotlinx-serialization-json`
- Persistence: Room 3 (`androidx.room3`) + `sqlite-bundled`, KSP for every target; `multiplatform-settings` (`ObservableSettings` + `-coroutines`) for key-value data; `SecureStorage` (doc 05) for secrets
- DI: Koin (constructor injection, `singleOf` / `factoryOf` / `viewModelOf`)
- Async: coroutines + `Flow` (no callbacks, no Rx in shared code)
- Date/time: `kotlinx-datetime`. Logging: Kermit
- Library catalog: only the **core** and **approved-when-needed** tables in
  `docs/architecture/01-project-structure.md`. Anything else must be discussed first.

## Package layout

`net.mercadosocial.moneda.features.<feature>.{data,domain,ui}` — package name == folder path.
Shared infrastructure: `api/` (`ApiEndpoint`, `HttpClientFactory`, `ApiWrapper`), `database/` (`AppDatabase`, `BaseDao`,
`converters.kt`), `di.kt`, `util/` (platform-service interfaces).

## API Layer

- Remote API: Mercado Social REST, base URL + `api/v2/`, built only by `ApiEndpoint`. Base URLs
  (production/debug) and the user-guide URL come from a git-ignored instance config
  (doc 08 #14) — the legacy equivalent is `ApiConfig.java`. Never hardcode or commit them.
- Each instance setting (`instance.properties`, doc 05) has a documented empty key in `instance.properties.template`,
  a check in the `generateInstanceConfig` Gradle task (the build fails with a message naming the key) and a const in
  the generated `InstanceConfig`. A setting the app needs as a typed value gets a small domain class that validates it
  in `init`, bound in `appModule` and injected, so tests pass their own value (pattern: `MapStyle`).
- Almost every content endpoint is **node-scoped**: `nodes/{idNode}/providers/`, `.../categories/`,
  `.../news/`, `.../offers/`. RemoteDS methods take `nodeId` and build the path with `nodePath()`;
  repositories read it from `NodesRepository` (selected by the user on first launch and from the menu;
  there is no default node).
- Account endpoints: `login/`, `register/`, `reset_password/`, `consumer/`, `provider/`,
  `profile_image/`, `member_status/` (see `data-model.md`). `invite/` is obsolete and not ported.
- Session (`features/auth`, doc 05): the token lives only in `SecureStorage` through `SessionHolder`, the account in
  Settings (`SessionCacheDS`). Store the account before the token, so nothing sees a token without its account,
  and read "logged in" from the token. Map errors by status code when the server's text is not stable (login:
  `400` → "access data incorrect"). Validate required fields before a request whose empty body makes the server
  fail.
- The client never sends the session token to hosts other than the API's.
- One `HttpClient` built by `createHttpClient()` (doc 02): `expectSuccess = false`, `defaultRequest`
  base URL, timeouts, GET-only retry, Kermit logging (off in release, `Authorization` hidden) and a
  `SessionHeaders` plugin that sets `Accept-Language` (content language: app language if the node
  enables it, else `es`) and `Authorization: Token <api_key>` from the injected `SessionHolder`.
  A `401` on an authenticated request expires the session (the API has no refresh tokens).
- Every call goes through `safeRequest { }` → `ApiResult<T>` (`Success` / `Error` / `NetworkError` /
  `UnexpectedError`); `CancellationException` is always rethrown.
- DTOs (`<X>Response` / `<X>Request`) live in their RemoteDS file, are `@Serializable`, annotate
  **every** field with `@SerialName` (API snake_case) and make anything the API may omit nullable.
  Legacy Gson models are the contract reference: check every field name against them.

## Data Layer

- **Single source of truth is local storage.** Network results are synced into Room or Settings;
  the UI observes them via `Flow`.
- Room: entity declared in its DAO file, DAOs extend `BaseDao<T>`, `observeX()` (Flow) vs
  `getX()` (suspend), full-list syncs via `@Transaction replaceAll` (`@Upsert` + delete stale ids).
  Local-only user state (favourites, read flags) in separate entities, keyed by `nodeId` when it refers
  to node content, so syncs don't wipe it.
- Room holds content for one (node, content language). `RefreshAllDataUseCase` clears node-scoped
  tables and resyncs when either changes (doc 02, "Content scope").
- A new synced resource needs four things: a `SyncedContent` value (its failure is kept on its own), a step in
  `RefreshAllDataUseCase` (after what it refers to), its `deleteAll()` in `clearIfScopeChanged()`, and its fixture in
  `respondFixture`. Its repository discards a response for a node that is no longer selected (pattern:
  `OffersRepository`). Store what the API returns and decide date-dependent rules ("current") on read.
- **Schema changes**: bump `AppDatabase.version`, add an `AutoMigration(from, to)` with a one-line
  comment (`AutoMigrationSpec` or a manual `Migration` only when needed), commit the exported
  `shared/schemas/` JSON and pin its `identityHash` in `SchemaHistoryTest`. **Destructive migration is
  forbidden.**
- Settings: `<X>CacheDS` (server data) / `<X>LocalDS` (local-only), keys as `const val` in the
  companion, nullable property == "absent → remove key".
- Repositories are concrete classes exposing `Flow`s, `suspend get*`, `sync*(): ApiResult<Unit>`,
  mutations `ApiResult<Domain>` and `deleteAll()`. **They never throw on API errors** and never
  hide failures with `runCatching`.
- Mappers are pure top-level extensions in `data_mappers.kt` (`toDbX`, `toDomainX`, `toCacheX`,
  `toRequest`) using named arguments.
- A one-shot server question (a member check, a text search) is a repository method returning `ApiResult<Domain>`
  with no storage: it is never cached and never synced. A request that the server answers with 500 on an empty value
  is guarded before it is sent.
- Use cases only for multi-repository flows (`RefreshAllDataUseCase`, `ChangeNodeUseCase`…).

## Auth Pattern

- `login/` returns `{ success, data: { api_key, username, entity | person } }`.
- The token is persisted in `SecureStorage` by `SessionHolder` (`StateFlow<String?>`, loaded at
  creation), which the HTTP client reads. No global mutable token, no DI cycle. Non-secret session
  data (person/entity) may live in a Settings `CacheDS`.
- Header format: `Authorization: Token <api_key>`. The legacy `ApiKey <username>:<api_key>`
  (`Data.getApiKeyFull()`) is defined but never used. The legacy app sent the token only to
  `consumer/`, `provider/`, `profile_image/`; the KMP client sends it on every API request while
  logged in — verify public endpoints accept it when porting auth.
- No refresh tokens: a `401` on an authenticated request clears the session and sends the user to login.
- An authenticated write whose answer updates the stored account stores it only for the session that sent it:
  take `AuthRepository.sessionToken()` before the request and store with a `whileToken` check
  (`setProfileImage(path, whileToken)`), so a logout, node change, expiry or new login during the request drops it.
- A session is either a **consumer** (`Person`) or a **provider** (`Entity`); features branch on it.
- Never log tokens or personal data (Kermit, release builds).

## Platform Services

Anything needing an Android `Context` or iOS API is an `interface` in `commonMain/util/` (app-wide) or in its
feature (`features/<f>/domain/`, e.g. `ImageProcessor`), with `Android<X>` / `Ios<X>` implementations in
`X.android.kt` / `X.ios.kt`, bound in both `platformModule`s. Keep the rule a platform service applies (a size, a
format) in a pure common function both implementations call, so it is tested once on the JVM
(`profileImageSize`), and test the platform part with a device test.
Before relying on an AndroidX helper inside a platform service, check it works without a live activity: a service
runs from any scope, and tests run with no activity. For example, on Android 13+ `AppCompatDelegate`'s locale getter
is empty and its setter does nothing until an `AppCompatActivity` exists (AppCompat 1.8). So `AndroidLanguageProvider`
reads and sets `LocaleManager` directly there, and keeps AppCompat only below 13, where `MainActivity` (an
`AppCompatActivity` since U16) applies and stores its value. Give the platform service's setter a device test that
sets the value and reads it back on both API ranges (pattern: `AndroidLanguageProviderTest`).
A platform service whose implementation calls a non-MES HTTP API (Apple's App Store lookup) gets its own plain client
from a common factory that takes the engine single (`createAppStoreHttpClient(engine, json)`): none of the API
client's plugins (base URL, session, language, retries), the factory reused by the RemoteDS tests over `MockEngine`.
Register the JSON converter for the content type the server really answers (Apple: `text/javascript`). A platform
event that must be seen beyond a screen's lifetime (Play's install state) is a `StateFlow` fed by a listener the
single registers once, not a `callbackFlow` that listens only while collected (pattern: `AndroidAppUpdateChecker`).
An Android service that needs an `Activity` takes `CurrentActivityHolder` (doc 05).
Expected for MES: `SecureStorage`, `ConnectivityChecker` (`isOnline: Flow`, UI only), `LanguageProvider`,
`AppInfo` (done), `AppUpdateChecker` (done, U18), the in-app browser (done: `rememberAppUriHandler`, provided as `LocalUriHandler`, doc 05), push
topics (FCM), QR scanning, maps, image picking. `expect/actual` only for Room's constructor,
`platformModule`, `getPlatform()` and composables. No `android.*`/`java.*`/`platform.*` in `commonMain`.

## Testing

- `commonTest` with `kotlin-test`, run on JVM via `./gradlew :shared:testAndroidHostTest` and on
  iOS via `./gradlew :shared:iosSimulatorArm64Test`.
- Required coverage for every ported feature: mappers, `ApiWrapper` error parsing, repositories
  (sync success / `Error` / `NetworkError` / `UnexpectedError`), use cases and ViewModels.
- Real RemoteDS/repositories over Ktor `MockEngine`, in-memory fake DAOs (DAOs are interfaces),
  `MapSettings`; Turbine + `kotlinx-coroutines-test` (doc 06). No mocking library. Use JSON fixtures captured
  from the real API (or the legacy app's `assets/data/*.json`) for DTO deserialization tests.
- **Characterization tests**: legacy behavior being ported (filters, sort order, date formats,
  node/language fallbacks) is pinned by tests before or with the Kotlin code.
- Shared test infrastructure (`commonTest/.../testutil/`): `TestEnvironment` (the real `createHttpClient`
  over a `MockEngine` with a swappable `handler`, `MapSettings`, `NodeCacheDS`, fake language/secure
  storage), `AppGraph` (the whole data layer for ViewModel tests), `ViewModelTest` (sets
  `Dispatchers.Main`), `FakeSecureStorage`, `FakeLanguageProvider`, `FakeAppInfo`, `FakeMapLauncher` (records
  requests; `opens = false` simulates "no maps app"), `FakeMailAppLauncher` (counts requests; `opens = false`),
  `AppGraph.authRepository` (log in with `respondFixture`'s `login/`), `fixtureNode(shortname)` (a
  fixture node as stored after a sync), and `respondFixture(request)` (`FakeServer.kt`: the live-API fixtures by
  path, what a full sync receives; add each newly synced resource there). Reuse them instead of re-wiring.
  Rules that depend on "today" get a fixed `kotlin.time.Clock` (`object : Clock { override fun now() = … }`, at
  noon UTC so the date is the same in every European time zone).
- API fixtures live in `commonTest/.../fixtures/` as Kotlin string constants (common tests have no
  resource loading), captured from the live API with the capture date in the KDoc; synthetic additions
  are labelled as such. Responses that need an account are captured once from the **test server** with test
  credentials kept outside the repository (`~/TestKeys/.mes-test.env`, read in the shell, never printed), then
  sanitized: personal values replaced, the token a placeholder, both hosts and every credential grepped for
  before writing. An endpoint whose success answer is personal data (a member's status) is only probed with made-up ids
  (its error shapes); its success fixtures are synthetic, built from the legacy model, and say so. A body that was not
  kept from a probe is labelled "representative".
- Work a ViewModel starts in `init` (a refresh, a sync) runs on the client's thread: don't read
  `TestEnvironment.requests` or storage right after creating it. Wait for a signal from the fake server (a
  `CompletableDeferred` completed in `handler`, awaited with a real-time timeout), or make that request fail when
  the test is about something else.
- For failure cases prefer a 4xx response: GET 5xx responses and exceptions are retried by the client
  with exponential back-off, which makes tests slow.
- Platform code that host tests cannot run (Keystore, Keychain, `LocaleManager`) is verified on the
  emulator/simulator and recorded in the change's verification task.
- A fake's `var` property must not be named after an interface setter: `var language` and
  `fun setLanguage(String)` clash on the JVM (`CONFLICTING_JVM_DECLARATIONS`). Name the state differently
  (`FakeLanguageProvider.current`, which stands for a change made outside the app) and record the calls
  (`setCalls`).
- Room migrations: `SchemaHistoryTest` (host) pins the committed schemas; `AppDatabaseMigrationTest` (device,
  `MigrationTestHelper`) migrates every old version to the latest and reads the result through a DAO. Data
  tests there insert rows with raw SQL in the old version's columns (doc 02).

## Git Workflow

- Platform, CLI, base branch and branch-naming formula: see `project-standards.md § Git & Platform` (single source of truth)
- Commits in English, imperative, max 72 chars subject line
- Small focused branches — one concern per branch

## Error Handling

| Layer | Contract |
|---|---|
| RemoteDS | `safeRequest` → `ApiResult<T>`; never throws |
| DAO / CacheDS | throws only on programming errors |
| Repository | `ApiResult`; logs failures with `Logger.e` (Kermit) |
| Use case | aggregates `ApiResult`s and returns the failures |
| ViewModel | `result.toUiError()` → `UiState.error`; no exception escapes `viewModelScope.launch` |

Django form errors (`{"field": ["msg"]}`) are turned into a readable message by
`toApiError()` inside `safeRequest`, which keeps them as `fieldErrors` and joins them into `message`.
Don't check connectivity before syncs: `safeRequest` already returns `NetworkError`.
