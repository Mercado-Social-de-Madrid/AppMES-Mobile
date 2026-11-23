# Proposal

## Why

The screens migrated so far (U0–U8) use plain Material 3 components and look nothing like the legacy app,
which the KMP app replaces in one release at parity. Users must find the same UI. From now on, every
migrated screen replicates the legacy XML layouts. Legacy UX problems are brought to the user, or fixed when
they are minor.

## What Changes

- **Look and feel** (legacy `values/` and `font/`):
  - the fonts: SinkinSans for body text, Comfortaa Bold for titles, League Gothic for the toolbar and buttons;
  - the colours, and the off-white content background (`#f8f7f2`);
  - the legacy icons (mipmaps and vectors), pill buttons, gradients and framed cards;
  - coloured messages like the legacy "Toasty";
  - **light theme only** (a dark version comes later).
- **Shell**:
  - one purple toolbar, with the drawer opening below it;
  - the orange account header as the legacy one: no username, and the whole header opens the profile. A
    temporary "Cerrar sesión" link stays until U9 brings the profile's logout button;
  - the legacy drawer icons, and the version at the bottom;
  - the yellow-green bottom bar with the legacy icons.
- **Screens rebuilt from their XML**:
  - entities rows (full-width photo with a dark band), and the filter as a right-hand side panel;
  - the entity detail as a plain column: an opaque purple title band, the gallery, logo and categories, orange
    and purple circle buttons, and purple section banners;
  - Highlighted rows (an image on the left; news rows on light purple, with no short description and no
    "Oferta" label);
  - the news and offer details (title band, image, green gradient);
  - login (the standard scaffold with a back arrow, the legacy card, and a show-password eye) and the
    registration cards;
  - node selection with the legacy blob buttons, and the node change as a dialog with the logout warning.
- **Minor UX and accessibility fixes** that keep the look, each recorded in the design: low-contrast labels,
  the offer detail's entity link affordance, and the drawer's overlapping icons.
- **Process**: a legacy-UI analysis task and a side-by-side screenshot check become mandatory steps for every
  future migration.

## Capabilities

### New Capabilities

- `visual-style`: the app-wide legacy look (theme, fonts, colours, shared components, light only) and the
  rule for UX fixes.

### Modified Capabilities

- `app-shell`: "Navigation drawer", "Account header" and "Change the Social Market from the drawer" (a
  dialog).
- `node-selection`: "Changing the node" (the dialog and its warning).
- `entities-list`: "Filter panel" (a right-hand side panel).
- `news`: "News list" (the legacy row).
- `highlighted`: "Offer row" (the legacy row, no label).
- `session`: "Login" (scaffold with back arrow, show-password eye).

## Non-goals

- Dark mode, the language picker (U16) and the map (U5).
- Behaviour changes beyond the presentation listed above.

## Impact

- **`:shared`**: `theme/`, `shared/ui` (new legacy components), every migrated screen, and `composeResources`
  (the fonts, icons and images copied from the legacy app).
- **Docs**: frontend standards, project mandatory steps, the `frontend-developer` agent, and an architecture
  note mapping the legacy styles to Compose.
- **Fonts**: SinkinSans (Apache 2.0), Comfortaa and League Gothic (SIL OFL 1.1), bundled with their licence
  notices.
