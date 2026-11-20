# Proposal

## Why

The architecture spec in `docs/architecture/` was revised on 2026-11-19 (Navigation 3, content scope,
`SecureStorage`, Kermit, `ApiResult.UnexpectedError`…) but none of its example code has been compiled.
Phase 0b of `docs/plan.md` validates it by building the golden feature for real. Using the real **News**
feature instead of the illustrative `Product` checks the spec against the live MES API and leaves the
first migrated feature behind instead of throwaway code.

## What Changes

- **Build setup**: core and test libraries in `gradle/libs.versions.toml` and `shared/build.gradle.kts`
  (Navigation 3, Ktor, Koin, Room 3 + KSP + exported schemas, multiplatform-settings, Kermit,
  kotlinx-datetime/serialization, Coil 3, HTML converter; kotlinx-coroutines-test, Turbine, ktor-client-mock,
  multiplatform-settings-test, koin-test, Konsist).
- **Shared infrastructure** as specified in docs 02–05: `api/` (`ApiEndpoint`, `createHttpClient`,
  `ApiWrapper`), `database/` (`AppDatabase`, `BaseDao`), `di.kt` + both `platformModule`s, `SessionHolder`,
  platform services (`SecureStorage`, `LanguageProvider`; `ConnectivityChecker` waits until a screen needs it), `ContentLanguageProvider`,
  `shared/ui` (`AppScaffold`, `LoadingIndicator`, `UnknownErrorView`, `UiError`, `UserMessage`), `theme/`,
  `shared/navigation` (`Routes`, `Navigation` with `NavDisplay`, `NavigationViewModel`), git-ignored
  instance config with a committed template.
- **Nodes (minimal)**: fetch `nodes/`, node-selection screen shown on first launch, selected node persisted
  in `NodeCacheDS`, changeable later. Legacy `current_node` is migrated on Android.
- **Content sync**: `RefreshAllDataUseCase` with the (node, language) content scope; runs on start and
  after a node change.
- **News**: list and detail of the selected node's news, synced from `nodes/{id}/news/` into Room and
  read offline; banner image, published date, HTML description, "more info" link.
- **Entry points**: `MesApp` (`initKoin`, Kermit) and `MainActivity` on Android; `initKoinIos()` on iOS.
- **Spec fixes**: every place where the code cannot follow `docs/architecture/` as written is corrected
  in the spec, with a row in doc 08 when it departs from Festiverso.
- Removes the template's `Greeting`/`GreetingUtil` sample code.

## Capabilities

### New Capabilities

- `node-selection`: choosing, persisting and changing the territorial node that scopes all content.
- `content-sync`: syncing node content into local storage, scoped to (node, content language).
- `news`: browsing the selected node's news offline (list and detail).

### Modified Capabilities

None (`openspec/specs/` is empty).

## Impact

- **Modules**: `:shared` (all new code), `:androidApp` (`Application`, `MainActivity`, manifest),
  `iosApp/` (`iOSApp.swift` calls `initKoinIos()`), `gradle/libs.versions.toml`, `.gitignore`.
- **Docs**: `docs/architecture/` (fixes found by the build), `docs/plan.md` (Phase 0b status),
  `custom-specboot/docs/project-mandatory-steps.md` (stale `composable<Routes.X>` step).
- **API**: read-only public endpoints `nodes/` and `nodes/{id}/news/`; no authentication needed.
- **Device data**: introduces the KMP `mes_settings` store; legacy `current_node` is migrated, other legacy
  keys are untouched by this change.
- **Platforms**: Android is built, tested and run on an emulator here. iOS sources are written and
  compiled where Kotlin/Native allows on Linux, but `iosSimulatorArm64Test` and the Xcode app **cannot run
  on this Linux machine**; that verification is recorded as pending.

## Non-goals

- Offers, entities, categories, map, member card, auth/profile screens (Login is only a route
  placeholder for session expiry).
- The offline-first UX contract (D3, deferred): no pull-to-refresh, staleness policy or
  "cached data + snackbar" behaviour.
- Push notifications / FCM topic moves, deep-link URLs (the mechanism is built, no URL is mapped yet),
  analytics, crash reporting.
- CI and detekt (no CI exists yet).
- Final visual design: the theme reproduces legacy colours and fonts only as far as needed to validate the
  pattern.
