## Adversarial review

**Scope**: OpenSpec change `validate-spec-with-news-feature` (Phase 0b), branch `validate-spec-with-news-feature`
**Sources**: `proposal.md`, `design.md`, `specs/{node-selection,content-sync,news}/spec.md`, `tasks.md`;
working-tree diff against `architecture-spec-revision` (nothing committed yet); 85 host tests; emulator run
(task 9.4). Reviewed in the same session that implemented the change — a second review in a fresh session
is still advisable.

### Spec and task alignment

- Every scenario of `node-selection`, `content-sync` and `news` maps to a test and/or the emulator run,
  except the gaps below.
- Deliberate deviations are recorded in `tasks.md` and `design.md`: node list stored in `NodeCacheDS`
  (golden rule 3), node change run from `NavigationViewModel`, `LocaleManager` on Android 13+.
- Non-goals respected: no auth screens (Login is a placeholder), no D3 contract, no FCM, no deep-link URLs.

### Findings

| Severity | Area | Finding | Evidence | Suggested fix |
|----------|------|---------|----------|---------------|
| Major — **fixed** | code | Changing node while a sync was already running (e.g. start-up sync on a slow network) kept the previous node's news visible until that sync ended (up to the 30 s request timeout). Violates `node-selection` "Changing the node". | New test `changingNodeWhileASyncRunsHidesThePreviousNodesNewsAtOnce` took 30.0 s, then failed with a 2 s real-time limit. | Done: `ChangeNodeUseCase` calls `clearIfScopeChanged()` before waiting for the sync lock (doc 03 updated). 85/85 tests pass. |
| Minor — **fixed** | code / spec | A per-app language change while the app is running (configuration change, ViewModels retained) does not trigger a sync; stored content stays in the previous language until the next start or retry. The spec only requires clearing "before new content is synced". | Code reading: only `NavigationViewModel.init` and node changes call `RefreshAllDataUseCase`. | Trigger a refresh when the content language changes (natural place: the in-app language picker, when ported); clarify `content-sync` then. |
| Minor — **fixed** | code | `NewsViewModel` shows the first failure of the whole sync; if `nodes/` fails but the news sync succeeds with no items, an error is shown instead of the empty state. | `NewsViewModel.state`: `sync.failures.firstOrNull()`. | Expose per-resource failures in `SyncDataState`, or ignore node-list failures in the news list. |
| Minor — **fixed** | code (a11y) | The check mark of the selected node has `contentDescription = null`; screen readers do not announce which node is selected. | `NodeSelectionScreen.NodeList`. | Add a localized "selected" description or use `Modifier.semantics { selected = true }`. |
| Minor — open (follow-up) | code | Template `Platform` interface / `getPlatform()` is unused and shadows `kotlin.native.Platform` (already caused a compile error in 8.2). | `Platform.kt`, `MainViewController.kt`. | Remove it, or keep it only if a feature needs it (doc 05 lists it as an allowed expect/actual). |
| Minor — **fixed** | tests | `AndroidSecureStorage` is never exercised (no authenticated flow yet); the Android < 13 language path and process-death restore of the back stack were not checked on a device. | Task 9.4 notes. | Verify with the auth feature; add a manual process-death check (`adb shell am kill` while backgrounded). |
| Minor — **fixed** | tests | `KoinGraphTest` declares `String`, `Boolean` and `Settings` as extra types, which would also hide a genuinely missing binding of those types. | `KoinGraphTest`. | Bind `AppConfig`/`ApiEndpoint`/legacy settings via typed definitions or named qualifiers and drop the extra types. |
| Minor — **fixed** | tests | `UnexpectedError` is tested in `ApiWrapperTest` but not through a repository/ViewModel (spec scenario "Server returns an unexpected body"). | Test list. | Add a `NewsRepositoryTest` case with a 200 + unreadable body. |
| Question | docs | New Basque texts (`back`, `retry`, `news_title`, `news_not_found`, `news_image`, `nodes_empty`, `login_*`) were written without a native-speaker review. | Task 7.3 note. | Ask the Navarra/Euskadi node for a review. |
| Question | platform | iOS: sources compile (`compileKotlinIos*`), but the framework link, `iosSimulatorArm64Test` and the Xcode app were not run (Linux host). | Task 9.3. | Run on a Mac before Phase 2 (recorded in `docs/plan.md`). |

#### Resolution of the Minor findings (follow-up, same day)

| Finding | Resolution |
|---|---|
| Language change while running | `NavigationViewModel.onResumed()` (called from `LifecycleResumeEffect` in `Navigation`) resyncs when the app language differs from the last one seen and a node is selected. New `content-sync` scenario "Language changed while the app is running"; doc 04 updated. Tests `appLanguageChangeWhileRunningResyncsInTheNewLanguage`, `appLanguageChangeBeforeANodeIsSelectedDoesNotSync`; checked on Android 15 (per-app locale switched to `eu-ES` while running → news resynced in Basque). |
| First failure of the whole sync | `SyncDataState.failures` is now `Map<SyncedContent, ApiResult.Failure>`; `NewsViewModel` reads only `SyncedContent.News`. Doc 03 and 07 updated. Test `aNodeListFailureDoesNotHideTheEmptyState`. |
| Check mark a11y | Node rows use `Modifier.selectable(selected = …)`; the icon stays decorative. On device the selected row is exposed as checkable/checked (Compose maps `selected` that way outside tabs). |
| Untested platform code | New `androidDeviceTest` source set (AndroidX Test runner 1.7.0 + ext-junit, listed in doc 01; doc 06 "Device tests"): `AndroidSecureStorageTest` (round trip across instances, encrypted at rest, remove, unreadable value discarded) and `AndroidLanguageProviderTest` (none → es, eu, unsupported → es). 85/85 on Android 8.1 (AppCompat path) and Android 15 (`LocaleManager` path). Process death checked by hand on Android 15: detail screen restored after `am kill`, back returns to the list. |
| Koin extra types | `extraTypes` is now `Context` only; `Boolean` and `Settings` are exempted per definition with `injectedParameters(definition<AppConfig>(…), definition<LegacyDataMigration>(…))`. Removing either makes the test fail. `String` needs no exemption: Koin's `verify` always accepts it. Doc 05 updated. |
| Repository `UnexpectedError` | `NewsRepositoryTest.unreadableBodyIsAnUnexpectedErrorAndKeepsStoredNews`. |
| Template `Platform` | Left as is by decision; remove it when a feature touches the iOS entry point. |

Reminder for the commit: include `shared/schemas/`, the fixtures and `InstanceConfigTemplate.kt.txt`; never
`InstanceConfig.kt` (git-ignored).

### Verdict

**PASS WITH GAPS** — the Major finding and six of the seven Minor findings are fixed and covered by tests;
the unused template `Platform` stays as an accepted follow-up, and the two questions have an owner. Archiving
is **advisable** for the Android scope; iOS verification stays open in `docs/plan.md`.

### Recommended next steps (before archive)

- Optionally re-run this review in a fresh session.
- Commit (via `/commit`), then `/opsx:archive` to sync the three capability specs into `openspec/specs/`.
