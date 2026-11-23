# Design

## Context

See `proposal.md` for the motivation. The state this change builds on:

- **Compose UI today**: `theme/` holds the legacy colours, but the scheme is a Material 3 purple/green with
  a dark variant. Typography is Material 3 with League Gothic only for `headlineSmall` / `titleLarge`, and
  body text uses the system font.
  - **Screens**: Material components (cards, outlined fields, M3 navigation bar, `ModalNavigationDrawer` over
    the whole home screen with one top bar per tab, a bottom-sheet filter panel).
  - **Shared UI** (`shared/ui`): `AppScaffold`, `LoadingIndicator`, `UnknownErrorView`, `HtmlText`,
    `SocialProfilesRow`, `ComingSoonScreen`, `rememberSubmitAction`.
- **Legacy UI** (read-only, `MES_Android/app/src/main/res`), analysed on 2026-11-23 from the XML and from
  screenshots of the legacy debug app (staging server) on the Android 8.1 emulator:

| Resource | Content |
|---|---|
| `values/colors.xml` | `purple #5a366c` (toolbar, accent), `purple_dark #4D2F5C`, `purple_light #B7A0BF`, `purple_extra_light #e4dce6`, `purple_light_design #864EA3`, `green #b6b10a`, `green_dark #989409`, `green_light #DAD40C` (bottom bar), `green_extra_light #f7ffc7`, `orange_mes #FF841D` (drawer header, contact circles), `orange_mes_dark #E8791E`, `grey #807f7f`, `grey_info #f8f7f2` (content background), `transblack_entities #CC000000`, `yellow #F7E32F` |
| `values/dimens.xml` | text 11/13/15/17/20/32 sp; `height_entity_row` 230 dp; `size_novelty_image` 80 dp; `spacing` 8/16 dp |
| `values/styles*.xml` | `TextBase`: SinkinSans 13 sp, black, line spacing +5 dp; `TextTitle`: League Gothic 32 sp; `ButtonMes`: purple pill (radius 25 dp), League Gothic 24 sp, white, min width 200 dp, padding 25×10; `ButtonMes.Green`: green pill, black text; `BtnRRSS`: 50 dp purple circle, white icon; `BtnEntityInfo`: 50 dp orange circle, black icon |
| `font/` | `sinkinsans_regular.otf` (Apache 2.0), `comfortaa_bold.ttf` (SIL OFL 1.1), `league_gothic.ttf` (SIL OFL 1.1) |
| Shapes | `green_gradient` (`#f7ffc7` → `#DAD40C`, top to bottom); `bg_white_corners` (white, 10 dp); `bg_frame_black_corners` (1 dp black stroke, 10 dp); `bg_frame_grey` (1 dp grey stroke); `bg_row_novelty` (5 dp, selected `purple_extra_light`); `bg_arrow_gallery` (oval `#60000000`); `shadow_header` (`#333` → transparent) |
| Icons | PNG mipmaps (`ic_entities`, `ic_novelties`, `ic_member_card`, `ic_search`, `ic_map`, `ic_drawer_user`, `ic_nav_email`, `ic_nav_web`, `ic_web`, `ic_map_marker2`, `ic_persons`, `ic_green_check`, `ic_red_cross`, `ic_remove_filters_thin`, `ic_arrow_gallery_left/right`, `ic_entity_not_found`, `ic_mes_v3_green`, `img_logo`, `bg_logo_mes_green`…) and vectors (`ic_swap`, `ic_language`, `ic_whats_new`, `ic_info`, `ic_phone`) |

## Goals / Non-Goals

**Goals:**

- One set of legacy tokens and components (`theme/` + `shared/ui/legacy`) that every screen uses, so a
  future migrated screen starts from the same parts.
- Each migrated screen laid out like its XML, with the recorded decisions and fixes only.
- A repeatable process for future units: XML analysis, then a side-by-side screenshot comparison.

**Non-Goals:**

- Dark mode, tablet layouts (`values-sw600dp`), the language picker (U16), the map (U5).
- Pixel-perfect identity: Compose and the View system differ in text rendering and ripples. The target is
  the same elements, sizes, colours, fonts and order.

## Decisions

### D1. Tokens and fonts

- `theme/Color.kt`: every legacy colour as a named constant (`MesColors`), plus the fixed contrast variants
  of D9.
- `Theme.kt`: a **light-only** `lightColorScheme`, so `AppTheme` ignores `isSystemInDarkTheme()` (spec
  `visual-style`, "Light theme only"):
  - `primary` purple, `secondary` green, `tertiary` orange;
  - `background` / `surface` `grey_info`;
  - `surfaceVariant` `purple_extra_light`.
- `Typography.kt` (`MesTypography`), with sizes from `dimens.xml`:
  - `bodyMedium` = SinkinSans 13 sp (line height +5 dp);
  - `bodyLarge` = SinkinSans 15 sp;
  - `titleMedium` = SinkinSans 17 sp;
  - `titleLarge` (toolbar) = League Gothic 26 sp;
  - `headlineSmall` = League Gothic 32 sp;
  - `labelLarge` (buttons) = League Gothic 24 sp.
  - A separate `MesFonts.comfortaa` for entity names and news and offer titles.
- The fonts are copied to `composeResources/font/` (`sinkinsans_regular.otf`, `comfortaa_bold.ttf`; League
  Gothic is already there).
- Their licence texts go to `composeResources/files/licenses/` (Apache 2.0 and OFL 1.1 require shipping them).

### D2. Legacy components (`shared/ui/legacy/`)

Each component replaces a legacy style. Screens use them, not raw Material components:

- `MesButton` (purple pill) and `MesButton.Green`, from `ButtonMes`.
- `CircleIconButton(color)` (50 dp, orange or purple), from `BtnEntityInfo` / `BtnRRSS`.
- `MesTitleBand(text)`: the opaque purple band with Comfortaa Bold 22 sp white text, centred, padding 10.
  Always the first item of a detail's column, scrolling with it (spec `visual-style`, "Detail title band").
- `SectionBanner(text)`: the full-width purple band with 17 sp white text, from the entity detail's
  "Ventajas" and "Ofertas" headers.
- `GreenGradientBackground`, `WhiteCard` (10 dp) and `FramedCard` (1 dp black stroke, 10 dp).
- `UnderlinedTextField`: the legacy `EditText` look (filter search), with `BoxedTextField` (login, a grey
  1 dp frame).
- `MesSnackbarHost`: the legacy Toasty look. The background follows a `UserMessage.kind`: success green,
  error red, neutral `grey_toast`. It is rounded, with a white icon and text. `UserMessage` gains `kind`, which
  defaults to `Error` because every message so far reports a problem; the login welcome is `Success`.
- `MesProgress`: the legacy `ProgressMES` (the rotating `ic_mes_v3_green`), replacing `LoadingIndicator`'s
  circular indicator.
- `MesAlertDialog`: Material 3 `AlertDialog` with the legacy AppCompat look:
  - 2 dp corners and a white background;
  - the title in SinkinSans 17 sp;
  - upper-case purple text buttons ("ATRÁS").

### D3. Shell (`features/home`)

- **One toolbar** for the whole home screen, above the drawer (legacy `activity_main`: toolbar, then
  `DrawerLayout`):
  - `HomeScreen` owns a single `MesTopBar`;
  - each tab supplies its title and actions (Entities: search; later the map);
  - when the drawer is open the menu icon becomes a back arrow (legacy `DrawerArrowToggle`).
- **Tabs** drop their own `AppScaffold`. A small `HomeTabSpec(title, actions)` is lifted to `HomeScreen`.
  This changes doc 04's "a tab keeps its own `AppScaffold`" rule.
- **Drawer**: white, `wrap_content` wide (about 280 dp), below the toolbar.
  - The items use the legacy icons (`ic_drawer_user`, `ic_swap`, `ic_nav_email`, `ic_nav_web`,
    `ic_whats_new`), grey section titles and dividers.
  - Then the social profiles row (35 dp icons), and the version centred at the bottom, which no longer
    overlaps the icons (D9).
- **Account header** (`view_header_menu`): orange, padding 10.
  - A 100 dp avatar tinted white, or a circular photo.
  - Logged out: "Ya tengo cuenta" / `MesButton("Entrar")` and "No tengo cuenta" / `MesButton("Registrarse")`.
  - Logged in: the name (17 sp), "Mercado: X" (13 sp) and the guest notice (11 sp), with the right arrow;
    the whole row opens the profile.
  - A small "Cerrar sesión" text link (legacy `btn_logout` style, `background_pressed_common`) stays until
    U9. The username and the "Mi perfil" button go.
- **Bottom bar**: `green_light` background, the legacy PNG icons, the selected label in purple and
  unselected ones in the D9 variant.

### D4. Node selection (`features/nodes`)

- `NodeButton`: the `row_mes_item` look.
  - The `bg_logo_mes_green` blob as background, tinted `grey_unselected` (green when selected).
  - The name in capitals, SinkinSans 20 sp, black (the legacy white failed contrast: D9, user decision).
- **First launch** (`NodeSelectionScreen`): the legacy intro's last page (`fragment_intro_last_item` with
  `view_select_mes`): "Selecciona Mercado Social" (15 sp) and the node buttons, on `grey_info`.
- **From the drawer**: a `MesAlertDialog` (`view_dialog_change_social_market`) with the node buttons, the
  purple warning text and "ATRÁS", shown over the home screen.
  - `Routes.NodeSelection` remains only for the first launch.
  - The drawer item shows the dialog, which calls `NavigationViewModel.onNodeSelected` as today.

### D5. Entities (`features/entities`)

- **Rows** (`row_entity`): 230 dp high.
  - The photo uses `ContentScale.Crop` and fills the row.
  - At the bottom, a `#CC000000` band (min height 78 dp, padding 8): the name in Comfortaa Bold 20 sp white
    (2 lines) and the categories in SinkinSans white (1 line).
  - The semantic-result marker is a white icon at the end. The star (favourites) waits for U10.
- **Empty state**: the `ic_entity_not_found` icon tinted grey, and the text below in grey, 200 dp wide.
- **Filter panel** (`fragment_filter_entities`): a right-hand side panel, a custom `AnimatedVisibility` panel
  below the toolbar and over the bottom bar (a `HomeTabSpec.overlay`), 94 dp from the left edge: the layout's
  30 dp margin plus `DrawerLayout`'s 64 dp minimum drawer margin, as measured on the legacy screenshot. The
  scrim is `DrawerLayout`'s 60 % black, and the toolbar shows a closing back arrow while the panel is open.
  - On white: an `UnderlinedTextField` (17 sp) with the info icon, a divider, the switches, a divider, and
    "Categorías" with checkboxes.
  - At the bottom: `MesButton.Green("Aplicar filtros")` and the `ic_remove_filters_thin` icon button.
  - `rememberSubmitAction` stays on both. This replaces U3's bottom sheet.
- **Entity detail** (`activity_entity_info`), one column on `grey_info`:
  1. `MesTitleBand(name)`.
  2. Gallery 200 dp on white, with the legacy arrows (40 dp `#60000000` circles).
  3. A row: the logo, 100 dp in an orange ring of 3 dp; then the categories (padding 10). The legacy logo
     overlapped the gallery by 50 dp; by the "no overlap" decision it sits below it.
  4. Divider; the short description (italic, 15 sp, centred); the description; "Productos y servicios"
     (bold 15 sp) and the services.
  5. "Contacto" (bold 15 sp, centred): `CircleIconButton`s, orange, with black icons (web, email, phone,
     map); below them the social profiles, purple, with white icons.
  6. The badge row: the purple text (weight 1), then the badge image, 150 dp high.
  7. `SectionBanner("Ventajas para soci@s")`, then the benefit content:
     - the texts;
     - the `ic_green_check` / `ic_red_cross` marks;
     - the code;
     - the benefit link as `MesButton`;
     - for U4's entities text and link, a second sub-heading in bold 15 sp.
  8. `SectionBanner("Ofertas de la entidad")`, then the offer rows (`row_entity_offer`): a 120 dp image on
     white, then the title (bold 15 sp, grey) and the date (13 sp, grey), padding 15.
- **Full-screen gallery**: black, with the legacy arrows.

### D6. Highlighted, news and offers

- **Rows** (`row_novelty`): padding 5, margin 2, corner 5.
  - An 80 dp square image on the left: the default `ic_offer_solid` for offers, `ic_mes_v3_green` for news.
  - The title (bold 15 sp, 2 lines), then the entity (grey) for offers, and the date right-aligned:
    "Válida hasta: …" or "Publicada: …".
  - News rows on `purple_extra_light`. No "Oferta" label, and no short description.
- **News and offer details** (`activity_novelty_detail`): `MesTitleBand(title)`, then the image (full width,
  crop), all on `GreenGradientBackground`.
  - The date (15 sp, centred).
  - For offers, the entity (17 sp, centred), styled as a link (D9).
  - U6's discount lines (15 sp, centred).
  - The description (15 sp, padding 15).
  - News only: the more-info button as `MesButton`.
  - The image opens full screen, as today.

### D7. Login and registration (`features/auth`)

- **Login**: `AppScaffold` with the purple toolbar and back arrow (decision), then on
  `GreenGradientBackground`:
  - the `img_logo`;
  - a `WhiteCard` (padding 20, margin 20) with two `BoxedTextField`s (e-mail; password with an eye toggle,
    as the legacy `TextInputLayout`);
  - `MesButton("Entrar")`;
  - a row with "Recordar\ncontraseña" and "¿No tienes cuenta?\n¡Regístrate!", centred and side by side,
    keeping the legacy line breaks.
  - The reset dialogs use `MesAlertDialog`. `rememberSubmitAction` stays.
- **Registration** (`activity_register_web`): the toolbar, then on `GreenGradientBackground`:
  - "Selecciona tu perfil";
  - two `FramedCard`s (padding 10, margin 10), each with a 30 dp purple icon (`ic_persons`, `ic_entities`)
    and the 17 sp purple label.

### D8. Other screens and states

- `ComingSoonScreen` and the member-card placeholder use the legacy background and `TextBase` style.
- `UnknownErrorView` uses the legacy message style (grey `TextBase` text, as the legacy `tv_error_msg`; no
  icon, since the legacy error views have none, only the entities empty state has `ic_entity_not_found`) and a
  `MesButton` for retry.
- The what's-new dialog uses `MesAlertDialog`.

### D9. Recorded UX and accessibility fixes (made without asking, keeping the look)

| Legacy problem | Fix |
|---|---|
| Unselected bottom-bar labels `#864EA3` on `#DAD40C` (3.69:1) | `#74428E` (4.60:1), still lighter than the selected purple |
| White text on the orange header (2.45:1); yellow guest notice on orange (1.87:1) | Header texts in `purple_dark` `#4D2F5C` (4.57:1); the guest notice in bold `purple_dark` |
| Grey `#807f7f` secondary text on `#f8f7f2` (3.72:1) | `#6F6E6E` (4.74:1) |
| White text on the Toasty success green `#388E3C` (4.12:1) | `ToastSuccess` `#2E7D32` (5.13:1) |
| White node names on the grey and green blobs (2.85:1, 2.26:1) | Black names (7.4:1, 9.3:1), same blobs (user decision) |
| The offer detail's entity name opens the entity but looks like plain text | Purple and underlined |
| The drawer's social icons cut off by the version text | The version below the icons, never over them |
| Sticky translucent title band (scrolled text showing through) | Opaque, first in the column, scrolling with it (user decision) |
| The logo overlapping the gallery | Below the gallery, beside the categories (the "no overlap" decision) |
| No back button on the login screen (no exit on iOS) | The standard toolbar with a back arrow (user decision) |

### D10. Process for future migrations

- `custom-specboot/docs/project-mandatory-steps.md`: every migration change gets two tasks.
  - **"Legacy UI analysis"** (before the UI tasks): the screen's XML, styles, drawables and strings. List the
    elements and their tokens or components, and the UX problems found: minor ones are fixed and recorded;
    important ones go to the user.
  - **"Visual comparison"** (verification): screenshots of the legacy debug app and of the new screen with
    the same data, on the Android 8.1 emulator. Every difference must be a recorded decision or fix.
- `frontend-standards.md`: the parity rule, the legacy components of D2, and "no raw Material component
  where a legacy component exists".
- Doc 04 and doc 06: the single home toolbar (D3) and the `shared/ui/legacy` package.
- A new architecture note, `docs/architecture/09-legacy-ui.md`, maps each legacy style, shape and colour to
  its Compose token or component. It is the table future units read first.
- The `frontend-developer` agent: read doc 09, run the analysis task, and compare screenshots.
- `docs/migration/inventory.md`: a "UI parity" column per unit.

```mermaid
flowchart LR
    XML[Legacy XML + styles + drawables] --> MAP[docs 09: legacy → Compose map]
    MAP --> TOK[theme/: MesColors, MesTypography, light only]
    MAP --> CMP[shared/ui/legacy: MesButton, MesTitleBand, SectionBanner, CircleIconButton, cards, fields, MesSnackbarHost, MesProgress, MesAlertDialog]
    TOK --> SCR[Screens: shell, nodes, entities, highlighted, news, offers, auth]
    CMP --> SCR
    SCR --> CHK[Side-by-side screenshots vs legacy debug app]
```

## Risks / Trade-offs

- **[UI tests find nodes by text and content description]** Layouts change but texts mostly stay. → Update
  the UI tests whose structure changes: the filter panel side drawer, the drawer header without username and
  "Mi perfil", Highlighted without "Oferta", and the news row without the short description.
- **[Single home toolbar]** The tabs' scaffolds and inset handling change (doc 04). → One `HomeTabSpec` per
  tab, and Android 8.1 and 15 inset checks in verification.
- **[Side panel from the right]** Material 3 has no end drawer. → An RTL-wrapped `ModalNavigationDrawer`
  (content set back to LTR), or a custom panel with a scrim. Choose the simpler one in implementation and
  test back and scrim taps.
- **[Font metrics]** SinkinSans is wider than the system font, so long Basque labels may wrap. → Check
  Basque in verification.
- **[iOS]** Not run (no Mac). The PNG icons and fonts are common resources. → Mac follow-up.

## Migration Plan

- No data change. The UI changes ship with the app; nothing to migrate.
- The temporary drawer "Cerrar sesión" link is removed in U9 (an inventory note).
