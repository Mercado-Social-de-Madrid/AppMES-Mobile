# Proposal

## Why

The "Highlighted" tab shows only the news since U1, and the entity detail lists offers that cannot be
opened (U4). Offers are how entities reach members with discounts, so they are the next unit in the
inventory's order (U6, legacy `NoveltiesFragment`, `NoveltyDetailActivity`, `OfferInteractor`).

## What Changes

- **Offers storage**: the sync downloads the node's offers (`nodes/{n}/offers/`, the legacy request) and
  stores them, so the list and the detail work offline. Database version 4, with an `AutoMigration`.
  Offers are cleared with the rest of the content on a node or language change.
- **Highlighted list**: one list merging the node's current offers and its news, newest first by published
  date (legacy `NoveltiesPresenter`).
  - An offer row shows its banner (or the default offer image), title, entity name and "Valid until".
  - A news row is unchanged.
  - Loading, empty and error states cover both kinds of content. The empty text is the legacy "no news and
    offers yet".
- **Current offers only**: an offer is listed when it is active and its end date is today or later, or it
  has none. This is the U4 rule. **Behaviour change**: the legacy list showed every offer the API
  returns; in Madrid 84 of 96 have ended and 5 are inactive.
- **Offer detail** (legacy `NoveltyDetailActivity`, offer part), read from storage:
  - title, banner (tapping it opens it full screen), and the entity's name (tapping it opens the entity
    detail);
  - "Valid until" and the HTML description, with tappable links;
  - **the discount** (percent and/or discounted price, when above 0). **Behaviour change**: the legacy
    detail never showed it, although the API sends it.
- **Entity detail**: tapping one of the entity's offers opens its detail (U4 left them not tappable).

## Capabilities

### New Capabilities

- `offers`: stored offers, the current-offer rule, and the offer detail with its discount and entity link.
- `highlighted`: the "Highlighted" list merging current offers and news, its order, rows and states.

### Modified Capabilities

- `news`: the news list becomes news rows inside the Highlighted list; its list states move to
  `highlighted`.
- `app-shell`: "Tab contents": the Highlighted tab shows the merged list.
- `content-sync`: the sync also downloads and stores the offers.
- `entity-detail`: "Entity offers": an offer opens its detail.

## Non-goals

- **The notification permission** the legacy app requests on this tab (Android 13+). It moves to U17,
  when push notifications exist, so no permission library is added now.
- Opening an offer from a push notification (`offers/{id}`, U17).
- Expired or inactive offers anywhere in the app.
- Showing the offer's begin date: the legacy app never did, and no live offer starts in the future.
- A filter or search on the Highlighted list (the legacy app has none).

## Impact

- **`:shared`**:
  - a new `features/offers` (RemoteDS, DAO, repository, domain rules, offer detail ViewModel and screen);
  - a new `features/highlighted/ui` (list ViewModel and screen) replacing `news/ui/list`;
  - `features/sync` (offers in `RefreshAllDataUseCase` and `SyncedContent`);
  - `features/entities` (offer tap) and `features/home` (tab content);
  - `database` (version 4, `SchemaHistoryTest` pin);
  - routes and navigation;
  - `composeResources` (legacy strings plus new discount texts that need a Basque review).
- **`iosApp`, `androidApp`**: none.
- **Dependencies**: none new.
- **Data compatibility**: no legacy preference keys belong to U6.
- **Docs**: inventory U6 and §6, plan, data model, doc 07 (the golden feature's list now lives in
  Highlighted).
