# Tasks

## 0. Branch

- [x] 0.1 No new branch: the work stays on the existing `ui-improvements` branch (user decision, 2026-12-21).
  Only this repo is affected. Verify with `git branch --show-current` → `ui-improvements`.
  
  - **Done 2026-12-21.** `git branch --show-current` → `ui-improvements`.

## 1. Preparation

- [x] 1.1 Read `docs/architecture/README.md`, `03-domain-layer.md` and `04-presentation-layer.md`, and
  `design.md` (D1–D3). No migration unit and no legacy class is ported: the legacy reference is only
  inventory §7.1. No new library, string, route, Koin binding or Room change. Verify by noting "none" for each in
  the commit notes.
  
  - **Done 2026-12-21.** Read the README, docs 03 and 04, and design D1–D3. No new library, string, route, Koin binding or Room change.

## 2. Domain rule (≈30 min)

- [x] 2.1 Add `BenefitInfo.forVisitor()` to `features/entities/domain/EntityDetailRules.kt` (design D1). For
  `Active` it clears `membersLink`, `entitiesLink` and `discountCode`; `None` and `NotLoaded` come back
  unchanged.
  
  - **Done 2026-12-21.** `BenefitInfo.forVisitor()` added to `EntityDetailRules.kt`.

- [x] 2.2 Add tests to `EntityDetailRulesTest` (`commonTest`):
  - an `Active` benefit with both links and a code loses all three and keeps its texts, marks, link text and
    intercoop flag;
  - `None` and `NotLoaded` are unchanged.
  
  Verify with `./gradlew :shared:testAndroidHostTest --tests '*EntityDetailRulesTest*'`.
  
  - **Done 2026-12-21.** `visitorLosesTheLinksAndTheCodeOnly`, `visitorSeesNoneAndNotLoadedUnchanged`: `EntityDetailRulesTest` 16/16 pass.

## 3. ViewModel (≈45 min)

- [x] 3.1 In `EntityDetailViewModel`, feed the existing `account` flow into the state's `combine`. When the
  account is null, map `detail.benefit` through `forVisitor()` (design D1–D3). Update the KDoc of `account`
  ("member number" → "member number and the benefit's member-only parts").
  
  - **Done 2026-12-21.** `account` added to the state's `combine`; without one, `detail.benefit` goes through `forVisitor()`. KDocs updated.

- [x] 3.2 Tests in `EntityDetailViewModelTest`:
  - logged out → the benefit has no links and no code;
  - logged in (`persona@…`, and `entidad@…`) → the full benefit;
  - logging in, then out, while subscribed updates `detail.benefit` both ways (spec scenario "Logging in while
    the detail is open").
  
  Check the existing benefit tests (`webBenefitLinkOpens`, `emailBenefitLinkOpensAMail`, …): they call
  `onBenefitLinkClick` directly, so they keep passing. Update any assertion on `detail.benefit` made while
  logged out. Verify with `./gradlew :shared:testAndroidHostTest --tests '*EntityDetailViewModelTest*'`.
  
  - **Done 2026-12-21.** Added `withoutASessionTheBenefitHasNoLinksAndNoCode`, `aLoggedInPersonSeesTheFullBenefit`, `aLoggedInEntitySeesTheFullBenefit`, `theBenefitFollowsTheSessionWhileOpen` (uses ASEGURADOS: two links + code). The existing link tests pass unchanged. `EntityDetailViewModelTest` 19/19 pass.
  - **Review fix 2026-12-21.** The benefit link tests now log in first, because the buttons need a session (spec delta, MODIFIED "Benefit link"): `webBenefitLinkOpens` as a person, `invalidBenefitLinkShowsAMessage` as an entity. The logged-out `emailBenefitLinkOpensAMail` is merged into the entity test, renamed `emailBenefitLinkOpensAMailWithoutANumberForAnEntity` (it keeps the trimmed address). 18/18 pass.

## 4. Screen (≈30 min)

- [x] 4.1 `EntityDetailScreen.ActiveBenefit` needs no change (design D1): confirm that with
  `entitiesLink == null` the entities heading depends on the text only. Update the `BenefitSection` comment if
  it mentions who sees the benefit.
  
  - **Done 2026-12-21.** No screen change: with `entitiesLink == null`, the heading condition is the entities text only. `BenefitSection` has no comment about who sees the benefit.

- [x] 4.2 Add Compose UI tests to `EntityDetailContentUiTest` (`composeUiTest`) that render
  `benefit.forVisitor()`:
  - no link button and no "Código" text, with both texts and the intercoop note shown;
  - with an entities link only, no "Benefits for entities" heading.
  
  Verify with `./gradlew :shared:connectedAndroidDeviceTest` on a running emulator (paste the summary).
  
  - **Done 2026-12-21.** Added `visitorBenefitShowsItsPublicPartOnly`, `visitorWithAnEntitiesLinkOnlyGetsNoEntitiesHeading`. Both pass on `Pixel_9_Pro_API_35` (Android 15) and on the iOS simulator. `EntityDetailContentUiTest` on the device: 14 tests, 1 failure, the existing `entityWithoutPhotosShowsTheBannerAndOpensNothing`. It is not from this change: commit `e56a3d6` dropped the "Imagen de la entidad" label and the test was not updated.

## 5. Verification

- [x] 5.1 `./gradlew :shared:testAndroidHostTest` passes (paste the summary).
  
  - **Done 2026-12-21.** `:shared:testAndroidHostTest`: 639 tests, 0 failures, 0 errors.

- [x] 5.2 `./gradlew :androidApp:assembleDebug` succeeds.
  
  - **Done 2026-12-21.** `:androidApp:assembleDebug` succeeds.

- [x] 5.3 `./gradlew :shared:iosSimulatorArm64Test` passes (macOS), or the task states that it was not run.
  
  - **Done 2026-12-21.** Run on macOS: 734 tests, 3 failures, all existing and caused by commit `e56a3d6` (removed image labels): `EntityDetailContentUiTest.entityWithoutPhotosShowsTheBannerAndOpensNothing`, `HighlightedContentUiTest.offerWithoutTitleShowsTheEntityOnceAndTheDefaultImage`, `ProfileContentUiTest.personContentsAndTheThreeButtons`. This change's tests pass.

- [x] 5.4 Architecture check: `grep -rnE "^import (android|java|platform)\." shared/src/commonMain` prints
  nothing.
  
  - **Done 2026-12-21.** The grep prints nothing.

- [x] 5.5 Manual check on the Android emulator (`./gradlew :androidApp:installDebug`), on Android 8.1 and 15,
  in Spanish and Basque. Use an entity with a benefit link and a code. Record the result with captures under
  the change's `evidence/` folder:
  - logged out: texts, marks and intercoop note shown, no button and no code;
  - log in from the drawer, then come back: the button and the code are shown;
  - log out with the detail in the back stack: they are hidden again.
  
  `/ui-verify` does not apply (no browser UI).
  
  There is no side-by-side capture with the legacy app (doc 09 visual comparison). Logged out, the legacy app
  showed no benefit at all, and logged in it showed a different, session-dependent layout (inventory §7.1). So
  neither state has a legacy screen to compare against. The new captures go in `evidence/` only.
  There is no Android 8.1 (API 27) emulator on this machine: use `Pixel_2_API_28` (Android 9) as the oldest
  device and say so in the result, or create an API 27 one first.
  
  - **Done 2026-12-21.** Checked manually by the user on the emulator: logged out, then logged in, then logged out with the detail open. The result is OK.

## 6. Close

- [x] 6.1 `/update-docs`. Update inventory §7.1 "Benefits are public" (the description is public, the claim
  links and the code need a session) and the U4 row's "Benefit is public" note. Check
  `custom-specboot/docs/data-model.md` and `frontend-standards.md` for mentions of the public benefit.
  
  - **Done 2026-12-21.** Inventory U4 row and §7.1 updated. `data-model.md` and `frontend-standards.md` do not mention the public benefit.

- [x] 6.2 `/adversarial-review`.
  
  - **Done 2026-12-21.** `/adversarial-review`: PASS WITH GAPS. Fixed: the "Benefit link" scenarios now need a session (spec delta and tests), and 5.5 records why the legacy comparison does not apply. The 3 existing UI test failures from commit `e56a3d6` are left for a separate commit.

- [x] 6.3 `/openspec-archive-change hide-benefit-request-logged-out`, then sync the `entity-detail` spec.
  
  - **Done 2026-12-21.** Archived with `openspec archive`, which applied the delta to `specs/entity-detail/spec.md`.
