## Adversarial review

**Scope**: `migrate-member-card` (U11 member card), branch `migrate-member-card`, uncommitted working tree.
**Sources**: `proposal.md`, `design.md`, `specs/{member-card,app-shell,session}/spec.md`, `tasks.md`; `git diff HEAD`
plus the new files under `features/membercard`, `LoginExitTest` and `MemberCardContentUiTest`.
**Caveat**: run in the same session that implemented the change, not an independent one.

### Spec and task alignment

- `member-card`: every requirement maps to code and a test. Logged-out view, contents, member type, QR text, no
  member id, inactive banner, intro, legacy flag, photo tap, accessibility and Basque are covered by
  `MemberCardRulesTest`, `MemberCardViewModelTest`, `MemberCardContentUiTest` and `LegacyDataMigrationTest`, and on
  the emulators (8.1 and 15).
- `session`: the active flag's rule and the refresh merge are pinned in `AuthMappersTest` (10 new cases).
- `app-shell`: "Home tab contents" holds. "Home screen tabs" does **not** hold as written (finding 1).
- Tasks: all checked items carry evidence. The authenticated checks were skipped on the user's standing instruction
  (no valid test credentials) and are listed in `docs/plan.md`.

### Findings

| Severity | Area | Finding | Evidence | Suggested fix |
|----------|------|---------|----------|---------------|
| **Major** | OpenSpec artifacts / behaviour | The `app-shell` delta says a login **from the drawer** opens the home on "Entities", and the design (D8) says `replaceAll(listOf(Routes.Home))` gives "a fresh home on Entities". Not true: `Routes.Home` is a `data object`, so `replaceAll` **keeps the existing Home entry**, its ViewModel and its saved selected tab (doc 04, "replaceAll … keeps that entry"; `HomeViewModel.SELECTED_TAB` in `SavedStateHandle`). A drawer login made while on "Highlighted" or "Member card" returns to that tab. The question put to the user during planning described the current behaviour the same wrong way ("a fresh home on Entities"). The new pop for a login from the card is therefore equivalent to the existing `replaceAll` in that case: the card already came back. | `shared/navigation/Routes.kt` (`data object Home`), `replaceAll` in `Routes.kt`, doc 04 lines 477–481, `HomeViewModel` lines 68 and 129 | User decision: (a) keep today's behaviour ("after a login, the home shows the tab it was on"): fix the spec and D8, and drop `Routes.Login(fromMemberCard)` as redundant; or (b) make a drawer login open "Entities" (legacy parity for the drawer) and keep the card's exception: add a tab reset on login and a test. |
| Minor (fixed) | Code | `migrateMemberCardIntro()` called `getBoolean` unguarded. On a non-boolean legacy value `SharedPreferences` throws `ClassCastException`, and the migration runs on every start until it succeeds, so the app would fail on every start. | `LegacyDataMigration.kt` | Fixed: the value is dropped with a Kermit warning; new test `unreadableLegacyIntroFlagIsDropped` (`LegacyDataMigrationTest` 18/0). |
| Minor | Tests | The `authEntries` wiring (pop vs `replaceAll`) is not exercised. Only the pure decision is (`LoginExitTest`), and no real login could run on a device. | `features/auth/ui/navigation.kt` | Depends on finding 1. If (b), add a navigation-level test; check on a device when credentials arrive. |
| Minor | Code | The QR quiet zone is a fixed 10 % a side: 4 modules for a version-4 code (measured), about 3.6 for a version-3 one (a shorter URL). Scanners usually tolerate it, but it is below ZXing's 4. | `MemberCardScreen.kt` (`QR_QUIET_ZONE`) | Optional: 11 % gives ≥ 4 modules down to version 3. A real camera scan is pending credentials. |
| Minor | Process | `mes_settings.xml` and `mes_secure.xml` were seen missing once on 8.1 after a session expiry and an `installDebug`, and the same steps did not reproduce it. Nothing in this change deletes those files. | `tasks.md` 5.4 | Watch for it; report if it recurs with logs. |
| Minor | Tests | `LoginContentUiTest.resetDialogAsksForTheEmail` (U7) is flaky on 8.1: a crash inside the Compose test framework in 1 of 4 runs. | `tasks.md` 5.3 | Outside this change; recorded in `docs/plan.md`. |
| Question | Design | Every migrated dialog (`MesAlertDialog`) uses SinkinSans, while the legacy AppCompat dialogs use the system font. | `cmp-intro.png` (scratchpad), `docs/plan.md` | User decision, across all dialogs. |

No auth, data-isolation or secret issues: the card reads only the stored account; `PUBLIC_URL` is public. No Room change.
The new Settings field is defaulted (`StoredAccount.isActive = true`). iOS compiles; its tests and an Xcode run need a
Mac.

### Verdict

**PASS WITH GAPS.** Archiving is **not advisable** until the user decides finding 1, and the spec, D8 and (for
option b) the code are brought in line with that decision.

**Update (same day): finding 1 resolved.** The user chose (a): every login returns to the tab it started from. The
`app-shell` delta (new scenarios: from the card, from the drawer on "Highlighted", after an expiry), the
`member-card` Enter scenario, the proposal, D8 and doc 04 were corrected. `Routes.Login(fromMemberCard)`,
`onMemberCardLoginClick` and `LoginExitTest` were removed. `HomeViewModelTest.loginKeepsTheSelectedTab` pins the
ViewModel side. Host tests 388/0; the build succeeds; `openspec validate --strict` passes. The "navigation wiring
untested" Minor no longer applies (no new wiring). Remaining: the Minors and the Question above. Archiving is
**advisable**.

### Recommended next steps (before archive)

- The user picks (a) or (b) for finding 1; then update the `app-shell` delta, D8, the proposal line and, for (a),
  remove `fromMemberCard`, or for (b), add the tab reset and its test.
- Optionally raise the QR quiet zone to 11 %.
