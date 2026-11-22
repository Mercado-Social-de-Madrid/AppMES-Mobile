# Architecture improvements — proposal

Status: **applied** (2026-11-19). Decisions and corrections are folded into `docs/architecture/`
(01–08), `CLAUDE.md`, `README.md`, `docs/plan.md` and the custom-specboot standards and agents. D3 is
deferred. See "Application notes" at the end for what changed while applying.

This report reviews the architecture spec (`docs/architecture/README.md`, 01–08) and proposes changes
that make it more robust and up to date. It is written now on purpose: the spec has not been compiled
yet (Phase 0b), and every pattern in `07-golden-feature.md` will be copied into every migrated feature,
so changes are cheapest before the first real feature exists.

How to read it:

- **Part 1 — Decisions** lists the changes that need a choice from the team: they change
  behaviour visible to users, add libraries outside the approved catalog, depend on the backend, or
  depart from a pattern adopted unchanged from Festiverso. Each one has options, a recommendation and
  what happens if it is postponed.
- **Part 2 — Technical improvements** is informative. These are corrections or refinements with a clear
  right answer; they only need a review when the spec is edited.
- **Part 3** summarizes everything and proposes next steps.

---

## Part 1 — Decisions

### D1. Navigation library — decided: Navigation 3 (confirmed in Phase 0b)

**Decision.** Recommended option: adopt Navigation 3, with one graph per feature and deep links. Phase 0b
confirms it by implementing the golden feature's list → detail flow; if it is not viable there, fall back
to navigation-compose. Compose Multiplatform supports Navigation 3 on all its platforms since CMP 1.10
(January 2026), with the artifact `org.jetbrains.androidx.navigation3:navigation3-ui`. Before Phase 0b,
check which version of that artifact is stable and compatible with CMP 1.12.

**Context.** The spec mandates `org.jetbrains.androidx.navigation:navigation-compose` with type-safe
routes and a single `NavHost` in `Navigation.kt` (doc 04). Navigation 3 (`navigation3`) is the newer
navigation library from the Android team, also published for Compose Multiplatform by JetBrains, and
Koin offers an integration for it.

**Options.**

| | navigation-compose (current spec) | Navigation 3 |
|---|---|---|
| Model | Library-owned back stack, `NavController` | The back stack is a plain list owned by the app (`SnapshotStateList<Route>`) |
| Adaptive layouts (list-detail on tablets / iPad) | Manual | Built-in "scenes" for multi-pane layouts |
| Maturity in KMP | Stable, widely used, Festiverso uses it | AndroidX stable since late 2025; multiplatform support since CMP 1.10 (Jan 2026) |
| Consistency with Festiverso | Same | Different |

**Recommendation.** Evaluate Navigation 3 during Phase 0b by implementing the golden feature's
list → detail flow with it. If the multiplatform artifacts are stable at that point, adopt it; otherwise
keep navigation-compose. Whichever is chosen, also adopt:

- **One navigation graph per feature** (`NavGraphBuilder.productsGraph(...)` or the Nav3 equivalent in
  `features/<feature>/ui/navigation.kt`) instead of one ever-growing `Navigation.kt`.
- **Deep links** in the spec: invitation links and links from news/offers will need Android App Links
  and iOS Universal Links routed into the navigation layer.

**Justification.** The navigation model is the hardest thing to change later: every screen and every
callback depends on it. MES has candidate multi-pane screens (entity list + detail, entity list + map),
which is exactly what Navigation 3 targets.

**If postponed.** Each migrated feature adds routes to the old model; switching later means touching
every feature.

---

### D2. One-shot events (`UiAction`) model — decided: options 1 + 2

**Decision.** `StateFlow<UiAction>` with compare-and-clear `onActionDone(handled)` for navigation-like
actions; a message queue in `UiState` for snackbars, alerts and validation messages.

**Context.** Doc 08 (row 5) keeps Festiverso's `StateFlow<UiAction>` + `onActionDone()` and drops
`SharedFlow`. This is already listed as an open point in `docs/plan.md`.

**Problem with the current pattern.** A `StateFlow` keeps only the latest value and ignores values equal
to the current one:

- Two actions emitted quickly (for example `ShowAlert` and then `Close`) → only the last one is seen.
- The same action emitted twice (`ShowAlert(EmailRequired)` after a second failed submit, if
  `onActionDone()` has not run yet) → it fires once.
- `onActionDone()` sets `None` unconditionally, so it can erase a newer action that arrived while the
  screen was handling the previous one (for example during a suspending `showSnackbar`).

**Options.**

1. **Keep `StateFlow<UiAction>`, fix the reset**: `onActionDone(handled)` does
   `_action.compareAndSet(handled, UiAction.None)`. Minimal change; still conflates bursts.
2. **Events as state, with a queue** (the approach recommended in Android's architecture guidance):
   `UiState.messages: List<UserMessage>` with an id per message, and `onMessageShown(id)` removes it.
   Navigation results (`Close`, `OpenLink`) can stay in option 1.
3. `Channel`/`SharedFlow`: rejected already in doc 08, because events are lost when nobody is collecting.

**Recommendation.** Option 1 for navigation-like actions, plus option 2 for user-facing messages
(snackbars, alerts, validation messages).

**Justification.** It keeps Festiverso's familiar shape while removing the lost/duplicated event
cases, which show up as "the error message didn't appear the second time" bugs.

**If postponed.** Low cost to change later, but every ViewModel copied from the golden feature
inherits the bug.

---

### D3. Offline-first UX contract — DEFERRED (not applied)

> Deferred on 2026-11-19. The text below is kept for when it is picked up again; the golden feature
> keeps its current list behaviour (full-screen error on a failed sync).

**Decision.** The UI table below is the standard for every list screen; syncs run on app start,
pull-to-refresh, return to foreground when data is stale, and when connectivity returns. Background sync
is out of scope. **Still open:** the staleness threshold N per resource (proposed default to confirm:
24 h for entities and categories, 1 h for news and offers) and whether the API supports `ETag` /
`If-Modified-Since`.

**Context.** The spec says local storage is the single source of truth, but the golden feature does not
behave offline-first (see T8 for the code details):

- the list replaces cached data with a full-screen error when a sync fails;
- an empty database shows an empty list instead of a loading state before the first sync;
- nothing defines when syncs run, nor how old cached data may be.

**Decisions needed (product + technical).**

1. **What the user sees** in each case:

   | Cached data | Sync | Proposed UI |
   |---|---|---|
   | none | in progress | full-screen loading |
   | none | failed | full-screen error with retry |
   | present | in progress | data + pull-to-refresh indicator |
   | present | failed | data + non-blocking snackbar ("couldn't update, showing saved data") |
   | none | succeeded, empty | empty-state view |

2. **When syncs run**: on app start, on pull-to-refresh, on return to foreground if data is older than
   N minutes, and when connectivity comes back. N per resource (entities change rarely; news/offers more
   often).
3. **Freshness metadata**: store `lastSyncedAt` per resource (Settings or a `SyncMetadata` table). If the
   MES API supports `ETag` / `If-Modified-Since`, use conditional requests to save data and battery.
4. **Background sync** (WorkManager / BGTaskScheduler): not needed now; decide explicitly that it is out
   of scope.

**Recommendation.** Adopt the table above as the standard behaviour for every list screen, and the
foreground-staleness rule for syncs.

**Justification.** The app is used in shops to show the member card and browse entities, often with poor
connectivity. Showing saved data with a warning is far more useful than an error screen.

**If postponed.** Every feature will implement its own variant; unifying later means revisiting every
list screen.

---

### D4. Scoping data by territorial node and language — decided: option A

**Decision.** Clear synced tables and resync on node or language change; local-only tables keyed by
`nodeId`; `NodeHolder` read by the `HttpClient`. **Confirmed:** the API localizes content by
`Accept-Language`, so a language change must clear and resync localized content. **Still open:** how the
API selects the node (host, path or header), and how the user picks the node (first launch, profile,
both). **Answered:** the node id is in the path (`nodes/{idNode}/…`); the user picks the node on first
launch and can change it from the menu.

**Context.** MES is scoped to a territorial node (Madrid, Euskadi…) and works in Spanish and Basque. The
spec does not say how these affect networking or the cache:

- the base URL (or a path/header) depends on the selected node;
- cached content (entity descriptions, news, categories) is in the language that was active when it was
  synced.

If the user switches node or language, Room still contains the previous node's or language's data.

**Options.**

| Option | Pros | Cons |
|---|---|---|
| A. Clear all synced tables on node/language change, then resync | Simplest; one database | Brief empty state after switching; local-only state (favourites, read flags) must be keyed per node or it is lost/mixed |
| B. `nodeId` (and `lang`) column on synced entities, queries filter by the current one | Instant switching back and forth | Every DAO query and primary key carries the scope; easy to forget a filter |
| C. One Room database file per node | Strong isolation, simple queries | Several DB instances; Koin must rebind on switch |

**Recommendation.** Option A, with local-only tables (favourites, read flags) keyed by `nodeId`.
Add a `NodeHolder` (same pattern as `SessionHolder`) read by the `HttpClient`'s `defaultRequest` and the
language header, and a single `ChangeNodeUseCase` / `ChangeLanguageUseCase` that clears and resyncs.

**Justification.** Users rarely switch node; switching language is more frequent but a resync is cheap.
Option A keeps every DAO simple.

**Needs input from the backend**: is the node selected by host, path or header? (`Accept-Language`:
confirmed.)

---

### D5. Session security and expiry — decided: `SecureStorage` + 401 → login

**Answered:** the API has no refresh tokens, so a `401` on an authenticated request clears the session
and sends the user to login.

**Decision.** A `SecureStorage` interface bound in `platformModule`: `KeychainSettings` on iOS, a small
Android Keystore wrapper on Android (chosen over DataStore + Tink because it adds no library), with the
files excluded from Android backups. **Still open:** whether the API issues refresh tokens, which decides
between Ktor `Auth` with `refreshTokens` and "401 → clear session → login".

**Context.** The session token is stored through multiplatform-settings (SharedPreferences /
NSUserDefaults), which is **not encrypted**. The member card and profile contain personal data. The spec
also does not define what happens when the API answers `401`.

**Decisions needed.**

1. **Secure storage** for the token (and cached member-card data):
   - iOS: `KeychainSettings` (part of multiplatform-settings, no new library).
   - Android: Keystore-backed encryption. Note that `androidx.security:security-crypto`
     (`EncryptedSharedPreferences`) is deprecated; the alternatives are DataStore + Tink, or a small
     Keystore wrapper behind a `SecureStorage` platform interface. Exclude these files from Android
     backups either way.
2. **Expiry policy** (depends on the backend): does the API issue refresh tokens? If yes, use Ktor's
   `Auth { bearer { loadTokens { }; refreshTokens { } } }`. If no, a `401` must clear the session and
   navigate to login, through a session-expired signal in `SessionHolder` observed by
   `NavigationViewModel`.

**Recommendation.** Bind a `SecureSettings`/`SecureStorage` interface in `platformModule` (Keychain on
iOS, Keystore-based on Android) and define the 401 behaviour in doc 02/05.

**Justification.** Tokens in plain preferences can be extracted from backups and rooted devices.
Without a 401 rule, an expired session shows as random "error" messages on every screen.

---

### D6. Key-value storage — decided: option 1 (observable multiplatform-settings)

**Decision.** Keep multiplatform-settings, bind `ObservableSettings`, add
`multiplatform-settings-coroutines` to the catalog, and have each `CacheDS` expose a `Flow`/`StateFlow`.

**Context.** `CLAUDE.md` says "the UI observes Room/Settings via `Flow`", but the `CacheDS` pattern in
doc 02 is a plain `var` property, which **cannot be observed**. The catalog includes
`multiplatform-settings` `-no-arg` and `-serialization` but not the coroutines extension.

**Options.**

1. **Keep multiplatform-settings, make it observable**: bind `ObservableSettings`, add
   `multiplatform-settings-coroutines`, and have each `CacheDS` expose a `Flow`/`StateFlow` next to its
   setter. Small change, same library as Festiverso.
2. **Switch to DataStore Preferences** (multiplatform): asynchronous, `Flow`-native, transactional
   updates. Departs from Festiverso and requires rewriting the `CacheDS` pattern.

**Recommendation.** Option 1. It fixes the inconsistency with minimum change; DataStore can be
reconsidered if synchronous main-thread reads become a problem.

---

### D7. Amounts — decided: `Double`

**Decision.** Amounts are represented as `Double` (euros only; the social currency is no longer used),
as the golden feature already does (`unitPrice: Double?`). No change to the spec.

**Caveat to document in the spec.** Binary floating point cannot store most decimal values exactly
(`0.1` is really `0.1000000000000000055…`). This is harmless when amounts are only received from the API
and displayed, which is the expected use. It matters only if the app does arithmetic on them. Conventions:

- Format for display in one shared helper, always rounded to 2 decimals (`12.5` → `12,50 €`).
- Never compare amounts with `==`; compare with a tolerance or after rounding to cents.
- If the app ever has to add up or discount amounts, round to cents after each operation.

---

### D8. Test strategy and test libraries — decided: option 1, libraries approved

**Decision.** Test the real data layer against `MockEngine` and an in-memory Room database; interfaces
only where a ViewModel test needs them. Approved for tests: `kotlinx-coroutines-test`, Turbine,
`ktor-client-mock`, `koin-test`.

**Context.** Doc 06 says fakes "subclass" concrete repositories/data sources. Kotlin classes are
`final` by default, so this does not compile unless every class is made `open`.

**Options.**

1. **Test the real data layer against fake infrastructure**: Ktor `MockEngine` for RemoteDS/HTTP and an
   in-memory Room database for DAOs. Repositories are tested for real; ViewModels are tested with real
   repositories on top of those fakes. No interfaces needed.
2. **Interfaces for repositories** (`ProductsRepository` interface + `DefaultProductsRepository`), with
   hand-written fakes for ViewModel tests. More boilerplate; departs from "repositories are concrete".

**Recommendation.** Option 1 as the default; introduce an interface only where a ViewModel test needs to
control a repository's behaviour precisely.

**Libraries to approve for `commonTest`** (outside the current catalog): `kotlinx-coroutines-test`,
Turbine (testing `Flow`s), `ktor-client-mock`, `koin-test`. All are standard in KMP projects.

---

### D9. Automated enforcement of the architecture rules — decided: approved

**Decision.** Konsist architecture tests, Koin `verify()` test, and detekt with the Compose rules set are
approved as build/test-only tools. detekt runs in CI once CI exists.

**Context.** The hard rules (no `android.*` in `commonMain`, package == folder, UI never touching DTOs
or entities, Material 3 only) are enforced only by documentation and agent instructions. CI is not set
up yet.

**Proposal.**

- **Architecture tests** with Konsist in `commonTest`/`androidHostTest`: imports per source set,
  package == folder, layer dependencies (`ui` must not import `*Response` / `*Entity`), naming
  (`*RemoteDS`, `*Repository`), no `androidx.compose.material.` (M2) imports.
- **Koin graph check**: a JVM test calling `verify()` on the modules, so a missing binding fails CI
  instead of crashing at runtime.
- **Static analysis**: detekt with the Compose rules set (or ktlint), run in CI once it exists.

**Decision needed.** Approve Konsist and detekt as build/test-only tools.

**Justification.** The migration will be done largely by agents across many features; mechanical checks
catch drift that reviews miss.

---

### D10. Logging library — decided: Kermit

**Decision.** Use Kermit (Touchlab) instead of Napier. Kermit is the actively maintained KMP logger and
supports crash-reporting integrations. Napier's release activity has slowed considerably.

**Impact on the spec.** Replace Napier with Kermit in the core stack (doc 01), the logging rules
(doc 06), the entry points (doc 05) and every example (`Napier.e("...")` → `Logger.e { "..." }`). Record
the change in doc 08, since Napier was adopted unchanged from Festiverso. Doing it before Phase 0b avoids
touching every repository later.

Whichever is chosen, `:shared` has no `BuildConfig`: "debug builds only" needs an `isDebug` value from an
`AppInfo` platform service, set from each entry point.

---

## Part 2 — Technical improvements (informative)

These do not need a decision; they should be applied when the corresponding doc is edited.

### Data layer (doc 02)

**T1. `safeRequest` must not swallow cancellation.** The spec says it "catches every exception into
`NetworkError`", which includes `CancellationException`. A cancelled `viewModelScope` then keeps running
and records a fake network error. The implementation should be written in the spec (not "copy
Festiverso's verbatim") and tested:

```kotlin
suspend inline fun <reified T> safeRequest(block: () -> HttpResponse): ApiResult<T> = try {
    val response = block()
    if (response.status.isSuccess()) ApiResult.Success(response.body<T>())
    else ApiResult.Error(response.status.value, response.parseErrorBody())
} catch (e: CancellationException) {
    throw e
} catch (e: SerializationException) {        // also Ktor's JsonConvertException
    ApiResult.UnexpectedError(e)
} catch (e: Exception) {
    ApiResult.NetworkError(e)
}
```

**T2. Clearer failure types in `ApiResult`.**
- Parse failures are currently `NetworkError`, so a server contract change shows "no connection".
  Add `UnexpectedError` (mapped to a generic "something went wrong" in `toUiError()`).
- Add `sealed interface Failure : ApiResult<Nothing>` implemented by the error cases, so
  `onFailure(block: (ApiResult.Failure) -> Unit)` needs no unchecked cast.
- Keep the structured field errors (`fieldErrors: Map<String, List<String>>`) next to the legible
  message, so forms (profile, invitations) can show errors per field.

**T3. Ktor client configuration.**
- `defaultRequest { url(baseUrl) }` instead of string concatenation in `ApiEndpoint`
  (`url: String?` can currently produce `"null/api/v1/..."`).
- `HttpTimeout` with explicit connect/request timeouts.
- `HttpRequestRetry` limited to idempotent requests (GET), with exponential backoff.
- `Logging`: `sanitizeHeader { it == HttpHeaders.Authorization }`, and `LogLevel.NONE` in release.
- `Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }` so missing fields
  and unknown enum values don't fail the whole response.

**T4. Room sync and migrations.**
- Replace `deleteAndInsertAll` (delete everything, insert everything) with `@Upsert` plus deleting rows
  whose ids are not in the response. This avoids churning every row, works with foreign keys, and keeps
  the same single-transaction guarantee. Mind SQLite's bound-parameter limit for large `NOT IN` lists
  (or use a sync-generation column).
- In `BaseDao`, prefer `@Upsert` over `@Insert(onConflict = REPLACE)`: `REPLACE` deletes and re-inserts,
  which fires cascades.
- Allow a hand-written `Migration` or an `AutoMigrationSpec` when `AutoMigration` cannot express a change
  (renames, splits). "Never destructive" stays.
- Add migration tests (Room's `MigrationTestHelper` on the Android host tests) against the committed
  `schemas/`. **Done 2026-11-22** (doc 02): `room3-testing` in the device tests, since `sqlite-bundled` has no
  host binary, plus a host test that pins each schema's `identityHash`.

**T5. Session token available from the first request.** `SessionHolder` starts as `null` and is filled
later by `AuthRepository`, so requests right after a cold start go out without the token. Initialize it
from storage when it is created (Settings reads are synchronous), or use the Ktor `Auth` plugin's
`loadTokens` (see D5).

### Domain layer (doc 03)

**T6. `RefreshAllDataUseCase` robustness.**
- Wrap the work in `try { } finally { syncing = false }`; today an exception leaves `syncing = true`
  forever.
- Guard against concurrent runs with a `Mutex` (it is a `single`, and several screens can trigger it).
- Return or expose an aggregated result (which syncs failed), as doc 06 already requires.
- Remove the `isConnected()` pre-check: it is racy and redundant, because `safeRequest` already returns
  `NetworkError`. Expose connectivity as a `Flow<Boolean>` instead, for an offline banner and for
  retrying when the connection returns (D3).

**T7. Initial state without placeholder objects.** `emptyX()` as the initial `UiState` value renders a
blank `Product(0, "")` for a moment and cannot tell "not loaded" from "not found". For detail screens,
prefer `product: Product?` or a small sealed `Loading / Content / NotFound`. `emptyX()` can stay for
previews and form defaults. (This departs from a pattern adopted unchanged from Festiverso; record it in
doc 08.)

### Presentation layer (doc 04)

**T8. Golden feature fixes** (implements D3):
- `loading` must stay `true` until the first sync finishes when the database is empty; today it becomes
  `false` as soon as Room emits an empty list.
- Trigger the initial sync, and give `onRefresh` an `isRefreshing` flag (Material 3 `PullToRefreshBox`).
- Clear `syncError` when a retry starts.
- Don't replace cached data with `UnknownErrorView` when a sync fails (`07-golden-feature.md`, line 237).
- Don't draw `LoadingIndicator` and the list at the same time.
- Detail screens observe `observeProductById(id): Flow<Product?>` instead of a one-shot read, so a sync
  in the background updates them.

**T9. `onActionDone(handled)` with `compareAndSet`** (implements D2 option 1):

```kotlin
fun onActionDone(handled: UiAction) { _action.compareAndSet(handled, UiAction.None) }
```

**T10. Load on collection, not in `init {}`.** Starting work from `onStart { }` before `stateIn(...)` (or
from the `WhileSubscribed` flow) avoids doing work for ViewModels whose screen is not visible and makes
ViewModel tests deterministic.

**T11. Route arguments.** With Navigation 3 (D1), each back-stack entry is the route object itself, so
the ViewModel receives the route (or its id) directly when the entry is built, through Koin's
Navigation 3 integration or `parametersOf(route)`. The spec should show one way only. If the project falls
back to navigation-compose, use `savedStateHandle.toRoute<Routes.ProductDetail>()` in the ViewModel
instead of `parametersOf(id)`.

**T12. Use common Compose APIs before writing platform services.**
- Opening web links: `LocalUriHandler.current.openUri(url)` works on both platforms; a `LinkOpener`
  platform service is only needed for things like an in-app browser or maps.
- Back handling: use `NavigationBackHandler` from `navigationevent-compose` in common code, which is
  the direction Compose Multiplatform has taken since 1.10 (the older `PredictiveBackHandler` is
  deprecated). `expect fun AppBackHandler` is then unnecessary. Confirm the exact API in CMP 1.12.

### DI (doc 05)

**T13. Koin graph verification** in tests (see D9), and keep the rule "no `by inject()` in classes".

### Conventions (doc 06)

**T14. Fix the testing paragraph**: it says fakes "subclass" concrete classes, which does not compile
with final Kotlin classes (see D8).

---

## Part 3 — Summary and next steps

| # | Item | Type | Docs affected | Priority |
|---|---|---|---|---|
| D1 | Navigation 3 + per-feature graphs + deep links | Decided (confirm in 0b) | 01, 04, 05, 07, 08 | High (hard to change later) |
| D2 | `UiAction` compare-and-clear + message queue | Decided | 04, 07, 08 | High |
| D3 | Offline-first UX contract and sync policy | Decided (N per resource open) | 02, 03, 04, 07 | High |
| D4 | Clear-and-resync on node/language change | Decided (node selection open) | 02, 05 | High |
| D5 | `SecureStorage` + 401 policy | Decided (refresh tokens open) | 02, 05 | High |
| D6 | Observable multiplatform-settings | Decided | 01, 02 | Medium |
| D7 | Amounts as `Double` + formatting/comparison conventions | Decided | 06 | Low |
| D8 | Real data layer on `MockEngine` + in-memory Room; test libraries | Decided | 01, 06 | Medium |
| D9 | Konsist, Koin verify, detekt | Decided | 01, 06 | Medium |
| D10 | Kermit instead of Napier | Decided | 01, 02, 05, 06, 07, 08 | Low |
| T1–T5 | Data layer corrections | Informative | 02 | High (T1, T2) |
| T6–T7 | Domain layer corrections | Informative | 03 | Medium |
| T8–T12 | Presentation corrections | Informative | 04, 07 | High (T8) |
| T13–T14 | DI and conventions | Informative | 05, 06 | Low |

Open items (none blocks editing the docs; each is written as a placeholder until answered):

- **Backend:** how the node is selected (host, path or header) — D4; refresh tokens or not — D5;
  `ETag` / `If-Modified-Since` support — D3.
- **Product:** staleness threshold per resource — D3; where the user picks the node — D4; whether each
  node has its own branding (affects doc 08 row 13, static `AppTheme`).
- **Versions:** stable Navigation 3 multiplatform artifact compatible with CMP 1.12 — D1; exact common
  back-handler API in CMP 1.12 — T12.

Next steps:

1. Apply the decisions and the Part 2 corrections to `docs/architecture/`, adding a row per departure to
   `08-differences-from-festiverso.md`, and update `CLAUDE.md`'s hard rules where they change.
2. Validate the result in Phase 0b by implementing the golden feature for real, as already planned in
   `docs/plan.md`.

---

## Application notes (2026-11-19)

Answers received: no refresh tokens (D5); node id in the path, picked on first launch and from the menu
(D4); no per-node branding; Navigation 3 adopted (D1); D3 deferred; `AppBackHandler` kept (T12).

Compatibility check for D1 (Maven Central metadata, to be confirmed by the Phase 0b build):
`org.jetbrains.androidx.navigation3:navigation3-ui` 1.2.0 requires Compose ≥ 1.10, AndroidX lifecycle
≥ 2.10 and Kotlin stdlib ≥ 2.2.20; the project has CMP 1.12.1, lifecycle 2.11.0 and Kotlin 2.4.20.
`lifecycle-viewmodel-navigation3` 2.11.0 matches. `koin-compose-navigation3` is not used (experimental).

Refinements made while applying:

- **D4**: the legacy API scopes node content by path (`nodes/{idNode}/…`), so RemoteDS methods take
  `nodeId` instead of a `NodeHolder` header. Instead of separate node/language use cases,
  `RefreshAllDataUseCase` stores the `(nodeId, language)` of the last sync and clears node tables when it
  differs; this also covers language changes made while the app was closed. The content language follows
  project-standards rule 5 (fall back to `es` when the node doesn't enable the app language), via a
  common `ContentLanguageProvider`.
- **No default node**: `project-standards.md` and `data-model.md` said "default node on first run:
  Madrid"; both now say the user picks it, and updating users keep their legacy `current_node`.
- **D5**: the legacy app only uses `Authorization: Token <api_key>` (the `ApiKey` format is defined but
  unused) and sent it only to profile endpoints. The spec sends it on every request to the API host — and
  never to other hosts such as the Fediverse server. To verify when the auth feature is ported.
- **D6**: one key per value (objects as JSON) observed with `-coroutines` flows; `-no-arg` and
  `-serialization` are no longer needed. `ObservableSettings` is bound per platform.
- **D8**: repositories are tested with fake DAOs (DAOs are interfaces) rather than an in-memory Room
  database, which needs a `Context` on Android host tests; DAO queries are tested on in-memory Room where
  no `Context` is needed. `multiplatform-settings-test` (`MapSettings`) was added to the test libraries.
- **T8**: only the parts independent of D3 were applied (no loading indicator over the list, error cleared
  on retry, reactive detail screens). Loading-until-first-sync, pull-to-refresh and "cached data + snackbar"
  wait for D3.
- **T10**: applied to list and detail screens (reactive `stateIn`); forms keep `init {}` so user edits are
  not reloaded on re-subscription.
- **T11**: route arguments go from the Navigation 3 route object through `parametersOf(route.id)`.
- **T12**: `LocalUriHandler` replaces `LinkOpener` for web links; `AppBackHandler` stays.
