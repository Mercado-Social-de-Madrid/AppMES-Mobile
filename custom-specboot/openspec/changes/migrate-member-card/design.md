# Design

## Context

See `proposal.md` for the motivation and `specs/` for the behaviour. The state this change builds on:

- **Session (U7)**: `AuthRepository.account: Flow<Account?>` is null without a token. `StoredAccount` in Settings
  (`session_account`) has `isIntercoop`, but the domain `Account` does not expose it. Neither keeps the active
  state. `refreshAccount()` runs on every start (`NavigationViewModel`) and merges `consumer/` or `provider/`
  through `withProfile`.
- **Home (U1)**: `HomeScreen` shows `ComingSoonTab()` for `HomeTab.MemberCard`. It already has the
  `onLoginClick`, `onRegisterClick` and `onProfileClick` callbacks (the drawer uses them). `HomeViewModel` keeps
  the selected tab in its `SavedStateHandle`. `Routes.Profile` opens a "coming soon" placeholder (U9).
- **Login (U7)**: `Routes.Login` is a `data object`. On success `onLoggedIn` calls
  `backStack.replaceAll(listOf(Routes.Home))`, which keeps an existing home entry and its selected tab (D8).
  `HomeViewModel` greets the user from `authRepository.justLoggedIn`.
- **Instance config**: the git-ignored `InstanceConfig.BASE_URL` (template `InstanceConfigTemplate.kt.txt`) feeds
  `ApiEndpoint`, the single place that knows the server URLs.
- **Legacy** (`MemberCardFragment`, `MemberCardPresenter`, `MemberCheckHelper.createQrUrl`, `Account`):
  - the card is rebuilt from the stored `Data` on every `onResume`;
  - the QR code is QRGen at 350 dp of `App.URL_QR_MEMBER_CARD` (`https://mercadosocial.app/socia/`, hard-coded
    in every build) + `?city=%s&member_id=%s`;
  - the member type string is lowercased with `Locale.ROOT`;
  - `Account.isActive()` is `active | !inactive`, both Gson primitives defaulting to `false`;
  - the intro dialog is shown in `onCreate` and `member_card_intro_seen` is set at once;
  - `tv_member_date` is `gone` and never set;
  - the scan menu (entities) belongs to U12.
- **Live API** (fixtures from the test server, 2026-11-23): the login's person and entity carry
  `"is_active": true, "inactive": false`; `consumer/` and `provider/` carry only `is_active`.
- **Legacy layout** (`fragment_member_card.xml`): a `bg_frame_green` card (white, 2 dp `#B6B10A` stroke), 15 dp
  margin and 20 dp padding, content centred. Logged in, from the top:
  - a row with the 90 dp avatar (`CircleTransform`, `ic_avatar_2` placeholder) and, 15 dp to its right, the
    name (`TextTitle`: League Gothic 32 sp, 0.8 line height), the type (`TextBase.White` 13 sp on `orange_mes`,
    5 dp padding), the number (15 sp `grey`);
  - 20 dp below, the red banner (white 13 sp, 8 dp padding, full width);
  - the QR code, full width with `adjustViewBounds`, at least 200 dp high, in a weight-4 frame;
  - the logo, 20 dp below, in a weight-1 slot.

  Logged out: the 15 sp text with 10 dp padding, then "Ya tengo cuenta" over an "Entrar" `ButtonMes`, and
  20 dp below "No tengo cuenta" over a "Registrarse" `ButtonMes`.

## Goals / Non-Goals

**Goals:**

- The card is derived from the stored account and the selected node only: no request, so it works offline and
  updates through the existing Flows.
- The QR text and the member type are pure functions, pinned by characterization tests.
- The intro flag lives in Settings and is migrated from the legacy preference.

**Non-Goals:**

- Anything the member check (U12) needs beyond the URL format: no parsing, no scanner, no App Link.
- A shared "public URL" abstraction for App Links: U12 adds what it needs on top of D4.

## Decisions

### D1. Feature layout: `features/membercard`

- `data/MemberCardLocalDS`: Settings key `member_card_intro_seen` (`isIntroSeen()`, `setIntroSeen()`), the
  same shape as `WhatsNewCacheDS`; `LocalDS` because the flag is local-only (doc 06).
- `domain/MemberCard.kt`:
  - `MemberType { Provider, Intercoop, Consumer }`;
  - `MemberCard(name, type, memberId: String?, qrText: String?, avatarUrl: String?, isActive: Boolean)`;
  - the pure `memberCardFor(account: Account, node: Node, endpoint: ApiEndpoint): MemberCard` (D3, D4).
- `ui/MemberCardViewModel`: `combine(authRepository.account, nodesRepository.selectedNode)` →
  `UiState(content: MemberCardContent, showIntro: Boolean)`. `MemberCardContent` is `Loading`, `LoggedOut` or
  `Card(MemberCard)`. `onIntroDismissed()`.
- `ui/MemberCardScreen`: `viewModel = koinViewModel()` and the callbacks `onLoginClick`, `onRegisterClick` and
  `onProfileClick`, plus a stateless `MemberCardContent(...)` for previews and UI tests.

A feature, and not part of `features/home` or `features/auth`, so U12 (member check) can grow beside it.
Package `membercard`: one lowercase word, as `highlighted`.

*Alternative:* computing the card in the screen from `Account`. Rejected: the type and QR rules would not be
unit-testable, and the screen would need the node and the endpoint.

### D2. The active state in the session

- `AccountResponse` gains `@SerialName("is_active") isActive: Boolean?` and `@SerialName("inactive")
  inactive: Boolean?`.
- One rule, `AccountResponse.activeOrNull(): Boolean?`:
  - `is_active` when it is sent;
  - otherwise `!inactive` when `inactive` is sent;
  - otherwise `null`.

  This keeps the legacy intent (`active | !inactive`) without its bug, as the user decided on 2026-11-23. The
  bug: a profile without `inactive` always counted as active.
- `StoredAccount.isActive: Boolean = true`:
  - `toStoredAccount` stores `activeOrNull() ?: true`;
  - `withProfile` stores `profile.activeOrNull() ?: isActive`, so a profile without the flags keeps the login's
    value;
  - a record written by U7 decodes as active.
- `Account` gains `isActive` and `isIntercoop`. An entity is never intercoop on the card (D3); the flag is mapped
  as stored.
- The legacy session migration reads the same `AccountResponse`, so a migrated legacy session keeps its state
  with no extra code.

### D3. Member type and name

`MemberType` is `Provider` for an entity, `Intercoop` for a person with `isIntercoop`, and `Consumer` otherwise,
in the legacy order of checks. The screen maps it to `member_entity` / `member_intercoop` / `member_consumer` and
lowercases it with `lowercase()`. Kotlin's `lowercase()` is locale-independent, which matches `Locale.ROOT`. The
name is `Account.displayName`, the legacy `getMemberName()`.

### D4. The QR text and the public URL

- `InstanceConfig.PUBLIC_URL` (git-ignored) holds the instance's public site, ending with "/"
  (`https://mercadosocial.app/` for the network). The committed template leaves it empty, as `BASE_URL`, so a fork
  sets its own site, the one serving its `socia/` page and `assetlinks.json` (user decision, 2026-11-23: no URL in
  versioned files). Its KDoc explains what the site must serve. `ApiEndpoint` rejects at startup an empty or
  malformed value (`PUBLIC_URL` an `https` URL ending with "/", `BASE_URL` an `http(s)` one), without printing it,
  so a fork that forgets it fails at once instead of making QR codes no scanner accepts.
- `ApiEndpoint(baseUrl, publicUrl)` gains `memberCardUrl(city, memberId) =
  "${publicUrl}socia/?city=$city&member_id=$memberId"`.
- Values are not URL-encoded, as in the legacy `String.format`: shortnames and member ids are plain
  alphanumerics, and an encoded value would break the legacy app's scanner during the transition.
- `qrText` is null when the member id is null or blank (spec "Member without a member number").

*Alternative:* deriving the host from `BASE_URL`. Rejected: a debug build against the test server would make QR
codes the legacy app's scanner rejects (`url.startsWith(URL_QR_MEMBER_CARD)`), and U12's App Links must use the
public host anyway.

### D5. QR rendering: QRose

- `io.github.alexzhirkevich:qrose` (approved in doc 01). Pin the newest release that supports this project's
  Compose Multiplatform version; Festiverso uses 1.1.2.
- `rememberQrCodePainter(qrText)`: black on white, in an `Image` that fills the card's width, square, at least
  200 dp, and centred in the weight-4 slot.
- It is drawn as vectors, so there is no 350 dp bitmap: the legacy size only set the bitmap's resolution.
- QRose draws no quiet zone, while the legacy ZXing bitmap had a 4-module white border. The image gets a 10 % white
  margin a side, about 4 modules for these URLs (version 4, 33 modules, measured on the device). Found on the device
  at apply: without it, the inactive banner touched the code.

### D6. Layout and contrast

The screen replicates the layout in Context with the `shared/ui/legacy/` components (`MesButton`, `MesFonts`,
`MesColors`, `MesAlertDialog`). The avatar is a Coil `AsyncImage` clipped to a circle, with the
`img_drawer_avatar` placeholder and error image (the same file as `ic_avatar_2`) and a `Role.Button` click. The
`img_logo_mes` image keeps its Basque variant. Three contrast fixes follow the recorded precedents (doc 09):

| Legacy | Fix | Contrast |
|---|---|---|
| White type label on `orange_mes` (2.45:1) | `OnOrangeReadable` (`PurpleDark`) | 4.57:1 |
| `grey` member number on white (3.99:1) | `GreyReadable` | 5.08:1 |
| White banner text on `red` `#FF0000` (4.00:1) | `RedDark` `#D10000` background | 5.66:1 |

Each fix is recorded in doc 09's table. The weights (4 : 1 for the QR code and the logo) keep the card on one
screen on a 5" phone. A `verticalScroll` fallback covers large fonts and landscape.

### D7. Intro dialog

`MemberCardViewModel` reads `isIntroSeen()` at creation: `showIntro = !seen`. `onIntroDismissed()` (on "Aceptar"
or a dismiss) sets the flag and hides the dialog. Marking it on dismiss rather than on show (the legacy order)
only differs if the process dies while the dialog is open, which shows it once more. The ViewModel is scoped to
the home entry, so switching tabs does not show it again. The dialog is a `MesAlertDialog`: title `member_card`,
text `member_card_intro_message`, button `accept`.

### D8. Login from the card returns to the card

Nothing to build. The login's `onLoggedIn` calls `replaceAll(listOf(Routes.Home))`, and `Routes.Home` is a
`data object`, so an existing home entry is **kept** with its ViewModel and the selected tab in its
`SavedStateHandle` (doc 04). A login started from the card therefore comes back to the card, and one started from
the drawer comes back to the tab it was on. After a session expiry the login is alone on the stack, so the home
starts fresh on Entities. The card's "Entrar" uses the same `onLoginClick` as the drawer. `HomeViewModelTest`
pins that a login does not change the selected tab.

*History:* the first version of this decision assumed `replaceAll` gave a fresh home on Entities, and added a
`Routes.Login(fromMemberCard)` that popped back to the home. The adversarial review found the premise wrong (the pop
was equivalent), and the user chose to keep "the tab it was on" for every login and drop the extra route field
(2026-11-23).

### D9. Legacy intro flag

`LegacyDataMigration` gains `LEGACY_MEMBER_CARD_INTRO_SEEN = "net.mercadosocial.moneda.member_card_intro_seen"`.
When the legacy value is `true`, it calls `MemberCardLocalDS.setIntroSeen()`. The legacy key is then removed,
whatever its value. A `false` or missing value leaves the new flag unset.

## Risks / Trade-offs

- [Every developer's git-ignored `InstanceConfig.kt` lacks `PUBLIC_URL`, so the build breaks until it is added]
  → The template gets it with a comment. The compile error names the constant. The tasks update the local
  file, and the README / `project-standards.md` setup note mentions it.
- [QRose does not support the project's CMP version] → Check its release notes before adding it. If no release
  fits, stop and ask, and do not pick another library silently.
- [Live accounts without `member_id` or with an inactive state could not be captured: the test credentials are
  invalid since 2026-11-23] → Pin both with synthetic fixtures built from the captured shapes, labelled as
  synthetic. The authenticated device checks wait for new credentials, as in the user's standing instruction.
- [Legacy screenshots of the logged-in card cannot be taken without credentials] → Compare the logged-out view
  and the intro dialog with legacy captures. Compare the logged-in card against the XML by measurement, using a
  preview or a UI test with a fake account. Record the gap in the tasks.

## Migration Plan

No server or Room change. On the first launch after the update, `LegacyDataMigration` moves the intro flag
(D9). Accounts stored by U7 builds read as active until the next start refresh brings `is_active` (D2).
Rollback: reverting the change leaves the new Settings key unused and harmless.
