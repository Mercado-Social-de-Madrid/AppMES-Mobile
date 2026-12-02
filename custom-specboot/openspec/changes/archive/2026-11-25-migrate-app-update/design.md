# Design

## Context

See proposal.md for the motivation and specs/app-update/spec.md for the behavior.

**Legacy behavior** (decompiled `com.triskelapps:simpleappupdate:0.1.4`, the AAR in the Gradle cache):

- `SimpleAppUpdateView` sits in `activity_main` inside the `DrawerLayout`'s content column, above the
  `content` frame and the bottom bar: below the toolbar and covered by the drawer.
- Layout `view_update_app`: a horizontal `LinearLayout` with padding 5 dp sides and 10 dp top/bottom, holding:
  - the message, weight 1, styled `TextBase.Purple` (SinkinSans 13 sp, `#5A366C`, line spacing +5 dp);
  - the button text, bold caps, 5 dp padding, 15 dp right margin;
  - the close icon (`ic_close`, black tint, 3 dp padding).
  
  `app:backgroundColor` is `green_light` `#DAD40C` and `app:foregroundColor` is black.
- When attached, the view asks Play once (`appUpdateInfo`) and becomes visible on `UPDATE_AVAILABLE`. The close
  icon only hides it, so it comes back on every new `MainActivity`.
- The button runs the immediate flow when `isUpdateTypeAllowed(IMMEDIATE)`, otherwise it opens
  `market://details?id=` (then the https URL). On `ON_RESUME` it restarts the immediate flow when the status is
  `DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS`.
- On Android 13+ the view requests `POST_NOTIFICATIONS` for the worker's notification.
- `App.onCreate` schedules `CheckAppUpdateWorker` (WorkManager, every 6 h) and stores `pref_last_version_notified`
  in the default `SharedPreferences`.
- Strings exist only in English and Spanish ("¡Nueva versión disponible!", "Actualizar").

**Current app:**

- `HomeScreen` is a `Column`: `MesTopBar`, then a `Box` holding `ModalNavigationDrawer` (around the `Scaffold`
  with the bottom bar) and the tab `overlay`.
- `NavigationViewModel` lives for the whole app. `Navigation` already has a `LifecycleResumeEffect`.
- Platform services are interfaces bound in both `platformModule`s. `AppInfo` gives the version name and code.
  Nothing in `androidMain` holds an `Activity` yet.
- WorkManager is not in the release runtime classpath (checked with `:androidApp:dependencies`), so the
  legacy periodic work is never run.
- Festiverso's `AppUpdateChecker` (an `expect object`) is the starting point, with the fixes in inventory §7.6.

## Goals / Non-Goals

**Goals:**

- Keep all the decisions (when to show, dismissal, which flow) in `commonMain`, as pure functions with JVM tests.
  The platform classes only translate Play and the lookup into common types.
- Make Play testable without a Play release, through `FakeAppUpdateManager` (shipped with the library).

**Non-Goals:**

- A shared "banner" component for other screens.
- Compose previews or screenshot tests beyond the UI tests below.

## Decisions

### D1. Feature `features/appupdate`, with the platform service in `domain`

```mermaid
flowchart LR
    subgraph common[commonMain]
        VM[AppUpdateViewModel] --> Repo[AppUpdateRepository<br/>single, checks once]
        Repo --> Checker{{AppUpdateChecker}}
        Repo --> LDS[AppUpdateLocalDS<br/>Settings: dismissed version]
        Repo --> Rules[appUpdateBanner&#40;&#41;<br/>pure rules]
        LookupDS[AppStoreLookupRemoteDS] --> Ver[compareVersions]
    end
    Checker -.android.-> A[AndroidAppUpdateChecker<br/>AppUpdateManager + CurrentActivityHolder]
    Checker -.ios.-> I[IosAppUpdateChecker]
    I --> LookupDS
```

`domain/AppUpdateChecker`:

```kotlin
interface AppUpdateChecker {
    suspend fun check(): StoreUpdate?            // null: none, not applicable or failed (never throws but CancellationException)
    val downloadStatus: Flow<DownloadStatus>     // Android flexible download; iOS: flowOf(None)
    fun startUpdate(update: StoreUpdate)
    fun completeUpdate()                         // Android only: installs a downloaded flexible update
    fun onResumed()                              // Android only: resumes an interrupted immediate update
}
data class StoreUpdate(val version: String, val downloaded: Boolean = false)
enum class DownloadStatus { None, Downloading, Downloaded, Failed }
```

The platform keeps its native handle internally: Android keeps the last `AppUpdateInfo`, iOS the lookup's
`trackViewUrl`. `version` is Play's `availableVersionCode` as a string, or the App Store version. This differs
from §7.6's `start(update)` / `AvailableUpdate` only in naming and the extra Android members. Alternative: an
`expect object` as in Festiverso. Rejected, because doc 05 binds platform services as interfaces in
`platformModule`.

### D2. Once per process: an `AppUpdateRepository` single

`AppUpdateRepository.checkOnce()` runs `checker.check()` the first time and keeps the result in a
`MutableStateFlow`. The flag is set only on success or on a `null` result, so a check cancelled with its
ViewModel runs again. It exposes:

```kotlin
val banner: Flow<AppUpdateBanner> = combine(result, localDS.dismissedVersion, checker.downloadStatus, closedThisRun) { … }
```

`AppUpdateBanner` is `Hidden`, `Available(version)` or `Downloaded`. The rules live in a pure function
`appUpdateBanner(result, dismissed, download, closedThisRun)`:

1. While downloading → `Hidden`.
2. Downloaded (from the status flow, or `StoreUpdate.downloaded` at start) and not closed in this run →
   `Downloaded`. A dismissed version does not apply here.
3. A result whose version is not the dismissed one, and the banner not closed in this run → `Available`.
4. Otherwise → `Hidden`. A `Failed` download falls through to rule 3.

"Comes back only for a newer version" is implemented as "a different version". Stores only move forward, so a
different version is a newer one, and this needs no version ordering on Android.

The single (not the ViewModel) holds the result. This keeps one check per process even when the home entry's
ViewModel is recreated: iOS rebuilds the UI on a language change (U16), and the onboarding flow creates the home
entry later.

### D3. `AppUpdateViewModel` + `AppUpdateBanner` composable, in a slot of `HomeScreen`

- `HomeScreen` gets `updateBanner: @Composable () -> Unit = {}`. It is drawn inside the
  `ModalNavigationDrawer` content, in a `Column` above the `Scaffold` (weight 1), so the drawer covers it
  (legacy).
- `home/ui/navigation.kt` passes `{ AppUpdateBanner() }`. `AppUpdateBanner(viewModel = koinViewModel())`
  follows doc 04: `state: StateFlow<UiState>` with `banner`; events `onUpdate()`, `onRestart()`, `onClose()`,
  `onResumed()`.
- `init` calls `repository.checkOnce()`.
- `onClose()` on `Available` stores the version in `AppUpdateLocalDS` (key `app_update_dismissed_version`). On
  `Downloaded` it only sets `closedThisRun`.
- A `LifecycleResumeEffect` in the banner calls `onResumed()`.
- The tab `overlay` (the entities filter panel) keeps covering everything below the toolbar, the banner
  included. That is acceptable: the panel is modal.
- Alternative: §7.6's "banner in `AppScaffold`, state in `NavigationViewModel`". Rejected, because the legacy
  banner is only on the home screen (U0–U8 parity), which does not use `AppScaffold`, and
  `NavigationViewModel` is already large.

### D4. Banner composable: legacy look, Material 3 parts

- `Row` with a `GreenLight` background, padding 5 dp horizontal and 10 dp vertical, and
  `semantics { liveRegion = Polite }`. It holds:
  - the message (`Text`, weight 1, SinkinSans 13 sp `Purple`, line height for +5 dp);
  - a `TextButton` with bold uppercase black text;
  - an `IconButton` with `Icons.Default.Close` tinted black.
- The two buttons keep the 48 dp minimum touch target. This is a minor deviation from the legacy 5 dp / 3 dp
  padding, recorded in doc 09 as accessibility.
- The `Downloaded` state swaps the texts ("Actualización descargada", "REINICIAR").
- New strings (es / eu), both to the native-review list (plan, item 5):

  | Key | es | eu |
  |---|---|---|
  | `new_version_available` | ¡Nueva versión disponible! | Bertsio berria eskuragarri! |
  | `update_app` | Actualizar | Eguneratu |
  | `update_downloaded` | Actualización descargada | Eguneraketa deskargatuta |
  | `restart_app` | Reiniciar | Berrabiarazi |
  | `close_new_version_notice` | Cerrar el aviso de nueva versión | Bertsio berriaren abisua itxi |

  `update_app` and `restart_app` are stored in sentence case and uppercased in code, like Festiverso.

### D5. Android: `AndroidAppUpdateChecker(appUpdateManager, activityHolder, appInfo, context)`

- **`check()`:**
  - Returns `null` unless the installer is Google Play (`com.android.vending`). It reads
    `getInstallSourceInfo().installingPackageName` on API 30+, and `getInstallerPackageName` below.
  - Otherwise one `requestAppUpdateInfo()` (ktx). It returns `StoreUpdate(availableVersionCode)` on
    `UPDATE_AVAILABLE`, or `downloaded = true` when `installStatus == DOWNLOADED`.
  - It keeps the info for `startUpdate`. Exceptions except `CancellationException` → `null` (Kermit warn).
- **`startUpdate()`:** picks the type by the spec's order (immediate when `updatePriority() >= 4` and allowed,
  else flexible, else immediate, else the store). It calls
  `startUpdateFlow(info, activity, AppUpdateOptions.defaultOptions(type))`, fire-and-forget: the banner follows
  the install status, not the dialog result. The store fallback uses `market://details?id=` with
  `FLAG_ACTIVITY_NEW_TASK`, then the https URL on `ActivityNotFoundException` (legacy). It is not opened in the
  in-app browser, because it is not a web page.
- **`downloadStatus`:** a `callbackFlow` over `registerListener(InstallStateUpdatedListener)`, mapping
  `PENDING`/`DOWNLOADING` → `Downloading`, `DOWNLOADED` → `Downloaded`, and `FAILED`/`CANCELED` → `Failed`. It
  is shared with `stateIn` in the single.
- **`completeUpdate()`:** calls `appUpdateManager.completeUpdate()`.
- **`onResumed()`:** only after this run started an immediate flow. It asks again and restarts the immediate
  flow on `DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS` (legacy).
- **Activity:** `CurrentActivityHolder` (an `Application.ActivityLifecycleCallbacks` keeping a weak reference to
  the last resumed `ComponentActivity`, cleared when that activity is destroyed) is a Koin single, registered by `MesApp.onCreate`. This is a small addition to
  `:androidApp`, which keeps only `Application` code.
- **Alternatives:**
  - `startUpdateFlowForResult` with an `ActivityResultLauncher` from Compose (§7.6.1). It needs an `expect`
    composable and splits the service in two. The `Task`-returning `startUpdateFlow` (used by the legacy
    library) needs only an `Activity`.
  - `requestUpdateFlow()` from ktx. It re-queries on every collection and hides `updatePriority`.
- **Binding:** `platformModule` binds `AppUpdateManagerFactory.create(androidContext())`, so device tests pass a
  `FakeAppUpdateManager`.

### D6. iOS: the lookup in `commonMain`, the checker in `iosMain`

- `data/AppStoreLookupRemoteDS(client)`: `GET https://itunes.apple.com/lookup?bundleId=&country=`, through
  `safeRequest`, into `AppStoreLookupDto(results: List<{version, trackViewUrl, minimumOsVersion}>)`. Unknown
  keys are ignored.
  - Apple answers `text/javascript`, so the plain client registers the JSON converter for that content type as
    well.
  - The Apple URL is a public constant, not an instance URL, so it may be versioned (the no-hardcoded-URLs rule
    covers MES instances).
- `domain/compareVersions(a, b)`: splits on `.`, pads with zeros and compares numbers. A non-numeric part sorts
  as 0. `isUpdateAvailable(lookup, installed, osVersion)` applies the spec's rules.
- `IosAppUpdateChecker(remoteDS, appInfo)`:
  - The bundle id is `NSBundle.mainBundle.bundleIdentifier`.
  - The country is `NSLocale.currentLocale.countryCode` in lowercase. When there is none, the parameter is left
    out.
  - The OS version is `UIDevice.currentDevice.systemVersion`.
  - `startUpdate` opens `trackViewUrl` with `UIApplication.openURL`, so iOS hands it to the App Store app.
  - `downloadStatus = flowOf(None)`; `completeUpdate` and `onResumed` do nothing.
- **The plain client:** `HttpClient(get<HttpClientEngine>()) { ContentNegotiation }`, built in the iOS
  `platformModule`. It has none of the API client's plugins (§7.6.5).
  - It shares the engine single. Ktor does not close an engine it was handed.
  - Alternative: a second `Darwin.create()`. Not needed.
- **Debug builds:** `AppUpdateRepository` skips the check when `AppConfig.isDebug` (both platforms, tested in
  `commonTest`). The Android installer rule stays in the checker.

### D7. Tests

- **`commonTest`:**
  - `compareVersions` (`2.0` vs `1.9.9`, `2.0` vs `2.0.0`, `1.10` vs `1.9`, garbage);
  - `isUpdateAvailable` (newer, same, minimum OS, no result);
  - the `AppStoreLookupRemoteDS` parse of a real lookup answer (captured once, of a public app, as a fixture),
    with `MockEngine` and `text/javascript`, plus an empty `results`;
  - `appUpdateBanner` rules (every row of D2);
  - `AppUpdateRepository` with a fake checker (one check for two ViewModels, debug skips, a failed check, a
    dismissed version through `MapSettings`);
  - `AppUpdateViewModel` (close stores the version, restart calls `completeUpdate`).
- **`androidDeviceTest`:**
  - `AndroidAppUpdateChecker` with `FakeAppUpdateManager`: available, not available, the flow-type choice by
    priority and allowed types, download → `Downloaded`, failure → `Failed`, `completeUpdate`.
  - The banner UI test: texts in es, the close label, the button order, and that it sits between the toolbar
    and the tab. Run on Android 8.1 and 15.
  - The installer rule can only be tested on a real install. Under instrumentation the installer is null, so
    the checker test injects it through a small `InstallerSource` lambda.

## Risks / Trade-offs

- [The Play flows cannot be exercised for real before the internal testing track (plan, Phase 2)] →
  `FakeAppUpdateManager` tests now. A plan item adds a check on the track (an older build from the track, then
  a newer release: flexible, restart, high priority).
- [`FakeAppUpdateManager` does not reproduce `startUpdateFlow` with a real activity] → The tests drive the fake's
  user actions (`userAcceptsUpdate`, `downloadCompletes`). The real dialog is part of the track check.
- [The device region is not the App Store storefront: a phone with region FR whose Apple ID is in the Spanish
  store gets no result] → No banner, which is harmless. The storefront API (StoreKit) uses ISO alpha-3 codes and
  is not worth it now. Recorded as a follow-up if iOS users report it.
- [The iOS app is not in the App Store yet and there is no Mac] → The logic is in `commonMain` and tested on the
  JVM. The iOS checker is a thin adapter, compiled only on macOS. Its device check goes to plan item 1.
- [The visual comparison cannot show the legacy banner live (it needs a Play update)] → Compare against the
  legacy layout and attributes listed above and the Festiverso banner. Capture the new banner through the UI
  test harness on the emulator.
- [`CurrentActivityHolder` could keep a stale or wrong activity: Play's own dialog wrapper runs in the app's
  process] → It only tracks `ComponentActivity` instances (the wrapper is a plain `Activity`), by weak reference,
  cleared on destroy. `startUpdate` without an activity does nothing (Kermit warn). A device test checks the
  holder ignores a plain `Activity`.
- [The dismissed key is kept forever] → One short string; no cleanup needed.

## Migration Plan

- No data migration. The legacy `pref_last_version_notified` (default `SharedPreferences`) is dropped and
  listed in inventory §5.1. The legacy WorkManager job stays inert (inventory "Removed from the product").
- Rollback: the slot defaults to empty. Removing `{ AppUpdateBanner() }` from `home/ui/navigation.kt` disables
  the feature.
