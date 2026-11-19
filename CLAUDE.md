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
- RemoteDS calls go through `safeRequest {}` → `ApiResult<T>` (`Success` / `Error` / `NetworkError` / `UnexpectedError`). Repositories return `ApiResult` and never throw on API errors. Never swallow `CancellationException`.
- The UI observes Room/`ObservableSettings` via `Flow`. Network data is synced into storage first. Room holds one node + one language at a time. Secrets go in `SecureStorage`.
- ViewModel: one `state: StateFlow<UiState>` (user messages as a `messages` queue inside it), optional `action: StateFlow<UiAction>` + compare-and-clear `onActionDone(handled)`. Errors are `UiError`.
- Navigation 3: routes in `Routes : NavKey`, one entry provider per feature (`ui/navigation.kt`). Screens take `viewModel = koinViewModel()` + callbacks, never the back stack. Actions are consumed in `LaunchedEffect`.
- Constructor injection with Koin only (`singleOf`, `viewModelOf`). Platform services are interfaces bound in `platformModule`.
- Material 3 only. Strings come from `composeResources`.
- Only libraries from `docs/architecture/01-project-structure.md` (core + approved catalog).
- Room schema changes: bump the version and add an `AutoMigration` with a comment (`AutoMigrationSpec` or a manual `Migration` only when needed). Never use destructive migration.
- Logging with Kermit only.

Festiverso is a reference for idioms. Where it differs from the spec, the spec wins
(see `docs/architecture/08-differences-from-festiverso.md`).

## Commands

- Android app: `./gradlew :androidApp:assembleDebug`
- Shared tests (JVM): `./gradlew :shared:testAndroidHostTest`
- iOS tests: `./gradlew :shared:iosSimulatorArm64Test`

<!-- custom-specboot SDD harness (line appended by setup.sh; safe to move, do not remove) -->
@custom-specboot/CLAUDE.md
