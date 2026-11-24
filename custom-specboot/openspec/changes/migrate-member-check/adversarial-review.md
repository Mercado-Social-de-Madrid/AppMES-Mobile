## Adversarial review

**Scope**: `migrate-member-check` (U12 member check), branch `migrate-member-check`, uncommitted working tree.
**Sources**: `proposal.md`, `design.md`, `specs/member-check/spec.md`, `tasks.md`; `git diff HEAD` plus the new files
(`features/membercheck/**`, `shared/ui/QrScanner.kt`, `shared/ui/legacy/MesDialogPanel.kt`, `instance.properties.template`,
the Gradle generation, the tests).
**Caveat**: run in the same session that implemented the change, not an independent one.

### Spec and task alignment

Each requirement maps to code and evidence:

| Requirement | Evidence |
|---|---|
| Entry points | `HomeViewModelTest.onlyAnEntityCanCheckMembers`, `MemberCheckTopBarActionsUiTest`, emulators (entity yes, person no) |
| Scan | `MemberScannerViewModel` + `MemberLinkTest`; camera and preview on both emulators; an actual decode is not verified (see findings) |
| Camera permission | Prompt, refusal text and settings button on Android 15; prompt on 8.1 |
| Typed id | `MemberIdDialogUiTest` (blank, trimmed id, cancel) |
| Keyboard closes on submit | `MemberIdDialogUiTest` on 8.1 and 15 |
| Status check and errors | `MemberCheckRepositoryTest`, `MemberCheckViewModelTest`, `MemberCheckDialogContentUiTest` |
| Links | `DeepLinksTest`, `NavigationViewModelTest`, merged manifest, `am start` on the emulators (valid, invalid, `/qr`, cold start, no node) |
| Only entities | ViewModel tests; emulators (person, fresh install); legacy comparison on 8.1 |
| Localized texts | Basque on Android 15 |

The non-goals hold: no iOS entitlement, no storage of results.

### Findings

| Severity | Area | Finding | Evidence | Suggested fix |
|----------|------|---------|----------|---------------|
| **Major (fixed)** | Code / config | A `publicUrl` with a path (`https://site/app/`) made the instance's own card codes `…/app/socia/…`, which `parseMemberLink` and the `/socia` App Link filter reject: a fork's scanner could not read its own cards, silently. | A throwaway probe test: `parseMemberLink(memberCardUrl(…), publicUrl)` → `NotAMemberLink` | Fixed: `publicUrl` must be an https **site root**. The Gradle check fails with "must be an https site root (no path)" (checked on a scratch file); the `ApiEndpoint` guard rejects it at startup (`ApiEndpointTest` 7/0); template, doc 05 and design D7 say so. |
| Minor (fixed at apply) | Code | An invalid link (null route values) crashed the app: Koin cannot inject a null parameter. | `NoDefinitionFoundException … java.lang.String` on the emulator | Fixed: non-null values; positional Koin definition; `MemberCheckKoinTest`. |
| Minor (fixed at apply) | Code | After a blank submit the focus stayed on the hidden submit target, so typing went nowhere. | Emulator check | Fixed: the focus returns to the field. |
| Minor | Tests | The scanner → check and id dialog → check swaps (`replaceLast`) and "back returns to the card" are verified on the emulators only, not by an automated test. | `memberCheckEntries` | Optional: a navigation test once a `NavDisplay` test harness exists. |
| Minor | Verification | Not verified: an actual QR decode (the emulator camera cannot be aimed at a code), a real `member_status/` answer for an existing member (no credentials, personal data), App Link verification with the release key. | `tasks.md` 1.3, 5.4 | Listed in `docs/plan.md` (real device, new credentials, release build). |
| Minor | Size | The bundled ML Kit model adds about 5–6 MB per device (23 MB to the universal debug APK). | `tasks.md` 1.3 | Accepted; reported to the user; zxing-cpp is the documented smaller alternative. |
| Minor | iOS | `NSCameraUsageDescription` is Spanish only (the plist is not localized); nothing ran on iOS. | `Info.plist` | Mac follow-up in the plan. |
| Minor | Code | A restored back stack (after process death) holding `MemberCheck` sends the check again. | `MemberCheckViewModel` `init` | Acceptable: the check is idempotent and cheap. |
| Question | Product | "Only entities check" is a UX gate: `member_status/` is public, as in the legacy app, so anyone can query a member's status. | Probe 2026-11-24 (404 without a token) | Server-side question for the network, not this app. |
| Question | Design | Dialogs use SinkinSans; the legacy ones used the system font. | `cmp-not-allowed.png` | Already an open user decision in the plan (U11). |

No secret or URL enters versioned files: the template has empty values, and the tests use `TEST_HOST`. Logs print no
member id or URL. The build fails with the key's name, never its value. `.gitignore` and `README.md` must be staged by
hunk (the user's harness edits).

### Verdict

**PASS WITH GAPS.** The one Major finding is fixed and tested; the remaining gaps are device and credential checks
already listed in the plan. Archiving is **advisable** once committed.

### Recommended next steps (before archive)

- Commit with `.gitignore` and `README.md` staged by hunk (only this change's lines), with no AI attribution.
- Keep the real-device scan, the credential checks and the iOS follow-up in the plan.
