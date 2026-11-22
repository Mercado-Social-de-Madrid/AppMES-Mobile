## Adversarial review

**Scope**: OpenSpec change `migrate-entity-detail` (U4, entity detail), branch `migrate-entity-detail`, uncommitted
working tree on top of `aada131`.
**Sources**: `proposal.md`, `design.md`, `specs/entity-detail/spec.md`, `specs/entities-list/spec.md`, `tasks.md`;
`git diff` and the new files under `shared/` and `iosApp/`.
**Limitation**: run in the same session as the implementation, not an independent one.

### Spec and task alignment

- Every requirement in `entity-detail` maps to code and to at least one test or recorded device check:
  - content and HTML: UI tests plus 6.4/6.5, including a tapped in-text link (Cyclos, Android 8.1);
  - stored data and removal: repository and ViewModel tests;
  - gallery: UI test, plus 6.5 with rotation;
  - contact actions and social profiles: UI test plus 6.5;
  - maps: `MapUrisTest`, ViewModel test, and 6.5 with both Google Maps and the OpenStreetMap fallback;
  - badge: UI test plus 6.5;
  - public benefit, benefit contents and benefit link: rules, mapper, ViewModel and UI tests, plus 6.5;
  - offers: rules and ViewModel tests with a fixed clock, plus 6.5;
  - Basque: 6.5.
- `entities-list` "Open an entity": the placeholder is deleted, `Routes.EntityDetail(id)` opens the detail,
  and back keeps the list position (6.5).
- Non-goals respected: no offer detail, no member id in the subject, no favourites, no zoom.
- Two behaviours found during verification were fixed and folded back into the artifacts:
  - offers hidden while details are not loaded (D1);
  - one link button per text (spec scenario "Different links for members and entities", D7).
- Database: version 3 `AutoMigration`. Verified 2→3 on Android 15 online and offline, and on Android 8.1
  online. A KSP trap (a build at the old version rewriting `2.json`) was caught, and is now documented in
  doc 02 and the project steps.
- No new endpoint, auth surface or secret. Fixtures use `${TEST_BASE_URL}` (host grep: 0), and a personal
  e-mail in the fixture was replaced. The personal and administrative API fields are not stored (a mapper
  test checks it).

### Findings

| Severity | Area | Finding | Evidence | Suggested fix |
|----------|------|---------|----------|---------------|
| Minor | verification | iOS not run: tests, Xcode run, the maps action sheet and the third-party URL formats, and `tel:` / `mailto:` | 6.3; `IosMapLauncher` compiled only | Mac follow-up (plan.md next action 1) — **verification** |
| Minor | code | "Today" for current offers is read when the state is built; a detail left open over midnight keeps showing an offer that ended "yesterday" until the next emission | `EntityDetailViewModel.state` | Acceptable; or re-emit on day change if U6 needs it — **code** |
| Minor | tests | No automated test taps an in-text HTML link (only the manual 8.1 check) | `EntityDetailContentUiTest` | Add one when the converter's link semantics are reachable from the test API — **tests** |
| Minor | verification | The benefit e-mail's subject was not seen in a mail app (the emulator's Gmail has no account); covered by `mailtoUri` and string tests | 6.5 | Check on a real device — **verification** |
| Minor | a11y | Tapping a gallery photo opens it full screen, but the photo's semantics only say "Imagen de la entidad", with no hint that it opens anything | `EntityGalleryPager` | Add an `onClickLabel` — **code** |
| Minor | UX (pre-existing) | On Android 8.1 without a default browser, web links show the system "Open with" chooser before the Custom Tab | 6.5 / review, `AndroidAppUriHandler` (U1) | Device-dependent; note for real-device checks — **docs** |
| Minor | verification | Legacy app not run side by side; behaviour was compared from its source | 6.5 | — |
| Question → resolved | catalog | Migrations were verified by hand: `room3-testing` was not approved | doc 02 | Approved 2026-11-22; migration and schema-pin tests added (tasks 7.4) |

### Verdict

**PASS WITH GAPS.** No Blocker or Major findings. The gaps are iOS verification and minor test, a11y and UX
items. Archiving is advisable once the user accepts the iOS follow-up.

### Recommended next steps (before archive)

- None blocking. Keep the iOS checks in the Mac follow-up and the Basque review list in `plan.md`.
