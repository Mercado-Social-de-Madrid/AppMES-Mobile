# Design

## Context

- `:shared` holds only the KMP template (`App.kt`, `Greeting`, `Platform`); the version catalog has only
  Compose, lifecycle and test basics. `:androidApp` has a template `MainActivity`; `iosApp` a template
  SwiftUI entry point. There is no remote, no CI.
- `docs/architecture/` (revised 2026-11-19) is binding and has never been compiled. This change is the
  first compile of it: where the code cannot follow it, the spec is fixed (see "Spec feedback loop").
- Live API facts checked on 2026-11-19 (public, no auth):
  - `GET api/v2/nodes/` → list of 5 nodes; fields include `id`, `name`, `shortname`, `visible`,
    `enabled_langs` (`["es","eu"]` for Navarra, `["es"]` for the rest), `banner_image`, `preferred_locale`.
  - `GET api/v2/nodes/{id}/news/?limit=100` → JSON array; `limit` is ignored (≈60 items for Madrid).
    Item: `id` (string, e.g. `"96"`), `title`, `short_description` (plain or HTML), `description` (HTML),
    `banner_image` (relative path or `""`), `published_date` (`2026-11-19T11:55:32.057658`, no zone),
    `more_info_text` (nullable), `more_info_url` (`""`, scheme-less, email, free text…), `node`,
    `published_by`. Order is not strictly by date.
  - `GET nodes/{id}/news/{id}` answers `301` → trailing slash needed. Not used: the list carries every field.
- Legacy behaviour to keep (`MES_Android`, read-only): `News` (`getBanner_image()` prefixes `MEDIA_URL`
  unless it starts with `http`), `Novelty.compareTo` (newest first), date `dd/MM/yyyy`,
  `NoveltyDetailActivity` (button only when `more_info_text != null`; `WebUtils.openLink` rejects
  non-`Patterns.WEB_URL` values with `invalid_link`), `LangUtils.getCurrentLang()` (first AppCompat
  app locale, else `es`), `App.getCurrentNode()` (Gson JSON in default SharedPreferences under
  `net.mercadosocial.moneda.current_node`).

## Goals / Non-Goals

**Goals:**
- Every pattern of docs 02–07 compiled and exercised at least once by real code and tests.
- The News feature becomes the golden feature: doc 07 is rewritten from the compiled News code, so the
  template agents copy is code that builds.

**Non-Goals:**
- Running iOS: Kotlin/Native iOS link and test tasks need macOS/Xcode (see Risks).
- Final UI polish, tablet layouts, list-detail panes.

## Decisions

### D1 — Library versions (pinned in `libs.versions.toml`)

Latest stable on Maven Central / Google Maven on 2026-11-19, checked against the project's
Kotlin 2.4.20, CMP 1.12.1, AGP 9.4.1, lifecycle 2.11.0:

| Library | Version | Note |
|---|---|---|
| Navigation 3 (`org.jetbrains.androidx.navigation3:navigation3-ui`) | 1.2.0 | needs CMP ≥ 1.10, lifecycle ≥ 2.10 |
| `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` | 2.11.0 | matches lifecycle |
| Ktor | 3.6.1 | okhttp / darwin / mock |
| Koin BOM | 4.2.2 | 4.3.0 is still beta |
| Room 3 (`androidx.room3`) | 3.0.3 | 3.1 is alpha |
| `androidx.sqlite:sqlite-bundled` | 2.7.1 | |
| KSP | 2.3.14 | KSP2, independent of the Kotlin version |
| multiplatform-settings (+ `-coroutines`, `-test`) | 1.3.0 | |
| Kermit | 2.2.0 | |
| kotlinx-datetime / serialization / coroutines | 0.8.0 / 1.13.0 / 1.11.0 | |
| Coil 3 (`coil-compose`, `coil-network-ktor3`) | 3.6.3 | |
| `be.digitalia.compose.htmlconverter` | 1.1.1 | approved-when-needed; KMP (iOS artifacts exist) |
| Turbine / Konsist | 1.2.1 / 0.18.1 | Konsist 1.0 is beta |

Alternative considered: Koin 4.3.0-Beta1 or Room 3.1 alphas — rejected, the spec validation must not be
confused by pre-release bugs. If a pinned version fails to resolve or compile, the newest stable that
works is used and the table in doc 01 is updated.

### D2 — Golden feature = News, doc 07 regenerated from it

The spec's `Product` example becomes `News`: `features/news/{data,domain,ui}` with list and detail.
Doc 07 is rewritten to show the compiled files (trimmed), so there is one source of truth.
Alternative: keep `Product` in doc 07 — rejected, it would drift from compiled code immediately.

### D3 — Navigation graph for this change

```mermaid
flowchart LR
    start{node selected?} -- no --> NS[Routes.NodeSelection]
    start -- yes --> NL[Routes.News]
    NS -- select --> NL
    NL -- item --> ND["Routes.NewsDetail(id: String)"]
    NL -- menu: change node --> NS2["Routes.NodeSelection (pushed)"]
    NS2 -- select --> NL
    any[[401 on API]] -.-> LG[Routes.Login placeholder]
```

- First-run selection uses `replaceAll(listOf(Routes.News))`, so back exits the app. From the menu (a top
  bar action, since there is no drawer yet), selection also ends in `replaceAll(listOf(Routes.News))`.
- `Routes.News` is the "Home" of this phase; `Routes.Home` from doc 04 is renamed when a real home exists.
- `Routes.Login` is a placeholder screen ("login not available yet"): session expiry cannot happen in this
  change (no authenticated call), but the wiring of doc 04/05 is compiled.

### D4 — Content sync and screen states

```mermaid
sequenceDiagram
    participant UI as NewsViewModel
    participant UC as RefreshAllDataUseCase
    participant NR as NewsRepository
    participant DB as Room
    participant API as MES API
    UI->>UC: syncStateFlow (collect)
    UC->>UC: mutex.withLock
    UC->>DB: clearIfScopeChanged(node, lang)
    UC->>NR: syncNews()
    NR->>API: GET nodes/{id}/news/?limit=100
    API-->>NR: ApiResult
    NR->>DB: replaceAll (only if node unchanged)
    DB-->>UI: observeNews() Flow
```

- `RefreshAllDataUseCase` runs from `NavigationViewModel` when the app starts with a node, and from
  `ChangeNodeUseCase` after a selection.
- `NewsViewModel` combines `newsRepository.news` with `syncStateFlow` to produce the states required by
  the `news` spec (loading only while syncing with nothing stored; error with retry only when the last sync
  failed with nothing stored). This is the minimum the spec needs on first launch and is **not** the
  deferred D3 contract (no pull-to-refresh, no staleness rule, no snackbar).
- `ContentLanguageProvider` reads the selected node's `enabled_langs`; `SyncCacheDS` stores the last
  `ContentScope`.

### D5 — Data model

```mermaid
erDiagram
    NODE_SETTING ||--o{ NEWS_ENTITY : "scopes (one node in Room at a time)"
    NODE_SETTING {
        long id
        string name
        string shortname
        list enabledLangs
    }
    NEWS_ENTITY {
        string id PK
        string title
        string shortDescription
        string description
        string bannerImage
        string publishedDate
        string moreInfoText
        string moreInfoUrl
    }
```

- The selected node is a `@Serializable` domain `Node` stored as JSON by `NodeCacheDS` (one key). The
  visible-node list is also stored by `NodeCacheDS` (key `nodes`) and observed by the selection screen, so
  the screen follows golden rule 3 (network → storage → UI). *(Changed during apply, task 4.1: the first
  draft fetched the list on demand, which would have passed network data straight to the UI.)*
- `NewsEntity.publishedDate` is stored as the API string (`LocalDateTime` ISO text sorts correctly) and
  parsed to `LocalDateTime` in the mapper; Room `ORDER BY publishedDate DESC` gives newest first.
- `AppDatabase` starts at `version = 1` with `NewsEntity`; `schemas/` is committed. No migration yet.

### D6 — Text, dates and links (pure, tested functions in `features/news/domain`)

- Short description: HTML → plain text with the HTML converter's text output, trimmed.
- Description: HTML → `AnnotatedString` with links (HTML converter), rendered in the detail.
- Date: `LocalDateTime.parse` (fractional seconds supported) → `dd/MM/yyyy` by zero-padding; no
  `java.text`.
- More-info link: `toWebUrlOrNull(raw)`: trims; accepts `http(s)://…`; adds `https://` to a value that is a
  host with a dot and an optional path (`elarenero.org`, `www.carnecruda.es`); returns `null` for empty
  values, emails and free text. Characterization tests use the real values seen in the API.
- Links open with `LocalUriHandler` (external browser). The legacy app used Chrome Custom Tabs; the
  in-app browser stays an approved library for later.

### D7 — Platform services in this change

| Service | Android | iOS |
|---|---|---|
| `SecureStorage` | Keystore AES/GCM + `secure_prefs` file excluded from backup | `KeychainSettings` |
| `LanguageProvider` | Android 13+: `LocaleManager.applicationLocales[0]`; below 13: `AppCompatDelegate.getApplicationLocales()[0]`; else `es` (legacy parity); anything but `es`/`eu` → `es`. *(Changed during apply, task 9.4: AppCompat returned an empty list on Android 13+ because `MainActivity` is not an `AppCompatActivity`, so Basque content was never requested.)* | `NSLocale.preferredLanguages` first entry, same mapping |
| `HttpClientEngine` | OkHttp | Darwin |
| `ObservableSettings` | `SharedPreferencesSettings("mes_settings")` | `NSUserDefaultsSettings` |

`androidx.appcompat` is already in the template catalog; it is used in `androidMain` only.

### D8 — Legacy `current_node` migration (Android)

`LegacyDataMigration` (androidMain) runs once from `MesApp` before the UI: reads the default
SharedPreferences key `net.mercadosocial.moneda.current_node` (Gson JSON, snake_case keys), maps `id`,
`name`, `shortname`, `enabled_langs` into `Node`, stores it through `NodeCacheDS`, then removes the legacy
key. Unreadable JSON → key removed, nothing stored. Other legacy keys are not touched (they belong to
other features). Old `node_mad.json`-based values lack `enabled_langs` → treated as `["es"]`.

### D9 — Instance config

`commonMain/.../InstanceConfig.kt` (git-ignored) defines `BASE_URL`; `InstanceConfigTemplate.kt.txt`
(committed, not compiled) documents it, and `README.md` explains the copy step. A missing file fails the
build with an unresolved reference to `InstanceConfig`. Alternative: Gradle-generated config — not in the
catalog; revisit when flavours are needed (doc 08 row 14).

### D10 — Test plan

| Test | Where | Covers |
|---|---|---|
| `ApiWrapperTest` | commonTest | each `ApiResult` case, `toApiError` parsing, `CancellationException` rethrown |
| `HttpClientFactoryTest` | commonTest | base URL, `Accept-Language`, token only to API host, 401 → session expired |
| `NewsMappersTest` | commonTest | real JSON fixture → DTO → entity → domain; banner URLs; dates; HTML text |
| `WebUrlTest` | commonTest | `toWebUrlOrNull` with real API values |
| `NewsRepositoryTest` | commonTest | sync over `MockEngine` + `FakeNewsDao`; late response for an old node discarded |
| `RefreshAllDataUseCaseTest` | commonTest | scope change clears, mutex serialises, `syncing` reset on failure |
| `ContentLanguageProviderTest` | commonTest | `eu` kept / fallback to `es` |
| `NewsViewModelTest`, `NodeSelectionViewModelTest` | commonTest | states of the specs (Turbine) |
| `KoinGraphTest`, `ArchitectureTest` (Konsist) | androidHostTest | DI graph, layer/import/package rules |
| `LegacyDataMigrationTest` | androidHostTest | migrate / unreadable / absent |

Fixtures: JSON captured from the live API, stored under `commonTest/resources`-equivalent Kotlin strings.

### Spec feedback loop

Each deviation found while compiling is recorded in `tasks.md` as it happens and fixed in the relevant
doc (01–08) in the same task; a final task reviews `docs/architecture/` against the code.

## Risks / Trade-offs

- [iOS cannot be built or tested on Linux] → write iOS sources against the spec, try
  `compileKotlinIosSimulatorArm64` (klib cross-compilation); record as **not run** what needs Xcode
  (`iosSimulatorArm64Test`, the Xcode app). A follow-up on macOS is needed before Phase 2.
- [Room 3 / Navigation 3 APIs differ from the spec's snippets] → that is what this change is for; fix the
  spec, keep the code idiomatic for the actual version.
- [`AppCompatDelegate.getApplicationLocales()` may be empty on API < 33 until an AppCompat activity
  restores stored locales] → content language falls back to `es` (legacy default); verify on an API 33+
  and an API 24–32 emulator if available, note the result.
- [`limit=100` ignored by the API, ≈60 news per node] → acceptable size; no paging.
- [Real API used in manual verification] → read-only public endpoints; tests use fixtures, never the
  network.

## Migration Plan

Not released; no rollback needed. The legacy `current_node` migration (D8) is idempotent and runs once.
