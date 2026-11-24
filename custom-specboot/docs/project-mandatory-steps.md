# Project-specific Mandatory Steps

> **Project layer** — owned by your project. `specboot update` never overwrites
> this file. Referenced from `openspec-tasks-mandatory-steps.md`.

Additional steps that every `tasks.md` must include for MES Mobile App (Kotlin
Multiplatform, Android + iOS), beyond the generic ones in
`openspec-tasks-mandatory-steps.md`.

## Before implementation

- **Read the architecture spec**: the first implementation task reads
  `docs/architecture/README.md` and the layer docs the change touches; new features start from a
  copy of `docs/architecture/07-golden-feature.md`.
- **Legacy reference (migration changes)**: list the legacy Java classes being replaced
  (`/home/julio/AndroidstudioProjects/MES_Android/app/src/main/java/net/mercadosocial/moneda/...`)
  and the target files/layers. The legacy repo is **read-only** — never modify it from this project.
- **Characterization tests first**: for ported behavior, add `commonTest` tests that pin the legacy
  behavior (DTO parsing with real JSON, filters, sorting, date formats, node/language fallbacks)
  before or together with the implementation.
- **Legacy UI analysis (migration changes with screens)**: a task reads each legacy layout behind the
  unit's screens (`res/layout`, and the styles, dimens, colours, fonts, drawables and strings they use),
  captures the legacy screens on the emulator, and maps them to the tokens and components of
  `docs/architecture/09-legacy-ui.md`. Legacy UX or accessibility problems found there are listed: minor ones
  are fixed keeping the look and recorded in doc 09; important ones (layout, navigation, behaviour) go to the
  user before the design is final.

## During implementation

- **New libraries**: if the change needs a library, check it against the catalog in
  `docs/architecture/01-project-structure.md`. If it is not listed, stop and ask the user before
  adding it. Versions go only in `gradle/libs.versions.toml`.
- **Room schema change**: bump `AppDatabase.version` **before the first build with the changed entity**, add
  `AutoMigration(from = N, to = N+1)` with a one-line comment, build to regenerate `shared/schemas/`, and commit
  the new schema JSON. Verify `git diff shared/schemas/` touches only the new version's file (a build at the old
  version rewrites the committed one, doc 02).
  Never use destructive migration. Pin the new version's `identityHash` in `SchemaHistoryTest` and run
  `AppDatabaseMigrationTest` on the device; add a data test there if the migration moves data (doc 02). Add a
  manual upgrade task (previous build, then this one over it, online) only when the change relies on the sync
  filling the new columns.
- **Koin wiring**: register every new DAO, RemoteDS, repository and use case in `dataModule` and
  every ViewModel in `viewModelsModule` (grouped by `// --- feature ---`); platform services in
  both `platformModule`s (`androidMain` **and** `iosMain`).
- **Forms**: a spec whose screen has a text field and a submit (button or keyboard action) includes a
  "Keyboard closes on submit" requirement, with one scenario per submit; the code wraps each submit with
  `rememberSubmitAction` (with the form's `SubmitFocusSink`) and a UI test asserts the field lost focus, on
  Android 8.1 and 15 (`frontend-standards.md`).
- **Strings**: every new user-visible string in `composeResources/values/strings.xml` (es) **and**
  `values-eu/strings.xml` (eu), reusing legacy texts where they exist.
- **Navigation**: new screens get a `Routes.<X>` (also registered in `navSavedStateConfiguration`) and an
  `entry<Routes.<X>>` in the feature's `ui/navigation.kt` (`<feature>Entries(backStack)`), called from `Navigation.kt`.
- **Device data**: if the change replaces a legacy SharedPreferences key, state whether it is
  migrated or dropped (see `data-model.md` invariant 4) and test the migration.
- **Secrets**: base URLs, the map style URL, API keys, `google-services.json` and iOS equivalents stay in
  git-ignored files; add a template file when introducing a new one. A new instance setting gets a documented
  empty key in `instance.properties.template`, a check in `generateInstanceConfig` and an `InstanceConfig` const
  (`backend-standards.md`, API Layer).

## Verification

- `./gradlew :shared:testAndroidHostTest` passes (paste the summary).
- `./gradlew :androidApp:assembleDebug` succeeds.
- `./gradlew :shared:iosSimulatorArm64Test` passes, or the task states explicitly that it was not
  run (requires macOS/Xcode) — iOS compilation must not be silently skipped.
- **UI changes**: instead of `/ui-verify` (browser-only, not applicable), verify the flow on an
  Android emulator (`./gradlew :androidApp:installDebug`) — and the iOS simulator when the change
  targets iOS — and record what was checked. Compare with the legacy app's behavior for ported screens.
- **Visual comparison (screens)**: capture every new or changed screen in the new app and in the legacy
  app with comparable data, on the Android 8.1 emulator, and compare them side by side (doc 09, "Capturing the
  legacy app"). Every visible difference is a recorded fix or a user decision; anything else is fixed. Also
  check Android 15 (insets), Basque (long labels) and the system dark mode (the app stays light). A screen with the
  map needs an arm device or an x86_64 emulator (no x86 MapLibre build, `frontend-standards.md` UI traps).
- **Architecture check**: no `android.*` / `java.*` / `platform.*` imports in `commonMain`
  (`grep -rnE "^import (android|java|platform)\." shared/src/commonMain` prints nothing).

## After implementation (migration changes)

- Mark the unit's status in `docs/migration/inventory.md` (§1 table, §4 graph and order, §5.1 keys it
  migrated or dropped) and update `docs/plan.md` if the phase status changed. The legacy app is replaced in
  one release at parity (inventory Q8), so there is no Java code to remove per unit.
