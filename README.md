# MES Mobile App

Mobile app of the **Mercado Social** network of the Social and Solidarity Economy, for Android and
iOS. Members and provider entities use it to browse the network's entities (list, map, category
filters, semantic search, social-balance badge), read news and offers, show their digital member
card (QR) to get discounts, manage their profile and send invitations. All content is scoped to a
territorial node (Madrid, Euskadi…), in Spanish and Basque.

It is a Kotlin Multiplatform (KMP) app with Compose Multiplatform UI, and an **incremental
migration** of the legacy Java Android app
([`Mercado-Social-de-Madrid/AppMES-Android`](https://github.com/Mercado-Social-de-Madrid/AppMES-Android)).

## Status

The app is being migrated feature by feature from the legacy Java app. The migration phases, the status
of each feature unit and the pending checks (such as the first iOS build on a Mac) are tracked in
[`docs/plan.md`](./docs/plan.md).

## Requirements

- **JDK 17** or newer to run Gradle and AGP 9 (bytecode targets Java 11).
- **Android SDK** with platform 37 (`compileSdk`/`targetSdk` 37, `minSdk` 24).
- **macOS with Xcode** for the iOS app and the iOS tests.
- Gradle comes with the wrapper (`./gradlew`, Gradle 9.6.0). Don't install it separately.

## Project structure

| Path | Role |
|---|---|
| [`shared/`](./shared/src) | KMP library with **all** app code: `commonMain`, `androidMain`, `iosMain`, and tests in `commonTest`, `androidHostTest`, `iosTest` |
| [`androidApp/`](./androidApp) | Android entry point only: `Application`, `MainActivity`, manifest, launcher resources |
| [`iosApp/`](./iosApp) | Xcode project. The Swift entry point calls `MainViewController()` from the `Shared` static framework |
| [`docs/architecture/`](./docs/architecture/README.md) | Binding architecture spec (01–08; 07 is the golden feature to copy) |
| [`docs/plan.md`](./docs/plan.md) | Migration plan and phase status |
| [`gradle/libs.versions.toml`](./gradle/libs.versions.toml) | The only place for dependency versions |
| [`custom-specboot/`](./custom-specboot/README.md) | SDD harness: standards, agents, OpenSpec specs and changes |

Inside `:shared`, code is organised by feature under `net.mercadosocial.moneda`:

```
features/<feature>/data     RemoteDS + DTOs, Dao + Entity, CacheDS, mappers, Repository
features/<feature>/domain   domain models and use cases
features/<feature>/ui       ViewModels and Compose screens
api/  database/  di.kt  shared/ui/  shared/navigation/  theme/  util/
```

The package name always equals the folder path. `commonMain` never imports `android.*`, `java.*` or
`platform.*`.

## Architecture

The architecture is a normalized version of the Festiverso KMP project, and
[`docs/architecture/`](./docs/architecture/README.md) is **binding**. Read it before writing code. In short:

- **Data**: Ktor `RemoteDS` calls go through `safeRequest {}` and return `ApiResult<T>`.
  Repositories sync network data into Room or Settings and never throw on API errors.
- **Domain**: plain domain models and use cases.
- **Presentation**: each ViewModel exposes one `state: StateFlow<UiState>` (plus an optional `action`).
  Screens take `koinViewModel()` and callbacks, never the navigation back stack. Material 3 only, and
  strings come from `composeResources` (es + eu).
- **DI**: constructor injection with Koin. Platform services are interfaces bound in `platformModule`.

The root [`CLAUDE.md`](./CLAUDE.md) lists the hard rules.

## Tech stack

| | Current (template) | Planned core stack |
|---|---|---|
| Language / build | Kotlin 2.4.20, AGP 9.4.1, Gradle 9.6.0 | — |
| UI | Compose Multiplatform 1.12.1, Material 3 | Navigation 3, Coil 3 |
| Data | — | Ktor + kotlinx-serialization, Room 3 (KSP) + sqlite-bundled, multiplatform-settings, kotlinx-datetime |
| DI / logging | — | Koin, Kermit |

The full list, including the "approved when needed" catalog, is in
[`docs/architecture/01-project-structure.md`](./docs/architecture/01-project-structure.md).
Libraries outside that catalog need a team decision before they are added.

## Configuration and secrets

API base URLs, the Google Maps API key, `google-services.json` and the iOS service configuration
live in **git-ignored** files, each with a committed template. Templates are added together with the feature that first needs
each file. Never commit these files and never
copy their values into docs, issues or logs.

| File (git-ignored) | Template | Contents |
|---|---|---|
| `instance.properties` (repository root) | `instance.properties.template` | `baseUrl` of the server the app talks to, `publicUrl` of the instance's public site (member card QR codes, App Links), and `mapStyleUrl`, the https URL of the entities map's MapLibre style (no API key). Gradle generates `InstanceConfig` and the manifest's App Link host from it |
| `androidApp/google-services.json` | none (downloaded from the Firebase console) | The instance's **production** Firebase project for push notifications (U17): Android app `net.mercadosocial.moneda`, used by release builds. The `com.google.gms.google-services` plugin reads it |
| `androidApp/src/debug/google-services.json` | none (downloaded from the Firebase console) | The **dev** Firebase project: Android app `net.mercadosocial.moneda.debug`, used by debug builds |
| `iosApp/Configuration/Release/GoogleService-Info.plist` | `GoogleService-Info-TEMPLATE.plist` next to it | The production project's iOS app `net.mercadosocial.etics` (Release builds) |
| `iosApp/Configuration/Debug/GoogleService-Info.plist` | `GoogleService-Info-TEMPLATE.plist` next to it | The dev project's iOS app `net.mercadosocial.etics.Debug` (Debug builds). The "Firebase config" build phase copies the plist of the build's configuration into the app. Each iOS app, in both projects, needs the team's APNs auth key (`.p8`, Key ID, Team ID) in Firebase → Cloud Messaging |

```bash
cp instance.properties.template instance.properties   # then fill in baseUrl, publicUrl and mapStyleUrl
```

`google-services.json` has no template: it is generated by the Firebase console (Project settings → Your apps →
the Android app → `google-services.json`), so a template would hold nothing worth copying. The Mercado Social
instance's file comes from the legacy app's Firebase project (`app-mes`); a fork creates its own Firebase project
and puts its file at `androidApp/google-services.json`. Without it the build stops with the google-services
plugin's message, which names the missing file. Debug builds (Android `.debug`, iOS `.Debug`) use a separate **dev**
Firebase project, so pushes sent from it, topics included, can never reach store installs: test there, with the same
topic names as production (`<node>_news_<lang>`, `<node>_offers_<lang>`; debug builds log their topics and FCM token).
Never send test pushes from the production project.

Checkouts from before the member check (U12) had `shared/src/.../InstanceConfig.kt`: copy its two values into
`instance.properties` and delete it (the build fails while both exist).

## Build, run and test

```bash
./gradlew :androidApp:assembleDebug        # build the Android app
./gradlew :androidApp:installDebug         # install on a running emulator/device
./gradlew :shared:testAndroidHostTest      # shared tests on the JVM
./gradlew :shared:iosSimulatorArm64Test    # shared tests on the iOS simulator (macOS only)

# Architecture check: must print nothing
grep -rnE "^import (android|java|platform)\." shared/src/commonMain
```

iOS app: open [`iosApp/`](./iosApp) in Xcode and run it from there.

Tests use `kotlin-test` in `commonTest` with hand-written fakes. Behavior ported from the legacy app
is pinned with characterization tests. **UI changes** are checked on an Android emulator, and on the
iOS simulator when the change targets iOS, and the record says what was checked. The browser-based
`/ui-verify` skill doesn't apply to this native app.

## Related repositories

These repositories are **read-only references**. Nothing from this project is ever written to them.

- **Legacy Android app**: [`Mercado-Social-de-Madrid/AppMES-Android`](https://github.com/Mercado-Social-de-Madrid/AppMES-Android)
  (Java, MVP, Retrofit + RxJava 1). It is the behavioral reference for the migration.
- **Festiverso**: `simbiotica-coop/festiverso/festiverso-mobile` on GitLab. It is the KMP project
  whose architecture was normalized into `docs/architecture/`.

## Contributing

Git and platform conventions (branch naming, commit format, PR format) are in
[`custom-specboot/docs/project-standards.md`](./custom-specboot/docs/project-standards.md) → *Git & Platform*.
The project invariants and the points still pending team agreement are in the same file. Code and
docs are written in English.

The repository has no remote yet. GitHub is the chosen platform, but the organisation and repository
name haven't been set.

## License

Not defined yet. This is pending team agreement (see `project-standards.md` → *Pending team agreement*).


## Spec-Driven Development (SDD)

This project uses [custom-specboot](./custom-specboot/README.md) with OpenSpec for spec-driven
development. The team's technical standards live in [`custom-specboot/docs/`](./custom-specboot/docs/),
and the binding architecture spec lives in [`docs/architecture/`](./docs/architecture/README.md).

### Getting started after cloning

The `.gitignore` excludes the regenerable integration layer (`/openspec`, `/.claude/`, `/.cursor/`, …),
so **a fresh clone doesn't contain it**, and no SDD tooling works until you regenerate it.
**Run this once after every clone:**

```bash
# Per machine, once: the OpenSpec CLI
npm install -g @fission-ai/openspec@latest

# Per clone, from the project root
bash custom-specboot/setup.sh   # regenerates the git-ignored integration layer (symlinks, entry points)
openspec init                   # regenerates the OpenSpec slash commands
```

> **Troubleshooting:** if `npm install -g` fails with `EACCES`, that machine's npm points at a root-owned
> system prefix (`/usr/lib/node_modules`). Move the global prefix into `$HOME`
> (`npm config set prefix ~/.npm-global`, then add `~/.npm-global/bin` to `PATH` in your shell rc),
> or install Node through nvm. `npx` is **not** a workaround, because the `openspec-*` skills call the
> `openspec` binary (`status`, `instructions`, `store`, `list`, `archive`, `new`), so it must be on `PATH`.
> See `custom-specboot/README.md` § "Paso 2" for the full note.

### If you use an agentic AI tool (Claude Code, Cursor, …)

Once you've run the block above, open the project in your AI tool. The standards in `custom-specboot/docs/`
and the hard rules in [`CLAUDE.md`](./CLAUDE.md) load automatically. To start a feature, use
`/openspec-propose "<feature>"`, then `/openspec-apply-change` and `/openspec-archive-change`.

### If you do NOT use agentic AI

`custom-specboot/docs/` holds the team's technical standards: data/domain layers (`backend-standards.md`),
Compose UI (`frontend-standards.md`), the data model, project invariants and the mandatory steps for every
change. Together with `docs/architecture/`, they are the source of truth, and **you must keep them up to
date by hand** as the project evolves. Treat updating them as part of the work, because no agent will
do it for you.
