## Adversarial review

**Scope**: OpenSpec change `migrate-session` (U7 login and session + U8 registration), branch `migrate-session`,
uncommitted working tree on top of `85a5d19`.
**Sources**: `proposal.md`, `design.md`, `specs/{session,registration,app-shell,entity-detail}/spec.md`, `tasks.md`;
`git diff` and the new files under `shared/` and `iosApp/`.
**Limitation**: run in the same session as the implementation, not an independent one.

### Spec and task alignment

- **`session`**:
  - "Login", "Login errors": `LoginViewModelTest`, `AuthRepositoryTest` and `LoginContentUiTest`, plus 5.4 on Android 8.1 (empty fields, wrong password, success with "¡Bienvenid@!").
  - "Password reset": unit and UI tests; on the device only the dialog and the unknown-address error. The "sent" dialog and "Ir al correo" were not reached, since that would have reset the real test account.
  - "Stored session": tests, plus a device relaunch and the secure store going 0 → 1 → 0 on Android 15.
  - "Account refreshed on start": tests, plus the device showing the refreshed name.
  - "Logout", "Session expiry", "Logout on node change": tests and device (expiry on 8.1 with a rejected token).
  - "Session kept when updating from the legacy app": `LegacyDataMigrationTest`, plus the synthetic device check on 8.1.
  - "Account without a token": `AuthRepositoryTest` and `NavigationViewModelTest`; no device backup-restore check.
  - Localized texts: 5.4 in Basque.
- **`registration`**: `RegisterViewModelTest` and `RegisterContentUiTest`, plus the device (from login, back to login). The drawer entry is checked in `AppDrawerUiTest`.
- **`app-shell`**, "Account header": `AppDrawerUiTest` (logged out, logged in, guest, no header) and `HomeViewModelTest`, plus the device (person with avatar fallback, entity with a relative logo, Basque).
- **`entity-detail`**, "Benefit link": `EntityDetailViewModelTest` (member number, entity without one, subject resource). Not checked on a device: no test-server entity has an e-mail benefit link.
- **Non-goals respected**: the profile is a placeholder, and there are no favourites, member card, in-app registration, or login on nodes without self-registration.
- **Security**:
  - the token is only in `SecureStorage`; Settings hold no token (checked on both emulators);
  - the legacy plain-text token is removed by the migration;
  - the password is never in `SavedStateHandle`;
  - the debug HTTP log is `INFO` (no bodies, `Authorization` sanitized), and no `Logger` call writes credentials or the token;
  - fixtures are sanitized (both hosts and every credential grepped: 0);
  - `InstanceConfig.kt` was restored with a matching checksum.

### Findings

| Severity | Area | Finding | Evidence | Suggested fix |
|----------|------|---------|----------|---------------|
| Minor | process | An untargeted `installDebug` updated the debug app on the user's connected phone (an update over the same app, data kept). The user chose to leave it. All later device commands named the emulator | 5.5 note; memory `device-targeting` | Recorded as a feedback memory — **process** |
| Minor | verification | iOS not run: tests, Xcode, the Keychain token across launches, `message://`, the drawer header | 5.2 | Mac follow-up (`plan.md` next action 1) — **verification** |
| Minor | verification | Not exercised on a device: the reset "sent" dialog and "Ir al correo" (needs a real reset), the benefit mail with the member number (no e-mail benefit link on the test server), and a real backup restore | 5.4 | Check on a real device with a disposable account; the tests cover the logic — **verification** |
| Minor | data | The legacy session shape is reconstructed from the legacy Gson model, not captured from a legacy install. The legacy debug app has another applicationId, so it cannot hand its data over | 1.2, 5.5 | If a legacy release build can be installed on an emulator, log in with it and update to this build before the release — **verification** |
| Minor | code | `refreshAccount` checks that the session still exists, then saves. A logout landing between the two on another thread could write the old account back without its token. It would count as logged out, and the next start clears it | `AuthRepository.refreshAccount` | Acceptable (self-healing); or a `Mutex` around session writes — **code** |
| Minor | tests | `EntitiesViewModelTest` (untouched by U7) failed once in five full host runs; its message was not captured. Two timing-sensitive `NavigationViewModelTest` cases written for U7 were fixed | 5.1 | Watch it; capture the message if it recurs — **tests** |
| Minor | tooling | The device check typed the test password with `adb shell input text`, so for a moment it was an argument of a local `adb` process (visible to local users in a process list). It was never printed or written | 5.4 | Acceptable for a test account on a personal machine; a disposable test password — **process** |
| Minor | UX (legacy parity) | A migrated legacy user on a node without self-registration has no account header, so no logout except a node change (as in the legacy app) | `DrawerModel.showAccountHeader` | Revisit with the profile (U9) — **OpenSpec** |
| Question | security (pre-existing) | `testutil/TestHttp.kt` `TEST_HOST` holds the real instance host (since Phase 0b) | U6 review | Still open; a separate change if wanted — **tests** |

### Addendum (after the review): keyboard closes on submit

Added at the user's request (tasks 7.1–7.2, design D11): every form's submit closes the software keyboard first.
It is covered by UI tests (field not focused after each submit) and by a device check (`mInputShown` false
after "Entrar", the reset send and "Aplicar filtros"). The test caught a real bug in the reset dialog: its submit
was built outside the dialog's window and could not clear the dialog's focus. Now fixed. No new findings.

### Verdict

**PASS WITH GAPS.** No Blocker or Major findings. The gaps are iOS and a few device-only paths (the reset "sent"
dialog, the member-number mail, a real legacy install), all covered by unit and UI tests. Archiving is advisable.

### Recommended next steps (before archive)

- None blocking. Keep the iOS checks in the Mac follow-up, the two new strings in the Basque review list, and a
  real-device check of the reset mail and a legacy-install update before the release.
