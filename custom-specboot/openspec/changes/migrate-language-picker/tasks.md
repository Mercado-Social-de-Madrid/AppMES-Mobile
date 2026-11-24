# Tasks

## 0. Branch

- [x] 0.1 Create the feature branch `migrate-language-picker` from `migrate-onboarding`, which holds U15 and its archive (`6c248eb`). The project formula is `<issue>-<slug>`, but no GitHub issue exists yet: rename the branch when one is opened. Verify with `git branch --show-current`.
  - Done (2026-11-24): `git branch --show-current` → `migrate-language-picker`. The harness update (0.15.1 → 0.15.2) found uncommitted in the working tree is not part of this change: leave it out of this change's commit.

## 1. Read

- [x] 1.1 Read the documents below, and note in this task any rule the design breaks (none expected).
  - `docs/architecture/README.md`, docs 04 (ViewModel, dialogs, navigation), 05 (platform services), 06 (tests) and 09.
  - `custom-specboot/docs/{base,frontend,backend}-standards.md` and `project-mandatory-steps.md`.
  - Legacy, read-only: `ui/main/MainActivity` (`showChangeLanguagePicker`, the menu handler), `App` (`clearContentCache`, `updateFirebaseTopicsLang`), `util/LangUtils.kt`, `res/values/langs.xml`, `res/menu/navigation_drawer.xml`, `res/drawable/ic_language.xml` and the manifest's `AppLocalesMetadataHolderService`. All of them were already read during planning (2026-11-24).
  - Verify by listing what was read here.
  - Done (2026-11-24): read doc 05 (platform services, entry points), `frontend-standards.md` (whole, with its UI traps) and doc 09 (tokens, components, icons, screens, fixes table). Docs 04 and 06 and `backend-standards.md` were read in this session's earlier units. The legacy files were read during planning. No rule is broken. Two notes:
    - `:androidApp` already sets `androidResources.localeFilters = es, eu`, so the APK only carries those two locales.
    - Doc 05's `LanguageProvider` row says `AppCompatDelegate` is empty on 13+ without an `AppCompatActivity`. That stays true for the reader, so `currentLanguage()` is left as it is (D2).

## 2. Legacy dialog capture (D6)

- [x] 2.1 On the phone (`ANDROID_SERIAL` = the Redmi Note 8T; the legacy debug app `net.mercadosocial.moneda.debug`), open the drawer and "Cambiar idioma", and capture the dialog (`adb exec-out screencap -p`, plus a `uiautomator dump`).
  - Measure the dialog's width and corner, the top and bottom list padding, the row height, the radio's size, colour and start padding, the gap between the radio and the text, and the text size and colour (bounds ÷ 2.75).
  - Do **not** choose the other language in the legacy app: it would change that app's stored locale. Back closes the dialog.
  - List any legacy problem beyond D6's accessibility fix, and bring important ones to the user before section 4.
  - Verify by listing the capture paths and the measurements here, and by updating D6 with them.
  - Done (2026-11-24) on the phone (legacy debug, Aragón, logged out, font scale 1.0). Captures are in the session scratchpad `u16/`: `legacy-drawer.png`, `legacy-dialog.png`, `dlg.png` (the dialog cropped) and the dumps `l1.xml` / `l2.xml`.
  - Measured (uiautomator bounds and ImageMagick, ÷ 2.75):
    - **Dialog:** `[72,991][1008,1299]`, so 340 × 112 dp, 26 dp from each side, white with small corners. It has no title and no buttons.
    - **List padding:** 8 dp above and below.
    - **Rows:** `CheckedTextView`s of 48 dp; "Castellano" is `checked="true"`.
    - **Radio:** the circle is 20 dp (56 px), drawn 26 dp in, so its centre is 36 dp in. It is `#5A366C` (`Purple`), checked or not.
    - **Text:** Roboto (the system font), `#212121`. The glyphs start 73 dp in, are 14.2 dp from cap to baseline (18 sp `textAppearanceMedium`), and are centred in the row.
    - **Drawer:** "Cambiar idioma" is right after "Cambiar Mercado Social", with the same 48 dp item height.
  - **Legacy problems:** only the missing title for screen readers, which D6 already fixes. The dialog has neither pane title nor radio semantics: the rows are `CheckedTextView`s, which TalkBack does read as "checked". D6 was updated with these values.

## 3. Language service (D1, D2, D3, D5)

- [x] 3.1 `LanguageProvider.setLanguage(language)` (D1), and `FakeLanguageProvider` records it (`setCalls`). Verify that `LanguageProviderTest` still passes and the host tests compile.
  - Done (2026-11-24): `setLanguage` added to `LanguageProvider`, with a KDoc that names the Android recreation and the iOS rebuild. `SUPPORTED_LANGUAGES`' KDoc points to `locales_config.xml` and `CFBundleLocalizations`.
    - `FakeLanguageProvider` records `setCalls`. Its property was renamed from `language` to `current`, because its JVM setter clashed with `setLanguage(String)`. The four test lines that set it directly (a change made outside the app) were updated.
    - `LanguageProviderTest`, `NavigationViewModelTest` and `RefreshAllDataUseCaseTest` pass.
- [x] 3.2 `AndroidLanguageProvider.setLanguage` through `AppCompatDelegate.setApplicationLocales` (D2), with a KDoc that says why AppCompat is used on every version. Extend `AndroidLanguageProviderTest` (device): `setLanguage("eu")` → `currentLanguage()` is `eu`, and `setLanguage("es")` → `es`. Verify that it compiles here; it runs on the phone in 6.3.
  - Done (2026-11-24): `AndroidLanguageProvider.setLanguage` → `AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))`, with a KDoc on why AppCompat is used. `AndroidLanguageProviderTest.setLanguageIsReadBackAtOnce` (eu, then es, set on the main thread). It is compiled in 4.4 and runs in 6.3.
- [x] 3.3 `:androidApp` (D2, D3):
  - `MainActivity : AppCompatActivity`;
  - theme `Theme.AppCompat.Light.NoActionBar`;
  - `implementation(libs.androidx.appcompat)`;
  - the manifest gets `AppLocalesMetadataHolderService` (`autoStoreLocales = true`, as the legacy manifest) and `android:localeConfig="@xml/locales_config"`;
  - a new `res/xml/locales_config.xml` with `es` and `eu`, whose comment points to `SUPPORTED_LANGUAGES` (and the reverse comment there).

  Verify with `./gradlew :androidApp:assembleDebug`, and with `aapt2 dump xmltree` (or the merged manifest) showing the service and the `localeConfig`.
  - Done (2026-11-24):
    - `MainActivity : AppCompatActivity` (with a KDoc), `implementation(libs.androidx.appcompat)`, and the theme `@style/Theme.AppCompat.Light.NoActionBar`.
    - The manifest gets `android:localeConfig` and `AppLocalesMetadataHolderService` (`autoStoreLocales`), and there is a new `res/xml/locales_config.xml` (es, eu).
    - `:androidApp:assembleDebug` succeeds. `aapt2 dump xmltree` of the APK shows `localeConfig` on `<application>`, the service with `autoStoreLocales = true`, and `res/xml/locales_config.xml` with `es` and `eu`.
- [x] 3.4 `IosLanguageProvider` (D5): `setLanguage` writes `AppleLanguages = [code]`, and a `language: StateFlow<String>` is updated by it. `MainViewController` wraps `App()` in `key(language)`. `Info.plist` gets `CFBundleLocalizations` (`es`, `eu`). Verify with `:shared:compileKotlinIosSimulatorArm64`. The behaviour needs a Mac (6.2).

  - Done (2026-11-24):
    - `IosLanguageProvider.setLanguage` writes `AppleLanguages = [code]` and updates `language: StateFlow<String>`.
    - `di.ios.kt` binds it as `single { IosLanguageProvider() } bind LanguageProvider::class`, so `MainViewController` can get the concrete class.
    - `MainViewController` wraps `App()` in `key(language)`, and `Info.plist` gets `CFBundleLocalizations` (es, eu).
    - `:shared:compileKotlinIosSimulatorArm64` succeeds.
## 4. Flow and UI (D4, D6, D7)

- [x] 4.1 `NavigationViewModel.onLanguageSelected(language)` (D4). Verify these `NavigationViewModelTest` cases:
  - the same language → no `setLanguage` and no sync;
  - another language with a stored node → `setLanguage` once and one sync;
  - a following `onResumed()` → no second sync;
  - another language with no stored node → `setLanguage` and no sync;
  - the existing resume case (a change made outside the app → one sync on resume) still passes.
  - Done (2026-11-24): `NavigationViewModel.onLanguageSelected` (KDoc), and the KDocs of `appLanguage` and `onResumed` were updated. New `NavigationViewModelTest` cases:
    - `choosingTheCurrentLanguageChangesNothing`;
    - `choosingAnotherLanguageSetsItAndResyncsOnceInIt`: one Basque news request, then `onResumed` adds no request and starts no sync;
    - `choosingALanguageBeforeANodeIsSelectedSetsItWithoutSyncing`.

    The two existing resume cases still pass. The class runs 21 tests with 0 failures.
- [x] 4.2 `HomeViewModel` (D4): `UiState.languageDialog`, `onChangeLanguageClick()` (reads the current language) and `onLanguageDialogDismissed()`. Verify these `HomeViewModelTest` cases: the dialog opens with the current language (`eu` when the fake says `eu`); dismissing closes it; it opens with the new value after the fake changes.
  - Done (2026-11-24): `LanguageDialog(selected)`, `UiState.languageDialog` (combined after the five-flow `combine`), `onChangeLanguageClick` and `onLanguageDialogDismissed`. `HomeViewModel` takes `LanguageProvider`. New cases in `HomeViewModelTest`: `languageDialogOpensWithTheCurrentLanguageAndCloses` (eu checked, then closed) and `languageDialogShowsALanguageChangedOutsideTheApp`. `HomeViewModelTest` runs 20 tests with 0 failures, and `KoinGraphTest` passes.
- [x] 4.3 Resources (D7):
  - `change_language` in `values/strings.xml` and `values-eu/strings.xml`, verbatim from the legacy app;
  - `language_name_es` and `language_name_eu` in both files;
  - `drawable/ic_legacy_language.xml` from the legacy vector, filled `#FF000000`.

  Verify that the resource accessors are generated (`:shared:generateComposeResClass` or the build).
  - Done (2026-11-24):
    - Strings: `change_language` ("Cambiar idioma" / "Hizkuntza aldatu", verbatim from the legacy app) and `language_name_es` / `language_name_eu` (Castellano / Euskara in both files, with a comment), placed after `change_social_market`.
    - `drawable/ic_legacy_language.xml` from the legacy `ic_language` path, filled `#FF000000`.
    - The accessors are generated: the build and the drawer that uses them compile.
- [x] 4.4 `LanguageDialog` (D6, with the 2.1 measurements), the drawer item in `AppDrawer` (after "Cambiar de Mercado Social", `DrawerActions.onChangeLanguageClick`), and `HomeScreen` wiring: open from the drawer, close on dismiss, and `onLanguageSelected` forwarded to the home entry → `NavigationViewModel`. Add UI tests:
  - **`LanguageDialogUiTest`:**
    - both names shown, the current one selected (semantics);
    - each row is a radio button;
    - tapping the other row calls `onSelected` with its code;
    - tapping the current one calls `onSelected` with the current code;
    - the pane title is "Cambiar idioma".
  - **`AppDrawer` test** (extend the existing drawer UI test): "Cambiar idioma" is present right after "Cambiar de Mercado Social" and fires its action.

  Verify that `:shared:compileAndroidDeviceTest` compiles them; they run on the phone in 6.3.
  - Done (2026-11-24):
    - **`LanguageDialog.kt`:** `LanguageDialog` (a `Dialog`, `usePlatformDefaultWidth = false`) and the window-less `LanguageDialogPanel`, measured as in D6 (26 dp margins, 8 dp padding, 48 dp rows, radio 24 dp in, name 24 dp after it, 18 sp `#212121`). It has `paneTitle`, `selectableGroup` and rows with `selectable(role = RadioButton)`, plus a preview.
    - **Drawer:** the item comes after "Cambiar Mercado Social" (`DrawerActions.onChangeLanguageClick`).
    - **`HomeScreen`:** opens the dialog through `onChangeLanguageClick` (closing the drawer); a tap closes it and calls `onLanguageSelected`; back or an outside tap closes it.
    - **Wiring:** `homeEntries(…, onLanguageSelected)` → `NavigationViewModel::onLanguageSelected`.
    - **Tests:** new `LanguageDialogUiTest` (4 tests: the current language selected, radio roles, taps report the row's code including the current one, pane title "Cambiar idioma", the dialog window shows the panel) and `AppDrawerUiTest.changeLanguageFollowsChangeSocialMarketAndFiresItsAction`.
    - `:shared:compileAndroidDeviceTest` succeeds. The tests ran in 6.3.
- [x] 4.5 Doc 09: a "Language dialog" screen note (the legacy list dialog, its measurements, `LanguageDialog`), the `ic_language` icon row, and a fixes-table row for the accessibility fix (pane title and radio semantics). Record the iOS home-tab reset (D5) as a known platform difference. Verify by listing the rows here.

  - Done (2026-11-24), in `docs/architecture/09-legacy-ui.md`:
    - A "Language dialog" screen note after "Drawer": the measurements, the drawer item's place, and the Android/iOS behaviour after a change (iOS returns to "Entidades").
    - The icon row: `ic_language` → `ic_legacy_language`.
    - A fixes-table row: the untitled dialog is announced as "Cambiar idioma", with radio rows.
## 5. Docs, inventory and plan

- [x] 5.1 Update the docs, and verify each change by listing it here:
  - **`docs/migration/inventory.md`:**
    - the U16 row ✅, with its behaviour and its deliberate differences (locale config, accessibility, iOS);
    - §3, the "Per-app language" row;
    - §4, the graph and the order (next U18);
    - §5.3, resolved by `AppCompatActivity` + `autoStoreLocales`, with the 6.4 check;
    - §6, which pins the U16 test classes;
    - U17's note: the push topics follow the content language, and a language change moves them (legacy `updateFirebaseTopicsLang`).
  - **`docs/plan.md`:**
    - the phase 3 status (U16 done on Android, next U18);
    - next action 1 (the Mac list) gets U16's iOS checks: the dialog, the immediate switch, `AppleLanguages` across launches, iOS Settings' per-app language, and the D5 risk;
    - any device check left as a follow-up.
  - **Docs 04/05:** `LanguageProvider`'s setter, `onLanguageSelected`, and the iOS `key(language)` rebuild.
  - **`custom-specboot/docs/data-model.md`:** the app language is platform-owned (AppCompat / `LocaleManager` / `AppleLanguages`), not a Settings key.

  - Done (2026-11-24):
    - **`docs/migration/inventory.md`:**
      - the U16 row ✅, with the behaviour and the three deliberate differences;
      - §3, the "Per-app language" row (✅, the setter per platform);
      - §4, the graph shows `U16 ✅`, and order item 11 is U16, next U18 (the later items were renumbered);
      - §5.3 settled, with the AppCompat file's name and the phone check;
      - §6, U16 pinned with its test classes;
      - the U17 row in §6 says it moves the topics on a language change, which U16 did not.
    - **`docs/plan.md`:** the phase 3 status (U16 done, next U18); action 1 gets U16's iOS checks and the D5 risk; action 3 now says continue with U18. Phase 4, step 1 already lists "Basque on Android < 13".
    - **Doc 04:** `onLanguageSelected`, the narrowed `onResumed`, and the `Navigation.kt` sample's `homeEntries(…, onLanguageSelected)`.
    - **Doc 05:** the interface's `setLanguage`, the implementations row (`LocaleManager` on 13+ and why; AppCompat below 13; `AppleLanguages` and the iOS flow), `MainActivity : AppCompatActivity`, the iOS `key(language)` sample and the iOS binding.
    - **`custom-specboot/docs/data-model.md`:** a new invariant 6, the app language as platform state.
## 6. Verification

- [x] 6.1 Run `./gradlew :shared:testAndroidHostTest` and paste the summary. Run `./gradlew :androidApp:assembleDebug`. Run the architecture grep (`grep -rnE "^import (android|java|platform)\." shared/src/commonMain` prints nothing).
  - Done (2026-11-24, `--rerun-tasks`): `:shared:testAndroidHostTest` **513 tests, 0 failures, 0 errors, 0 skipped** (U15 ended at 508). `:androidApp:assembleDebug` succeeds. The architecture grep prints nothing (0 lines).
- [x] 6.2 iOS: compile the `iosSimulatorArm64` main and test sources. State that `iosSimulatorArm64Test` and the Xcode run were not done (they need a Mac); the checks go to plan action 1 (5.1).
  - Done (2026-11-24): `:shared:compileKotlinIosSimulatorArm64` and `:shared:compileTestKotlinIosSimulatorArm64` succeed (on Linux). **Not run:** `iosSimulatorArm64Test` and the Xcode run, which need a Mac. The iOS checks and the D5 risk are in plan action 1.
- [x] 6.3 Device tests on the phone (`ANDROID_SERIAL`; `am instrument` with the kept test package, device rule): `AndroidLanguageProviderTest`, `LanguageDialogUiTest`, the drawer test and the home UI tests. Paste the results. The API 33+ path of `AndroidLanguageProviderTest` needs an emulator: **ask the user** whether one API 33+ emulator may be started (one at a time). Without a yes, record it as a follow-up.
  - Done (2026-11-24). The user allowed one API 33+ emulator (`Pixel_8_Pro_API_35`, Android 15). The test APK was kept installed on both devices and run with `am instrument -e class` for `AndroidLanguageProviderTest`, `LanguageDialogUiTest`, `AppDrawerUiTest` and `HomeLayoutUiTest`.
    - **Phone (Android 11): OK (16 tests).**
    - **Emulator (Android 15), first run: 1 failure.** `setLanguageIsReadBackAtOnce` expected `eu` but got `es`. In AppCompat 1.8, `setApplicationLocales` on 13+ finds `LocaleManager` only through a live `AppCompatActivity`'s delegate (`getLocaleManagerForApplication`), and does nothing without one.
    - **Fix (design D2 updated):** `AndroidLanguageProvider.setLanguage` calls `LocaleManager.setApplicationLocales` on 13+, mirroring the reader. AppCompat is still used below 13.
    - **Rerun: phone OK (16 tests), emulator OK (16 tests).**
- [x] 6.4 Manual checks on the phone (Android 11, the AppCompat path), online, with a node that enables `eu` if the server has one (otherwise note which node, and that the content stays in Spanish). Record each result here:
  - The drawer item and the dialog: "Castellano" is checked.
  - Choosing "Castellano" does nothing.
  - Choosing "Euskara":
    - the home screen is shown in Basque on the same tab and node, and the session is kept;
    - the content is resynced once (logcat: one sync, `Accept-Language: eu` when the node enables it);
    - the dialog now shows "Euskara" checked.
  - Force-stop and relaunch: still Basque.
  - `installDebug` over it: still Basque.
  - Switch back to Spanish.
  - **Legacy carry-over below 13:** AppCompat's own file is what the legacy app wrote. Checking it from a real legacy install would need the release signing key and the legacy package. The relaunch above exercises the same file and the same library, so record that as the evidence, and the release-signed upgrade test as a Phase 4 item (plan, Phase 4 step 1 already lists "Basque on Android < 13").
  - Done (2026-11-24). The server is the regular one (`nodes/` 200). Requests were counted from the debug `Http` log, and the content language was read from `last_content_scope`.
    - **Android 15 emulator** (the onboarding first, then Navarra, which enables `eu`; logged out):
      - "Castellano" in the dialog makes 0 requests.
      - On "Destacados", choosing "Euskara":
        - the UI is in Basque on the same tab ("Nabarmenduak"), with Basque news;
        - one sync ran (`nodes/`, `news`, `categories`, `providers`, `offers`, once each, in the same process);
        - the scope is `{"nodeId":3,"language":"eu"}`, and `cmd locale get-app-locales` gives `[eu]`.
      - The dialog then shows "Euskara" checked, and the drawer item reads "Hizkuntza aldatu".
      - A force-stop and relaunch keeps Basque.
      - **System setting** (`cmd locale set-app-locales … es-ES` while the app runs): the UI is in Spanish, one resync ran with scope `es`, and the dialog shows "Castellano" checked.
    - **Android 11 phone** (Madrid, `es` only; logged out):
      - "Castellano" makes 0 requests.
      - "Euskara":
        - the UI is in Basque ("Entitateak", "Bazkide txartela"), so the D2 risk did not happen: AppCompat sets the locale Compose reads;
        - the content stays Spanish (scope `{"nodeId":2,"language":"es"}`) after one sync;
        - AppCompat's `files/androidx.appcompat.app.AppCompatDelegate.application_locales_record_file` holds `application_locales="eu"`.
      - A force-stop and relaunch keeps Basque, and so does `adb install -r` over it.
      - Back to "Castellano": Spanish, and the file says `es`.
    - **Legacy carry-over:** the legacy debug app (AppCompat 1.7.0) has no such file, because no language was ever chosen there; AppCompat writes the file only on a change. Both versions use the same `application_locales_record_file`, which is what the relaunch read back. The upgrade from a release-signed legacy install is Phase 4, step 1.
- [x] 6.5 Visual comparison (doc 09) on the phone: the new drawer (with the new item) and the language dialog against the 2.1 captures, side by side (`magick … +append`), measuring what looks close. Every difference must be a recorded fix or a user decision. Also look at the launch with the AppCompat theme (D2 risk) against a U15 launch capture. Android 15 insets and dark mode: run them only if 6.3 got an emulator; otherwise record them as follow-ups.

  - Done (2026-11-24). Captures are in the session scratchpad `u16/`: `cmp-dialog.png` and `cmp-drawer.png`, plus `emu-*.png` for Android 15.
    - **Dialog (phone, the same pixel crops as 2.1):**
      - The edges are identical: white from x 72 to 1007 and y 991 to 1298.
      - The radio is 55 × 55 px at +72+39 (legacy 56 × 56 at +71+38).
      - The text is within 2 px (under 1 dp). "Castellano" is 228 against 232 px wide, which is Roboto rendering.
    - **Drawer:** "Cambiar idioma" with the globe icon, right below "Cambiar Mercado Social", 176 px below the header (legacy 177). The other drawer differences (header, section spacing, black navigation bar, version text) were already recorded in `ui-legacy-parity` / U1.
    - **AppCompat theme (D2 risk):** the launch and the home screen look as before. Both themes' window backgrounds are light, and `enableEdgeToEdge` draws the bars.
    - **Android 15 insets:** the dialog is centred and the drawer sits below the toolbar.
    - **Dark mode** (`cmd uimode night yes`): the dialog and the home screen stay light.
    - **Basque:** the long "Merkatu Soziala Aldatu" and "Hizkuntza aldatu" fit on one line.
## 7. Review

- [x] 7.1 Run `/update-docs` and record what else it changed.
  - Done (2026-11-24): `/update-docs` changed two files.
    - **`custom-specboot/docs/frontend-standards.md`:**
      - Localization: the locale config and `CFBundleLocalizations` stay in sync with `SUPPORTED_LANGUAGES`. The language can change at runtime (Android recreation, iOS `key(language)` rebuild), so strings are resolved in the UI, and `key` stays out of common `App()`.
      - Data fetching: the legacy single-choice list dialog pattern (`LanguageDialog`).
      - UI traps: AppCompat's locale setter does nothing on 13+ without an `AppCompatActivity`, with how to read the stored language and the content language on a device.
    - **`custom-specboot/docs/backend-standards.md`:**
      - Platform Services: the "works without a live activity" rule, updated for the AppCompat getter and setter (`MainActivity` is now an `AppCompatActivity`), plus the set-then-read device test.
      - Testing: a fake's `var` must not be named after an interface setter (JVM clash).
    - The `data-model.md` invariant and docs 04, 05 and 09 were changed in 4.5 and 5.1. OpenSpec specs are not edited by hand: the archive creates `app-language` and updates `content-sync`.
    - Not part of this change: the diffs in `base-standards.md`, `openspec-tasks-mandatory-steps.md` and `project-standards.md` come from the uncommitted harness update (0.1).
- [x] 7.2 Run `/adversarial-review` on this change and record the verdict. Fix the Blocker and Major findings before archiving.

  - Review (2026-11-24, same session as the implementation): **PASS WITH GAPS**, with 0 Blockers, 1 Major (fixed), 4 Minors and 1 Question.
    - **Major M1 (code, iOS), fixed:**
      - The finding: `IosLanguageProvider.currentLanguage()` read `NSLocale.preferredLanguages`, which may only follow a new `AppleLanguages` value on the next launch. If so, `onLanguageSelected` would record the old language, and the sync would ask for the old content language. This breaks the interface's "read back at once" contract.
      - The fix: it now reads the `AppleLanguages` user default (in-process writes are visible at once), with `preferredLanguages` as the fallback. Design D5 and doc 05 were updated. Compose resources still read `preferredLanguages`, so the in-place UI switch remains the D5 risk for the Mac check.
    - **Minor m1 (verification), done:** back and a tap outside closing the dialog were only covered at ViewModel level. On the Android 15 emulator, both close it with 0 requests and the language unchanged.
    - **Minor m2 (tests), fixed:** "the same logged-in account" was not tested. New `NavigationViewModelTest.choosingALanguageKeepsTheNodeAndTheSession` (logged in; after the sync, the node and the session are kept). It waits on a request signal, not on `syncing`, so it cannot hang. Run 3 times: 22/22 each.
    - **Minor m3 (verification), follow-up:** TalkBack was not run with a real screen reader. The pane title and the radio semantics are asserted by `LanguageDialogUiTest`.
    - **Minor m4 (verification), Phase 4:** the carry-over from a real legacy install is shown only through the shared AppCompat file (6.4). The release-signed upgrade test is Phase 4, step 1.
    - **Question Q1 (spec, user):**
      - The finding: with no per-app choice on an Android device whose system language is Basque, the texts follow the system (Basque) while the content and the dialog's checked row are Spanish (`AndroidLanguageProvider` → `es`). That is the legacy behaviour (`LangUtils`), but the spec said "the app is in Spanish". iOS follows the device's preferred language instead.
      - Done: the spec ("Language choice persists", with a new scenario) and the proposal's non-goal now describe the current behaviour.
      - For the user: whether Android should follow a supported system language when nothing was chosen, as iOS does. That changes the content language for those users, so it is not changed without a decision.
    - After the fixes: `:shared:testAndroidHostTest` **514 tests, 0 failures**; `:androidApp:assembleDebug` and both iOS compiles succeed; `openspec validate --strict` passes; the proposal is 586 words.
## 8. No choice made follows the phone (D8, user decision after review Q1)

- [x] 8.1 Add `resolveAppLanguage(appLocale, systemLocale)` to `util/LanguageProvider.kt` (D8). Verify these `LanguageProviderTest` cases:
  - per-app `eu-ES` → `eu`, whatever the system;
  - per-app `es` with a Basque system → `es`;
  - no per-app locale with a Basque system → `eu`;
  - no per-app locale with an English or a missing system locale → `es`;
  - an unsupported per-app `fr` with a Basque system → `es`.
  - Done (2026-11-24): `resolveAppLanguage` (KDoc), and the `LanguageProvider` KDoc mentions it. `LanguageProviderTest` runs 6 tests with 0 failures; the 4 new cases cover the five listed.
- [x] 8.2 `AndroidLanguageProvider.currentLanguage()` uses it, with the system locale from `Resources.getSystem().configuration.locales[0]` (KDoc updated). In `AndroidLanguageProviderTest`, `noPerAppLanguageMeansSpanish` becomes "no per-app language follows the system language", with the expected value computed from the device's system locale. Verify on the phone (Android 11) and an Android 13+ emulator (allowed by the user): the device tests pass.
  - Done (2026-11-24): `AndroidLanguageProvider.currentLanguage()` → `resolveAppLanguage(perApp, Resources.getSystem().configuration.locales[0].language)`, with the KDoc updated. In `AndroidLanguageProviderTest`, `noPerAppLanguageFollowsTheSystemLanguage` replaces `noPerAppLanguageMeansSpanish`.
    - Phone (Android 11, system `es-ES`): **OK (4 tests)**.
    - Android 15 emulator (system `en-US`), started again with the user's standing approval: **OK (4 tests)**.
- [x] 8.3 Manual check on the Android 15 emulator (Navarra, which enables `eu`): with the per-app locale reset and the system language set to Basque (`cmd locale set-system-locales`, or the settings provider and a restart), the app opens with Basque texts and content (`last_content_scope` `eu`), and the dialog shows "Euskara" checked. Choosing "Castellano" gives Spanish, also after a relaunch. Restore the emulator's system language afterwards, and record the results here.
  - Done (2026-11-24) on the Android 15 emulator:
    - `settings put system system_locales eu-ES` and a reboot. The per-app locale was then reset (`[]`); the earlier reset had not persisted across the emulator stop, as the UI trap says.
    - Launch: "Entitateak" / "Nabarmenduak". The start sync saw the scope change and resynced: `last_content_scope` `{"nodeId":3,"language":"eu"}`, with the five requests once each.
    - The dialog shows "Euskara" checked (capture `u16/emu-d8-dialog.png`).
    - "Castellano": "Entidades", the per-app locale `[es]`, scope `es`. After a force-stop and relaunch, still "Entidades".
    - Restored: `system_locales en-US` and the per-app locale `[]` (checked, with the app restarted first), then the emulator was stopped.
- [x] 8.4 Docs: doc 05's `LanguageProvider` row, invariant 6 of `data-model.md`, the inventory's U16 row and §5.3 (the legacy rule changed for Basque phones), and §6 (the new test cases). Verify by listing them here.
  - Done (2026-11-24):
    - Doc 05's `LanguageProvider` row: the system fallback through `resolveAppLanguage`.
    - `data-model.md` invariant 6: with no choice, the phone's language when `es` or `eu`, on both platforms.
    - `docs/migration/inventory.md`: the U16 row's deliberate differences (Basque phones), §5.3 (the D8 note), and §6 (the `resolveAppLanguage` cases).
    - Already done in the refinement: the proposal, the spec ("Language choice persists", two new scenarios) and design D8.
- [x] 8.5 Re-run `./gradlew :shared:testAndroidHostTest`, `:androidApp:assembleDebug` and the iOS compiles, then `/adversarial-review` on section 8 (base-standards §7), and record both here.

  - Done (2026-11-24): `:shared:testAndroidHostTest` **518 tests, 0 failures**. `:androidApp:assembleDebug`, `:shared:assembleAndroidDeviceTest` and both iOS compiles succeed. `openspec validate --strict` passes.
  - `/adversarial-review` of section 8: **PASS**, with no new findings. Checked:
    - **Reading the language before `MainActivity` exists (below 13):** AppCompat has not loaded its stored choice yet, so the phone's language would be read. Nothing reads it there: the first reader is `NavigationViewModel`, created in `setContent`, and `Accept-Language` is read per request. This is unchanged from before, where the fallback was `es`.
    - **`Resources.getSystem()`:** AppCompat's override (below 13) and `LocaleManager` (13+) do not change it, and it is only consulted with no per-app locale.
    - **The order of a phone's preferred languages:** Android takes the system list's first locale, as iOS takes the first `AppleLanguages` entry. A phone set to "English, Basque" gives `es` on both.
    - **Existing Basque-phone users:** they move from `es` to `eu` content on the first start after the update, through the scope check (8.3 showed the resync).
## Workflow follow-up

- Commit (only with the user's explicit go-ahead, `/commit`), leaving the unrelated harness update out.
- `/openspec-archive-change migrate-language-picker`, which creates the `app-language` spec and updates `content-sync`.
