# Design

## Context

See `proposal.md` for the motivation. The state this change builds on:

- **Session plumbing already exists (Phase 0b, doc 05):**
  - `SessionHolder` keeps the token in `SecureStorage` (`auth_token`), exposes it as a `StateFlow` and is read
    at creation;
  - the `SessionHeaders` plugin sends `Authorization: Token <token>` to the MES API only;
  - a `401` on a request that carried the token calls `onSessionExpired()`, which clears the token;
  - `NavigationViewModel` turns that into `UiAction.SessionExpired` → `backStack.replaceAll(listOf(Routes.Login))`.

  Nothing stores the account yet, and nothing logs in.
- **Login placeholder**: `features/auth/ui/LoginPlaceholderScreen` behind `Routes.Login`, opened from the
  drawer's account header (only on nodes with `self_register_allowed`).
- **Legacy**:
  - `LoginPresenter` posts `login/` and stores the whole `Data` (`api_key`, `username` = the typed e-mail,
    `person` or `entity`) as Gson JSON in `shared_user_data`.
  - `MainPresenter.updateProfileStatus()` refreshes it from `consumer/` or `provider/` on every start.
  - `onLogoutClick()` removes it, and is also called on every node change.
  - The benefit mail subject always reads `data.getAccount().getMemberId()`, so it crashes when logged out.
- **Live API** (test server, captured 2026-11-23 with test accounts):

  | Request | Answer |
  |---|---|
  | `POST login/` | `200 {"success": true, "data": {"api_key", "user_id": int, "type": "person"\|"entity", "person": {...}\|null, "entity": {...}\|null}}`. The person has `id`, `member_id`, `name`, `surname`, `email`, `profile_image` (`""`), `profile_thumbnail`, `is_guest_account`, `is_intercoop`, `fav_entities`, `nif`, `address`, `city`; the entity has `id`, `member_id` (`null`), `name`, `profile_image` (relative path), `cif`, `hidden`… |
  | Wrong password | `400 {"non_field_errors": ["No puede iniciar sesión con las credenciales proporcionadas."]}`. The legacy check for `"incorrect"` never matches it |
  | Unknown user (live server) | `404 {"error": "Usuario no encontrado."}`, translated in Basque |
  | Empty body | `500` HTML |
  | `GET consumer/` | the person's profile: `name`, `surname`, `first_name`, `last_name`, `member_id`, `profile_image`, `favorites` (not `fav_entities`), `node`, `owner`, `registration_date`. No guest fields |
  | `GET provider/` | the entity's full record (`name`, `profile_image`, `member_id`, gallery, benefit…) |
  | No token / bad token | `401 {"detail": …}` |
  | `reset_password/`, unknown e-mail (live server) | `404` with an empty body |

  The existing `toApiError()` already reads all these bodies (`error`, `non_field_errors` and `detail` become
  the message).

## Goals / Non-Goals

**Goals:**

- One source of truth for "logged in": the token in `SessionHolder`. The account in Settings is only shown
  when the token exists.
- Every way out (logout, `401`, node change, missing token) clears the same two things.
- No secret in plain Settings, and the legacy plain-text token removed.

**Non-Goals:**

- Profile editing, favourites and the member card, which only read the stored account later.
- A token-refresh flow: the API has none.

## Decisions

### D1. Feature layout: `features/auth`

- `data/`:
  - `AuthRemoteDS` (`login`, `resetPassword`, `getPersonProfile`, `getEntityProfile`) with its DTOs;
  - `SessionCacheDS` (Settings key `session_account`, JSON);
  - `AuthRepository`;
  - mappers.
- `domain/`: `Account` (`type: AccountType`, `username`, `name`, `surname`, `memberId`, `avatarUrl`,
  `guestUntil: LocalDate?`) with `displayName` (a person's name and surname, an entity's name).
- `ui/login/`: `LoginViewModel` and `LoginScreen`.
- `ui/register/`: `RegisterScreen` (U8) and a small `RegisterViewModel`, which reads the selected node's
  two links from `NodesRepository`. A stateless `RegisterContent(links)` keeps the screen testable.

`LoginPlaceholderScreen` is deleted.

### D2. What is stored, and where

- **Token**: `SessionHolder.setAuthToken()` (existing, `SecureStorage`).
- **Account**: `StoredAccount`, a `@Serializable` record of the fields the drawer and later units need.
  - Fields: `type`, `username` (the typed e-mail, as the legacy app), `userId`, `accountId`, `name`,
    `surname`, `memberId`, `profileImage` (path as sent), `isGuestAccount`, `guestExpirationDate`
    (`String?`), `isIntercoop`.
  - **Not stored**: `nif`, `cif`, `email` (the username already is one), `address`, `city`,
    `fav_entities` (U10 decides how favourites are kept), the entity's display fields.
  - Every field has a default, so a record written by an older version still decodes (as `Node`).
- `AuthRepository.account: Flow<Account?>` combines the token and the stored account: no token means `null`,
  whatever is stored (spec `session`, "Account without a token").

### D3. Login and its errors

- `AuthRepository.login(username, password): ApiResult<Account>`:
  1. posts `login/`;
  2. on `success == true` with a token, stores the account first and then the token, so the drawer never
     sees a token without an account;
  3. on `success == false` or a missing token, returns `UnexpectedError`.
- `LoginViewModel` keeps the fields in `SavedStateHandle`. It refuses to send with a blank field (marks
  it, no request: the server answers `500`). It maps a failure to a message:
  - `Error` with code `400` → `access_data_incorrect` (the legacy text; the live server sends
    `non_field_errors`, not `"incorrect"`);
  - another `Error` with a message → that message (for example "Usuario no encontrado.");
  - anything else → `toUiError()` (generic or no connection).
- On success it emits `UiAction.LoggedIn`. The entry replaces the back stack with `Routes.Home`, so back
  from home leaves the app, as the legacy app's `startActivity(Main)` did.
- The login screen leaves the back stack at once, so it cannot show "Welcome!" itself.
  `AuthRepository.justLoggedIn` is set on login. `HomeViewModel`, whichever home entry is shown, turns it
  into its own message and calls `onWelcomeShown()`.
- The password is never written to the `SavedStateHandle`; the e-mail is.

### D4. Password reset

- `resetPassword(email)` posts `reset_password/` (`{"email"}`).
- The screen owns two dialogs, driven by `UiState.resetDialog`: `AskEmail` (pre-filled with the
  username field) and `Sent`.
- "Go to email" calls a new platform service, `MailAppLauncher.open(): Boolean`:
  - Android: `ACTION_MAIN` + `CATEGORY_APP_EMAIL`; `false` on `ActivityNotFoundException`;
  - iOS: `message://` through `UIApplication.openURL`. `message` is added to `LSApplicationQueriesSchemes`.
  - `false` → "no app can open the link".
- It is bound in both `platformModule`s, with `FakeMapLauncher`'s pattern for tests (`FakeMailAppLauncher`).
- An empty-bodied `404` gives a blank message, so `toUiError()` shows the generic error.

### D5. Refresh on start, logout, expiry, node change

- **`AuthRepository.refreshAccount()`**: with a token, it calls `consumer/` or `provider/` by the stored
  type. It updates `name`, `surname` (person), `memberId` and `profileImage`, and keeps the rest; the
  profile has no guest fields, and the legacy overwrite lost them. A failure keeps the account; a `401` is
  handled by the client (expiry).
- **When it runs**: `NavigationViewModel.init` calls `authRepository.clearOrphanAccount()` (account without
  token → delete), then launches `refreshAccount()` when logged in, next to the start sync.
- **`AuthRepository.logout()`**: `sessionHolder.setAuthToken(null)` and `sessionCacheDS.clear()`.
- **Expiry**: `NavigationViewModel` already observes `sessionExpired`. It now also calls
  `authRepository.clearAccount()` (the token is already gone).
- **Node change**: `ChangeNodeUseCase` calls `authRepository.logout()` when `node.id` differs from the
  selected one. This is a deliberate difference: reselecting the same node keeps the session. The legacy
  app logged out there too, though the "an account belongs to one node" reason does not apply.

### D6. Drawer header

- `DrawerModel` gains `account: Account?`. `HomeViewModel` combines it from `AuthRepository.account`.
- `AppDrawer`'s `AccountHeader` has two states:
  - **logged out**: "Login" and "Register" (legacy `view_enter_buttons`);
  - **logged in**: avatar (Coil, circle, `ic_avatar` default), `displayName`, username, `mes_format`
    ("Mercado: %s"), the guest line (`guest_account_info_format` with `dd/MM/yyyy`) when `guestUntil` is
    set, "My profile" (→ a "coming soon" route, `Routes.Profile` placeholder) and "Logout".
- `DrawerActions` gains `onRegisterClick`, `onProfileClick` and `onLogoutClick`. `onLogoutClick` →
  `HomeViewModel.onLogout()`.

### D7. Benefit subject with the member number

- `EntityDetailViewModel` reads `AuthRepository.account`. `UiAction.OpenBenefitMail` gains
  `memberId: String?`.
- The screen picks `benefit_request_email_subject` ("…. Número de socia: %1$s", the legacy text, es and eu)
  when it is set, and the existing `_no_member` text otherwise.

### D8. Legacy session migration

- `LegacyDataMigration.migrateSession()` reads `net.mercadosocial.moneda.shared_user_data`. It is the
  legacy `Data` as Gson wrote it: the same field names as the API (`api_key`, `username`, `person` /
  `entity` with `member_id`, `profile_image`, `is_guest_account`, `expiration_date`…).
- Decoding uses the login DTO (`ignoreUnknownKeys`).
- When it has a token and no KMP session exists yet, it stores account and token, as login does.
- The key is always removed afterwards, readable or not, which deletes the plain-text token.
- The migration gets `SessionHolder` and `SessionCacheDS`.

### D9. Registration (U8)

- `Node` gains `registerConsumerUrl` and `registerProviderUrl` (defaults `null`; `register_consumer_url` /
  `register_provider_url` in the DTO, blank → null).
- `RegisterScreen` shows a button per link that `toWebUrlOrNull` accepts. A tap opens it with the
  in-app browser (`tryOpenUri`).
- `Routes.Register`, opened from the drawer and the login screen. The legacy login screen closed itself
  when opening registration; here back returns to it.

### D10. Test data

- **Fixtures**: `fixtures/AuthFixture.kt` holds the sanitized test-server captures (login person, login
  entity, `consumer/`, `provider/`, wrong password), with personal values replaced and `api_key` =
  `TEST_API_KEY`.
- **Credentials**: they live in `~/TestKeys/.mes-test.env`, outside the repository, read only by the
  one-off capture script. No test reads them.
- **Device check**: a login on the emulator against the test server needs a build pointing at it. That is
  a temporary change to the git-ignored `InstanceConfig.kt`, made only with the user's go-ahead and
  reverted after.

### D11. Keyboard closes on submit (added after the review, at the user's request)

- `shared/ui/SubmitAction.kt`: `rememberSubmitAction(submit)` hides the software keyboard
  (`LocalSoftwareKeyboardController`), clears focus (`LocalFocusManager`) and then runs the submit. A form wraps
  its submit button and its keyboard action with it.
- A dialog has its own window, focus and keyboard, so its submit is built inside the dialog's content (the reset
  dialog), not in the screen around it.
- Used by the login ("Entrar", Done), the reset dialog (send button and keyboard send) and the entities filter panel
  ("Aplicar filtros", "Borrar filtro", keyboard search). `frontend-standards.md` makes it the rule for every form,
  and `project-mandatory-steps.md` adds the requirement to every spec with a form.

```mermaid
sequenceDiagram
    participant UI as LoginViewModel
    participant R as AuthRepository
    participant API as login/
    participant C as SessionCacheDS
    participant H as SessionHolder
    UI->>R: login(email, password)
    R->>API: POST {username, password}
    API-->>R: 200 {success, data{api_key, type, person|entity}}
    R->>C: save(StoredAccount)
    R->>H: setAuthToken(api_key)
    R-->>UI: Success(Account) → "Welcome!" + Home
    Note over H,C: logout / 401 / node change / no token → token and account cleared
```

## Risks / Trade-offs

- **[Test server vs live server]** The captures come from the test server, whose error bodies may differ
  from the live one (wrong password `400 non_field_errors` there; unknown user `404 error` on the live
  server). → The mapping keys on the status code (`400` → "access data incorrect") and otherwise shows any
  server message, so both shapes work. The device check uses the test server.
- **[Legacy session shape]** It is reconstructed from the legacy Gson model, not captured from a device. →
  A characterization test built from the legacy `Data` / `Person` / `Entity` field names. A check on the
  Android 8.1 emulator: install the legacy debug app, log in, update to this build. This is possible only
  if the legacy app's build talks to a server where the test account exists; otherwise the check is
  recorded as not run.
- **[Token on every request]** `SessionHeaders` sends the token on every MES API request, not only the three
  the legacy app used (inventory 5.2, decided). A revoked token therefore ends the session on the first
  request of any kind. → This is intended: expiry opens the login screen.
- **[Avatar paths]** The person's `profile_image` was empty in the capture and the entity's is a relative
  path. → The same absolute-URL rule as the other media fields, and the default avatar on error.

## Migration Plan

- Legacy key `shared_user_data` migrated by `LegacyDataMigration` (D8). Inventory §5.1 is updated.
- No database change: the account goes to Settings, so there is no new Room version.
- Nothing to roll back: a failed migration leaves the user logged out, and the key is removed.
