# Migration plan: legacy Java Android app → Kotlin Multiplatform

Goal: migrate the legacy Java Android app to this KMP project (Android + iOS, Compose Multiplatform)
incrementally, replicating the architecture of the Festiverso KMP project (`~/KMPProjects/Festiverso`).

## Current status (2026-10-27)

| Phase | Status |
|---|---|
| 0. Extract architecture spec from Festiverso | ✅ Spec written and revised (2026-11-19, `docs/architecture-improvements-proposal.md`) |
| 0b. Validate spec with a real feature in `:shared` | ✅ Android (2026-11-20) — News + Nodes built, 89 host + 7 device tests, verified on emulators (Android 8.1 and 15); ⏳ iOS needs a Mac |
| 1. Inventory of the Java app | ⏳ Blocked: Java codebase not yet added (`/add-dir <path>`) |
| 2. Strangler skeleton (legacy app + shared modules) | ⬜ Not started |
| 3. Feature-by-feature migration | ⬜ Not started |
| 4. Remove legacy code, bridges and old app | ⬜ Not started |

### Done so far

- Analysed Festiverso: build setup, DI, API layer, Room database, a full feature (`bands`),
  auth/profile flows, `RefreshAllDataUseCase`, navigation, entry points, platform code.
- Decisions taken:
  - Spec is **normalized** Festiverso: same structure and stack, one pattern per concern;
    every deviation is listed in `architecture/08-differences-from-festiverso.md`.
  - **Keep the MES AGP 9 template modules** (`:shared` + `:androidApp` + `iosApp`) instead of
    Festiverso's single-module layout.
  - Docs in **English**.
  - **Core library stack mandatory**; Festiverso's other libraries are an "approved when needed" catalog.
- Written:
  - `docs/architecture/README.md` and `01`–`08` (see index there).
  - `CLAUDE.md` at the project root with the hard rules and commands.
- Not yet done: no build files changed, no code written, and the example code in the spec
  has not been compiled.

### Spec revision (2026-11-19)

The doc 08 normalizations were reviewed and the spec revised following
`docs/architecture-improvements-proposal.md` (decisions D1–D10 and corrections T1–T14): Navigation 3,
`UiAction` compare-and-clear + message queue, content scoped to (node, language), `SecureStorage` and
401 → login, observable Settings, Kermit, `ApiResult.UnexpectedError`, `replaceAll` syncs, tests over
`MockEngine` + fake DAOs with Koin `verify()`/Konsist/detekt. Static `AppTheme` confirmed (no per-node branding).

Still open:
- D3 (offline-first UX contract and sync policy) — deferred.
- iOS: sources compile on Linux, but the framework link, `iosSimulatorArm64Test` and an Xcode run need a Mac.
- The common back handler (`navigationevent-compose`) is to be tried later; `AppBackHandler` stays.

### Questions to settle before Phase 2

- Targets: ship iOS at the same time, or Android first?
- Does the Java app keep an on-device database whose data must survive the migration?
- Release cadence: ship each migrated feature on its own, or in batches?

---

## Phase 0 — Architecture spec

Output: `docs/architecture/` + `CLAUDE.md` (done).

**0b — validate the spec: done for Android (2026-11-20)**, OpenSpec change `validate-spec-with-news-feature`.
The golden feature is the real **News** feature (plus a minimal **Nodes** feature and the content-scoped
sync); doc 07 is generated from its compiled code. 89 host tests (incl. Koin graph and Konsist architecture
checks) pass and the app was verified on an Android 15 emulator against the live API. Spec fixes found while
building are recorded in the change's `tasks.md` notes. **Pending: iOS** (framework link, iOS tests, Xcode run
on a Mac). Steps followed:
1. Add the core libraries to `libs.versions.toml` and `shared/build.gradle.kts`
   (Ktor, Koin, Room 3 + KSP + schemas, multiplatform-settings + coroutines, Kermit, datetime, Navigation 3
   + lifecycle-viewmodel-navigation3, Coil, serialization; test libraries and Konsist/detekt from doc 01).
2. Create the infrastructure: `api/ApiWrapper.kt`, `api/ApiEndpoint.kt`, `database/`, `di.kt` + `platformModule`,
   `SessionHolder`, `shared/ui/` (`AppScaffold`, `LoadingIndicator`, `UiError`…), `theme/`, `shared/navigation/`.
3. Android `Application` class with `initKoin`, and iOS `initKoinIos()`.
4. Build Android and iOS, and run the tests. Fix the spec wherever reality differs.

This infrastructure becomes the foundation for the migration.

## Phase 1 — Java app inventory

Add the Java codebase read-only (`/add-dir <path>`) and produce `docs/migration/inventory.md`:
1. **Feature list**: each screen or flow and its dependencies, grouped into vertical migration units.
2. **Library mapping**, checked against the catalog in doc 01:

   | Java/Android | KMP target |
   |---|---|
   | Retrofit/OkHttp | Ktor client |
   | Gson/Moshi | kotlinx.serialization |
   | Room/SQLite | Room 3 |
   | RxJava / AsyncTask / LiveData | Coroutines + Flow |
   | Dagger/Hilt | Koin |
   | `java.time` / `Date` | kotlinx-datetime |
   | SharedPreferences | multiplatform-settings |

3. **Platform-bound code** (camera, scanners, Bluetooth, NFC, printers, location…). Each becomes
   an interface in `commonMain` with implementations per platform (doc 05).
4. **Dependency order** between features, so shared models and services are migrated first.
5. **Data compatibility**: the existing DB schema and preference keys on devices, and the migration path for them.
6. **Test coverage gaps**: areas that need characterization tests before porting.

## Phase 2 — Strangler skeleton

Keep the app shippable throughout the migration:
1. Import the Java app into this repo as a `:legacyApp` module (or make it the Android app module)
   so it keeps building and releasing.
2. `:legacyApp` depends on `:shared`, so Java code can call the new Kotlin repositories and use cases.
3. **Java interop bridge**: Java can't call `suspend` functions or collect `Flow`s, so add thin adapters
   (callbacks / `CompletableFuture` / Rx wrappers) in `androidMain` or `:legacyApp`.
   These are temporary and get deleted with their Java callers.
4. CI builds all targets and runs the tests.

## Phase 3 — Per-feature migration loop

Order: foundations first (core models, networking, persistence, DI), then features in dependency order.
For each feature:
1. **Spec the slice**: `docs/migration/<feature>.md` with the current behavior, edge cases, and a map
   from Java classes to target files and layers.
2. **Lock down behavior**: characterization tests, or recorded API contracts and DB schema.
3. **Generate the Kotlin code from the spec** (`docs/architecture/`), not by line-by-line translation
   (don't use the IDE Java→Kotlin converter for shared code).
4. **Wire it into the legacy app** through the bridge, behind a feature flag if the change is risky.
5. **Move the UI** to Compose Multiplatform and switch navigation to the new screen.
6. **Delete the Java code** and the bridge code for the feature.
7. **Update `docs/migration/status.md`** (spec → data → domain → presentation → UI → Java removed).

Tooling: a `/migrate-feature <name>` skill that runs this loop and pauses for review after
step 1 and after the data/domain layers.

## Phase 4 — Cleanup

Remove `:legacyApp`, the bridges and the feature flags; `:androidApp` becomes the only Android entry point.
Complete the iOS release if it was deferred.

## Next actions

1. Verify iOS on a Mac: `./gradlew :shared:iosSimulatorArm64Test`, then build and run `iosApp` in Xcode.
2. Start the Phase 1 inventory of the Java app (read-only at `/home/julio/AndroidstudioProjects/MES_Android`).
