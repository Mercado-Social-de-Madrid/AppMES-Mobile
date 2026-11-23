# Proposal

## Why

The "Member card" tab has shown a "coming soon" placeholder since U1. Members show this card in shops to get
their discounts, so the app cannot replace the legacy app without it. It is next in the inventory's order
(U11), and the session it needs arrived with U7.

## What Changes

- **Member card tab** (legacy `MemberCardFragment`, `MemberCardPresenter`, `fragment_member_card.xml`), with the
  legacy look: a white card in a green frame with the round profile photo, the name, the member type on an
  orange label, the member number, the "inactive member" banner, the QR code and the MES logo.
- **Member type**: "socia proveedora" (entity), "socia intercooperación" (intercoop person) or
  "socia consumidora" (lowercase, as in the legacy app).
- **QR code** of `<public site>socia/?city=<node shortname>&member_id=<member id>` (for the network,
  `https://mercadosocial.app/`), read by the
  member check (U12). The host comes from the instance config, so a build against another server still makes
  production codes, as the legacy app did.
- **Logged out**: the legacy text "Para ver tu carné de socia tienes que entrar…" with the "Entrar" (login) and
  "Registrarse" (registration) buttons.
- **Profile photo tap** opens the profile, as in the legacy app. Until U9 that is the same "coming soon"
  placeholder the drawer opens.
- **One-time intro dialog** ("Este carnet certifica tu pertenencia…") the first time the tab opens, whether or
  not the user is logged in.
- **Legacy data**: the legacy `member_card_intro_seen` preference is migrated, so legacy users do not see the
  intro again.
- **Session**: the stored account also keeps whether the member is active.
- **Deliberate differences** (the first two decided by the user, 2026-11-23):
  - **A login returns to the tab it started from** (the card, from the card); the legacy app opened Entities.
  - **The inactive banner follows `is_active`.** The legacy app showed it only when the login sent
    `inactive: true`; the profile refresh on every start sends only `is_active`, so after it the legacy app
    always showed the member as active.
  - **No member number**: "Error. No se ha encontrado información de soci@" instead of a QR code and
    "Número de socia: null".
  - Contrast fixes that keep the look (doc 09): orange label, member number and red banner.

## Capabilities

### New Capabilities

- `member-card`: the member card tab: logged-out view, card contents, member type, QR code, inactive banner,
  intro dialog and its legacy flag.

### Modified Capabilities

- `app-shell`: "Tab contents" is replaced by "Home tab contents" (the card instead of the placeholder); "Home
  screen tabs": after a login the home shows the tab it was on.
- `session`: "Stored session" also keeps the active state; "Account refreshed on start" also updates it.

## Non-goals

- **Member check (U12)**: the entities' scan menu, typing a member id, `member_status/` and the `/socia/` App
  Link.
- **Profile (U9)**: the photo tap opens the existing placeholder.
- **Sign-up date**: the legacy "Fecha de alta" line is always hidden and never filled.
- Screen brightness or a full-screen QR code (the legacy app had neither); any request of its own: the card is
  built from the stored account.

## Impact

- **`:shared`**: a new `features/membercard`; `features/auth` (active state, intercoop in `Account`); `features/home` (the tab); `LegacyDataMigration`; `InstanceConfig` and its template (the public URL);
  `composeResources` (legacy strings, es and eu).
- **Dependencies**: QRose (approved in doc 01's catalog), added to `libs.versions.toml`.
- **Data compatibility**: the legacy key `member_card_intro_seen` is migrated (inventory §5.1). The stored
  account gains a defaulted field, so accounts stored by an earlier build still decode as active.
- **Room**: no change.
- **Docs**: inventory U11, plan, data model, doc 09.
