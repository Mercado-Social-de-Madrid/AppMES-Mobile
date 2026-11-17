# MES Mobile App

Kotlin Multiplatform (Android + iOS, Compose Multiplatform) app. It is being migrated incrementally
from a legacy Java Android app. Its architecture replicates the Festiverso KMP project
(`~/KMPProjects/Festiverso`), normalized.

## Architecture

**Read `docs/architecture/README.md` before writing code.** The spec is binding. When creating a feature,
copy `docs/architecture/07-golden-feature.md`.

Hard rules:
- All app code lives in `:shared`. `:androidApp` only holds `Application`, `MainActivity` and the manifest.
- No `android.*` / `java.*` / `platform.*` imports in `commonMain`.
- Package layout: `features/<feature>/{data,domain,ui}`. Package name == folder path.
- RemoteDS calls go through `safeRequest {}` → `ApiResult<T>`. Repositories return `ApiResult` and never throw on API errors.
- The UI observes Room/Settings via `Flow`. Network data is synced into storage first.
- ViewModel: one `state: StateFlow<UiState>`, optional `action: StateFlow<UiAction>` + `onActionDone()`. Errors are `UiError`.
- Screens take `viewModel = koinViewModel()` + callbacks, never a `NavController`. Actions are consumed in `LaunchedEffect`.
- Constructor injection with Koin only (`singleOf`, `viewModelOf`). Platform services are interfaces bound in `platformModule`.
- Material 3 only. Strings come from `composeResources`.
- Only libraries from `docs/architecture/01-project-structure.md` (core + approved catalog).
- Room schema changes: bump the version and add an `AutoMigration` with a comment. Never use destructive migration.

Festiverso is a reference for idioms. Where it differs from the spec, the spec wins
(see `docs/architecture/08-differences-from-festiverso.md`).

## Commands

- Android app: `./gradlew :androidApp:assembleDebug`
- Shared tests (JVM): `./gradlew :shared:testAndroidHostTest`
- iOS tests: `./gradlew :shared:iosSimulatorArm64Test`

<!-- custom-specboot SDD harness (line appended by setup.sh; safe to move, do not remove) -->
@custom-specboot/CLAUDE.md
