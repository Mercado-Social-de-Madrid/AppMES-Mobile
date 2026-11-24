# Design

## Context

See `proposal.md` for the motivation, and `specs/app-language/spec.md` and `specs/content-sync/spec.md` for the
behaviour. The state this change builds on, read during planning (2026-11-24):

- **Legacy** (`ui/main/MainActivity`, `App`, `util/LangUtils.kt`, `res/values/langs.xml`, the manifest; read-only):
  - **Menu:** `menuItem_change_language` (`ic_language`, `change_language`, always visible) sits between
    "Cambiar de Mercado Social" and the hidden invitations item.
  - **Dialog:** `showChangeLanguagePicker` builds an AppCompat `AlertDialog` with only
    `setSingleChoiceItems(language_names, indexOf(current))`. It has no title and no buttons.
    - The lists are `language_names` = Castellano, Euskara (only in `values/`, so the same in Basque) and
      `language_codes` = es, eu. Catalan and Galician are commented out.
    - A tap dismisses. The same language returns.
    - Another language runs `clearContentCache()` (the entities and categories prefs), `setNewLaunch(true)`, removes
      the `EntitiesFragment`, then `AppCompatDelegate.setApplicationLocales(forLanguageTags(code))` and
      `updateFirebaseTopicsLang(old, new)`.
  - **Current language:** `LangUtils.getCurrentLang()` is the first of `AppCompatDelegate.getApplicationLocales()`,
    or `es`. A fresh install is Spanish whatever the device language.
  - **Storage:** the manifest declares `AppLocalesMetadataHolderService` with `autoStoreLocales = true`. Below
    Android 13, AppCompat keeps the choice in its own file in the app's files directory, and reads it back when the
    first `AppCompatActivity` is created. On 13+ AppCompat delegates to `LocaleManager`, which the system keeps.
  - **No locale config:** the legacy app is not listed in Android 13's per-app language setting.
- **KMP:**
  - **Reading the language:** `LanguageProvider.currentLanguage()` (`util/`) has two implementations:
    - `AndroidLanguageProvider` reads `LocaleManager` on 13+ and `AppCompatDelegate` below.
    - `IosLanguageProvider` reads `NSLocale.preferredLanguages`.
  - **Content language:** `ContentLanguageProvider` applies the node's fallback. It feeds `Accept-Language` per
    request and `RefreshAllDataUseCase`'s (node, language) scope, which deletes old content before syncing.
  - **Resume:** `NavigationViewModel.onResumed()` (a `LifecycleResumeEffect` in `Navigation`) resyncs when the app
    language differs from the one it last saw. A system-settings change is therefore already handled.
  - **No setter, and a gap below 13:** nothing sets the language. `MainActivity` is a `ComponentActivity` (theme
    `Theme.Material.Light.NoActionBar`) and the manifest has no AppCompat service. Below 13, a legacy Basque choice
    is therefore never read back (inventory §5.3).
  - **Resources:** Compose resources pick strings from `androidx.compose.ui.text.intl.Locale.current`, checked in
    the 1.12.1 sources:
    - Android: `LocaleList.getDefault()`, which the activity's configuration sets.
    - iOS: `NSLocale.preferredLanguages.first`.

    The environment is `remember`ed by that locale, so the UI needs a recomposition from the top to pick up a new
    one.
  - **Dialog building blocks:** the drawer (`AppDrawer`, `DrawerActions`) and the node dialog flag in `HomeScreen`,
    the "What's new" dialog state in `HomeViewModel`, and `MesAlertDialog` / `MesDialogPanel` (doc 09).
  - **Callbacks:** `onNodeSelected` already travels from `HomeScreen` to `NavigationViewModel`, so it runs in the
    app-wide scope.

## Goals / Non-Goals

**Goals:**

- One language rule on both platforms: a per-app choice of `es` or `eu`, or Spanish when nothing was chosen.
- The same storage as the legacy app on Android, so no migration code is needed.
- One sync per change: the in-app path and the resume path must not both sync.

**Non-Goals:**

- A language domain model or repository. The app language is platform state behind one service.
- Keeping each screen's scroll position across the change. Android recreates the activity, as the legacy app did.

## Decisions

### D1. One platform service: `LanguageProvider.setLanguage`

- `interface LanguageProvider { fun currentLanguage(): String; fun setLanguage(language: String) }`:
  - `setLanguage` takes a code from `SUPPORTED_LANGUAGES`;
  - `currentLanguage()` returns the new value as soon as `setLanguage` returns.
- `FakeLanguageProvider` records the calls.
- **Rejected:** a separate `LanguageSetter`. It would be two bindings for one piece of platform state, and every
  caller of the setter also reads.

### D2. Android: AppCompat on every version (`MainActivity : AppCompatActivity`)

- **`AndroidLanguageProvider.setLanguage`:** it mirrors the reader, on the main thread (a click).
  - **On 13+:** `LocaleManager.setApplicationLocales`. AppCompat's `setApplicationLocales` reaches `LocaleManager`
    only through a live `AppCompatActivity`'s context and silently does nothing without one. This was found by
    `AndroidLanguageProviderTest` on Android 15: the AppCompat 1.8 source has
    `getLocaleManagerForApplication()` iterate the active delegates.
  - **Below 13:** `AppCompatDelegate.setApplicationLocales(forLanguageTags(code))`, which stores the choice through
    `autoStoreLocales` and recreates the active `AppCompatActivity`s.
- **Reading:** `currentLanguage()` is unchanged.
- **`:androidApp`:**
  - `MainActivity` extends `AppCompatActivity`, with theme `Theme.AppCompat.Light.NoActionBar`. Compose draws every
    pixel, and `enableEdgeToEdge` works the same.
  - `libs.androidx.appcompat` is added to the module.
  - The manifest declares AppCompat's `AppLocalesMetadataHolderService` with `autoStoreLocales = true`, as the legacy
    manifest did. The same library therefore reads the legacy file, and a legacy Basque user below 13 stays in
    Basque with no migration code. AppCompat reads it when `MainActivity`'s delegate is created, before
    `setContent`, so before `NavigationViewModel` reads the language.
- **Rejected:**
  - Storing the language in Settings and wrapping the context in `attachBaseContext`. That needs a manual recreate,
    reading AppCompat's private file once for the legacy choice, and bridging to `LocaleManager` on 13+.
  - Reading the legacy file directly: it is AppCompat's private format.

### D3. Android 13+ locale config (user decision)

- A hand-written `androidApp/src/main/res/xml/locales_config.xml` with `es` and `eu`, and
  `android:localeConfig="@xml/locales_config"` on `<application>` (ignored below 13).
- **Rejected:** AGP's `generateLocaleConfig`. It derives the list from the Android `res/` qualifiers. The app's
  strings live in `composeResources`, and the list would follow whatever `values-*` folders happen to exist.
- **Keeping it in sync:** the file must match `SUPPORTED_LANGUAGES`; a comment in both places says so.
- **System changes:** a change made in the system setting reaches the app through the existing `onResumed` resync.

### D4. Flow: the dialog in `HomeViewModel`, the change in `NavigationViewModel`

```mermaid
sequenceDiagram
    actor U as User
    participant HS as HomeScreen
    participant HVM as HomeViewModel
    participant NVM as NavigationViewModel
    participant LP as LanguageProvider
    participant S as RefreshAllDataUseCase
    U->>HS: drawer "Cambiar idioma"
    HS->>HVM: onChangeLanguageClick()
    HVM-->>HS: state.languageDialog = LanguageDialog(current = LP.currentLanguage())
    U->>HS: taps "Euskara"
    HS->>HVM: onLanguageDialogDismissed()
    HS->>NVM: onLanguageSelected("eu")
    alt same as LP.currentLanguage()
        NVM-->>NVM: nothing
    else different
        NVM->>LP: setLanguage("eu")
        NVM->>NVM: appLanguage = "eu"
        NVM->>S: launch refreshAllData() (if a node is stored)
        Note over HS: Android recreates the activity, iOS rebuilds the UI (D5)
        Note over NVM: onResumed() sees appLanguage == current → no second sync
    end
```

- **`HomeViewModel` dialog state:** `UiState.languageDialog: LanguageDialog?`, with
  `LanguageDialog(selected: String)`, as `whatsNew`. `onChangeLanguageClick()` reads the language when the dialog
  opens, so it is never stale after a system-settings change. `onLanguageDialogDismissed()` closes it.
- **`NavigationViewModel.onLanguageSelected(language)`:** runs in the app-wide scope, like `onNodeSelected`. Both
  the Android recreation and the iOS rebuild keep this ViewModel, so the sync is not cancelled. Updating
  `appLanguage` before the recreation prevents `onResumed` from syncing a second time.
- **Callback:** `HomeScreen` gets `onLanguageSelected: (String) -> Unit`, wired in the home entry like
  `onNodeSelected`.
- **Content:** the legacy `clearContentCache` / `newLaunch` / fragment removal are replaced by the sync's scope
  check, which deletes the old language's content first. With a node that only enables `es`, the scope does not
  change, and the sync only refreshes.

### D5. iOS: `AppleLanguages` and an in-process rebuild (user decision)

- **`IosLanguageProvider.setLanguage(code)`:** writes `AppleLanguages = [code]` to
  `NSUserDefaults.standardUserDefaults`. This is the key iOS Settings' per-app language writes, and the one
  `NSLocale.preferredLanguages` reads. `currentLanguage()` reads that same user default, falling back to
  `preferredLanguages`. A value written in this process is therefore returned at once, so the sync that follows asks
  for the new content language even if `preferredLanguages` only changes on the next launch (review M1).
- **Language flow:** the class also exposes `language: StateFlow<String>` (iOS-only API, not on the interface),
  updated by `setLanguage`.
- **Rebuild:** `MainViewController` gets the provider from Koin and wraps the app:
  `ComposeUIViewController { val lang by provider.language.collectAsState(); key(lang) { App() } }`. This is the
  pattern of JetBrains' resource-environment docs. The rebuilt composition reads the new `Locale.current`.
- **What survives the rebuild:** the `ViewModelStoreOwner` comes from the view controller, outside `key`, so
  `NavigationViewModel` and its sync survive. The back stack is rebuilt at its start route, which is `Home`, the
  only place the dialog opens. Entry-scoped ViewModels are recreated, so the home tab returns to "Entidades"
  (recorded difference; Android keeps the tab).
- **`Info.plist`:** gets `CFBundleLocalizations = [es, eu]`, so iOS Settings offers both.
- **Rejected:** `key()` in common `App()`. On Android it would reset the saved back stack in the old activity
  just before its recreation saves state.

### D6. The dialog (`features/home/ui/LanguageDialog.kt`)

- **API:** `LanguageDialog(selected: String, onSelected: (String) -> Unit, onDismiss: () -> Unit)`, stateless.
- **Look:** a `Dialog` (`usePlatformDefaultWidth = false`) with a white `Surface`, matching the legacy AppCompat
  list dialog measured in task 2.1 (Android 11 phone, 2.75 px/dp):
  - no title and no buttons;
  - the screen width less 26 dp each side (340 dp on the phone), 2 dp corners;
  - 8 dp above and below the list, 112 dp in all.

  One 48 dp row per `SUPPORTED_LANGUAGES` code:
  - a Material 3 `RadioButton(onClick = null)`, which is 24 dp with a 20 dp circle, starting 24 dp in (circle
    centre at 36 dp). The legacy `select_dialog_singlechoice_material` used `?dialogPreferredPadding`;
  - the radio is `Purple` whether checked or not, as the legacy tint;
  - then 24 dp, then the name in the system font, 18 sp (`textAppearanceMedium`), `#212121`. The legacy glyphs start
    73 dp in.
- **Semantics:** `paneTitle = change_language` on the surface, `selectableGroup()` on the list, and
  `selectable(selected, role = Role.RadioButton)` on each row. The radio button itself has `onClick = null`. This is
  the recorded accessibility fix: the legacy dialog had no title to announce.
- **Behaviour:** a tap calls `onSelected(code)`. The screen closes the dialog and forwards the code; the
  ViewModel ignores the current language. Back or a tap outside calls `onDismiss`.
- **Names:** `language_name_es` = "Castellano" and `language_name_eu` = "Euskara", written in both string files
  with the same text (autonyms, as the legacy app had them).

### D7. Resources

- **Strings:** `change_language`: "Cambiar idioma" / "Hizkuntza aldatu", from the legacy app. The language names
  from D6.
- **Icon:** `ic_language.xml` → `composeResources/drawable/ic_legacy_language.xml`. Its fill is set to
  `#FF000000`, as `ic_legacy_swap`; the drawer tints its icons.

### D8. No choice made: the phone's language (decision updated, 2026-11-24, review Q1)

- **The rule:** the per-app locale when set, otherwise the phone's language, both mapped by `toSupportedLanguage`
  (so an unsupported language gives `es`). It lives in a pure common function,
  `resolveAppLanguage(appLocale: String?, systemLocale: String?)`, so it is host-tested once.
  - A per-app locale that is set but unsupported (only possible through `cmd`, since the locale config lists es and
    eu) gives `es`, and not the phone's language: Compose resources then fall back to the default `values/`, which
    are Spanish.
- **Android:** `AndroidLanguageProvider` passes the per-app locale (`LocaleManager` on 13+, AppCompat below) and
  the system locale (`Resources.getSystem().configuration.locales[0]`, which ignores the app's override) to it.
- **iOS:** unchanged. `AppleLanguages` already resolves to the app's value or the device's list.
- **Why:** before this, a Basque phone with no choice showed Basque texts (Compose follows the system) with Spanish
  content and "Castellano" checked. That was the legacy `LangUtils` rule, and the user chose consistency with iOS
  over parity.
- **Effect on existing installs:** a Basque-phone user with no choice gets `eu` after the update. The start sync
  sees the scope change and resyncs in Basque (spec `content-sync`, "Language changed while the app was closed").
  A change of the phone's language while the app runs recreates the activity and resyncs on resume, as a
  system-setting change does.

## Risks / Trade-offs

- **[Below 13, AppCompat might not update `LocaleList.getDefault()`, which Compose resources read]** → Verify on the
  Android 11 phone. If the strings stay in Spanish, set `LocaleListCompat` as the default in
  `MainActivity.attachBaseContext` from `AppCompatDelegate.getApplicationLocales()`.
- **[iOS: `preferredLanguages` might not reflect a new `AppleLanguages` value until a relaunch]** → JetBrains'
  documented pattern relies on it. Verify on a Mac (plan item 1). If it fails, the fallback (a "restart the app"
  notice) changes the spec, so it goes back to the user.
- **[Theme switch to AppCompat changes a system-drawn detail]** (window background before the first frame, dialogs
  drawn by the platform) → Compare the launch and the dialogs with the phone captures from U15.
- **[`locales_config.xml` and `SUPPORTED_LANGUAGES` drift apart]** → Cross-referencing comments. A third language is
  a deliberate change that touches both anyway.
- **[A sync runs while Android recreates the activity]** → The sync lives in `NavigationViewModel`'s scope, which
  survives configuration changes. The content is deleted first, so no old-language text is shown with the new
  strings.
- **[The Android 13+ paths (`LocaleManager`, the system setting) cannot be checked on the Android 11 phone]** → The
  device test runs on the phone, and a check on an API 33+ emulator needs the user's go-ahead (one emulator at a
  time).

## Migration Plan

- **Device data:** no SharedPreferences key is involved. AppCompat's own locale file (below 13) and the system's
  per-app locale (13+) are reused as they are, which settles inventory §5.3.
- **Rollback:** reverting the change returns to a read-only language. A Basque choice made in the new app stays
  in AppCompat's file and in `LocaleManager`, where the legacy app also reads it.

