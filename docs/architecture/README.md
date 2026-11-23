# MES Mobile App — Architecture Spec

This spec defines how code in this project is structured. It is derived from the
**Festiverso** KMP app (`~/KMPProjects/Festiverso`), normalized: Festiverso's structure and stack
are kept, and where Festiverso uses several patterns for the same problem, one has been chosen.
Every deliberate departure from Festiverso is listed in
[08-differences-from-festiverso.md](08-differences-from-festiverso.md).

## Documents

| # | Document | Covers |
|---|---|---|
| 01 | [Project structure](01-project-structure.md) | Gradle modules, source sets, package layout, library catalog |
| 02 | [Data layer](02-data-layer.md) | RemoteDS, `ApiResult`, Room DAOs/entities, CacheDS, repositories, mappers, sync |
| 03 | [Domain layer](03-domain-layer.md) | Domain models, use cases |
| 04 | [Presentation layer](04-presentation-layer.md) | ViewModels, `UiState`/`UiAction`, screens, navigation, previews, resources |
| 05 | [DI & platform code](05-di-and-platform.md) | Koin modules, platform services, entry points |
| 06 | [Conventions](06-conventions.md) | Naming, error handling summary, logging, checklist |
| 07 | [Golden feature](07-golden-feature.md) | A complete feature, file by file — copy this when creating a feature |
| 08 | [Differences from Festiverso](08-differences-from-festiverso.md) | Normalizations and why |
| 09 | [Legacy UI parity](09-legacy-ui.md) | Legacy styles → tokens and components, screen layouts, recorded UX fixes, visual comparison |

## The architecture in one picture

```
            ┌──────────────── commonMain (shared module) ────────────────┐
            │                                                            │
 Screen ──► ViewModel ──► Repository ──┬─► RemoteDS ──► HttpClient (Ktor) │
 (Compose)  StateFlow<UiState>         ├─► Dao ───────► AppDatabase (Room)│
            UiAction                   └─► CacheDS ───► ObservableSettings│
                 │                          ▲                             │
                 └──► UseCase ──────────────┘  (only for multi-repo flows)│
            │                                                            │
            └── platform services: interfaces here, impls in androidMain/iosMain
```

- Layers per feature: `data` → `domain` → `ui`. Dependencies only point downward / inward:
  `ui` may use `data` (repositories) and `domain`; `data` uses `domain`; `domain` depends on nothing.
- **Single source of truth is local storage** (Room or Settings). Remote data is *synced* into it;
  the UI observes local data through `Flow`.
- All business and UI code lives in `commonMain`. Platform code is limited to platform service
  implementations, DB builders, and entry points.

## Golden rules

1. No `android.*`, `java.*` or `platform.*` imports in `commonMain`.
2. Every HTTP call goes through `safeRequest { }` and returns `ApiResult<T>`. Repositories never throw on API failures.
3. The UI observes local storage via `Flow`; network results are written to storage, not passed straight to the UI.
   Room holds content for one territorial node and one language at a time.
4. A ViewModel exposes exactly one `state: StateFlow<UiState>` (user messages are a queue inside it) and, if
   needed, one `action: StateFlow<UiAction>` cleared with compare-and-clear `onActionDone(handled)`.
5. Screens never receive the back stack; they receive callbacks (`onXClick`, `onBack`). Only each feature's
   Navigation 3 entries (`ui/navigation.kt`) touch the back stack.
6. Every class is registered in Koin; ViewModels get runtime arguments via `parametersOf(...)`.
7. Package name == folder path. One feature == one folder under `features/`.
8. DTOs, entities and domain models are three distinct types connected by mappers in `data_mappers.kt`.
9. Secrets (the session token) live in `SecureStorage`, never in plain Settings.
10. The rules above are also checked by tests (Koin `verify()`, Konsist — doc 06).
