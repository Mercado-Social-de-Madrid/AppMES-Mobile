# Proposal

## Why

New users of the legacy app first see a short introduction to the Social Market and the app, ending on the node
choice. The KMP app opens straight on a bare node list. U15 is next in the inventory's order (§4, item 10). It is
the last first-launch difference left before parity.

## What Changes

- **Onboarding pager** (legacy `IntroActivity`, 7 pages), on the legacy green gradient:
  - **Six slides** (`IntroItemFragment`, `intro.xml` es + eu). Each has a white rounded card with a purple title
    and a text, and the slide's image overlapping the card's bottom edge.
  - **The last page** (`IntroLastItemFragment`): "¿Comenzamos?", the node selector and "¡Comenzar!".
  - **Controls**: a green round "next" button, hidden on the last page. The MES logo shows on every slide but the first.
  - **Swiping**: each slide's white card stays in place and cross-fades (`IntroTransformer`).
- **Shown until completed once.** It replaces node selection as the first-launch screen. "¡Comenzar!" with a node
  chosen stores and syncs the node, marks the intro seen and opens the home screen.
- **Choose, then confirm** (legacy): tapping a node highlights it, and "¡Comenzar!" confirms it. With no node
  chosen it shows "Selecciona el mercado al que quieres acceder". A stored node starts highlighted.
- **Legacy flag migrated** (Android): `shared_intro_seen_3 = true` marks the intro as seen, then the key is
  removed.
- **Intro seen but no node stored** (an unreadable legacy node): only the last page is shown.
- **Deliberate differences** (minor fixes, recorded in the design):
  - Back goes to the previous page, and on the first slide it leaves the app. The legacy intro ignored back.
  - Pre-selecting the stored node works. In the legacy app it lost a race with the list's loading.
  - The selector keeps its current error, retry and empty states.
  - First-launch node selection moves from `grey_info` to the green gradient of `activity_intro`.

## Capabilities

### New Capabilities

- `onboarding`: the first-launch introduction. It covers its pages, layout and navigation (next, swipe, back),
  the "seen once" rule and its legacy migration, and its texts and accessibility.

### Modified Capabilities

- `node-selection`: "Node selection on first launch" (the list becomes the onboarding's last page) and "Selecting
  a node" (on first launch a tap highlights and "¡Comenzar!" confirms). The drawer dialog is unchanged.

## Non-goals

- The language picker (U16) and the app update notice (U18).
- Reopening the intro from a menu (the legacy app had none).
- Tablet layouts, landscape (the legacy intro was portrait only) and dark mode.
- Changes to the drawer's "Change Social Market" dialog.

## Impact

- **`:shared`**:
  - A new `features/onboarding` (local flag, pager screen with Foundation `HorizontalPager`, entries).
  - `features/nodes/ui`: the shared last page and a pending choice in `NodeSelectionViewModel`.
  - `shared/navigation`: `Routes.Onboarding`, the start route and the deep-link base.
  - `migration/LegacyDataMigration`.
  - `composeResources`: 17 legacy strings (es + eu) and 7 images.
- **No new library**, and no Room or API change.
- **`:androidApp`** and **`iosApp`**: no change.
