# Design

## Context

See `proposal.md` for the motivation. The state this change builds on:

- **Highlighted tab**: `HomeTab.Highlighted` shows `news/ui/list/NewsScreen` (`NewsViewModel`, U0/U1). The
  news detail (`Routes.NewsDetail`) stays as it is.
- **Offers already reach the device**, embedded in each provider of `nodes/{n}/providers/`. U4 stores a
  reduced copy (`StoredOffer`: id, active, title, banner, end date) in `ProviderEntity.details` and lists
  them with `currentOffers(offers, today)`.
- **Sync**: `RefreshAllDataUseCase` runs nodes → news → categories → providers. Each step returns its own
  `ApiResult`, and failures are keyed by `SyncedContent`. `clearIfScopeChanged()` deletes node content.
- **Database**: version 3. Since U4, `SchemaHistoryTest` pins every schema's `identityHash`, and
  `AppDatabaseMigrationTest` (device) migrates every old version to the latest.
- **Live API** (captured 2026-11-22):
  - `nodes/{n}/offers/?limit=100` returns every offer, newest first by `published_date`, whatever its
    state. Madrid has 96 (12 current, 84 ended, 5 inactive), Navarra 9, Aragón 6, Murcia 3, La Rioja 0.
  - Each offer embeds `provider` (`id`, `name`, `profile_image`, `webpage_link`). Two Aragón offers
    (both ended) belong to providers that are not in the providers list.
  - `discount_percent` (`0.0` to `100.0`, sometimes `7.69` or `null`) and `discounted_price` (`0.0`, `null`
    or a price such as `40.5`). `0.0` means "none".
  - `begin_date` and `end_date` are `yyyy-MM-dd` or `null`; no offer begins in the future.
    `published_date` uses the news format (`2026-11-20T10:09:51.750503`).
  - `title` and `description` follow `Accept-Language`, falling back to Spanish (`title_eu` is set on only
    2 Navarra offers).
- **Legacy**: `NoveltiesPresenter` fetches offers, then news, and sorts them together by published date,
  newest first. `NoveltyDetailActivity` shows the title, banner (opening full screen), the entity (opening
  the entity detail), "Valid until" and the HTML description. It shows neither the discount nor the begin
  date.

## Goals / Non-Goals

**Goals:**

- One source for an offer's data on the device, readable by id. U17 will open an offer from a
  notification by its id.
- One "current offer" rule shared by the entity detail and the Highlighted list.
- No change to how the news is stored or synced.

**Non-Goals:**

- Replacing U4's embedded offers in the entity detail with a query on the offers table. The embedded
  list already shows the right offers, and tapping one opens the detail by id (D2).
- Recomputing "today" while a screen stays open over midnight. This is the accepted U4 behaviour.

## Decisions

### D1. Offers get their own request and table

`OffersRemoteDS.getOffers(nodeId)` calls `nodes/{n}/offers/?limit=100`, as the legacy app did.
`OffersRepository.syncOffers()` stores the response in a new `OfferEntity` table, through
`OffersDao.replaceAll` in one transaction. Like the news, it discards a response for a node that is no
longer selected. Every offer is stored, current or not: "current" depends on the date, so it is decided
when the offers are read (D3).

`OfferEntity` holds:

| Field | Notes |
|---|---|
| `id`, `active`, `title`, `descriptionHtml` | |
| `bannerImage` | the path as the API sends it; the media URL is added when mapping to the domain |
| `providerId`, `providerName` | from the embedded `provider`, so a row stands alone (offers of providers that are not stored still show their name) |
| `discountPercent`, `discountedPrice` | `Double?` |
| `endDate`, `publishedDate` | `String?`, parsed when mapping (D5) |

The begin date and the provider's logo and website are not stored, since no screen shows them.
`title` is nullable: 3 of Madrid's 96 offers (2 of them current) have `title: null`, and an empty
description is stored as null. The domain `Offer.displayTitle` is `title ?: providerName` (spec `offers`,
"Offer detail"; spec `highlighted`, "Offer row"), found while recording the fixture.

- **Alternative: derive the offers from the providers' embedded copies.** There would be no new
  request and no new table, but every read of the list would decode all providers' JSON. An offer could
  only be found by id through a scan. The two Aragón offers of unlisted providers would be lost, and
  U17's open-by-id would need a stored copy anyway. Rejected.

### D2. The entity detail keeps its embedded offers, and a tap opens the detail by id

U4's `EntityDetailContent` lists `detail.offers`, already filtered. Each `OfferRow` becomes clickable
and calls `onOfferClick(id)`, which navigates to `Routes.OfferDetail(id)`. The detail reads the offers
table. If the offers sync failed or has not run yet, the id may be missing, and the detail then shows
"offer not available" (spec `entity-detail`, "Offer not stored yet").

### D3. One current-offer rule

A new `features/offers/domain/OfferRules.kt` holds `isCurrentOffer(active, endDate: LocalDate?, today)`.
U4's `currentOffers` delegates to it, so the two lists cannot drift. "Today" comes from the injected
`kotlin.time.Clock` via `todayIn(TimeZone.currentSystemDefault())`. ViewModel tests use a fixed clock at
noon UTC (backend standards).

### D4. The Highlighted list is its own feature, and the news list moves into it

There's a new `features/highlighted/`:

- `domain/HighlightedItem`: `sealed { NewsItem(news); OfferItem(offer) }`, with `publishedAt:
  LocalDateTime?`.
- `domain/mergeHighlighted(news, offers, today)`: keeps the current offers, then sorts with
  `compareByDescending(nullsFirst()) { it.publishedAt }`. Items with no date come last, and the sort is
  stable, so items with the same date keep API order.
- `ui/HighlightedViewModel` combines `NewsRepository.news`, `OffersRepository.offers` and
  `RefreshAllDataUseCase.syncStateFlow` into `UiState(loading, items, error)`, with the rules of spec
  `highlighted`, "Highlighted list states":
  - `loading` = nothing listed and syncing;
  - `error` = nothing listed, not syncing, and a failure for `News` or `Offers`;
  - `onRetry()` runs the sync.
- `ui/HighlightedScreen`, with its `HighlightedContent` composable for previews and UI tests. It holds a
  news row (moved unchanged from `NewsScreen`) and an offer row.

`news/ui/list` (`NewsScreen`, `NewsViewModel`, `NewsViewModelTest`) is deleted. Its state rules move to
`HighlightedViewModelTest`. `HomeScreen` shows `HighlightedScreen(onNewsClick, onOfferClick, …)`.

- **Alternative: add the offers to `NewsViewModel`.** That keeps the golden feature's files, but puts
  offers in the news feature, against the one-feature-per-package rule. Rejected. Doc 07 gets a note that
  the app now lists the news through `highlighted`, and its list code stays as the pattern for a list with
  one source.

### D5. Dates and numbers

- `published_date` uses the news `parseApiDate` (moved from `news/domain/NewsFormatting.kt` to
  `util/ApiDates.kt` with `formatDate`, since three features use them).
- `end_date` uses U4's `parseOfferDate` (moved to the same file). An unreadable value is `null` and
  logged: for the current rule, `null` means "no end date".
- The discount is formatted in common code, with a comma decimal separator in both app languages:
  - the percentage keeps up to 2 decimals without trailing zeros (`10%`, `7,69%`, `12,5%`);
  - the price always has 2 decimals and the euro sign after it (`12,50 €`).

  The `%` goes into the argument, so the string resources need no escaping. Strings:
  `offer_discount_x` ("Descuento: %1$s") and `offer_discounted_price_x` ("Precio con descuento: %1$s"),
  both new, and both need a Basque review.

### D6. The offer detail

`features/offers/ui/detail/OfferDetailViewModel(id, OffersRepository)` observes
`offersRepository.observeOffer(id)` and exposes `UiState(loading, offer, notAvailable, messages)`. No
`UiAction`: no link needs a decision, so the description's links open from the screen, like the entity
detail's contact links, and a link no app opens calls `onLinkNotOpened()` (a message). `OfferDetailScreen` has the title `offer` ("Oferta"), and its body follows the
legacy layout:

- title;
- banner (tap → `Routes.EntityGallery(listOf(url), 0)`, reusing U4's full-screen pager);
- the entity's name as a text button (tap → `Routes.EntityDetail(providerId)`);
- "Valid until";
- the discount lines (D5);
- the description.

`HtmlText` moves from `EntityDetailScreen` (private) to `shared/ui/HtmlText.kt`, so both details use the
same link handling. The detail of an offer that is no longer current still opens: lists never show one,
but a notification (U17) could.

### D7. Rows and images

- **Offer row**: the banner or `img_default_offer` (from the legacy `mipmap-xxhdpi/ic_offer_solid.png`),
  the title, the entity's name, and "Valid until" when there is an end date. It has a small "Oferta" label
  (legacy `offer`), so offers stand out from news. The legacy app marked the news rows with a background
  instead; a label is clearer and needs no colour token.
- **Empty text**: the legacy `no_novelties` ("De momento no hay noticias y ofertas.\n¡En breve
  lanzaremos la primera!"), in es and eu.
- The legacy `novelty_image` is reused as the row image's content description.

### D8. Sync, scope and database

- `SyncedContent.Offers` is added. `RefreshAllDataUseCase` calls `offersRepository.syncOffers()` after
  the providers, and its failure is independent. `clearIfScopeChanged()` also deletes the offers.
- Database version 4, with `AutoMigration(from = 3, to = 4), // offers table`. Bump the version before
  the first build with the new entity (doc 02 trap). Pin `4.json`'s hash in `SchemaHistoryTest`.
  `AppDatabaseMigrationTest` covers 3→4 with no change, since the table is new and no data moves.
- Test infrastructure: `OFFERS_JSON` fixture and an `/offers/` path in `respondFixture`.
  `FakeOffersDao`, and `AppGraph` gains the repository.

```mermaid
flowchart LR
    API["nodes/{n}/offers/"] --> RDS[OffersRemoteDS] --> REPO[OffersRepository] --> DAO[(OfferEntity)]
    DAO --> REPO
    REPO -->|offers| HVM[HighlightedViewModel]
    NEWS[NewsRepository] -->|news| HVM
    CLOCK[Clock] --> HVM
    HVM -->|mergeHighlighted| HL[HighlightedScreen]
    REPO -->|observeOffer id| OVM[OfferDetailViewModel] --> OD[OfferDetailScreen]
    ED[EntityDetail offer row] -->|Routes.OfferDetail id| OD
    HL -->|Routes.OfferDetail id| OD
    OD -->|Routes.EntityDetail providerId| ED
```

## Risks / Trade-offs

- **[One more request per sync]** Madrid's offers response is about 310 KB, against about 1.1 MB for the
  providers. → Acceptable: it runs with the rest of the sync, and a failure leaves the stored offers.
- **[Two copies of an offer]** One is embedded in the provider and one is in the offers table. They come
  from the same sync, but either request can fail alone, so the entity detail may list an offer the table
  lacks (or has an older version of). → The detail says "not available"; the next sync fixes it.
- **[Only Spanish descriptions]** Most offers have no Basque text; the API falls back to Spanish, as the
  legacy app did. → Nothing to do in the app.
- **[Removing the golden feature's list]** Doc 07 points at files that no longer exist. → Doc 07 gets a
  note, and its list code stays as the reference pattern.

## Migration Plan

- No legacy preference keys (inventory §5.1 has none for U6).
- Room 3 → 4 by `AutoMigration`, adding the table, covered by `AppDatabaseMigrationTest` and the
  `SchemaHistoryTest` pin. A manual upgrade on the emulator, online, checks that the first sync after the
  upgrade fills the offers.
