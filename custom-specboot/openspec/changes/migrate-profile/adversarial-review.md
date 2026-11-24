## Adversarial review

**Scope**: `migrate-profile` (U9 Profile), uncommitted working tree on branch `migrate-profile`. Same-session review
(the implementing session): an independent session is still advisable before the parity release.
**Sources**: `proposal.md`, `design.md`, `specs/{profile,app-shell,session,member-card}/spec.md`, `tasks.md`;
`git diff HEAD` of `shared/`, `gradle/`, `docs/` plus the new `features/profile` files (the user's harness edits
excluded).

### Spec and task alignment

- `profile`: every requirement is implemented and has a test or a recorded manual check: opening from the drawer and
  the card, back to each (6.4); contents for person, entity, guest with and without a date, no image, refresh
  (`ProfileViewModelTest`, `ProfileContentUiTest`); the permission branches (`ProfileViewModelTest`, 6.4 on 8.1 and
  15); sources and cancel (6.4); processing (`ProfileImageSizeTest`, `ImageProcessorAndroidTest`); upload, failure,
  offline, session ended (`ChangeProfileImageUseCaseTest`, `ProfileViewModelTest`, 6.4); logout (`ProfileViewModelTest`,
  6.4); the deletion request with and without a member number or a contact address (`ProfileViewModelTest`,
  `AppUriHandlerTest`, 6.4 through `dumpsys`); accessibility and Basque (UI test, 6.4).
- `app-shell`, `session`, `member-card` deltas: the drawer has no logout link (`AppDrawerUiTest`), logout from the
  profile opened from the card lands on the card's logged-out view (6.4).
- Not verifiable here, as planned: a real upload and its answer (no credentials), everything on iOS (no Mac). Both
  are in the plan.
- Design drift, already reflected in the artifacts: `OpenDeletionMail(address, memberId)` instead of `OpenMail(uri)`
  and `no_app_to_open_link` instead of `error_unexpected` (D6/D8 updated in 4.1); the camera's fixed destination
  file and the dialog's "CANCELAR" (D4 updated in 5.2/6.4).

### Findings

| Severity | Area | Finding | Evidence | Suggested fix |
|----------|------|---------|----------|---------------|
| Major (fixed) | code | With no account (the first frame before the Settings flow emits, or after the account is gone) `ProfileContent` drew "Cerrar sesión" and "Eliminar cuenta" without the band, against D6 ("the screen shows nothing"), and flashed on open | `state.profile?.let { ProfileHeader }` followed by unconditional buttons | Fixed: nothing but the background without a profile; `ProfileContentUiTest.nothingWithoutAnAccount` (9/0 on 15 and 8.1) |
| Minor (fixed) | code | A very tall image (a panorama turned upright: width ≤ 800 is kept, height unbounded) could throw `OutOfMemoryError` in the decode and crash the app | `AndroidImageProcessor` caught nothing | Fixed: `OutOfMemoryError` → null → "Ha habido un error al subir la imagen"; `ImageProcessorAndroidTest` 7/0 on 15 and 8.1 |
| Minor | code | A quick double tap on "Cambiar imagen" (or a source row) can queue a second permission request or picker after the first one is answered | `onChangeImageClick` launches a coroutine per tap; actions are compare-and-clear | Accept (same as other screens' buttons); revisit if seen on a device |
| Minor | code | `AuthRepository.sessionToken()` exposes the token to callers, only to compare sessions | `ChangeProfileImageUseCase` | Accept for now (KDoc says it is never sent or stored); a session id counter in `SessionHolder` would avoid it if another caller needs it |
| Minor | tests | The screen's wiring (moko state mapping, FileKit launchers, deleting the camera file) has no automated test; it was checked by hand on both emulators | `ProfileScreen` | Accept: the decisions are in the ViewModel (tested); the wiring needs the system UI |
| Minor | tests | U7's flaky `LoginContentUiTest.resetDialogAsksForTheEmail` failed in every 8.1 run of this change (once it stopped the suite at 71 tests) | 6.3 | Not this change's code; plan item 7 updated. Worth a dedicated fix: it now hides the rest of the suite when it crashes |
| Question (answered) | product | The filled buttons' shadow is now on every screen (`MesButton`), not only the profile | doc 09 fixes table | The user kept it app-wide (2026-11-24): it matches the legacy app everywhere |

Checked and not a finding: HTTP logging is `INFO` in debug (no request bodies, so the base64 image is not logged);
the uploading dialog cannot be dismissed (back and outside call a no-op), so the screen cannot be left mid-upload;
a 401 during the upload ends the session through the client and the profile is replaced by the login (6.4);
`PUT profile_image/` carries the `Authorization` header (`ProfileRepositoryTest`); the answer is stored only for the
same token (`ChangeProfileImageUseCaseTest`: logout, another login, expiry); no `android.*`/`java.*`/`platform.*`
import in `commonMain`; no URL or secret in a versioned file (the fixtures use the test host constant).

### Verdict

**PASS WITH GAPS**: the Major and one Minor were fixed and re-verified (host 458/0; profile, drawer and image tests
on Android 15 and 8.1). The gaps are the planned ones (a real upload, iOS) and the accepted Minors above.

### Recommended next steps (before archive)

- ~~The user confirms the app-wide `MesButton` shadow (Question).~~ Confirmed 2026-11-24: kept app-wide.
- Commit only with the user's go-ahead; then `/opsx:archive`.
- Archiving is **advisable** in the current state.
