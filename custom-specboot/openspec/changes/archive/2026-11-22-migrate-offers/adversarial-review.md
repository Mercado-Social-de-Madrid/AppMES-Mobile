## Adversarial review

**Scope**: OpenSpec change `migrate-offers` (U6, offers and the Highlighted list), branch `migrate-offers`,
uncommitted working tree on top of `6f759ea`.
**Sources**: `proposal.md`, `design.md`, `specs/{offers,highlighted,news,app-shell,content-sync,entity-detail}/spec.md`,
`tasks.md`; `git diff` and the new files under `shared/`.
**Limitation**: run in the same session as the implementation, not an independent one.

### Spec and task alignment

- `offers`:
  - "Current offers": `isCurrentOffer`, `OfferRulesTest`, `OffersMappersTest`, and an unreadable end date counting as none.
  - "Offer detail", including the no-title and empty-description scenario: `OfferDetailViewModelTest` (removal
    while open), `OfferDetailContentUiTest`, and 5.5 on both emulators.
  - "Offer discount": every scenario in `OfferRulesTest` and the UI test, plus 5.5 (10%, 10% + 63,00 €, 12,5%, none).
  - Banner full screen and the offer's entity: UI test and 5.5.
  - Localized texts: 5.5 in Basque.
- `highlighted`:
  - merge order: `HighlightedRulesTest`, and the scrolled live list compared with the stored data (62 titles);
  - rows: UI test and 5.5;
  - states: `HighlightedViewModelTest`, with all 5 scenarios plus "only the offers fail";
  - Basque: 5.5.
- `news`: the MODIFIED "News list" is the unchanged news row inside Highlighted. The REMOVED "News list states"
  moved to `highlighted` with the same rules (the cases moved from `NewsViewModelTest`).
- `app-shell`: the Highlighted tab shows the merged list, and back returns to it (5.5).
- `content-sync`:
  - offers are synced and fail on their own (`RefreshAllDataUseCaseTest.offersFailingAloneLeaveTheRestUpdated`);
  - offers are cleared on a node or language change (scope tests, and La Rioja in 5.5 with 0 offers stored).
- `entity-detail`: the offer tap (UI test and 5.5); "Offer not stored yet" is the detail's "not available".
- Non-goals respected:
  - no notification permission and no permission library;
  - no `offers/{id}`;
  - no begin date, no filter, no expired offers.
- Database: version 4. `SchemaHistoryTest` pins `4.json`. `AppDatabaseMigrationTest` covers 3→4 on both
  emulators. The live upgrade from U4's build on Android 8.1 gave `user_version` 4, 96 offers, and the other
  content kept.
- Security:
  - no new endpoint, auth surface or secret;
  - the offers fixture has no instance host, e-mail or phone (scanned);
  - the URLs in it are entities' public websites.

### Findings

| Severity | Area | Finding | Evidence | Suggested fix |
|----------|------|---------|----------|---------------|
| Question → resolved | product / data | The API's discount fields can contradict the offer's text: Planea (Aragón) is titled "10% descuento" with `discount_percent` 50, so the detail shows "Descuento: 50%". The legacy app never showed the fields, so the mismatch did not surface there | 5.5; live data | **Decided 2026-11-22: keep showing the fields** (spec `offers`, "Offer discount", unchanged); wrong values are data for the node to fix — **none** |
| Question | security (pre-existing) | `testutil/TestHttp.kt` `TEST_HOST` holds the real instance host, committed in Phase 0b (`075bc6c`), against the rule that the host never goes into fixtures | 1.2 | Outside this change: replace with `example.org` in a separate commit if wanted (history keeps the old value) — **tests** |
| Minor | verification | iOS not run: the iOS tests and the Xcode run of the list, the detail and the offer tap | 5.2; compile only | Mac follow-up (`plan.md` next action 1) — **verification** |
| Minor | a11y | The full-screen viewer describes an offer banner as "Imagen de la entidad" (U4's gallery text); the banner and the list rows have no click label | 5.5; `EntityGalleryScreen` | A content-description parameter for the viewer, and `onClickLabel`s (with U4's same gap) — **code** |
| Minor | consistency | The entity detail lists the offers embedded in the provider and opens them from the offers table. Both come from the same sync, but either request can fail alone, so a listed offer can be missing from the table (it shows "not available") or older there | design D2, risks | Accepted (design); the next sync fixes it — **none** |
| Minor | code | "Today" is read when each state is built, so a list left open over midnight keeps an offer that ended "yesterday" until the next emission (same as U4) | `HighlightedViewModel.state` | Accepted, or re-emit on day change if push needs it — **code** |
| Minor | tests | No automated test taps a link inside an offer's description (it was checked by hand on 8.1, through the "Open with" chooser into a Custom Tab) | 5.5 | Same gap as U4 — **tests** |
| Minor | tooling | On this machine the first device-test run after starting can end with BUILD FAILED before any test runs; a rerun passes. A comma-separated class list for the runner runs only the first class | 3.3, 4.4 | Note in the device-test docs if it keeps happening — **docs** |
| Minor | code | Two DTOs named `OfferResponse` (U4's embedded offer in `entities.data`, U6's in `offers.data`) | 2.3 | Rename one if they are ever imported together — **code** |

### Verdict

**PASS WITH GAPS.** No Blocker or Major findings. Two questions are for the user: whether to keep showing
discount values that can contradict the text, and the pre-existing test host. The other gaps are iOS
verification and minor a11y, consistency and test items. The user decided to keep the discount fields, so
archiving is advisable.

### Recommended next steps (before archive)

- Done: the user kept the discount fields (2026-11-22).
- Keep the iOS checks in the Mac follow-up and the three new strings in the Basque review list.
