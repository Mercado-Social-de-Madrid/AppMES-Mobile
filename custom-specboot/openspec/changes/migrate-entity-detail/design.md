# Design

## Context

U3 left a placeholder at `Routes.EntityDetail(id, name)`. The legacy detail (`EntityInfoActivity`,
`EntityInfoPresenter`, `EntitiyOffersAdapter`, `ProviderSocialProfileAdapter`, `gallery/*`) reads the entity
from the cached list and makes no request; it opens offers in `NoveltyDetailActivity`.

Facts from the live API (2026-11-21, all five nodes):

- `GET nodes/{n}/providers/` already returns every detail field, and `providers/{id}/` returns exactly the
  same object. So the sync that U3 runs already downloads the detail; it is just not stored.
- Madrid: 215 entities. 214 have an HTML description (`p`, `span`, `strong`, `li`, `a`, `h1`–`h4`…, and HTML
  entities), 14 have services, 47 a short description, 21 a phone (one is `999999999  /   9`), 215 an
  e-mail, 208 an `http(s)` website, 2 a bare domain, 5 none.
- 200 have social profiles (`name`, `url`, `logo`); the logo is a relative path.
- 77 have a benefit, all `active: true`:
  - its texts are HTML (`p`, `a`, `br`); 38 entities texts are identical to the members text;
  - `discount_link_*` is empty, an e-mail address or an `https` URL; `discount_link_text` is set on all;
  - 17 have a discount code, and 10 exclude intercoop members.
- Offers: 96, with `active`, `title`, `banner_image` (relative or null), `begin_date`, `end_date`
  (`yyyy-MM-dd` or null), `description` (HTML) and `provider` (an object). Only 2 end today or later.
- Gallery: up to 28 photos.
- The balance URL is set on 33 Aragón and 31 Navarra entities, and on none in Madrid. Every node has a
  `balance_badge` image path.
- Fields never shown: `cif`, `member_id`, `owner`, `legal_form`, `registration_date`, `polymorphic_ctype`,
  `node`, and the `*_es` / `*_eu` copies. The plain field already comes in the content language.

## Goals / Non-Goals

**Goals:**

- Show the detail from storage (offline), with the public benefit (7.1) and "open in maps" in any maps
  app (7.2).
- Pin the rules of inventory §6 (U4) with characterization tests.

**Non-Goals:**

- The offer detail and offer taps (U6).
- The member id in the e-mail subject (U7).
- Favourites (U10).
- Gallery zoom.

## Decisions

### D1. Storage: one JSON `details` column, Room version 3

`ProviderEntity` gains `details: ProviderDetails?` (nullable), stored as JSON by `ProviderDetailsConverter`
in `database/converters.kt` (doc 02: nested objects in a column use JSON).

- `ProviderDetails` is a `@Serializable` data-layer class in `features/entities/data`. Every field has a
  default, and the converter's `Json` ignores unknown keys. Its fields:
  - the texts: `shortDescription`, `descriptionHtml`, `servicesHtml`;
  - the contact data: `profileImage`, `website`, `email`, `phone`;
  - `photos: List<String>` (raw paths);
  - `socialProfiles: List<StoredSocialProfile>`;
  - `benefit: StoredBenefit?`;
  - `offers: List<StoredOffer>`.
- A value that fails to decode reads as `null`, the same as "not synced yet". The converter catches
  `SerializationException` and `IllegalArgumentException`, and logs a warning.
- Database version 3: `AutoMigration(from = 2, to = 3) // providers.details column`. Commit `3.json`.

*Why one column and not ~20:*
- The detail fields are never queried or filtered; the list keeps its own columns.
- One nullable column is the simplest `AutoMigration`.
- Later API fields are a data-class change, not a schema bump.

*Alternatives:*
- A column per field: about 20 columns, and the benefit, offers and profiles would need JSON anyway.
- A separate `ProviderDetailEntity` table: a second `replaceAll` to keep in step, for no gain.

**After the upgrade**, existing rows have `details = null` until the next sync. The sync runs at every
start, so this only shows when the first start after the update is offline. The detail then shows the
list fields (the name, the categories, and the cover image as its only photo). It hides the sections that
need the details, the benefit and the offers, so it never wrongly says "no benefit" or "no offers"
(`ProviderDetail.detailsLoaded`; found in the 6.4 offline check).

`toDbProvider()` fills `details` from the DTO:
- blank strings become `null`;
- the offers and the benefit are stored as the API sends them, and the rules of D3 run at read time,
  because "today" changes while the data is stored;
- the personal and administrative fields are not read (the DTO does not declare them).

### D2. DTOs and domain model

**DTOs.** `ProviderResponse` gains:
- `short_description`, `description`, `services`, `email`, `phone_number`, `webpage_link`;
- `social_profiles`, whose DTO and mapper are shared with nodes: `SocialProfileResponse` moves to
  `api/` or stays in nodes and is imported. The implementer picks the smaller diff and notes it.
- `offers` (`OfferResponse`: `id`, `active`, `title`, `banner_image`, `end_date`; the `provider` object
  is ignored).

`BenefitResponse` gains `benefit_for_members`, `benefit_for_entities`, `in_person`, `online`,
`includes_intercoop_members`, `discount_code`, `discount_link_members`, `discount_link_entities` and
`discount_link_text`.

**Domain model** (`features/entities/domain`):

```kotlin
data class ProviderDetail(
    val id: String, val name: String, val categories: List<Category>,
    val logoUrl: String?, val photoUrls: List<String>,          // absolute; empty → default banner
    val shortDescription: String?, val descriptionHtml: String?, val servicesHtml: String?,
    val website: String?, val email: String?, val phone: String?, // already validated (D3); null → hidden
    val location: GeoPoint?, val balanceUrl: String?,
    val socialProfiles: List<SocialProfile>,                       // nodes' domain type, reused
    val benefit: BenefitInfo,                                      // NotLoaded | None | Active(...)
    val offers: List<ProviderOffer>,                               // all; the ViewModel filters (D3, D6)
)
```

- `BenefitInfo.NotLoaded` covers `details == null`, so the screen hides the section.
- `ProviderOffer(id, title, imageUrl?, endDate: LocalDate?)` is named so it does not clash with U6's
  `Offer`. U6 may merge the two.
- Relative paths get the media URL, as in U3: the photos, logo, offer images and profile logos.

**Mapping and lookup.**
- `ProviderEntity.toDomainProviderDetail(categories, mediaUrl)` lives in `data/data_mappers.kt`.
  `ProviderDetail.offers` holds every offer; the ViewModel applies `currentOffers(today)` with its clock, so
  the repository needs none.
- `ProvidersDao.observeProvider(id): Flow<ProviderEntity?>`.
- `ProvidersRepository.observeProviderDetail(id): Flow<ProviderDetail?>` combines the DAO and the
  categories. It is null when the entity is not stored.

### D3. Rules as pure functions (`domain/EntityDetailRules.kt`)

These are characterization targets for inventory §6:

- **`websiteUrl(raw)`:** trims `raw`.
  - `http(s)://…` is returned unchanged.
  - A bare domain (`[www.]label.tld[/path]`) gets `https://`.
  - Anything else gives `null`.
- **`validEmail(raw)`:** a simple `local@domain.tld` check, else `null`.
- **`dialNumber(raw)`:** takes the part before the first `/`, `,` or `;`, and keeps a leading `+` and the
  digits. It gives `null` when fewer than 6 digits are left. For example, `999999999  /   9` gives
  `999999999`.
- **`classifyBenefitLink(raw)`:** gives `Web(url)` (same rule as `websiteUrl`), `Email(address)`, or
  `Invalid`. An empty link has no button.
- **`currentOffers(offers, today)`:** keeps offers that are `active != false`, with `endDate == null ||
  endDate >= today`. It keeps the API order. An unparsable `end_date` counts as no end date, and is logged.
- **`benefitTexts(members, entities)`:** gives the entities text only when it is non-blank and differs
  from the members text after trimming.
- **Location:** `GeoPoint` only when both coordinates are non-null and non-zero (the legacy check,
  `latitude != 0 && longitude != 0`).
- **`websiteUrl`** also collapses a doubled scheme (`http://https://…`, two live Aragón websites).

### D4. `MapLauncher` platform service (7.2)

```kotlin
// commonMain/util/MapLauncher.kt
interface MapLauncher {
    /** Opens the location in a maps app. False when no app can; the caller then opens [openStreetMapUrl]. */
    fun open(latitude: Double, longitude: Double, label: String): Boolean
}
// commonMain/util/MapUris.kt: pure builders, tested in commonTest
fun geoUri(lat, lng, label): String           // geo:<lat>,<lng>?q=<lat>,<lng>(<label, encoded, no parentheses>)
fun openStreetMapUrl(lat, lng): String        // https://www.openstreetmap.org/?mlat=..&mlon=..#map=17/../..
fun appleMapsUrl(lat, lng, label): String     // https://maps.apple.com/?ll=<lat>,<lng>&q=<label>
fun organicMapsUrl(...) / osmAndUrl(...) / googleMapsAppUrl(...)
```

- Coordinates are formatted with a `.` decimal separator whatever the locale.
- **`AndroidMapLauncher(context)`** starts `ACTION_VIEW` on `geoUri`, with `FLAG_ACTIVITY_NEW_TASK` when
  the context is not an Activity. It returns `false` on `ActivityNotFoundException`. No manifest
  `<queries>` entry is needed, because it does not resolve the handler first.
- **`IosMapLauncher`** builds a `UIAlertController` action sheet:
  - an "Apple Maps" entry is always present;
  - Organic Maps (`om://map?v=1&ll=..&n=..`), OsmAnd (`osmandmaps://?lat=..&lon=..&z=17&title=..`) and
    Google Maps (`comgooglemaps://?q=..&center=..`) appear when `canOpenURL` is true;
  - a localized "cancel" entry closes it.

  The sheet is presented from the key window's top view controller, and `open` returns `true`.
  `iosApp/iosApp/Info.plist` gains `LSApplicationQueriesSchemes` `om`, `osmandmaps` and `comgooglemaps`.
  The URL formats come from each app's documentation and **cannot be verified on a device here** (no
  Mac), so a task records that.
- Both are bound in their `platformModule` (doc 05). Doc 05's platform services table gains a row.

### D5. Node balance badge

`Node` gains `balanceBadgeUrl: String? = null`, mapped from `NodeResponse.balance_badge` with the media
URL. The default keeps a node stored by U1 decodable. The selected node is refreshed by the nodes sync
(U1), so the field fills in on the next start. With no badge, or when the badge image fails to load, the
detail shows the legacy `img_distntivo_balance.png`, copied to `composeResources/drawable/`.

### D6. `EntityDetailViewModel`

`EntityDetailViewModel(id, providersRepository, nodesRepository, mapLauncher, clock: Clock)`. It is
created with `koinViewModel { parametersOf(route.id) }`, as `NewsDetailViewModel` is. `Clock` is
`kotlin.time.Clock`, bound as `Clock.System` in `appModule` so tests can fix "today".

```kotlin
data class UiState(
    val loading: Boolean = true,
    val detail: ProviderDetail? = null,     // null and !loading → "not available"
    val balanceBadgeUrl: String? = null,
    val messages: List<UserMessage> = emptyList(),
)
sealed interface UiAction { data object None; data class OpenLink(val url: String); data class OpenBenefitMail(val address: String) }
```

- `state` combines `observeProviderDetail(id)`, the selected node (for the badge) and `messages`, with
  `stateIn(WhileSubscribed(5000))`.
- `onMapClick()` calls `mapLauncher.open(...)`. When that returns `false`, it emits
  `OpenLink(openStreetMapUrl)`.
- `onBenefitLinkClick(raw)`:
  - `Web` emits `OpenLink`;
  - `Email` emits `OpenBenefitMail`;
  - `Invalid` queues `invalid_link`.
- `onLinkNotOpened()` queues `no_app_to_open_link`.
- `onActionDone` / `onMessageShown` follow doc 04.
- Website, e-mail, phone, social-profile and in-text links open directly from the screen through
  `LocalUriHandler.tryOpenUri`; a failure calls `onLinkNotOpened()`. They need no ViewModel logic, as in
  the U1 drawer.
- The screen builds the benefit e-mail with `mailtoUri(address, stringResource(benefit_request_subject))`.
  The subject string is the legacy sentence without the member id. U7 switches to the legacy string with
  `%s` when a session exists.

### D7. Screens

- **`EntityDetailScreen` / `EntityDetailContent(state, actions)`** use an `AppScaffold` titled
  `entity_information` with a back button. Inside is one scrolling `Column`, in the legacy order:
  1. the gallery;
  2. the logo (circle, 64 dp; hidden when blank or failing to load), name and categories;
  3. the short description, the description, and "Products and services";
  4. "Contact": the icon buttons for website, e-mail, phone and map, with the legacy content
     descriptions, and the social profiles;
  5. the badge with `distintivo_info`;
  6. "Benefits for members";
  7. "Entity offers".
- **HTML texts** use `htmlToAnnotatedString` (the converter the news already uses), with links through
  `LocalUriHandler`.
- **Benefit links:** each button sits under the text it belongs to; an entities link that differs gets the
  "Ventajas para entidades" heading even when the text is shared (found in 6.5: two identical buttons in a
  row could not be told apart). `BenefitInfo.Active` carries `membersLink` and `entitiesLink`.
- **Benefit marks:** in person / online use the Material `Check` / `Close` icons in the primary and error
  colours, with the text label, so meaning never depends on colour alone.
- **Not available:** `!loading && detail == null` shows `UnknownErrorView(entity_not_available)` with no
  retry.
- **`SocialProfiles`:** the drawer's private composable moves to `shared/ui/SocialProfilesRow.kt` and is
  used by both.
- **Gallery:** a `HorizontalPager` (Compose foundation, common), 220 dp high, with previous and next
  `IconButton`s that are hidden at the ends, and a "n / total" label.
  - Tapping a page opens `Routes.EntityGallery(photos: List<String>, page: Int)`.
  - The route carries the absolute URLs (at most 28), so `EntityGalleryScreen` needs no ViewModel.
  - `EntityGalleryScreen` is a full-screen black `HorizontalPager` with `ContentScale.Fit`, the same
    arrows and a close / back button. Its `rememberPagerState(route.page)` keeps the page.
- **Offers:** rows with a 56 dp image (default banner as fallback), the title and `valid_until` with
  `formatDate`. The news has a `formatDate` for `LocalDateTime`; a `LocalDate` overload is added next to
  it. The rows are not clickable.

### D8. Navigation

`Routes.EntityDetail(id)` drops `name`: the title is fixed, and the route was only added in U3. There
is a new `Routes.EntityGallery(photos, page)`, and both are registered in `navSavedStateConfiguration`.
`entitiesEntries` replaces the placeholder (`EntityDetailPlaceholderScreen` is deleted) and adds the
gallery entry. Home's `onEntityClick` passes only the id.

### D9. Tests

- **Fixture:** `ProviderDetailFixture.kt`, about 5 live Madrid and Aragón entities with all detail
  fields, trimmed, using `${TEST_BASE_URL}`. Edited cases are marked:
  - a benefit with identical texts and one with different texts;
  - an e-mail link, a URL link and an invalid link;
  - `includes_intercoop_members: false`;
  - a bare-domain website and a two-number phone;
  - offers that are current, expired, inactive and without an end date;
  - a balance URL, and a gallery with no photos.
- **Unit tests:** `EntityDetailRulesTest`, `MapUrisTest`, `ProviderDetailsMappersTest` (DTO to entity
  to domain, media URLs, `details == null`), `ProviderDetailsConverterTest` (round trip; unreadable
  JSON gives null), `ProvidersRepositoryTest` additions (`observeProviderDetail`: found, missing,
  updated by a sync), `NodesMappersTest` (badge) and `EntityDetailViewModelTest`, which covers:
  - loading, found and not found;
  - removal while open;
  - the map fallback action;
  - the three benefit-link results;
  - the badge from the node;
  - a fixed clock for the offers.
- **Compose UI tests** (`composeUiTest`) on `EntityDetailContent`:
  - sections hidden without data;
  - "no benefit" and "no offers" texts;
  - benefit texts deduplicated;
  - tapping the map calls the action;
  - the gallery arrows change the page.
- `FakeMapLauncher` lives in `testutil`.

## Risks / Trade-offs

- **iOS map picker unverified:** the URL formats and the action sheet are compiled but never run here.
  Task 7.3 states it, and the Mac follow-up in `plan.md` gains this item.
- **Offline first start after the upgrade** shows a reduced detail (D1). It is acceptable and documented.
  The alternative, clearing the providers in a manual migration, would show "no connection" on the
  list instead, which is worse.
- **HTML rendering**: `htmlToAnnotatedString` is a pure-Kotlin parser, so Android and iOS render the same
  subset (headings come out as plain paragraphs, as in the news). Links go through `linkInteractionListener` and
  `tryOpenUri` (implementation finding).
- **Stored payload grows**: about 1.1 MB of JSON for Madrid, now mostly stored instead of discarded. That
  is fine for Room, and the read is one row.
- **Intercoop note:** inventory 7.1 lists `benefits_not_for_intercoop` as "not migrated". This design
  reuses its text as the information note, because it has a native Basque translation. This is a
  deliberate deviation, recorded in the inventory.

## Migration Plan

- No legacy preference keys (inventory §5.1 has none for U4).
- Room 2 → 3 by `AutoMigration`, verified on an emulator by installing this build over the U2/U3 build
  (`git archive migrate-entities-list`), online and offline. Since task 7.4 it is also covered by
  `AppDatabaseMigrationTest` (device) and `SchemaHistoryTest` (host).
