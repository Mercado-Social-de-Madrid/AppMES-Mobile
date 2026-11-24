# Tasks

## 0. Branch

- [x] 0.1 Create the feature branch `migrate-onboarding` from `migrate-map`, which holds U5 and its archive (`256f485`). The project formula is `<issue>-<slug>`, but no GitHub issue exists yet: rename the branch when one exists. The user's uncommitted harness update (`custom-specboot/` 0.15.2, `.gitignore`, `README.md`) stays in the working tree and is not part of this change. Verify with `git branch --show-current`.
  - Done (2026-11-24): `git branch --show-current` → `migrate-onboarding`.

## 1. Read and analyse

- [x] 1.1 Read the documents below. Note in this task any rule the design breaks (none expected).
  - `docs/architecture/README.md` and docs 04 (ViewModel, actions, messages, navigation), 06, 07 and 09.
  - `custom-specboot/docs/{base,frontend,backend}-standards.md` and `project-mandatory-steps.md`.
  - Legacy, read-only: `ui/intro/{IntroActivity,IntroPagerAdapter,IntroItemFragment,IntroLastItemFragment,IntroTransformer}`, `views/SelectMESView`, `MainActivity` (intro start, `REQ_CODE_INTRO`) and `App` (`SHARED_INTRO_SEEN`, `clearContentCache`, `setNewLaunch`).
  - Already read during planning (2026-11-24): every legacy file above, the layouts `activity_intro`, `fragment_intro_item`, `fragment_intro_last_item`, `view_select_mes` and `row_mes_item`, the drawables `green_gradient`, `bg_oval_white` and `bg_button_green_circle`, `intro.xml` (es and eu), and the KMP `NavigationViewModel`, `DeepLinks.kt`, `Routes.kt`, `NodeSelectionScreen` / `ViewModel`, `ChangeNodeUseCase`, `LegacyDataMigration` (+ test), `MemberCardLocalDS`, `LegacyComponents` and `Typography`.
  - Read at apply (2026-11-24): doc 04 (whole), `frontend-standards.md` (whole, with its UI traps), doc 09 (tokens, components, icons, screens, fixes table); the rest was read in the units of this session. No rule broken. Three facts corrected the plan: `composeUiTest` compiles only into the device and iOS test sets, so 3.3/3.4 compile them and 4.3 runs them; the legacy `img_logo` is already `img_logo_mes`; copied PNGs are renamed by role and given explicit dp sizes (`ic_arrow_right` → `ic_intro_next`). Design D5/D7 updated.
- [x] 1.2 Legacy UI capture (doc 09) on the phone (`ANDROID_SERIAL` = the Redmi Note 8T; the legacy debug app `net.mercadosocial.moneda.debug` is installed there).
  - The legacy intro only shows on a clean state. **Ask the user first** whether `pm clear net.mercadosocial.moneda.debug` may be run. Without a yes, capture nothing and note it here.
  - With a yes, capture with `adb exec-out screencap -p`: slide 1 (no logo), slide 2 (logo), slide 6, a mid-swipe frame between slides 2 and 3 (`input swipe` with a long duration, and a capture during it), the last page before and after a node tap, and the `select_market` toast.
  - Measure the card width and corner, the image overlap, the logo and button positions and the text sizes against the XML values in the design.
  - List any legacy problem beyond design D8 and bring important ones to the user before section 3.
  - Verify by listing the capture paths and the measurements here.
  - Done (2026-11-24) on the phone (1080 × 2340, 2.75 px/dp, legacy 4.8.x debug, Android 11). The user chose: reset only the intro flag (no `pm clear`). The prefs file was backed up, `shared_intro_seen_3` removed through `run-as`, and after the captures the backup was restored (md5 identical). Captures in `/tmp/claude-1000/-home-julio-AndroidStudioProjects-MES-Mobile-App/973d3423-fb1a-400e-a104-fc6f15b51754/scratchpad/u15/`: `legacy-0.png` … `legacy-6.png` (every page), `legacy-6-toast.png`, `legacy-mid.png` (mid-swipe 2→3), `legacy-1.xml` and `legacy-6.xml` (view bounds).
  - Measured (uiautomator bounds ÷ 2.75):
    - **Card:** 200 × 200 dp. On slide 2 the text wraps to 4 lines.
    - **Image view:** 160 dp high and 137 dp wide (`adjustViewBounds` caps the width at the 205 px hdpi intrinsic). So the drawn image is 137 dp square, centred in a 160 dp box. It overlaps the card by 40 dp.
    - **Logo:** 60 dp high, 60 dp below the status bar. The drawn logo is about 174 × 60 dp (the 576 × 199 xhdpi `img_logo_mes` scaled to 60 dp).
    - **Next button:** 40 dp, 60 dp above the navigation bar.
    - **Slide column:** centred vertically in the area between the bars (card top 719 px, as computed).
    - **Last page:** "¿Comenzamos?" 26 dp line, then "Selecciona Mercado Social" directly below. The node list is a `RecyclerView` (min 350 dp) that scrolls by itself, and MADRID is clipped above "¡Comenzar!" (200 × 52 dp, 10 dp below the list).
    - **Toast:** the MIUI plain toast near the bottom.
    - **Mid-swipe:** the card stays centred and fades, while the image moves with its page. The logo stays put.
    - **Status bar:** purple dark, with the white system navigation bar (not edge to edge on Android 11).
  - Legacy problems beyond D8: the clipped, self-scrolling node list. The current selector scrolls with the whole page, so nothing is clipped. This difference already existed in U1, and the user had not flagged it; it is recorded in doc 09 with the D8 rows. The white node names are already a user decision (black). Nothing important to bring to the user.

## 2. Data, migration and navigation (D1, D2, D6)

- [x] 2.1 `features/onboarding/data/OnboardingLocalDS` (key `onboarding_completed`), registered under Koin `// --- onboarding ---`. Verify that `OnboardingLocalDSTest` (not completed by default; completed after `setCompleted`) and `KoinGraphTest` pass.
  - Done (2026-11-24): `features/onboarding/data/OnboardingLocalDS` (key `onboarding_completed`), Koin `// --- onboarding ---`. `OnboardingLocalDSTest` 1/0, `KoinGraphTest` 1/0.
- [x] 2.2 `LegacyDataMigration`: add `LEGACY_INTRO_SEEN` and `migrateIntroSeen()` (D6), add the constructor parameter and wire it in `di.android.kt`. Replace the two "owned by U15" assertions in `LegacyDataMigrationTest`. Verify that these cases pass:
  - `true` → completed, key removed;
  - `false` → not completed, key removed;
  - a non-boolean value → dropped without an exception;
  - absent → nothing changes;
  - legacy node and intro together → the node is migrated and the onboarding is completed.
  - Done (2026-11-24): `LEGACY_INTRO_SEEN` + `migrateIntroSeen()` (KDoc list updated), constructor parameter `onboardingLocalDS`, wired in `di.android.kt`. The two "owned by U15" lines were removed from the drop tests. Five new cases (true, false, absent, non-boolean, node + intro together). `LegacyDataMigrationTest` 23/0.
- [x] 2.3 Navigation (D2): add `Routes.Onboarding` (and its `navSavedStateConfiguration` entry). In `NavigationViewModel`: the three-way `startRoute`, `onIntroDone(node)` and `baseRoute()`. `parseDeepLink` takes `base: Routes`. Verify that these cases pass:
  - `NavigationViewModelTest`: not completed → `Onboarding` with no start sync, even with a stored node; completed and no node → `NodeSelection`; completed with a node → `Home` and one sync; `onIntroDone` marks the onboarding completed before the node change and runs `ChangeNodeUseCase` (same node: session kept; another node: logout).
  - `DeepLinksTest`: updated for `base` (a link on a fresh install → `[Onboarding, MemberCheck]`).

  - Done (2026-11-24): `Routes.Onboarding` (+ saved-state entry); `NavigationViewModel` takes `OnboardingLocalDS`, `startRoute = baseRoute()` (Onboarding → NodeSelection → Home), `onIntroDone(node)` (completed first, then `onNodeSelected`), deep links use `baseRoute()`; `parseDeepLink(url, publicUrl, base)`. Tests: `NavigationViewModelTest` 18/0 (new: first launch → Onboarding without sync; unfinished onboarding with a stored node → Onboarding; completed + no node → NodeSelection; `onIntroDone` new node, same node keeps the session, other node logs out; member link on a fresh install → over the onboarding; the others start with the onboarding completed), `DeepLinksTest` 5/0, `KoinGraphTest` 1/0. The onboarding entry itself is wired in 3.4.
## 3. UI (D3, D4, D5, D7)

- [x] 3.1 Resources (D7): the 17 strings in `values/strings.xml` and `values-eu/strings.xml`, copied verbatim from the legacy files (`start` → `intro_start`); `ic_intro_0…5.png` → `drawable-hdpi/`; `ic_arrow_right.png` → `drawable-xhdpi/ic_intro_next.png`. Verify that the build generates the `Res` accessors (`:shared:compileAndroidMain`) and that a diff of each string against the legacy XML shows nothing but the renamed key.
  - Done (2026-11-24): 17 strings appended to `values/strings.xml` and `values-eu/strings.xml` under an "Onboarding (U15)" comment, generated from the legacy `intro.xml` + `strings.xml` by a script (texts verbatim; `start` → `intro_start`); both files parse as XML. `ic_intro_0…5.png` → `drawable-hdpi/`, `ic_arrow_right.png` → `drawable-xhdpi/ic_intro_next.png`. The `Res` accessors compile: `Res.string.select_market` is used by `NodeSelectionViewModel` and its test, which build and pass (3.2).
- [x] 3.2 `NodeSelectionViewModel` (D3): pending choice, `messages`, `UiAction.Confirmed`, `onNodeTapped`, `onStartClick`, `onMessageShown` and `onActionDone`. Verify that these `NodeSelectionViewModelTest` cases pass:
  - the stored node is highlighted;
  - a tap overrides it without storing anything;
  - "start" with no node → one Neutral `select_market` message;
  - "start" with a node → `Confirmed(node)`, and `onActionDone` clears it;
  - a highlighted node missing from a reloaded list → the message, not the action;
  - the existing load, error and retry cases still pass.
  - Done (2026-11-24): `NodeSelectionViewModel` gets a private `Choice` flow (pending node id + `messages`) combined into `state` (`selectedNodeId = pending ?: stored`), `UiAction.None/Confirmed(node)`, `onNodeTapped`, `onStartClick`, `onMessageShown`, `onActionDone`. `NodeSelectionViewModelTest` 8/0 (3 existing + highlight without storing, message Neutral `select_market` then shown, tapped node confirmed + compare-and-clear, stored node confirmed, stored node missing from the list → message).
- [x] 3.3 `IntroStartPage` and the reworked `NodeSelectionScreen` (D4): green gradient, "¿Comenzamos?", the selector and "¡Comenzar!", snackbar host, action in a `LaunchedEffect`. `ChangeNodeDialog` keeps selecting on tap. Wire `nodesEntries` to the action. Update the existing node-selection UI tests (`ChangeNodeDialogUiTest`, first-launch selector), keeping the dialog unchanged. Add `IntroStartPageUiTest`:
  - the title, the button and the nodes are shown;
  - a tap marks the node selected (semantics) and fires no callback;
  - "¡Comenzar!" with nothing selected shows the `select_market` snackbar;
  - "¡Comenzar!" with a node calls back with it.

  `composeUiTest` compiles only into the device and iOS test sets (doc 06): verify here that `:shared:compileAndroidDeviceTestKotlinAndroid` (or the task the build names) compiles them; they run on the phone in 4.3.
  - Done (2026-11-24):
    - `NodeSelectionScreen.kt` has `NodeSelectionScreen(viewModel, onNodeConfirmed)` and the stateless `NodeSelectionContent`: the green gradient, `StatusBarStrip`, `IntroStartPage` and a `MesSnackbarHost`.
    - `IntroStartPage` is "¿Comenzamos?" (`titleMedium`, purple), `SelectMesView` and `MesButton` "¡Comenzar!" (10 dp above). It is centred in a scrolling column, using `BoxWithConstraints` with `heightIn(min = maxHeight)`. The old screen's `verticalScroll` + `Arrangement.Center` never centred anything.
    - Two `internal` helpers are shared with the onboarding: `NodeChoiceMessages` (the messages queue → `showMesSnackbar`) and `NodeConfirmedEffect` (`Confirmed` → callback + `onActionDone`).
    - `nodesEntries` passes `onNodeConfirmed`. There is a new preview, and `ChangeNodeDialog` is unchanged.
    - `ChangeNodeDialogUiTest` needed no change: `SelectMesView`'s signature is unchanged and its first-launch selector test still applies.
    - New `IntroStartPageUiTest`: title, nodes and button; a tap highlights without starting; "¡Comenzar!" is forwarded; the Neutral `select_market` snackbar is shown and then reported shown.
    - `:shared:compileAndroidMain` and `:shared:compileAndroidDeviceTest` succeed. The tests run in 4.3.
- [x] 3.4 `OnboardingScreen` / `OnboardingContent` (D5): pager, slides, cross-fade transform, logo, next button and `AppBackHandler`; `onboardingEntries` wired in `Navigation.kt` to `onIntroDone`. Add `OnboardingContentUiTest`:
  - slide 1 shows "¡Hola!" with no logo;
  - "next" → slide 2 with the logo (described as `logo_mes`);
  - six taps reach the last page, with no "next" button and no logo;
  - back on slide 4 → slide 3;
  - the slide images are not in the semantics tree;
  - "¡Comenzar!" with a node calls `onCompleted`.

  Verify as in 3.3 (compile here, run in 4.3).
  - Done (2026-11-24):
    - **`features/onboarding/ui/OnboardingScreen.kt`:**
      - `OnboardingScreen(viewModel = koinViewModel<NodeSelectionViewModel>(), onCompleted)` and the stateless `OnboardingContent(pagerState, nodeState, …)`.
      - A `HorizontalPager` of 7 pages (`beyondViewportPageCount = 1`). `IntroSlidePage` is a 200 dp white card with a 150 dp radius and 30 dp padding, `titleMedium` purple + `bodyLarge` 30 dp lower, and a 137 × 160 dp image that `overlapAbove(40.dp)` draws 40 dp up and 40 dp shorter, as the legacy −40 dp margin.
      - The card has the `graphicsLayer` cross-fade (offset × page width, alpha 1 − |offset|).
      - The logo is `img_logo_mes`, 60 dp high, 60 dp from the top. The next button is 40 dp `Green` (`GreenDark` pressed) with the purple `ic_intro_next`, 60 dp from the bottom, and is not composed on the last page.
      - The last page is `IntroStartPage`. `AppBackHandler` uses `onboardingBackTarget`.
      - The pure rules `onboardingBackTarget` / `onboardingShowsLogo` are host-tested, because common UI tests cannot send the Android back key.
    - **`navigation.kt`:** `onboardingEntries`, which calls `onCompleted` (`NavigationViewModel::onIntroDone`) and then `replaceAll(listOf(Routes.Home))`. It is wired in `Navigation.kt`.
    - **Artifacts corrected from the 1.2 captures:** the logo shows on slides 2 to 6 (pages 1..5), not 2 to 5. The spec, design D5 and proposal are fixed.
    - **Tests:**
      - `OnboardingRulesTest` 3/0 (back on the fourth slide → the third; the first slide leaves; the logo pages).
      - `OnboardingContentUiTest`: slide 1 texts with no logo; next → slide 2 with the logo; six nexts → the node page with no next and no logo, and slide 6 still has the logo; only the next button is described on slide 1 (the images are decorative); a node tap and "¡Comenzar!" are forwarded on the node page.
      - `:shared:compileAndroidDeviceTest` succeeds. The UI tests run in 4.3, and the back key is checked by hand in 4.4.
- [x] 3.5 Doc 09: an "Onboarding" screen note (pager, card and image overlap, transformer, controls), the components used and the five rows of D8 in the fixes table. Also correct the `ui-legacy-parity` D4 line about `grey_info`. Verify by listing the edits here.

  - Done (2026-11-24), in `docs/architecture/09-legacy-ui.md`:
    - A new "Onboarding" screen note (pager, card and image overlap, cross-fade, logo and next button).
    - The "Node selection" note rewritten (`IntroStartPage` on the green gradient, choose then confirm; the drawer dialog unchanged). This is the correction of the old `GreyInfo` line.
    - Two icon rows (`ic_arrow_right` → `ic_intro_next`, `ic_intro_0…5`).
    - Six fixes-table rows: the five of D8, plus the clipped legacy node list found in 1.2.
    - The archived `ui-legacy-parity` design is history and was left as it is: the current statement is doc 09.
## 4. Verification

- [x] 4.1 Run `./gradlew :shared:testAndroidHostTest` and paste the summary. Run `./gradlew :androidApp:assembleDebug`. Run the architecture grep (`grep -rnE "^import (android|java|platform)\." shared/src/commonMain` prints nothing).
  - Done (2026-11-24): `:shared:testAndroidHostTest` **508 tests, 0 failures, 0 errors, 0 skipped** (U5 ended at 487); `:androidApp:assembleDebug` succeeds; the architecture grep prints nothing (0 lines).
- [x] 4.2 iOS: compile the `iosSimulatorArm64` main and test sources. State that the iOS tests and the Xcode run were not done (they need a Mac): the pager swipe, the transformer and the last page on iOS go to the plan's Mac list.
  - Done (2026-11-24): `:shared:compileKotlinIosSimulatorArm64` and `:shared:compileTestKotlinIosSimulatorArm64` succeed (on Linux). **Not run**: `iosSimulatorArm64Test` and the Xcode run (they need a Mac). The pager swipe, the cross-fade, the last page and a deep link over the onboarding on iOS go to the plan's Mac list (5.1).
- [x] 4.3 Device tests on the phone (`ANDROID_SERIAL`, `am instrument` with the kept test package; device rule): the new and changed UI test classes (`OnboardingContentUiTest`, `IntroStartPageUiTest`, `ChangeNodeDialogUiTest`). Paste each total. The two known U6 phone failures (plan item 7) are not this change's.
  - Done (2026-11-24) on the phone (Redmi Note 8T, Android 11): `assembleAndroidDeviceTest`, `adb install -r -t` of the test APK (kept installed), `am instrument -e class …`: `OnboardingContentUiTest` **OK (5 tests)**, `IntroStartPageUiTest` **OK (4 tests)**, `ChangeNodeDialogUiTest` **OK (3 tests)**.
- [x] 4.4 Manual checks on the phone, online, against a server whose `nodes/` answers and whose node has content. On 2026-11-24 the user pointed `instance.properties` at the test server, where `nodes/` answers 500 and the node content is empty (probed while planning). So re-probe first (status codes only). If it still fails, ask the user whether to run these checks against the regular server (they own the file), or to check only the error and retry state on the last page.
  - **Ask the user first** before `pm clear net.mercadosocial.moneda`: it also clears the session and the stored node.
  - Fresh launch:
    - the intro is shown;
    - the swipe and the next button move through the pages;
    - back moves to the previous page, and back on slide 1 leaves the app;
    - a relaunch shows the intro again;
    - "¡Comenzar!" with no node shows the message;
    - Madrid, then "¡Comenzar!", opens the home screen on "Entities" with Madrid's content synced;
    - back leaves the app;
    - a relaunch opens the home screen directly.
  - Then reinstall over it (`installDebug`): the intro is not shown.
  - Basque and TalkBack: run them only if the user can switch the phone's language or enable TalkBack (Android 11 has no per-app language). Otherwise record them as follow-ups.
  - Record each result here.
  - Done (2026-11-24) on the phone, against the regular server (re-probed: not the test server; `nodes/` 200, 5 visible). The user chose to allow the removal of our onboarding and node keys, through `run-as`. `mes_settings.xml` was backed up first, and the phone ends with Aragón stored (its node before the checks) and the onboarding completed. Results:
    - **Update with a stored node** (`installDebug` over the U5 build: Aragón stored, no flag): the onboarding is shown, and its last page has Aragón highlighted (green, screenshot).
    - **Back:** from the last page it goes to slide 6, then slide 5, and so on down to slide 1. Back on slide 1 leaves the app (the resumed activity is the previous app). A relaunch shows "¡Hola!" again.
    - **Paging:** the next button and a swipe both move the pages.
    - **Choose, then confirm:** tapping MADRID highlights it alone. "¡Comenzar!" opens Entities, which loads and lists Madrid's entities. `onboarding_completed` is true. The node is shown by the content (Madrid's entities). A grep for `"name":"Madrid"` also matched the cached `nodes` list, so the stored node was re-checked on its own line during the review (5.3). Back from the home screen leaves the app. A relaunch, and a reinstall over it, open Entities directly.
    - **Fresh state** (flag and node removed): the onboarding is shown with no node highlighted. "¡Comenzar!" shows "Selecciona el mercado al que quieres acceder" as the neutral message, and the page stays open. Choosing Aragón and then "¡Comenzar!" opens Aragón's entities.
    - **Pages 2 and 6:** the logo shows, and the next button is absent on the last page.
    - **Follow-ups**, recorded for plan item 12:
      - Basque: Android 11 has no per-app language, and switching the phone's language is a setting change the user did not ask for. The texts are the legacy translations verbatim (3.1).
      - TalkBack: covered by the UI test of the descriptions (4.3).
      - The deep link over the onboarding: host-tested (2.3).
- [x] 4.5 Visual comparison (doc 09) on the phone: the new slide 1, slide 2, slide 6, the mid-swipe frame and the last page against the 1.2 captures, side by side (`magick … +append`), measuring what looks close. Every difference must be a recorded fix (D8, doc 09) or a user decision. If 1.2 captured nothing, compare against the XML values and say so.

  - Done (2026-11-24), comparing the 1.2 captures with the new app on the phone (side-by-side PNGs `cmp-0.png`, `cmp-1.png`, `cmp-1-crop.png`, `cmp-5-6.png`, `cmp-message.png` and `cmp-mid.png` in the 1.2 scratchpad folder). Measured with ImageMagick and uiautomator:
    - **Card:** width 265–814 px in both (200 dp). Its height was first 7 dp short: the title line 4 dp and the text 3 dp, from Android's font padding. With vertical paddings of 2 dp and 1.5 dp on the card's texts, the card rows are 719–1268 against the legacy 719–1267. This is recorded in the code.
    - **Matches:** the image overlap and position, the logo (60 dp high, 60 dp from the top), and the next button (centre y 1990 px in both).
    - **Last page:** same structure. The node pitch is the same (196 px = 71 dp).
    - **Recorded differences:**
      - The node order follows each server: the legacy debug app uses staging.
      - Black node names, "REGIÓN DE MURCIA" on one line, and every node visible because the page scrolls: U1 and D8 rows.
      - The neutral message is the app's legacy message style (D8).
      - The black navigation bar is the app's (doc 09, `StatusBarStrip` row).
      - Mid-swipe: the same cross-fade. The logo appears when the swipe passes halfway (Compose's `currentPage`) instead of on release (the legacy `onPageSelected`). This timing difference is minor and accepted.
    - The Android 15 insets and dark mode checks (doc 09) were not run: there is no emulator by the device rule. The screen uses the same `StatusBarStrip` and `safeDrawing` insets as `NodeSelectionScreen` (verified on 15 in U1). This is a follow-up in plan item 12.
## 5. Docs, inventory and review

- [x] 5.1 Update the docs, and verify each change by listing it here:
  - `docs/migration/inventory.md`: the U15 row ✅ with its behaviour and deliberate differences; the §4 graph and order (next unit U16); the §5.1 `shared_intro_seen_3` row (migrated); §6, which pins the U15 test classes.
  - `docs/plan.md`: the phase 3 status and the next actions: U15 done and U16 next, U15's iOS checks in the Mac list, and any device check left as a follow-up.
  - `custom-specboot/docs/data-model.md`: the onboarding flag in the device settings.
  - Done (2026-11-24):
    - **`docs/migration/inventory.md`:**
      - The U15 row is ✅, with its behaviour and deliberate differences.
      - §4: the graph shows `U15 Onboarding ✅`, and order item 10 is ✅ U15, next U16 then U18.
      - §5.1: the `shared_intro_seen_3` row is migrated.
      - §6: U15 is pinned, with its test classes.
    - **`docs/plan.md`:**
      - The phase 3 row: U15 done on Android, next U16.
      - Next action 1 (the Mac list) gets the U15 iOS checks, and action 3 now says continue with U16, then U18.
      - Action 6: the credentials were renewed on 2026-11-24, and the test server is only for auth checks because `nodes/` answers 500 there.
      - A new action 13: U15's Basque, TalkBack and Android 15 / dark mode checks.
    - **`custom-specboot/docs/data-model.md`:** rule 2 (the onboarding, then node selection, `onboarding_completed`) and rule 4's status (`shared_intro_seen_3` → `OnboardingLocalDS`).
    - **Also doc 04:** `startRoute` (three-way, `onIntroDone`), `parseDeepLink(url, publicUrl, base)` and the `Navigation.kt` sample with `onboardingEntries`.
    - Doc 09 was changed in 3.5.
- [x] 5.2 Run `/update-docs` and record what else it changed.
  - Done (2026-11-24): `/update-docs` changed `custom-specboot/docs/frontend-standards.md`:
    - **Data fetching:** two patterns. The pager pattern (`HorizontalPager`, page state in `rememberPagerState`, legacy transformer → `graphicsLayer` with the offset formula, overlays decided by pure page functions; pattern `OnboardingContent`). The "centred while it fits, scrolling past that" column (`BoxWithConstraints` + `heightIn(min = maxHeight)`; pattern `IntroStartPage`).
    - **Testing:** the back key cannot be sent from common UI tests, so a pure back-target function is host-tested and the key is checked by hand.
    - **UI traps:** three. The centred card a few dp short from the font padding, with its paddings. uiautomator does not report Compose `selected`. Capturing a clean-install-only legacy screen by removing only its flag through `run-as`, with a backup and md5 restore.
    - `backend-standards.md`: nothing new (the `<X>LocalDS` flag and `LegacyDataMigration` patterns already exist).
    - OpenSpec specs: none by hand. The `onboarding` spec is created and `node-selection` updated at archive.
- [x] 5.3 Run `/adversarial-review` on this change and record the verdict. Fix the Blocker and Major findings before archiving.

  - Review (2026-11-24, same session as the implementation): **PASS WITH GAPS**, 0 Blockers, 1 Major (fixed), 6 Minors and 1 Question.
    - **Major M1 (verification), fixed:**
      - The finding: the node page alone (onboarding completed, no node) was never run on a device. Only its start route was host-tested.
      - Checked on the phone after removing only `selected_node`, within the user's 4.4 approval:
        - the page opens on the green gradient with nothing highlighted;
        - "¡Comenzar!" shows the neutral message;
        - Aragón then "¡Comenzar!" opens Aragón's entities, and `selected_node` (read on its own line) is Aragón;
        - back leaves the app.
    - **Minor m1 (evidence), fixed:** 4.4 claimed `selected_node` was Madrid from a grep that also matched the cached `nodes` list. Reworded, and the node is now checked on its own line.
    - **Minor m2 (artifacts), fixed:** design D5 said the next button keeps its space on the last page, and it named `IntroSlide(index)`. The code composes no button there (it is an overlay) and the slide is `IntroSlidePage(slide)`.
    - **Minor m3 (stability), plan item 13:**
      - One ANR ("Input dispatching timed out", 121 % CPU, then 0 %) during a cold start while the phone had 183 MB free. The stray `input tap` of that run hit only the status bar, and the developer options were unchanged.
      - It was not reproduced. Cold starts are slow on that phone with or without U15 (node page 3.8 s, home 4.2 s, 33–76 skipped frames).
    - **Minor m4 (edge, accepted):**
      - A session expiry during the onboarding (only possible for a legacy session without a completed legacy intro, which the legacy app did not allow) goes to the login and then home, skipping the onboarding.
      - The flag stays false, so the next launch shows it. No fix.
    - **Minor m5 (parity, accepted):** a first launch offline with no stored node list cannot complete the onboarding (the error and retry, then the message). The legacy app needed the network too.
    - **Minor m6 (tests, accepted):** the back key itself has no automated test. Its rule is host-tested, and the key was checked by hand (4.4).
    - **Question:**
      - With TalkBack, are the pager's off-screen neighbour page (`beyondViewportPageCount = 1`) and the logo read in the order the spec describes?
      - The UI test pins the descriptions only. Plan item 13.
    - **Verified:** host tests 508/0 (4.1), the onboarding UI tests re-run on the phone after the padding change (`OnboardingContentUiTest` OK, 5 tests), the spec scenarios mapped to tests or device checks, and `openspec validate` valid.
    - **Archiving is advisable** once committed. The Basque, TalkBack and Android 15 / dark mode checks are follow-ups (plan item 13).
## Workflow follow-up

- Commit only with explicit confirmation, with no AI attribution. Then archive with `/opsx:archive`, which creates the `onboarding` spec and updates `node-selection`.
- On a Mac: the iOS tests and the Xcode run, plus the onboarding on iOS (swipe, cross-fade, last page, deep link over the onboarding).
- Separate from U15: plan item 6 (real login, card, member check and profile upload) can now run with the renewed `~/TestKeys/.mes-test.env` credentials.
