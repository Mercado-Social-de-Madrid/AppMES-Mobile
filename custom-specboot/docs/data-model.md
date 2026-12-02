# Data Model

The domain is the **Mercado Social** (Social Market) network of the Social and Solidarity
Economy (ESS): territorial **nodes** (e.g. Madrid, Euskadi), the **entities** (providers) that
belong to them, the **members/consumers**, and the **offers** and **news** they publish.

Source of truth for the contract: the Mercado Social REST API (`/api/v2/`) as consumed by the
legacy app's Gson models (`MES_Android/app/src/main/java/net/mercadosocial/moneda/model/` and
`api/`). The legacy app keeps **no SQLite database** — only JSON blobs in SharedPreferences.
In the KMP app each entity below becomes DTO (`<X>Response`) → storage (Room `<X>Entity` or
Settings) → domain model (`<X>`), per `docs/architecture/02-data-layer.md`.

> Names below are the **domain** names as the users and the legacy app say them. **Code naming of the
> provider entity** (decided in the `entities` feature, U3): the data and domain types are called
> `Provider` (`ProviderResponse`, `ProviderEntity`, `ProvidersDao`, `ProvidersRemoteDS`,
> `ProvidersRepository`, `Provider`), after the API resource `providers/` and the offers' `provider`
> field. That avoids `EntityEntity` and a clash with Room's `@Entity`. Screens, routes and strings keep the
> user-facing word "entities" (`features/entities/`, `EntitiesScreen`, `Routes.EntityDetail`).

## Core Entities

| Entity | API source | KMP storage (target) | Description |
|--------|-----------|----------------------|-------------|
| Node | `nodes/` (the list carries every field; `nodes/{id}` is not needed) | Settings via `NodeCacheDS`: `selected_node` and the visible-node list `nodes` (JSON); stored fields: id, name, shortname, enabled langs, contact e-mail, website, info page, self-register and member-card flags, social profiles (logo URL resolved against the media URL), balance badge image URL | A territorial Social Market; scopes all content |
| Entity (provider) | `nodes/{n}/providers/` (plain list, no paging: about 1.1 MB for 215 entities), `.../{id}`, `provider/` | Room (`ProviderEntity`): the list's fields as columns (id, name, category ids as a JSON list, cover image path — first gallery photo, else profile image —, has-active-benefit flag, balance URL, latitude/longitude) and the detail's in one nullable JSON column `details` (`ProviderDetails`: profile image, gallery photo paths, short description, description and services HTML, website, e-mail, phone, social profiles, benefit, embedded offers). **Not stored**: `cif`, `member_id`, `owner`, `legal_form`, `registration_date`, address, city and the `*_es`/`*_eu` copies (the plain field is already in the content language). **Inactive entities (`is_active: false`) are dropped** before storing and from search results (a deliberate change: the legacy app listed them) | ESS business/organisation with location, categories, gallery, benefit |
| Category | `nodes/{n}/categories/` (plain list) | Room (`CategoryEntity`): id, name, colour, position (API order) | Entity category (with colour). The legacy bundled default set (`assets/data/categories_default.json`) is **not ported**: the legacy app never managed to read it (a wrapped object parsed as a list) and its ids are obsolete |
| Offer | `nodes/{n}/offers/?limit=100` (every offer, current or not: Madrid 96, of which 12 current), `.../{id}` (U17); also embedded in each provider (`offers`) | Room (`OfferEntity`, U6): id, active, title (nullable), description HTML, banner path, the embedded provider's id and name, discount percent and discounted price, end and published dates as text. **Not stored**: `begin_date`, the provider's logo and website, the `*_es`/`*_eu` copies. Every offer is stored; "current" (active, end date today or later or none) is decided on read. The embedded copies are also stored inside `ProviderEntity.details` (id, active, title, banner, end date) for the entity detail | Discount/offer published by an entity ("novelty") |
| News | `nodes/{n}/news/?limit=100`, `.../{id}/` | Room (`NewsEntity`) | News item published by the node ("novelty") |
| Person (consumer) | `consumer/` (refreshes the stored account on start) | Settings (`StoredAccount`, U7) | Member consumer account |
| Session | `login/` → `data` | `SecureStorage` (`auth_token` = `api_key`, through `SessionHolder`) + Settings (`session_account`: `StoredAccount`) | The token is the source of truth for "logged in": an account stored without it counts as logged out and is cleared (backups never hold `SecureStorage`) |
| MemberStatus | `member_status/?city=&member_id=` (public: no token needed) | none (on demand, never stored) | Member check result: only `is_active` is used (U12) |
| ProfileImage | `PUT profile_image/` (authenticated) | the returned path replaces `StoredAccount.profileImage` (same session only) | The member's new profile image (U9) |
| Device | — | — | Unused in the legacy app: the FCM token is never sent; push uses topics `<shortname>_news_<lang>` / `<shortname>_offers_<lang>` |

## Node

```json
{
  "id": "long",
  "name": "string",
  "shortname": "string — used in FCM topics (<shortname>_news_<lang>)",
  "visible": "bool",
  "latitude": "double", "longitude": "double",
  "contact_email": "string",
  "self_register_allowed": "bool",
  "register_provider_url": "string", "register_consumer_url": "string",
  "preferred_locale": "string",
  "banner_image": "string (url)",
  "info_page_url": "string", "webpage_link": "string",
  "member_card_enabled": "bool (default true)",
  "social_profiles": "[SocialProfile]",
  "takahe_server": "string — not used (Fediverse feature removed; the DTO ignores it)",
  "takahe_invite_url": "string — not used",
  "balance_badge": "string (url) — social-balance badge image",
  "enabled_langs": "[string] — e.g. [\"es\", \"eu\"]"
}
```

## Account (base of Entity and Person)

```json
{
  "id": "string",
  "is_active": "bool",
  "inactive": "bool — login only (the profile refresh does not send it)",
  "member_id": "string",
  "is_intercoop": "bool?",
  "registered": "string (date)",
  "profile_image": "string (url)"
}
```

## Entity (provider) — extends Account

```json
{
  "name": "string", "email": "string", "cif": "string",
  "description": "string", "short_description": "string", "services": "string",
  "city": "string", "address": "string", "phone_number": "string",
  "num_workers": "int?", "legal_form": "string",
  "categories": "[string] — category ids, resolved to Category in the domain model",
  "latitude": "double?", "longitude": "double?",
  "gallery": "{ photos: [{ photo: url, order: int }] }",
  "webpage_link": "string",
  "social_profiles": "[{ name, url, logo }]",
  "benefit": "Benefit?",
  "balance_url": "string? — social balance/audit; presence means 'guarantee badge'",
  "offers": "[Offer]",
  "fav_entities": "[string] — only on the logged-in provider",
  "exact_match": "bool?", "similarity_level": "string?", "similarity": "float?  — semantic search"
}
```

## Benefit

Public (inventory 7.1): an active benefit is shown to every user, with both texts (the entities text only
when it differs from the members text); the session only adds the member id to the request e-mail's subject
(U7). Live data: the texts are HTML; `discount_link_*` is empty, an e-mail address or an `https` URL. Domain:
`BenefitInfo` (`NotLoaded` for a row stored before the detail existed, `None` for no or an inactive benefit,
`Active`). The detail domain model is `ProviderDetail`; the embedded offers are `ProviderOffer` (only active
ones ending today or later are listed).

```json
{
  "id": "string", "active": "bool",
  "benefit_for_entities": "string", "benefit_for_members": "string",
  "discount_code": "string",
  "discount_link_entities": "string", "discount_link_members": "string", "discount_link_text": "string",
  "in_person": "bool", "online": "bool", "includes_intercoop_members": "bool"
}
```

## Person (consumer) — extends Account

```json
{
  "nif": "string", "name": "string", "surname": "string", "email": "string",
  "address": "string", "city": "string",
  "profile_thumbnail": "string (url)",
  "fav_entities": "[string] — favourite entity ids",
  "is_guest_account": "bool?",
  "expiration_date": "string (date)?"
}
```

## Offer / News ("novelties")

```json
// Offer
{ "id": "string", "active": "bool", "title": "string", "description": "string",
  "banner_image": "url", "banner_thumbnail": "url",
  "discount_percent": "float?", "discounted_price": "float?",
  "begin_date": "date", "end_date": "date", "published_date": "datetime",
  "provider": "Entity" }
// News
{ "id": "string", "title": "string", "short_description": "string", "description": "string",
  "banner_image": "url", "more_info_text": "string", "more_info_url": "url",
  "published_date": "datetime" }
```

Observed on the live API (2026-11): `id` is a string (`"96"`); the list endpoint ignores `limit` and
returns every item, not strictly in date order (sort locally, newest first); the list already carries
`description`, so no detail call is needed (the detail URL needs a trailing slash, otherwise `301`);
`banner_image` is a path relative to the media URL, an absolute URL, or `""`; `short_description` may be
HTML; `more_info_url` is free text: a URL, a bare host (`elarenero.org`), an email, `""` or prose — only web
addresses are opened (legacy `WebUtils.isValidLink`), the rest shows "invalid link".

Offers (live API, 2026-11-22): `title` is `null` for 3 of Madrid's 96 (the app shows the entity's name),
`description` can be `""`, `banner_image` can be `""`, `discount_percent` and `discounted_price` are
`0.0` (none), `null` or a value (`7.69`, `40.5`), and may contradict the offer's own text (an offer titled
"10% descuento" with `discount_percent` 50). The provider embedded in an offer may be missing from the
providers list (an inactive entity). The list comes newest first by `published_date`.

Legacy date formats: API date `yyyy-MM-dd`, API datetime `yyyy-MM-dd'T'HH:mm:ss.SSS`
(microseconds in practice), user date `dd/MM/yyyy`, user datetime `dd/MM/yyyy - HH:mm`.
Use `kotlinx-datetime`; pin parsing with characterization tests.

## Category, MemberStatus, Session

```json
// Category
{ "id": "string", "name": "string", "description": "string", "color": "string (hex)" }
// MemberStatus
{ "city": "string", "is_active": "bool", "is_guest_account": "bool", "is_intercoop": "bool", "member_type": "string" }
// Session (login response `data`; the legacy `shared_user_data` adds `username` and has no `type`)
{ "api_key": "string", "user_id": "int", "type": "person|entity", "entity": "Entity?", "person": "Person?" }
```

Observed on the test server (2026-11-23): `login/` answers `200 {"success": true, "data": {...}}`; a wrong password
`400 {"non_field_errors": [...]}` (not the legacy `"incorrect"`); an empty body `500`; the live server answers an
unknown user `404 {"error": "Usuario no encontrado."}` (translated). `consumer/` sends `name`, `surname`,
`first_name`, `last_name`, `member_id`, `profile_image`, `favorites` (not `fav_entities`), `node`, `owner`, and **no**
guest fields; `provider/` sends the entity's full record. A person's `profile_image` can be `""`; an entity's is a
relative path. `reset_password/` with an unknown e-mail answers `404` with an empty body.

**Stored account** (`StoredAccount`, Settings key `session_account`, every field defaulted): type, username (what was
typed to log in), user id, account id, name, surname, member id, profile image path, guest flag and expiry, intercoop
flag, active flag (`is_active` when sent, else `!inactive`, else active; a record written before U11 reads as
active). **Not stored**: `nif`, `cif`, `email`, `address`, `city`, `fav_entities` (U10 decides), the entity's display
fields. The start refresh updates name, surname, member id and profile image, and the active flag when the profile
sends it (`consumer/` and `provider/` send `is_active` only); it keeps the guest fields.

**Member card** (U11): built from the stored account and the selected node, never stored. Its QR code encodes
`<PUBLIC_URL>socia/?city=<node shortname>&member_id=<member id>` (`ApiEndpoint.memberCardUrl`; `PUBLIC_URL` comes
from the instance config, the production site whatever the server, as the legacy `URL_QR_MEMBER_CARD`); no QR
code without a member id. The intro dialog's flag is Settings `member_card_intro_seen` (`MemberCardLocalDS`).

**Member links** (U12): a member link is `https` on the public site's host with the path `/socia` or `/socia/…` and
non-blank `city` (a node's shortname) and `member_id` (`parseMemberLink`); the card's code is one. `member_status/`
(probed 2026-11-24): an unknown member or node answers `404` (HTML), a missing `member_id` answers `500`, so a blank
id is never sent.

**Profile image** (U9): `PUT profile_image/` with the session's `Authorization` and the JSON body
`{"profile_image": "<base64>"}`, the image as a JPEG (upright, 800 px wide at most, quality 100) in standard Base64
with 76-character lines each ending in `\n`, as the legacy `Base64.DEFAULT` sent it. The answer's `profile_image` (a
path, as the login sends it) replaces the stored account's profile image only while the token is the one the upload
started with (a logout, a node change, an expiry or another login drops it); an answer without it is an error. Not
tried against the server yet (no test credentials since 2026-11-23): the answer's shape is the legacy model's.

## Relationships

```mermaid
erDiagram
    NODE ||--o{ ENTITY : "has providers"
    NODE ||--o{ CATEGORY : "defines"
    NODE ||--o{ NEWS : "publishes"
    NODE ||--o{ OFFER : "lists"
    ENTITY }o--o{ CATEGORY : "categories (ids)"
    ENTITY ||--o{ OFFER : "provider"
    ENTITY ||--o| BENEFIT : "offers"
    ENTITY ||--o{ PHOTO : "gallery"
    SESSION ||--o| PERSON : "consumer"
    SESSION ||--o| ENTITY : "provider"
    PERSON }o--o{ ENTITY : "fav_entities"
```

- Categories are referenced by id from entities and resolved in the repository/mapper (`combine` of the two
  DAO flows); ids not among the stored categories are dropped from the domain model.
- Offers embed their provider entity; the offer row keeps the provider's id and name (so an offer of an entity
  that is not stored still shows it), and the entity detail is opened by that id.
- Favourites (`fav_entities`) are server-side on the account; any local-only favourite/read state
  goes in a separate entity (keyed by `nodeId`) so `replaceAll` doesn't wipe it.

## Critical Invariants

1. **Node scoping**: every node-scoped record belongs to exactly one node. Changing the current node
   clears entities, categories, offers and news caches before showing the new node's content
   (legacy `App.clearContentCache()`), and moves FCM topics (`PushTopicsSync`, requested by every sync after its nodes
   step, so a language change or new enabled languages move them too).
2. **Node selection**: on first run the onboarding (U15, `Routes.Onboarding`) ends on the node choice; it is
   shown until completed once (Settings `onboarding_completed`, `OnboardingLocalDS`), and with the onboarding
   completed but no stored node the node page is shown alone (`Routes.NodeSelection`); there is no default node (the legacy app defaulted to Madrid, `assets/data/node_mad.json`). Users
   updating from the legacy app keep their `current_node` through the key migration (invariant 4).
3. **Exactly one of** `person` / `entity` is set in a session; the session type decides which
   profile, member-card and favourites flows are available.
4. **Legacy device data** (default SharedPreferences, keys prefixed `net.mercadosocial.moneda.`):
   `shared_user_data` (session JSON), `current_node` (Node JSON), `shared_intro_seen_3`,
   `member_card_intro_seen`, `shared_categories_saved`, `shared_entities_cache`,
   `shared_token_firebase_sent`, `shared_force_send_token_fcm_device`, `multilang_topics_updated`, plus
   the unprefixed `last_version_changes_seen`, `shared_valid_test_code` and `pref_last_version_notified` (the
   legacy update library's). The migrate/drop decision per key
   is in `docs/migration/inventory.md` §5.1.
   The KMP Android app ships with the same `applicationId`, so each key must be explicitly
   **migrated or deliberately dropped** (documented in the feature's change) — never silently ignored.
   Migrations run once from `MesApp` in `migration/LegacyDataMigration` (androidMain; doc 05).
   Status: `current_node` → migrated to `NodeCacheDS` with its menu fields (a legacy node without
   `enabled_langs` counts as `["es"]`); `last_version_changes_seen`, `shared_categories_saved` and
   `shared_entities_cache` → dropped (removed; the first sync refills Room); `shared_user_data` → the session
   (U7); `member_card_intro_seen` → `MemberCardLocalDS` when `true` (U11); `shared_intro_seen_3` →
   `OnboardingLocalDS` when `true` (U15); `pref_last_version_notified` → dropped (removed, U18; the update banner's own
   key is `app_update_dismissed_version`, `AppUpdateLocalDS`); `shared_token_firebase_sent`,
   `shared_force_send_token_fcm_device` and `multilang_topics_updated` → dropped (removed, U17). All other keys:
   pending, owned by the features not yet migrated.
5. **Push topics** (U17) live with the Firebase installation, which cannot list them. `PushTopicsLocalDS` keeps in
   Settings the topics the app subscribed to (`push_subscribed_topics`, a JSON array, written after each successful
   call, so a failure leaves it telling the truth) and `push_cleanup_done` (the one-off legacy topic cleanup). The FCM
   token is never stored or sent.
6. Room schema changes always bump the version with a commented `AutoMigration`; no destructive migration.
7. **App language** (U16) is platform state, not a Settings key: AppCompat's `autoStoreLocales` file below Android
   13 (the legacy app's own, read back by `MainActivity`), the system's per-app locale on 13+ (`LocaleManager`), and
   the app's `AppleLanguages` default on iOS. With no choice, the phone's language when it is `es` or `eu`, otherwise
   `es` (`resolveAppLanguage`), on both platforms. The content language and the stored content
   scope (`last_content_scope`) follow from it with the node's fallback.
