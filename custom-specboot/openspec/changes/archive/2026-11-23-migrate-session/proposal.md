# Proposal

## Why

The drawer's "Login" opens a placeholder since U1. Every account feature still to come (member card,
profile, favourites, member check) needs a session, and legacy users must stay logged in after the update.
It is next in the inventory's order (U7), with U8 registration folded in because the login screen links
to it.

## What Changes

- **Login** (legacy `LoginActivity`, `LoginPresenter`, `AuthInteractor`): e-mail and password, both
  required (an empty request makes the server fail). Wrong credentials show the legacy "access data
  incorrect" text; other server messages are shown as sent.
- **Reset password**: a dialog asks for the e-mail and calls `reset_password/`. On success, a dialog
  offers to open the mail app.
- **Session**: the token in `SecureStorage`, the account (name, username, type, member id, avatar, guest
  account) in Settings; kept across restarts and refreshed from `consumer/` or `provider/` on start, as the
  legacy app did.
- **Logout** from the drawer clears the session; a `401` on an authenticated request also ends it and opens
  the login screen.
- **Changing node logs out** (inventory Q7: an account belongs to one node). **Behaviour change**:
  reselecting the same node keeps the session (the legacy app logged out then too).
- **Drawer account header** (legacy `view_header_menu`), only on nodes that allow self-registration as
  today:
  - logged out: "Login" and "Register";
  - logged in: avatar, name, username, the Social Market's name, the guest-account notice, "Go to
    profile" and "Logout".
- **Legacy session migration**: the legacy `shared_user_data` (with the token in plain text) moves to
  `SecureStorage` and Settings once, then is deleted, so legacy users stay logged in. Account data restored
  from a backup without its token counts as logged out and is cleared.
- **Benefit e-mail**: the subject includes the member id when there is one (deferred from U4).
- **Keyboard closes on submit** in every form (login, reset, filter panel); a rule for future forms.
- **Registration (U8)** (legacy `RegisterWebActivity`): a screen with one button per registration link
  the node has (person, entity), opening it in the in-app browser.

## Capabilities

### New Capabilities

- `session`: login, password reset, the stored session and its refresh, logout, session expiry, logout on
  node change, and the legacy session migration.
- `registration`: the registration screen with the node's web registration links.

### Modified Capabilities

- `app-shell`: "Account header" shows the logged-out buttons or the account, with logout.
- `entity-detail`: "Benefit link": the e-mail subject includes the member id when there is one.
- `entities-list`: the filter panel's submits close the keyboard.

## Non-goals

- The profile screen and its editing (U9): "Go to profile" opens a "coming soon" placeholder.
- Favourites (U10), member card (U11) and member check (U12), although the session they need lands here.
- In-app registration (`register/`): the legacy app never used it; registration stays on the web.
- Login on nodes without self-registration (never offered by the legacy app).

## Impact

- **`:shared`**:
  - `features/auth` (RemoteDS, repository, session cache, domain, login and registration screens), replacing
    the login placeholder;
  - `features/home` (drawer header), `features/entities` (benefit subject), `features/nodes` (logout on
    change, the node's registration links);
  - a new `MailAppLauncher` platform service (open the mail app);
  - `migration/LegacyDataMigration` (the session key);
  - routes, navigation and `composeResources` (legacy strings, a few new ones for the Basque review).
- **`iosApp`**: `Info.plist` adds the `message` scheme.
- **Dependencies**: none new.
- **Data compatibility**: legacy key `shared_user_data` migrated (inventory §5.1, §5.2).
- **Test data**: sanitized fixtures captured once from the **test server** (credentials outside the repository).
- **Docs**: inventory U7/U8, plan, data model, doc 05.
