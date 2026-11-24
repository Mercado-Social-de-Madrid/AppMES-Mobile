# Design

## Context

See `proposal.md` for the motivation, and `specs/onboarding/spec.md` and `specs/node-selection/spec.md` for the
behaviour. The state this change builds on, read during planning (2026-11-24):

- **Legacy** (`ui/intro/*`, `MainActivity`, `App`, `views/SelectMESView`, read-only):
  - **Start:** `MainActivity.onCreate` starts `IntroActivity` for a result while `shared_intro_seen_3` is not
    `true`. On its result it refreshes the drawer and the data.
  - **Node:** `App` always has a node (it defaults to Madrid from `assets/data/node_mad.json`). So in practice the
    intro is the only first-launch node choice.
  - **Back:** `IntroActivity` ignores back (`onBackPressed` is empty).
  - **Pages:** `IntroPagerAdapter` has 7 pages: `IntroItemFragment(0…5)` and then `IntroLastItemFragment`.
  - **Controls** (`activity_intro`): a `RelativeLayout` on `green_gradient` (`#F7FFC7` → `#DAD40C`, top to
    bottom).
    - The pager fills it.
    - The logo is `img_logo`, 60 dp high, 60 dp from the top. It is hidden on page 0 and page 6.
    - The "next" button (`btn_intro_next`) is a 40 dp oval: `green`, `green_dark` when pressed. It holds
      `ic_arrow_right` tinted `purple`, with 8 dp padding, sits 60 dp from the bottom and is described as
      `next_intro_screen`. It is `INVISIBLE` on page 6, so its space is kept.
  - **Slide** (`fragment_intro_item`): centred vertically.
    - The `view_white_bg` card is 200 dp wide, white, with a 150 dp corner radius and 30 dp padding.
    - Inside it: the title (`TextBase`, 17 sp, purple, centred), then the text 30 dp below (15 sp, black,
      centred).
    - The image `ic_intro_N` is 160 dp high (`adjustViewBounds`), placed below the card with a −40 dp margin,
      so it overlaps the card's bottom and is drawn on top of it. `contentDescription` is `@null`.
  - **Transformer** (`IntroTransformer`): only `view_white_bg` is transformed. For the page at `position` p
    (−1…1), the card gets `translationX = width × −p` and `alpha = 1 − |p|`. The card stays still and
    cross-fades, while the image slides with its page.
  - **Last page** (`fragment_intro_last_item`): a vertical centred column with 40 dp side padding:
    - "¿Comenzamos?" (`TextBase.Purple`, 17 sp);
    - `SelectMESView`: "Selecciona Mercado Social" (15 sp), a progress bar, an error text and the node list
      (`row_mes_item` blobs);
    - "¡Comenzar!" (`ButtonMes`), 10 dp below.

    A tap on a node only highlights it. "¡Comenzar!" stores the node, writes `shared_intro_seen_3 = true` and
    finishes. With nothing highlighted it shows a plain `Toast` (`select_market`, long).
    `selectNode(currentNode)` runs before the async node list arrives, so it never highlights anything.
  - The page also clears the legacy entities and categories caches and sets `newLaunch`, which makes the
    entities screen reload. Their KMP equivalent is the sync that a node choice starts.
  - **Images:** `ic_intro_0…5` exist only in `mipmap-hdpi` (205 × 205 px, which is about 137 dp, drawn at
    160 dp). `ic_arrow_right` exists only in `mipmap-xhdpi` (48 px = 24 dp).
  - **Strings:** `intro.xml` es + eu (`title_intro_0…5`, `text_intro_0…5`). In `strings.xml`: `start`,
    `go_to_entities_list`, `select_market`, `logo_mes` and `next_intro_screen`, all with Basque translations.
- **KMP**:
  - **Start route:** `NavigationViewModel.startRoute` is `NodeSelection` with no node stored, and `Home`
    otherwise. The start sync only runs for `Home`. `onNodeSelected` runs `ChangeNodeUseCase` in the
    navigation scope: a different node logs out, then the sync runs.
  - **First-launch screen:** `NodeSelectionScreen` is the legacy last page without its title and button, on
    `grey_info`. A tap selects the node and goes home at once (`ui-legacy-parity` D4).
  - **Drawer:** `ChangeNodeDialog` reuses `SelectMesView` and selects on tap. This matches the legacy
    `DialogSelectMES` and stays as it is.
  - **Node ViewModel:** `NodeSelectionViewModel.UiState.selectedNodeId` is the stored node.
  - **Deep links:** `parseDeepLink(url, publicUrl, hasNode)` uses `NodeSelection` or `Home` as the base.
  - **Legacy migration:** `LegacyDataMigration` (Android, run in `MesApp` before any screen) leaves
    `shared_intro_seen_3` for U15, and its tests assert that.
  - **Building blocks:** the precedent for a device flag is `MemberCardLocalDS` (Settings, read by the
    ViewModel). Messages are a `UserMessage` queue shown by `MesSnackbarHost`. The available legacy components
    are `MesButton`, `greenGradientBackground`, `StatusBarStrip`, `NodeButton` and `MesProgress`, plus
    `AppBackHandler` (expect/actual).
  - **Resources:** `img_logo` is already in `composeResources` as `img_logo_mes`. None of the intro strings or images are.
  - **Typography:** `titleMedium` = SinkinSans 17 sp (`text_large`), `bodyLarge` = 15 sp (`text_medium`) and
    `labelLarge` = League Gothic 24 sp (`ButtonMes`).

## Goals / Non-Goals

**Goals:**

- The legacy intro's look and flow, with the recorded fixes only.
- One last page, "¿Comenzamos?" + selector + "¡Comenzar!", shared by the onboarding and by the
  intro-seen-but-no-node case.
- Legacy users who completed the intro never see it again.

**Non-Goals:**

- A ViewModel for the pager. The current page is screen state, kept with `rememberPagerState`.
- Re-showing the intro on a version bump (the legacy `_3` suffix did that once). That would be a new key, if
  ever needed.

## Decisions

### D1. Feature layout: `features/onboarding`

- `data/OnboardingLocalDS(settings: ObservableSettings)`: `isCompleted()` and `setCompleted()` on the key
  `onboarding_completed`, as `MemberCardLocalDS` does. Registered under Koin `// --- onboarding ---`.
- `ui/OnboardingScreen(onCompleted: (Node) -> Unit)`: holds the `PagerState` and the last page's
  `NodeSelectionViewModel` (`koinViewModel()`).
  - `OnboardingContent(...)` is stateless and is what the UI tests drive.
- `ui/navigation.kt`: `onboardingEntries(backStack, onCompleted)`, which provides `entry<Routes.Onboarding>`.
  It calls `onCompleted(node)` and then `backStack.replaceAll(listOf(Routes.Home))`.
- No `domain/` folder: there is no rule beyond a flag (golden feature: domain only when it holds logic).

### D2. Start route and completion (`shared/navigation`)

```mermaid
flowchart TD
    S[App start] --> M[LegacyDataMigration<br/>Android only]
    M --> Q1{onboarding completed?}
    Q1 -- no --> O[Routes.Onboarding<br/>7 pages]
    Q1 -- yes --> Q2{node stored?}
    Q2 -- no --> N[Routes.NodeSelection<br/>last page alone]
    Q2 -- yes --> H[Routes.Home + start sync]
    O -- "¡Comenzar! with node" --> C[onIntroDone: setCompleted + ChangeNodeUseCase]
    N -- "¡Comenzar! with node" --> C2[onNodeSelected: ChangeNodeUseCase]
    C --> H2[replaceAll Home]
    C2 --> H2
```

- `startRoute` becomes `Onboarding` / `NodeSelection` / `Home`, in that order. The start sync still runs only
  for `Home`.
- `NavigationViewModel.onIntroDone(node)`: `onboardingLocalDS.setCompleted()` first (synchronous, so a kill
  during the sync does not show the intro again), then the existing `changeNode(node)` in the navigation scope.
  - Reselecting the stored node keeps the session and syncs, which replaces the legacy
    `clearContentCache` / `newLaunch` / `refreshData`.
- The deep-link base follows the same rule. `parseDeepLink(url, publicUrl, base: Routes)` takes the base from a
  `NavigationViewModel.baseRoute()` that is evaluated when the link arrives.
  - A member-card link on a fresh install opens the check dialog over the onboarding, which is today's
    behaviour over node selection.
- `Routes.Onboarding` is a `data object`, registered in `navSavedStateConfiguration`.

### D3. Choose, then confirm (`NodeSelectionViewModel`)

- **State:**
  - A private `_pending: MutableStateFlow<Long?>`.
  - `UiState.selectedNodeId = pending ?: stored`, so a stored node starts highlighted.
  - `UiState.messages: List<UserMessage>`.
- **Events:**
  - `onNodeTapped(node)` sets the pending node.
  - `onStartClick()`: with no highlighted node visible in the list, it queues
    `UserMessage(select_market, kind = Neutral)`, because the legacy plain toast is information. Otherwise it
    sets `action = UiAction.Confirmed(node)`.
  - `onMessageShown(id)` and `onActionDone(handled)` (compare-and-clear) follow the doc 04 pattern.
- **Drawer dialog:** `ChangeNodeDialog` keeps calling its `onNodeSelected` on tap. It ignores `pending`, the
  messages and the action. It already uses its own ViewModel instance, scoped to the home entry.
- **Alternative rejected:** keeping the tap that selects at once, as now. That breaks parity: the legacy
  intro's tap only highlights, and "¡Comenzar!" would have no role.

### D4. The last page, shared (`features/nodes/ui`)

- **`IntroStartPage(state, onNodeTapped, onStartClick, onRetry, modifier)`:** a vertically scrollable centred
  column with 40 dp side padding:
  - "¿Comenzamos?" (`titleMedium`, `Purple`);
  - `SelectMesView` (unchanged; its `onNodeClick` becomes `onNodeTapped`);
  - `MesButton("¡Comenzar!")` 10 dp below.
- **`NodeSelectionScreen`:** becomes `greenGradientBackground` + `StatusBarStrip` + `IntroStartPage` +
  `MesSnackbarHost`, and consumes `UiAction.Confirmed` in a `LaunchedEffect`. Its `grey_info` was a
  `ui-legacy-parity` slip: `activity_intro` is on `green_gradient`.
- **Onboarding:** the onboarding's page 6 is the same `IntroStartPage`. Both screens show the messages with
  `MesSnackbarHost` + `showMesSnackbar`.

### D5. The pager (`OnboardingContent`)

- **Layout:** a `Box` on `greenGradientBackground`, with `StatusBarStrip` on top, as `NodeSelectionScreen`. The
  status bar of the legacy intro on Android < 15 is the theme's purple dark one.
  - `HorizontalPager(pageCount = 7, beyondViewportPageCount = 1)` fills the box.
  - Overlaid: the logo (`img_logo_mes`, 60 dp high, top 60 dp, described as `logo_mes`), shown when
    `currentPage in 1..5` (hidden only on the first slide and the last page, legacy `onPageSelected`).
  - Overlaid: the next button (40 dp `CircleShape`, `Green` / `GreenDark` pressed, `ic_intro_next` tinted
    `Purple`, 8 dp padding, bottom 60 dp, `Role.Button`, label `next_intro_screen`).
    - It calls `animateScrollToPage(currentPage + 1)`.
    - On page 6 it is not composed at all: it is an overlay of the pager, so its space never affected the
      layout (the legacy `INVISIBLE` mattered only in its `RelativeLayout`).
- **Slide** `IntroSlidePage(slide)`: a centred column, 10 dp from the top.
  - A 200 dp `Column` with `RoundedCornerShape(150.dp)`, white and 30 dp padding, holding the title
    (`titleMedium`, `Purple`, centred) and then the text 30 dp lower (`bodyLarge`, black, centred).
  - Then the `Image(ic_intro_N, contentDescription = null)`, 160 dp high, drawn 40 dp up over the card
    (`offset(y = −40.dp)` after the card, so it is on top).
- **Transformer:** the card's `graphicsLayer`, with `offset = (pagerState.currentPage − index) +
  pagerState.currentPageOffsetFraction`:
  - `translationX = offset × pageWidthPx`, where the page width comes from the pager's `onSizeChanged`, not the
    card's own width;
  - `alpha = 1 − |offset|`, clamped to 0…1.

  This is the legacy formula with Compose's opposite sign for the offset. Only the cards are transformed.
- **Back:** `AppBackHandler(enabled = currentPage > 0) { animateScrollToPage(currentPage − 1) }`. On page 0 the
  handler is off, so Navigation 3 pops the only entry and the app is left. The flag stays unset, so the next
  launch shows the intro again.
  - **Recorded fix:** the legacy intro trapped back.
  - On iOS there is no back key; the swipe moves the pages.
- **Rejected:** a `Routes` entry per page. The legacy app is one swipeable screen, and per-page routes would
  break the cross-fade.

### D6. Legacy flag (`LegacyDataMigration`)

- `LEGACY_INTRO_SEEN = "net.mercadosocial.moneda.shared_intro_seen_3"`, migrated as the member-card flag:
  - when the key exists: `true` → `onboardingLocalDS.setCompleted()`;
  - a non-boolean value is logged and dropped (`ClassCastException`);
  - the key is always removed.
- `OnboardingLocalDS` joins the constructor, and `di.android.kt` passes it in.
- Earlier legacy keys (`shared_intro_seen`, `_2`) are not in the current legacy source and are left alone
  (unknown, harmless).

### D7. Resources

- **Strings:** `title_intro_0…5`, `text_intro_0…5`, `intro_start` (legacy `start`; renamed because `start` is
  too generic for one shared namespace), `go_to_entities_list`, `select_market`, `logo_mes` and
  `next_intro_screen`. All 17 are copied verbatim from the legacy es and eu files.
- **Images:** `ic_intro_0…5.png` → `drawable-hdpi/` and `ic_arrow_right.png` → `drawable-xhdpi/ic_intro_next.png`
  (renamed by role, doc 09), at the legacy densities. The logo is the existing `img_logo_mes`. Every PNG gets an
  explicit dp size, because Compose draws an unsized raster at its pixel size (doc 09): the slide image is 160 dp
  high with its aspect ratio, the arrow 24 dp and the logo 60 dp high. There is no source for sharper copies.

### D8. Fixes recorded in doc 09

| Legacy | New | Why |
|---|---|---|
| Back ignored during the intro | Previous page; leaves the app on page 0 | A trapped back key (minor) |
| `selectNode(currentNode)` before the list loads | The stored node is highlighted | Intended behaviour that never ran |
| `SelectMESView` error is a bare text, with no retry and no empty state | The current `UnknownErrorView` with retry, and `nodes_empty` | Already the app's selector (U1) |
| Toast `select_market` | Neutral `MesSnackbar` | The app's legacy message style (spec `visual-style`) |
| First-launch node page on `grey_info` (U1/D4) | `green_gradient` | Matches `activity_intro` |

## Risks / Trade-offs

- **Upscaled images:** the `ic_intro` images are hdpi only and are scaled up on xxhdpi phones (the Redmi Note
  8T is 440 dpi). They are as soft as in the legacy app. This is accepted, because there are no sources.
- **Transformer fidelity:** the Compose pager's fling and snap differ slightly from `ViewPager`. The comparison
  checks the cross-fade's look at rest and mid-swipe, not the timing.
- **Card width in Basque:** Basque texts are longer ("Gizarte Merkatuaren erakundeak eta haien eskaintzak
  aurkitzea") and wrap to more lines in the 200 dp card. The card grows in height as in the legacy app. Check on
  the device that the image overlap still reads well.
- **First-launch verification needs a clean app state:** checking the intro on the phone needs
  `pm clear net.mercadosocial.moneda`, which also clears the session and the node, and the same for the legacy
  debug app. The device rule requires asking the user first.
  - The fallback is a debug-only reset, which is not planned: the UI tests cover the content, and a clean state
    is only needed for the flow checks.
- **Back on page 0:** leaving the app instead of trapping back is a behaviour change. It is recorded as a minor
  fix, and the user can still ask for the legacy trap.
- **No auth path:** the onboarding uses only public endpoints (`nodes/` and the sync), so the renewed test
  credentials are not needed. Reselecting the stored node keeps any session (`ChangeNodeUseCase`).
