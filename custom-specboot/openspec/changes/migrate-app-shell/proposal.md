# Proposal

## Why

The KMP app opens straight on the news list and has no place for the units that follow: no bottom bar and
no menu. Unit U1 of `docs/migration/inventory.md` ports the legacy app's shell (`MainActivity` with its
bottom bar and left drawer) so every later unit (entities, offers, member card, login…) has a tab or a
menu item to land on, and so the node's menu links (info page, website, e-mail, social profiles) work.

## What Changes

- New **home screen** (`Routes.Home`) replacing the news list as the start destination: a bottom bar with
  **Member card** (only when the node has `member_card_enabled`), **Entities** (selected by default) and
  **Highlighted**, in the legacy order. Highlighted shows the existing news list; Entities and Member card
  show a placeholder until U3 and U11.
- **Navigation drawer** driven by the selected node:
  - account header with a **Login** button (to the existing login placeholder), only when the node has
    `self_register_allowed`;
  - **"Social Market: <node>"** opening `info_page_url` in the in-app browser, only when the node has one;
  - **Change Social Market** (the existing node selection; back on the home screen on the Entities tab);
  - **Contact**: e-mail (`contact_email`, with the legacy subject) and website (`webpage_link`), each only
    when present;
  - the node's **social profiles** (logo + link);
  - **About the app**: "What's new" (all versions) and the app version.
- **"What's new" on update**: the current version's notes are shown once after an update that has notes,
  as in the legacy app.
- **In-app browser** for web links: Custom Tabs on Android, `SFSafariViewController` on iOS, plugged in as
  Compose's `UriHandler`, so existing `LocalUriHandler` callers (news "more info") use it too.
- **Node fields**: `contact_email`, `webpage_link`, `info_page_url`, `self_register_allowed`,
  `member_card_enabled` and `social_profiles` are read from the API and the legacy `current_node`.
  Social-profile logos are resolved against the media URL (the legacy app loaded the relative path as is).
- **App version** from a new `AppInfo` platform service.
- **Legacy data**: `last_version_changes_seen` is deliberately dropped (removed) by `LegacyDataMigration`.

## Capabilities

### New Capabilities

- `app-shell`: the home screen with its bottom bar, the node-driven navigation drawer and its links,
  "What's new" and the app version.

### Modified Capabilities

- `node-selection`: after selecting a node, on relaunch and after the legacy update, the user lands on the
  home screen (Entities tab) instead of the news list; node selection is opened again from the drawer.

## Non-goals

- Login, session, account header with user data, logout on node change: U7 (the header shows only the
  Login button).
- Sign-up button and registration links: U8.
- Language picker: U16. Entities list, filters drawer: U3. Member card content: U11. Offers in Highlighted:
  U6. App update banner: U18.
- App Links (`/qr` dialog and `/socia/`): moved to U12, which needs the same intent filters, host
  configuration and iOS associated domains.
- The legacy "user guide" and "open source repository" items (hidden and never shown) and the "Where to
  consume" button of the info screen (a Custom Tab cannot host it).
- A separate `nodes/{id}` refresh: the `nodes/` list already returns every field and the sync already
  updates the stored selected node from it.

## Impact

- **Modules**: `:shared` (commonMain, androidMain, iosMain, tests, composeResources); `:androidApp` only if
  the Custom Tabs dependency needs a manifest `queries` entry (it did not); `iosApp`: `mailto` added to
  `LSApplicationQueriesSchemes` in `Info.plist` (found during apply).
- **Code**: new `features/home/`, `shared/ui/`, `util/` (`AppInfo`, in-app `UriHandler`), `features/nodes/`,
  navigation, `LegacyDataMigration`; the news list's "change node" action moves to the drawer.
- **Dependencies**: `androidx.browser` (approved catalog, Android only).
- **Data**: the stored selected node gains fields with defaults, so values stored by Phase 0b still decode.
