# Tasks

## 0. Branch

- [x] 0.1 Create the feature branch `migrate-session` from `migrate-offers`, which holds U6 and its archive. The project formula is `<issue>-<slug>`, but no GitHub issue exists yet: rename the branch when it does. Verify with `git branch --show-current`.
  - Created during planning (2026-11-23); `git branch --show-current` → `migrate-session`.

## 1. Read and set up

- [x] 1.1 Read the following, and note in this task any rule the design breaks (none expected):
  - `docs/architecture/README.md` and docs 02, 04, 05 (`SessionHolder`, `SecureStorage`, platform services), 06 and 07;
  - `custom-specboot/docs/{base,frontend,backend}-standards.md` and `project-mandatory-steps.md`;
  - read-only, in the legacy app: `ui/auth/login/*`, `ui/auth/register_web/RegisterWebActivity`, `interactor/AuthInteractor`, `interactor/UserInteractor` (profile calls), `api/AuthApi`, `api/UserApi`, `api/response/{Data,LoginResponse}`, `model/{Account,Person,Entity}`, `App.{saveUserData,getUserData,removeUserData}`, `ui/main/MainPresenter` (`updateProfileStatus`, `onLogoutClick`), the node-change handler in `MainActivity`, `EntityInfoPresenter.onBenefitLinkClick`, and the layouts `activity_login.xml`, `activity_register_web.xml` and `view_header_menu.xml`.
  - Read during planning (2026-11-23): the legacy classes and layouts listed, and the KMP `SessionHolder`, `SessionHeaders`, `NavigationViewModel`, `ChangeNodeUseCase`, `NodeCacheDS`, `SecureStorage`, `LegacyDataMigration`, `HomeViewModel` / `AppDrawer`, `ApiWrapper` / `UiError` and doc 05 (`SessionHolder`). No rule broken. The account goes to Settings (doc 02: secrets only in `SecureStorage`), and `MailAppLauncher` is a platform interface bound in both `platformModule`s (doc 05).
- [x] 1.2 Write `fixtures/AuthFixture.kt` from the sanitized test-server captures (2026-11-23): login person, login entity, `consumer/`, `provider/` (trimmed to the fields the app reads plus a few it ignores), and the wrong-password body. Use `${TEST_BASE_URL}` only. Before writing, check:
  - every personal value is replaced (names, e-mails, NIF/CIF, member ids, addresses, `first_name` / `last_name`, the entity's `name_*`);
  - the token is `TEST_API_KEY`;
  - a grep of the fixtures for the live host, the test host and each credential value finds nothing. The credential check reads `~/TestKeys/.mes-test.env` in the shell and prints only counts.

  Record in the KDoc that the source is the test server. Add a synthetic legacy `shared_user_data` JSON, built from the legacy `Data` / `Person` field names, for D8.
  - `fixtures/AuthFixture.kt`: login person and entity, `consumer/`, `provider/` (trimmed, entity texts replaced) and the wrong-password body from the test server (2026-11-23); the live server's unknown-user body (from the probe); synthetic, labelled: a guest login (with `expiration_date`) and two legacy `shared_user_data` values (person, entity) built from the legacy Gson model. Personal values are placeholders (person "Persona De Prueba", member id `1234`; "Entidad de Prueba"); token `TEST_API_KEY`. Scan of `fixtures/`: live host 0, test host 0, each credential value 0 (read from `~/TestKeys/.mes-test.env` in the shell, only counts printed); the e-mails are placeholders or organisations' public addresses from earlier fixtures.

## 2. Data: session storage and API (design D1–D5, D8, D9)

- [x] 2.1 Add `AuthRemoteDS` and its DTOs (`LoginRequest`, `LoginResponse` / `LoginData`, `AccountResponse` for person and entity, `ResetPasswordRequest`, `PersonProfileResponse`, `EntityProfileResponse`), the domain `Account` / `AccountType`, `StoredAccount` and the mappers. Write `AuthMappersTest` on the fixtures, and verify it passes. Cover:
  - person and entity login data;
  - `displayName`;
  - a relative `profile_image` resolved and an empty one null;
  - a guest account with and without an expiry date;
  - a profile refresh keeping the guest fields;
  - personal fields (`nif`, `cif`, `email`, `address`) not stored.
  - `features/auth/data/AuthRemoteDS.kt` (`login`, `resetPassword`, `getPersonProfile`, `getEntityProfile`; DTOs `LoginRequest`, `ResetPasswordRequest`, `LoginResponse`, `LoginData`, and one `AccountResponse` shared by login, `consumer/` and `provider/` since the fields the app keeps have the same names), `StoredAccount` (defaults on every field), domain `Account` / `AccountType` (`displayName`), mappers `toStoredAccount`, `withProfile`, `toDomainAccount`. `LoginData` also reads the legacy `shared_user_data` (adds `username`; with no `type`, the account kind comes from `person` / `entity`). `AuthMappersTest` 10/0: person, entity, guest with and without expiry, absolute and relative avatar, no account, both refreshes keeping the guest fields, personal fields and token not stored, both legacy sessions.
- [x] 2.2 Add `SessionCacheDS` (Settings key `session_account`; unreadable JSON → null and a Kermit warning) and `AuthRepository`:
  - `account` (null without a token);
  - `login` (account stored before the token; `success == false` or no token → `UnexpectedError`);
  - `resetPassword`;
  - `refreshAccount` (by type; a failure keeps the account);
  - `logout`;
  - `clearAccount`;
  - `clearOrphanAccount`.

  Wire Koin and `AppGraph`. Verify that these `AuthRepositoryTest` cases pass:
  - login success (person and entity; the request body; the token set in `SessionHolder` and sent on the next request);
  - wrong password `400`;
  - unknown user `404` with a message;
  - `500`, offline and an unreadable body;
  - reset success, and an empty-bodied `404`;
  - refresh success for each type, refresh failure, and refresh `401` (session expired, account cleared);
  - logout;
  - an orphan account cleared.

  `KoinGraphTest` passes.
  - `SessionCacheDS` (key `session_account`; unreadable → null + warning), `AuthRepository` (`account`, `isLoggedIn`, `login` storing the account before the token, `resetPassword`, `refreshAccount` (skips saving if the session ended meanwhile), `storeSession`, `logout`, `clearAccount`, `clearOrphanAccount`). Koin `// --- auth ---` in `dataModule`; `AppGraph.authRepository`. `AuthRepositoryTest` 16/0: person and entity login (URL, JSON body, token stored and sent on the next request), wrong password 400, unknown user 404 message, 500 / offline / unreadable body, `success: false`, reset success and empty 404, person and entity refresh, refresh failure, refresh 401 (session expired), refresh without a session, logout, orphan account cleared, valid session kept. `KoinGraphTest` 1/0.
- [x] 2.3 `ChangeNodeUseCase`: log out when the selected node changes, and keep the session when the same node is reselected. Verify the new `ChangeNodeUseCaseTest` (or `RefreshAllDataUseCaseTest`) cases pass.
  - `ChangeNodeUseCase` takes `AuthRepository` and calls `logout()` when the chosen node differs from the selected one, before selecting it. New `ChangeNodeUseCaseTest` 2/0 (a different node ends the session: token and account gone; the same node keeps it). `RefreshAllDataUseCaseTest` 14/0 with the new constructor.
- [x] 2.4 `NavigationViewModel`:
  - `clearOrphanAccount()` before the start sync;
  - `refreshAccount()` launched when logged in;
  - expiry also clears the account.

  Verify that the `NavigationViewModelTest` cases (new, or extended) pass: an orphan account cleared on start; the refresh called only with a session; expiry → account cleared and `SessionExpired` emitted.
  - `NavigationViewModel` takes `AuthRepository`: `clearOrphanAccount()` first in `init`, `refreshAccount()` launched when logged in, and the expiry collector clears the account before emitting `SessionExpired`. `respondFixture` serves `login/`, `consumer/` and `provider/`. `NavigationViewModelTest` 11/0, 3 new: orphan account cleared on start; refresh only with a session (and with the token); expiry clears the account. `KoinGraphTest` 1/0.
- [x] 2.5 `LegacyDataMigration.migrateSession()` (D8), with `SessionHolder` and `SessionCacheDS` injected in `di.android.kt`. Verify that these `LegacyDataMigrationTest` cases pass:
  - a legacy person session migrated (token in the fake secure storage, account stored, key removed);
  - a legacy entity session;
  - an unreadable value removed and logged out;
  - an existing KMP session not overwritten;
  - no key → nothing happens.
  - `LegacyDataMigration.migrateSession()` reads `shared_user_data` with the login DTO and stores it through `AuthRepository.storeSession()` (the same path as login), so the migration takes `AuthRepository` instead of `SessionHolder` and `SessionCacheDS` separately. It skips this when a session exists, and always removes the key. It runs in `MesApp.onCreate`, before any screen, so `NavigationViewModel`'s orphan check sees the migrated token. `LegacyDataMigrationTest` 14/0, 6 new: person migrated (token, account with guest fields, key gone); entity migrated; unreadable value removed and logged out; value without a token removed; existing session not overwritten; no key. `KoinGraphTest` 1/0.
- [x] 2.6 `Node.registerConsumerUrl` / `registerProviderUrl` (defaults null; blank → null). Add them to `NodesFixture` from the live API. Verify that a `NodesMappersTest` case passes, and that a node stored without the fields still decodes.
  - `NodeResponse.registerConsumerUrl` / `registerProviderUrl` → `Node` (defaults null, blank → null). `NodesFixture` gained the five live values (2026-11-23); links on the instance host are written as `${TEST_BASE_URL}`. `NodesMappersTest` 12/0, 2 new: links mapped, a blank one absent; a node stored without the fields decodes.

## 3. Platform: MailAppLauncher (design D4)

- [x] 3.1 Add `util/MailAppLauncher.kt` (interface), `AndroidMailAppLauncher` (`ACTION_MAIN` + `CATEGORY_APP_EMAIL`, `FLAG_ACTIVITY_NEW_TASK`; `false` on `ActivityNotFoundException`) and `IosMailAppLauncher` (`message://`). Bind them in both `platformModule`s, and add `message` to `LSApplicationQueriesSchemes`. Add `testutil/FakeMailAppLauncher`. Verify that `assembleDebug` succeeds, the iOS main compilation succeeds, and `KoinGraphTest` passes.
  - `util/MailAppLauncher.kt` (interface), `AndroidMailAppLauncher` (`ACTION_MAIN` + `CATEGORY_APP_EMAIL`, new-task flag outside an activity, `false` on `ActivityNotFoundException`), `IosMailAppLauncher` (`message://` after `canOpenURL`), bound in both `platformModule`s; `message` added to `LSApplicationQueriesSchemes`; `testutil/FakeMailAppLauncher`. `assembleDebug`, `compileKotlinIosSimulatorArm64` and `KoinGraphTest` (1/0) pass.

## 4. Presentation (design D3, D4, D6, D7, D9)

- [x] 4.1 Write failing `LoginViewModelTest`, then implement `LoginViewModel` (fields in `SavedStateHandle`) and register it. Verify the tests pass. Cover:
  - blank fields → marked, no request;
  - success → `LoggedIn` action and "Welcome!" message;
  - `400` → `access_data_incorrect`;
  - `404` message shown;
  - offline → no-connection error;
  - loading while the request runs, and a second tap ignored;
  - reset: dialog → sent dialog; empty `404` → generic error; "Go to email" with no app → message.
  - `LoginViewModel(savedState, authRepository, mailAppLauncher)` in `viewModelsModule`: the e-mail and reset e-mail in `SavedStateHandle`; the password **not** (never written to the saved state); blank fields marked with no request; `LoggedIn` action; errors per D3; reset dialogs `AskEmail` (pre-filled) → `Sent`; "Go to email" through `MailAppLauncher`. **Refinement (design D3 updated)**: the login screen leaves the back stack on success, so "Welcome!" is shown by the home screen through `AuthRepository.justLoggedIn` (set on login, cleared by `onWelcomeShown`). `LoginViewModelTest` 10/0: blank fields; success (action, session, `justLoggedIn`); 400 → `access_data_incorrect` keeping the e-mail; 404 message; offline; loading with a second tap ignored (one request); password not in the saved state; reset → sent → mail app; empty 404 → generic error; no mail app → message. `KoinGraphTest` 1/0.
- [x] 4.2 Implement `LoginScreen` and stateless `LoginContent`. Its parts are: e-mail (keyboard type e-mail), password (hidden), "Enter", "Remember password", "Don't have an account? Register!", and the two reset dialogs, with previews. Add the legacy strings in es and eu: `welcome`, `access_data_incorrect`, `remember_password`, `remember_password_success_message`, `go_to_email`, `send_to_email`, `password`, `not_account_yet_register`. Add any new string to the Basque review list. Replace `LoginPlaceholderScreen`. Verify that `LoginContentUiTest` passes: the fields and buttons, the required-field marks, the dialogs, and the callbacks.
  - `LoginScreen` + stateless `LoginContent` (e-mail with the e-mail keyboard, hidden password with Done → login, "Entrar" with a progress indicator while loading, "Recordar contraseña", "¿No tienes cuenta? ¡Regístrate!", and the `AskEmail` / `Sent` dialogs), three previews. `LoginPlaceholderScreen` and the `login_not_available` string deleted. Legacy strings added in es and eu: `welcome`, `access_data_incorrect`, `password`, `remember_password`, `remember_password_success_message`, `go_to_email`, `send_to_email`, `not_account_yet_register`, and for 4.3 and 4.4 the drawer and registration texts. The legacy line breaks inside the two button texts were dropped. New and on the Basque review list: `field_required`, `user_avatar`. `LoginContentUiTest` on Android 8.1: 6/0. **Fixed on the device**: (1) the ViewModel now clears `loading` before showing an outcome, so no state shows both; (2) `LoginViewModelTest` ends each Turbine block with `cancelAndIgnoreRemainingEvents()` (device timing emits more states); (3) the UI test accepts the extra empty value Android 8.1 reports when the hand-built state resets the field. `LoginViewModelTest` 10/0 on the host and on the device.
- [x] 4.3 Implement `RegisterViewModel`, `RegisterScreen` and stateless `RegisterContent` (U8, D9), with `Routes.Register` (also in `navSavedStateConfiguration`). Add the legacy strings `new_register`, `select_profile`, `customer` and `entity` in es and eu. Verify that `RegisterContentUiTest` passes (both links; consumer only; a tap opens its URL) and that `RegisterViewModelTest` passes.
  - `RegisterViewModel` (the selected node's links through `toWebUrlOrNull`, the legacy `isValidLink` rule, so a bare host gets `https://`), `RegisterScreen` + stateless `RegisterContent` ("Selecciona tu perfil", "Consumidora", "Entidad"; a link no app opens → message), `Routes.Register` (in `navSavedStateConfiguration`), entry in `authEntries`. Legacy strings `new_register`, `select_profile`, `customer`, `entity` in es and eu. `RegisterViewModelTest` 2/0 (both links; an invalid link hidden); `RegisterContentUiTest` 2/0 on Android 8.1.
- [x] 4.4 Drawer (D6):
  - `DrawerModel.account`, from `AuthRepository.account` in `HomeViewModel`;
  - the logged-out "Login" and "Register";
  - the logged-in header: avatar from the legacy `mipmap-xxhdpi/ic_avatar_2.png` as `img_default_avatar`, name, username, `mes_format`, the guest line, "My profile" → `Routes.Profile` "coming soon" placeholder, and "Logout" → `HomeViewModel.onLogout()`;
  - legacy strings `logout`, `go_to_profile`, `already_have_account`, `dont_have_account`, `register`, `mes_format`, `guest_account_info_format` in es and eu.

  Verify that `HomeViewModelTest` cases pass (account shown, logout clears it), that the `AppDrawer` UI test cases pass (logged out, logged in, guest, logout callback), and that the existing drawer tests still pass.
  - `DrawerModel.account` from `AuthRepository.account` in `HomeViewModel` (now also `onLogout()`, and the "Welcome!" greeting from `justLoggedIn`). `AppDrawer`'s header: logged out "Ya tengo cuenta" / "Entrar" and "No tengo cuenta" / "Registrarse"; logged in the avatar (Coil, circle, `img_default_avatar` from the legacy `mipmap-xxhdpi/ic_avatar_2.png`), name, username, "Mercado: <node>", the guest line, "Mi perfil" → `Routes.Profile` (a new shared `ComingSoonScreen`) and "Cerrar sesión". `DrawerActions` gained `onRegisterClick`, `onProfileClick`, `onLogoutClick`, wired in `HomeScreen` and `homeEntries`. Legacy strings added in es and eu. `HomeViewModelTest` 16/0 (2 new: account in the drawer and logout; a fresh login greeted once). New `AppDrawerUiTest` 4/0 on Android 8.1 (logged out; logged in with profile and logout; guest line; no header without self-registration). There was no drawer UI test before.
- [x] 4.5 Benefit subject (D7): `EntityDetailViewModel` reads the account, `OpenBenefitMail(address, memberId)`, and the screen uses the legacy `benefit_request_email_subject` (es and eu) when there is a member id. Verify that `EntityDetailViewModelTest` cases pass (logged out → no member id; logged in with member id 1234 → `1234`; an entity without a member id → none) and that a test of the subject string passes.
  - `EntityDetailViewModel` takes `AuthRepository` (the account kept eagerly as a value); `OpenBenefitMail(address, memberId)`; the screen picks the subject through `benefitMailSubjectResource(memberId)`: the legacy `benefit_request_email_subject` ("…. Número de socia: %1$s", es and eu, added in 4.2) with a member id, `_no_member` otherwise. `EntityDetailViewModelTest` 15/0, 3 new: a logged-in person's `1234` goes into the action; an entity with a null member id sends none; subject resource with, without and with a blank id. Logged out keeps the existing test (no member id). `KoinGraphTest` 1/0.
- [x] 4.6 Navigation:
  - login success → `backStack.replaceAll(listOf(Routes.Home))`;
  - login → `Routes.Register`; drawer → `Routes.Login` / `Routes.Register` / `Routes.Profile`;
  - expiry → `Routes.Login` (existing).

  Verify that `assembleDebug` succeeds and that a back-stack test (or the manual check in 5.5) shows back from home after login leaves the app.
  - Wired while building the screens: login success → `backStack.replaceAll(listOf(Routes.Home))`; login → `Routes.Register`; drawer → `Routes.Login` / `Routes.Register` / `Routes.Profile` (`ComingSoonScreen`); expiry → `Routes.Login` (existing, checked on 8.1 in 5.5). `assembleDebug` succeeds. On the device (5.4): after a login, back closed the drawer and the next back left the app; registration's back returns to login, and login's back to home.

## 5. Verification

- [x] 5.1 Run `./gradlew :shared:testAndroidHostTest` and paste the summary. Run `./gradlew :androidApp:assembleDebug`. Run the architecture grep (`grep -rnE "^import (android|java|platform)\." shared/src/commonMain` prints nothing).
  - `./gradlew :shared:testAndroidHostTest`: 47 classes, **353 tests, 0 failures** (U6 ended at 297). `:androidApp:assembleDebug` succeeds; the architecture grep prints nothing. **Flakiness found and fixed**: two new `NavigationViewModelTest` cases read the request list while the start refresh ran on the client's thread. The refresh test now waits for a signal from the fake server; the expiry test makes the start refresh fail, so nothing writes the account back after the clear. 5 isolated runs: 11/0 each. **Observed once**: in one of five full runs `EntitiesViewModelTest` (untouched by U7) had a failure that did not recur in 4 isolated and 3 more full runs; its message was not captured. Recorded for the review.
- [x] 5.2 iOS: compile `iosSimulatorArm64` main and test. State that the iOS tests and the Xcode run were not done (they need a Mac). Add the login, the drawer header and "Go to email" (`message://`) to the Mac follow-up in `docs/plan.md`.
  - `compileKotlinIosSimulatorArm64` and `compileTestKotlinIosSimulatorArm64` succeed (run in 5.1). The iOS tests (`iosSimulatorArm64Test`) and the Xcode run were **not** done: they need a Mac. U7/U8 added to the Mac follow-up in `docs/plan.md` (next action 1): login, the reset dialogs, "Ir al correo" (`message://`), the drawer header, logout, the token in the Keychain across launches, registration.
- [x] 5.3 Device tests on **one emulator at a time** (RAM limit): `./gradlew :shared:connectedAndroidDeviceTest` with `ANDROID_SERIAL` set to an emulator, never the phone. Run Android 8.1, then Android 15, each alone. Include `AndroidSecureStorageTest` and `AppDatabaseMigrationTest`. Paste each total.
  - One emulator at a time, always with `ANDROID_SERIAL` (the phone was connected all along). **Android 8.1** (`emulator-5558` alone): full suite 388 tests, 0 failures, 0 skipped, including `AndroidSecureStorageTest` 4/0 and `AppDatabaseMigrationTest` 5/0. Then 8.1 was stopped and **Android 15** (`emulator-5556` alone): 388/0/0.
- [x] 5.4 Manual checks against the **test server**, on one emulator.
  - **Setup**: only with the user's explicit go-ahead at that moment, temporarily point the git-ignored `InstanceConfig.kt` at `MES_TEST_BASE_URL`, edited in the shell without printing either URL. Restore it after, and verify the restore with a checksum taken before.
  - **Log in**: test person and test entity (credentials typed with `adb shell input` from the env file, never echoed): "Welcome!", the drawer header and avatar, relaunch still logged in.
  - **Errors**: a wrong password shows "Datos de acceso incorrectos"; an empty field is marked.
  - **Reset**: the "Remember password" dialog only, sent with a reserved `example.org` address (no reset is triggered for the real test account).
  - **"Go to email"** opens the mail app, or the "no app" message.
  - **Logout**: drawer back to "Login" / "Register".
  - **Node change** logs out; reselecting the same node keeps the session.
  - **Benefit e-mail**: the subject with the member number, if the test account has one.
  - **Registration**: the screen on Madrid (both links) and on Navarra (consumer only), and the link opens.
  - **Basque**, and the **Android 8.1** insets.
  - With the user's go-ahead (2026-11-23): `InstanceConfig.kt` pointed at the test server, edited in the shell without printing either URL (checksum `ebadff7a…` taken first, backup in the scratchpad). **Restored** afterwards: checksum matches, backup deleted, git shows no change; the emulator got the normal build back with its data cleared. Builds were installed with `ANDROID_SERIAL` only. Credentials were typed with `adb shell input` from the env file and never echoed; outputs were filtered so no test e-mail or name was printed. **Android 8.1**:
    - empty fields → "Campo obligatorio" twice; a wrong password → "Datos de acceso incorrectos" with the e-mail kept;
    - test person login → "¡Bienvenid@!" on home; the drawer shows avatar, the refreshed name, username, "Mercado: Madrid", "Mi perfil", "Cerrar sesión"; relaunch still logged in; "Mi perfil" → "Próximamente…";
    - logout → "Entrar" / "Registrarse", account removed;
    - "Recordar contraseña" with a reserved `example.org` address → "Error al obtener datos" (no reset for the real test account, so the "sent" dialog and "Ir al correo" were not reached on the device; the UI and ViewModel tests cover them);
    - registration from the login screen: Madrid on the test server has only a consumer link, so only "Consumidora" shows; it opened through 8.1's "Open with" chooser (U1 behaviour); back → registration → login;
    - test entity login: its logo loads from the relative path, the entity name shows;
    - reselecting Madrid keeps the session; choosing Navarra ends it (logged-out header, account removed);
    - login screen insets correct.
  - **Android 15** (app locale `eu`): drawer "Dagoeneko kontua dut / Sartu / Ez dut konturik / Izena eman"; login "Emaila, Pasahitza, Pasahitza gogoratu, Ez duzu konturik? Eman izena!, Sarbidea"; registration "Erregistro berria, Hautatu zure profila, Kontsumitzailea"; login → "Ongietorri!", header "Merkatua: Madrid / Nire profila / Saioa itxi"; logout. The secure store went 0 → 1 → 0 entries across login and logout, and no token is in plain settings.
  - **Not checked on a device**: the benefit mail with the member number (the test server's 3 Madrid entities have no e-mail benefit link; unit tests cover it); the "sent" dialog and "Ir al correo".
  - **Finding**: the reset dialog's e-mail field does not take focus when it opens (the first attempt typed nothing) **Fixed**: the field requests focus when the dialog opens; `LoginContentUiTest` now asserts it, and passes on Android 15 (6/0).
- [x] 5.5 Legacy session migration on the Android 8.1 emulator: if the installed legacy debug app (`net.mercadosocial.moneda.debug`) can log in to a server where a test account exists, log in there and install this build over it. It is a different applicationId, so this checks the reading code only. Otherwise, write a legacy `shared_user_data` with the synthetic fixture into this app's default preferences with `run-as`, and relaunch. Verify that the user is logged in, the key is gone, and the token is not in the plain preferences file.
  - Android 8.1 (`emulator-5558`), synthetic variant: the legacy debug app has a different applicationId, so it cannot hand its data over. On a fresh install of this build, `shared_prefs/net.mercadosocial.moneda_preferences.xml` was written with the legacy `current_node` (Madrid) and the `LEGACY_USER_DATA_PERSON_JSON` session. Launched **offline** (the synthetic token is not valid on any server): the drawer showed "Persona De Prueba", the username, "Mercado: Madrid", "Cuenta invitada. Válida hasta: 31/01/2027", "Mi perfil" and "Cerrar sesión". `session_account` is in `mes_settings.xml`; the legacy key is gone; `LEGACY_API_KEY` is in no preferences file in plain text (the token is only in the encrypted `mes_secure.xml`). Relaunched **online**: the start refresh got 401, the app opened on the login screen alone, and the account was removed, which checks the expiry path on a device. **Found**: the default avatar was black on the purple header; the legacy app tinted it white, and the app now does the same.

## 6. Docs, inventory and review

- [x] 6.1 Update the docs, and verify each change by listing it here:
  - `docs/migration/inventory.md`: U7 and U8 ✅ with their deliberate differences (wrong credentials by status code; same-node reselect keeps the session; refresh keeps the guest fields; registration back returns to login); §4 graph and order; §5.1 `shared_user_data` ✅ migrated; §6 U7 pinned;
  - `docs/plan.md`: phase status, next action, the Mac follow-up and the Basque review list;
  - `custom-specboot/docs/data-model.md`: `Account` / `StoredAccount`, what is not stored, and the login / profile shapes and their differences;
  - doc 05: `MailAppLauncher` in the platform services table and both module snippets, and the account clearing on expiry.
  - `docs/migration/inventory.md`: U7 ✅ and U8 ✅ (folded in) with their deliberate differences (wrong credentials by HTTP 400; same-node reselect keeps the session; the refresh keeps the guest fields; both fields required; password not in the saved state; member number only when there is one; registration back returns to login); §3 open-mail row (`MailAppLauncher`); §4 graph and order (next U11); §5.1 `shared_user_data` ✅ migrated; §6 U7 pinned with its test classes. `docs/plan.md`: phase 3 status (U7 + U8 done, next U11), next action 3, the Basque list (U7's `field_required`, `user_avatar`), and the Mac follow-up (from 5.2). `custom-specboot/docs/data-model.md`: the Person and Session rows (where each part is stored, the token as source of truth), the login shape with `user_id` / `type`, the observed answers of `login/`, `consumer/`, `provider/` and `reset_password/`, and the `StoredAccount` fields and what is not stored. Doc 05: the session paragraph (account in Settings, orphan check, refresh, expiry, the three ways out, the migration through `storeSession`), `MailAppLauncher` in the platform-services table and both module snippets, and `message` in the iOS query schemes.
- [x] 6.2 Run `/update-docs` and record what else it changed.
  - `/update-docs` found three more files. `backend-standards.md`: the session rules (token only in `SecureStorage`, account before token, "logged in" read from the token, errors by status code when the text is unstable, required fields before a request that fails on an empty body); `FakeMailAppLauncher` and `AppGraph.authRepository` in the test infrastructure; capturing account responses from the test server with credentials outside the repository; waiting for work a ViewModel starts in `init` through a fake-server signal. `frontend-standards.md`: a message that outlives its screen as a one-shot repository flag (`justLoggedIn`); no secrets in `SavedStateHandle`; a form shows its outcome only after `loading` is false. Doc 04: the expiry flow as settled (account cleared, login alone, login → `Routes.Home`; the welcome through the repository flag), replacing the "once the auth feature exists" note. `base-standards.md` and `openspec-tasks-mandatory-steps.md` need nothing; the main OpenSpec specs are synced at archive.
- [x] 6.3 Run `/adversarial-review` on this change and record the verdict. Fix Blocker and Major findings before archiving.
  - Verdict **PASS WITH GAPS**, no Blocker or Major (full report in `adversarial-review.md`; same-session review). Minor: the untargeted install on the user's phone (left as is at the user's request; memory saved); iOS not run; device-only paths not exercised (reset "sent" dialog and "Ir al correo", member-number mail, a real backup restore); the legacy session shape reconstructed, not captured; a tiny self-healing race in `refreshAccount`; one unexplained `EntitiesViewModelTest` failure; the test password briefly in a local `adb` argument; no account header (so no logout) on nodes without self-registration, as in the legacy app. Question: the pre-existing `TEST_HOST`.

## 7. Keyboard closes on submit (added after the review, at the user's request, 2026-11-23)

- [x] 7.1 Add `shared/ui/SubmitAction.kt` (`rememberSubmitAction`: hide the software keyboard, clear focus, then submit) and use it on every submit of every form: login ("Entrar" and the password's Done), the reset dialog (send button and keyboard send, built inside the dialog) and the entities filter panel ("Aplicar filtros", "Borrar filtro" and the keyboard search). Verify with UI tests that the field loses focus after each submit, and on the device that the keyboard closes.
  - `LoginContentUiTest` 9/0 on Android 15 (3 new: "Entrar", keyboard Done, reset send); new `FilterPanelKeyboardUiTest` 3/0 (apply, keyboard search, remove); `EntitiesContentUiTest` still 8/0. **Found by the test**: the reset dialog's submit was first built in the screen around the dialog, whose focus manager cannot clear the dialog's field (a dialog has its own window); it is now built inside the dialog. On the device (Android 15, `mInputShown` from `dumpsys input_method`): login field → keyboard shown, "Entrar" → hidden (with the empty-password mark); reset dialog opens with the keyboard (the 5.4 focus fix), send → hidden; filter panel text → shown, "Aplicar filtros" → hidden.
- [x] 7.2 Add the requirement to every spec with a form, and make it the rule for future ones. Verify with `openspec validate --strict`.
  - `session`: ADDED "Keyboard closes on submit" (Enter, keyboard action, password reset). `entities-list`: a new delta in this change, ADDED "Keyboard closes on submit" (apply, keyboard search, remove). The other specs (`app-shell`, `content-sync`, `entity-detail`, `highlighted`, `news`, `node-selection`, `offers`, `registration`) have no text field, so no keyboard opens there. Proposal (`entities-list` under Modified Capabilities) and design (D11) updated. `frontend-standards.md`: the rule, the dialog caveat and the UI-test assertion. `project-mandatory-steps.md`: a "Forms" step so every future spec with a form gets the requirement. `openspec validate migrate-session --strict` passes.

## Workflow follow-up

- Commit (only with explicit confirmation, no AI attribution), then archive with `/opsx:archive`. The archive syncs the new `session` and `registration` specs and the `app-shell`, `entity-detail` and `entities-list` deltas.
- On a Mac: the iOS tests and the Xcode run, with the pending checks of earlier units.
