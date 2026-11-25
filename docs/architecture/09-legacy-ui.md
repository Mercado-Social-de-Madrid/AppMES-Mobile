# 09 — Legacy UI parity

Every migrated screen replicates the legacy XML layout (`MES_Android/app/src/main/res`). This document maps the
legacy styles to the Compose tokens and components that replace them, records the layout notes of the screens
migrated so far, and lists the UX fixes made on top of the legacy look. It comes from the change
`ui-legacy-parity`; the binding requirements are in the `visual-style` spec.

Rules:

- **Read the XML first.** Before writing a screen, read its layout, the styles, dimens, drawables and strings it
  uses, and capture the legacy screen (see "Capturing the legacy app"). The Compose screen copies the structure,
  sizes, colours and fonts.
- **Use the legacy components** in `shared/ui/legacy/` and the `MesColors` / `MesFonts` tokens. A raw Material
  component is only used where no legacy component exists, styled with the tokens.
- **UX problems:** a minor UX or accessibility problem is fixed without asking, keeping the look, and recorded in
  the table at the end. An important one (it changes the layout, the navigation or the behaviour) goes to the
  user before it is fixed.
- **Light only.** The legacy app has no dark theme; `AppTheme` ignores the system's dark mode.

## Tokens

### Colours (`theme/Color.kt`, `MesColors`)

| Legacy (`colors.xml`) | Value | Token | Used for |
|---|---|---|---|
| `purple` / `colorAccent` / `toolbar` | `#5A366C` | `Purple` (`primary`) | toolbar, pills, banners, links, title band |
| `purple_dark` / `colorPrimaryDark` | `#4D2F5C` | `PurpleDark` | text on orange (D9) |
| `purple_light` | `#B7A0BF` | `PurpleLight` | |
| `purple_extra_light` | `#E4DCE6` | `PurpleExtraLight` (`surfaceVariant`) | news rows |
| `purple_light_design` | `#864EA3` | `PurpleLightDesign` | replaced by `TabUnselectedReadable` (D9) |
| `green` / `colorPrimary` | `#B6B10A` | `Green` (`secondary`) | green pill, selected node |
| `green_dark` | `#989409` | `GreenDark` | |
| `green_light` | `#DAD40C` | `GreenLight` | bottom bar, gradient end |
| `green_extra_light` | `#F7FFC7` | `GreenExtraLight` | gradient start |
| `orange_mes` | `#FF841D` | `OrangeMes` (`tertiary`) | drawer header, contact circles, logo ring |
| `orange_mes_dark` | `#E8791E` | `OrangeMesDark` | (palette; unused so far) |
| `grey` | `#807F7F` | `Grey` | icons only; text uses `GreyReadable` (D9) |
| `grey_unselected` | `#999999` | `GreyUnselected` | unselected node blob |
| `grey_disabled` | `#7DABABAB` | `GreyDisabled` | disabled pill |
| separator / dividers | `#CACACA` | `Separator` (`outlineVariant`) | dividers |
| `grey_info` | `#F8F7F2` | `GreyInfo` (`background`, `surface`) | content background |
| `transblack_entities` | `#CC000000` | `TransBlackEntities` | band over entity photos |
| `black_semitransp` | `#60000000` | `BlackSemitransp` | gallery arrows |
| `yellow`, `red`, `red_dark` | | `Yellow`, `Red`, `RedDark` (`error`) | |
| Toasty success / error / info | | `ToastSuccess`, `ToastError`, `GreyToast` | `MesSnackbarHost` |

### Text (`theme/Typography.kt`, `MesFonts`)

| Legacy | Compose |
|---|---|
| `TextBase` (SinkinSans 13 sp, +5 dp line spacing) | `bodyMedium` |
| `text_small` 11 sp | `bodySmall` |
| `text_medium` 15 sp | `bodyLarge` |
| `text_large` 17 sp | `titleMedium` |
| `text_extra_large` 20 sp | `bodyLarge.copy(fontSize = 20.sp)` |
| `TextTitle` (League Gothic 32 sp): toolbar title | `titleLarge` (Material's top-bar role), `headlineSmall` |
| `ButtonMes` text (League Gothic 24 sp) | `labelLarge` |
| `@font/comfortaa_bold` (names, title band) | `MesFonts.comfortaa` |
| `NavigationView`, `BottomNavigationView`, `SwitchCompat`, `CheckBox` labels (system font; 14 sp for the switch and checkbox) | `FontFamily.Default`, set explicitly |
| Plain `EditText` with no style (filter search, `text_large`) | `FontFamily.Default` 17 sp (`UnderlinedTextField`) |

**Line height.** SinkinSans' natural line height is 1.0 em (hhea 810 / -190), so a legacy `TextBase` line is the
font size plus its 5 dp `lineSpacingExtra`: the SinkinSans styles use `lineHeight = size + 5`. Android also pads the
first and last lines to the glyph box (`includeFontPadding`), so the styles keep the full line
(`LineHeightStyle.Trim.None`): Compose's default trim made every legacy text block about 5 dp shorter. Each block
is within 3 dp of the legacy one. `labelLarge` (buttons) is 24 sp in a 32 dp line, so `MesButton` is 52 dp high as
`ButtonMes`.

Fonts are in `composeResources/font/`; their licences (Apache 2.0, SIL OFL 1.1) and copyright lines are in
`composeResources/files/licenses/`.

### Shapes, buttons and other styles → components (`shared/ui/legacy/`)

| Legacy | Component |
|---|---|
| `ButtonMes` (purple pill, radius 25, min width 200, padding 25 × 10, AppCompat's 2 dp elevation, 6 dp pressed) / `ButtonMes.Green` / `app:backgroundTint` | `MesButton(green = …, containerColor = …)` (the profile's `RedDark` "Eliminar cuenta") |
| `ButtonMes.Green` over `bg_button_purple_outline` (no fill, 2 dp purple outline, black text, no shadow) | `MesOutlinedButton` (the profile's "Cerrar sesión") |
| `BtnEntityInfo` (50 dp orange circle, black icon) / `BtnRRSS` (purple, white icon) | `CircleIconButton` |
| `tv_entity_name` / `tv_novelty_title` (Comfortaa Bold 22 sp on a band) | `MesTitleBand` (opaque purple, first in the column) |
| Purple section header (17 sp white, padding 12, start margin 20) | `SectionBanner` |
| `green_gradient` | `Modifier.greenGradientBackground()` |
| `bg_white_corners` | `WhiteCard` |
| `bg_frame_black_corners` | `FramedCard` |
| `EditText` with the accent underline | `UnderlinedTextField` |
| `EditTextAuth` (`bg_frame_grey`, 10 dp padding, 15 sp) + `TextInputLayout` password toggle | `BoxedTextField(isPassword = true)`: 42 dp high (48 with the eye), not Material's 56 dp field |
| `SwitchCompat` | `LegacySwitch` (display only; the row is the toggle) |
| `ProgressMES` (turning `ic_mes_v3_green`) | `MesProgress` (`LoadingIndicator` uses it) |
| AppCompat `AlertDialog` (upper-case purple buttons; the screen width less 26 dp each side) | `MesAlertDialog` (same width; not capped in landscape, which was not checked), `MesDialogButton` |
| The same dialog, as a back-stack entry (Navigation 3 `DialogSceneStrategy`, whose scene already is a dialog window) | `MesDialogPanel` (same look, no window of its own; an optional icon before the title, as `setIcon`; an optional `neutralButton` at the start of the row, as `setNeutralButton`, laid out `SpaceBetween` so a long end label stays on one line in the wider app font, U17) |
| `toolbar.xml` | `MesTopBar` (`TopBarNavigation`); `AppScaffold` uses the same colours and title style. Both 56 dp high (`LegacyToolbarHeight`, not Material's 64), the title 16 dp further in after a navigation icon (72 dp, `contentInsetStartWithNavigation`) |
| `colorPrimaryDark` status bar | `StatusBarStrip` (drawn above every toolbar and on toolbar-less screens; `MainActivity` sets white status-bar icons and a black navigation bar) |
| `row_mes_item` (`bg_logo_mes_green` blob: the text plus 10 dp, at least the nine-patch's 145 × 48 dp) | `NodeButton` |
| Toasty | `UserMessage.kind` + `MesSnackbarHost` |
| `SimpleAppUpdateView` (`view_update_app` of `com.triskelapps:simpleappupdate`: `TextBase.Purple` message on `green_light`, bold caps black action, black `ic_close`) | `AppUpdateBannerContent` (`features/appupdate/ui`): the 50 dp legacy row with 48 dp targets (a `TextButton` with 5 dp padding, an `IconButton`), a polite live region (U18) |
| Google Maps' default info window (title only) | `MarkerBubble` (`features/entities/ui/EntitiesMapView.kt`): white, 2 dp corners and elevation, a 12 × 6 dp tail, the name in the system font bold 15 sp black, a button |

### Icons

Legacy PNGs are copied from the highest density present into `drawable-<density>/` (language variants such as
`mipmap-eu-xhdpi` into `drawable-eu-xhdpi/`); vectors into `drawable/` (write `@android:color/…` as hex: the Compose
parser does not resolve it). **Give every PNG an explicit dp size** (legacy px ÷ density factor): Compose Resources
draws an unsized raster image at its pixel size, so it comes out too small on dense screens. Files are renamed by
role:

| Legacy | Resource |
|---|---|
| `ic_entities`, `ic_novelties`, `ic_member_card` | `ic_tab_entities`, `ic_tab_highlighted`, `ic_tab_member_card` |
| `ic_search` | `ic_toolbar_search` |
| `ic_map`, `ic_list`, `ic_marker_mes` | `ic_toolbar_map`, `ic_toolbar_list`, `ic_map_marker` |
| `ic_drawer_user`, `ic_swap`, `ic_language`, `ic_nav_email`, `ic_nav_web`, `ic_whats_new` | `ic_drawer_social_market`, `ic_legacy_swap`, `ic_legacy_language`, `ic_drawer_email`, `ic_drawer_web`, `ic_legacy_whats_new` |
| `ic_avatar_2` | `img_drawer_avatar` |
| `ic_web`, `ic_phone`, `ic_map_marker2` | `ic_contact_web`, `ic_legacy_phone`, `ic_contact_map` |
| `ic_green_check`, `ic_red_cross` | `ic_benefit_yes`, `ic_benefit_no` |
| `ic_arrow_gallery_left/right` | `ic_gallery_left/right` |
| `ic_info`, `ic_remove_filters_thin` | `ic_legacy_info`, `ic_remove_filter` |
| `ic_entity_not_found`, `ic_offer_solid`, `ic_mes_v3_green`, `img_logo`, `ic_persons` | `ic_entity_not_found`, `img_offer_solid`, `img_mes_progress`, `img_logo_mes`, `ic_register_person` |
| `bg_logo_mes_green.9.png` | `bg_node_blob` (nine-patch border removed) |
| `ic_arrow_right` (the intro's next button) | `ic_intro_next` |
| `ic_intro_0…5` (hdpi only) | `ic_intro_0…5` |

## Screens

**Shell** (`activity_main`, `HomeScreen` / `HomeLayout`). One `MesTopBar` on top; below it the drawer, which
covers the tabs and the bottom bar. The menu icon turns into a back arrow while the drawer (or a tab panel) is
open. Tabs have no toolbar: their title and actions are a `HomeTabSpec`, and a panel such as the entities
filter is its `overlay`.

**Drawer** (`view_header_menu`, `navigation_drawer`). A 280 dp square white sheet (`NavigationView`'s maximum width). The orange header: the 100 dp
white avatar; logged out, "Ya tengo cuenta" / Entrar and "No tengo cuenta" / Registrarse pills; logged in, the
name, "Mercado: X", the guest notice and an arrow, and the whole header opens the profile (logout is there since U9). The menu on `#FAFAFA` with 54 % black icons and system-font labels, grey section
titles under dividers; the social profiles; the bare version pinned at the bottom, outside the scrolling part.

**Language dialog** (`MainActivity.showChangeLanguagePicker`, AppCompat `select_dialog_singlechoice_material`, U16).
`LanguageDialog` (`features/home/ui`): a `Dialog` with a white 2 dp-corner surface, the screen width less 26 dp each side, no
title and no buttons, 8 dp above and below the list. Each row is 48 dp: a Material 3 radio (`Purple` checked or not) 24 dp
in, then 24 dp, then the name in the system font 18 sp `#212121`. "Castellano" and "Euskara" are the same in both
languages. Measured on the Android 11 phone, the edges match to the pixel. The drawer item "Cambiar idioma" follows
"Cambiar Mercado Social". After a change, Android recreates the activity: the screen, the tab and the session are kept.
iOS rebuilds the UI on the home screen and returns to "Entidades" (`migrate-language-picker` design D5).

**Update banner** (`activity_main`'s `SimpleAppUpdateView`, U18). Inside the drawer's content, above the tab and the
bottom bar, so the open drawer covers it: `HomeLayout`'s `updateBanner` slot. `GreenLight`, 5 dp in from the start; the
message (`bodyMedium` `Purple`, 10 dp from the top and bottom as the legacy padding) takes the free width and wraps; then
"ACTUALIZAR" (system font 14 sp bold black, 5 dp padding) and, 23 dp after the text, the 24 dp black close icon. 50 dp
high, as the legacy row (10 + 30 + 10). Downloaded (Android flexible update): "Actualización descargada" / "REINICIAR".
Measured on the Android 11 phone: the row is 50 dp, the Basque texts fit on one line.

**Bottom bar** (`BottomNavigationView`). A plain 56 dp row on `GreenLight`, no indicator: purple selected (14 sp
bold), `TabUnselectedReadable` unselected (12 sp); the member-card icon always purple.

**Onboarding** (`activity_intro`, `fragment_intro_item`, `IntroTransformer`, U15). On the green gradient, below the
`StatusBarStrip`: a 7-page `HorizontalPager`. Six slides: centred, 10 dp lower, a white 200 dp card (150 dp corners, 30
dp padding) with the purple title (`titleMedium`) and, 30 dp below, the text (`bodyLarge`), then the slide image
(137 × 160 dp, the hdpi PNG fitted) drawn 40 dp up over the card's bottom. While swiping, only the card is transformed:
it stays in place and cross-fades (`graphicsLayer`, the legacy formula). Over the pager: the logo (`img_logo_mes`, 60 dp
high, 60 dp from the top) on every slide but the first, and the round next button (40 dp `Green`, `GreenDark` pressed,
the purple `ic_intro_next`, 60 dp from the bottom), not on the last page. The last page is the node page below.

**Node selection** (`fragment_intro_last_item`, `view_select_mes`, `view_dialog_change_social_market`). First
launch, as the onboarding's last page or alone (`IntroStartPage`): on the green gradient, no toolbar, centred 40 dp from
the sides, "¿Comenzamos?" (`titleMedium`, purple), "Selecciona Mercado Social" and the `NodeButton`s, then the
"¡Comenzar!" `MesButton` 10 dp below; a tap highlights a node and "¡Comenzar!" confirms it. From the drawer: a
`MesAlertDialog` with the scrolling selector, the purple logout warning and "ATRÁS"; a tap selects at once.

**Entities** (`row_entity`, `fragment_entities_list`, `fragment_filter_entities`). Rows 230 dp, edge to edge:
the photo, and a `TransBlackEntities` band with the name (Comfortaa Bold 20 sp) and the categories. Empty state:
`ic_entity_not_found` and grey text 200 dp wide. Filter: a white panel from the right, 94 dp from the left edge
(the layout's 30 dp plus `DrawerLayout`'s 64 dp), over a 60 % black scrim, below the toolbar and over the bottom
bar; search field, switches, categories, the green "Aplicar filtros" pill and the remove icon.

**Entities map** (`EntitiesMapFragment`, `menu/fragment_entities.xml`, U5). The toolbar's map/list action sits left of
the search action: `ic_map` (28.5 dp) on the list, `ic_list` (24 dp) on the map, both tinted white as every toolbar
icon, "Mapa - Lista". The map (MapLibre, the instance's style; OpenFreeMap in development) fills the tab: one
`ic_map_marker` (34 dp, anchored at its bottom tip) per shown entity with coordinates; markers closer than 50 dp
are clustered into a `Purple` circle with a 2 dp white ring and a white bold count in the style's own font (36 / 44 /
52 dp for < 10 / < 50 / ≥ 50), and a cluster tap zooms to where it splits. A marker tap shows `MarkerBubble` above
it; the bubble opens the detail; a tap elsewhere closes it. The camera fits every marker with the legacy 20 dp
`padding_map` whenever the shown entities change, and keeps the user's pans and zooms otherwise (back from a detail
shows the same camera). The map shows its attribution, the MapLibre logo, a compass while rotated and a scale bar
while zooming.

**Entity detail** (`activity_entity_info`, `row_entity_offer`). One column on `GreyInfo`: title band, gallery
200 dp, logo (100 dp, orange ring) and categories, divider, short description, description, services, "Contacto"
with orange and purple circles, the badge row, the "Ventajas para soci@s" and "Ofertas de la entidad" banners,
offer rows with a 120 dp image.

**Highlighted** (`row_novelty`). Padding 5, 2 dp apart, 5 dp corners; an 80 dp image, the bold title, the grey
entity (offers), the date right-aligned. News rows on `PurpleExtraLight`; no label, no short description.

**News and offer details** (`activity_novelty_detail`). On the green gradient: the title band, the image across
the screen, the date and the entity centred, the discount lines, the description, the more-info pill.

**Login and registration** (`activity_login`, `activity_register_web`). Login in the standard scaffold with a back
arrow; centred on the gradient: the logo (288 dp wide; a Basque variant under `drawable-eu-xhdpi`), a `WhiteCard`
with `BoxedTextField`s, the "Entrar" pill, and the two wrap-content links with a spacer between them. Registration: "Selecciona tu perfil" and a `FramedCard` per profile.

**Member card** (`fragment_member_card`). A white card with a 2 dp `Green` stroke, 15 dp from the screen edges on
`GreyInfo`, 20 dp padding, content centred. Logged out: the 15 sp text and the "Ya tengo cuenta" / Entrar and "No tengo
cuenta" / Registrarse pills. Logged in: the 90 dp round avatar and, 15 dp to its right, the name (`headlineSmall`), the
type label on orange and the number; 20 dp below, the inactive banner, the QR code (a square as wide as the card) and,
20 dp below it, the 100 dp logo. `MemberCardLayout` keeps the legacy `LinearLayout` weights: natural sizes when they
fit, otherwise the QR code and the logo shrink 4 : 1 (the QR code not below 200 dp, the card scrolling past that).
The intro is a `MesAlertDialog`.

**Member check** (`menu/member_card.xml`, zxing's capture screen, `EditTextDialog`, `MemberCheckHelper`'s dialogs).
For an entity, the card tab's toolbar shows the scan icon (32 dp, the action menu's maximum) and the check icon
(24 dp), white. The scanner: the standard scaffold with "Comprobar socia" and a back arrow, the camera full-screen and
"Enfoca al código QR de la socia" in white on a 60 % black band at the bottom. The typed id, the progress, the result
(the 25 dp green check or red cross before "Socia ACTIVA" / "Socia INACTIVA") and the messages are `MesDialogPanel`s
over the screen below; message texts in `bodyMedium`, as the other dialogs.

**Profile** (`activity_profile`, U9). "Cuenta" in the standard scaffold with a back arrow, on the green gradient: a
`GreyInfo` band (15 dp padding) with two centred columns, the 110 dp round avatar (untinted `img_drawer_avatar`, black)
over "Cambiar imagen" (`MesButton`, no minimum width, 8 dp above, 20 dp below), and 15 dp to the right the name
(`headlineSmall`, 20 dp below), "Tipo" / value and "Mercado" / value (`bodyMedium`, values purple bold 3 dp below,
"Mercado" 10 dp below the type); each text centred in its column, its lines start-aligned (a wrap_content view). Below
the band, the legacy empty 20 dp row, then "Cerrar sesión" (`MesOutlinedButton`) and "Eliminar cuenta"
(`MesButton` on `RedDark`), each 20 dp above and 15 dp below, at least 70 dp wide. Dialogs are `MesAlertDialog`s:
the deletion and camera explanations (no title, the two legacy buttons), "Cambiar imagen" with the rows "Hacer una
foto" / "Elegir de la galería" and "CANCELAR", and the modal "Subiendo imagen..." with `MesProgress`. On 8.1 every
single-line legacy `TextBase` view is 2 dp taller (its `lineSpacingExtra` is added to the last line before Android
9), so the right column is up to 5 dp shorter; the band's height, the avatar and the buttons match.

**Push dialog** (`BaseActivity.showNoveltyDialog`, U17). A `MesDialogPanel` over the current screen: the title
("Noticia del MES", "Nueva oferta de <entidad>" / "Nueva oferta"), the push title in bold, a paragraph break and the
message (`bodyMedium`), "CERRAR" as the neutral button at the start and "VER NOTICIA/OFERTA COMPLETA" at the end.
Measured on Android 8.1: the same width and height (213 dp) and title as AppCompat's; the shared panel's spacing
puts the buttons about 19 dp higher (plan item 8). The notification permission's explanation ("Permiso de
notificaciones", "CANCELAR" / "ACEPTAR") is a `MesAlertDialog` on the Highlighted tab.

**Other states.** Loading is `MesProgress`; errors are grey `TextBase` text and a retry pill; dialogs are
`MesAlertDialog`.

## Recorded UX and accessibility fixes

Made without asking because they keep the look (contrast computed with the WCAG formula):

| Legacy problem | Fix |
|---|---|
| Unselected bottom-bar labels `#864EA3` on `GreenLight` (3.69:1) | `TabUnselectedReadable` `#74428E` (4.60:1) |
| White header texts and yellow guest notice on orange (2.45:1) | `OnOrangeReadable` = `PurpleDark` (4.57:1) |
| White text on the Toasty success green `#388E3C` (4.12:1) | `ToastSuccess` `#2E7D32` (5.13:1) |
| White node names on the grey and green blobs (2.85:1, 2.26:1) | Black names (7.4:1, 9.3:1), same blobs (user decision) |
| Grey `#807F7F` secondary text on `GreyInfo` (3.72:1) | `GreyReadable` `#6F6E6E` (4.74:1) |
| The offer detail's entity looked like plain text, though it opens the entity | Purple and underlined |
| The drawer's version text covered the last items | Version outside the scrolling part |
| Translucent title band floating over the content | Opaque, first in the column (user decision) |
| Entity logo overlapping the gallery by 50 dp | Below the gallery (user decision) |
| Login with no way back | Standard scaffold with a back arrow (user decision) |
| Logout only in the profile, not migrated yet | Temporary "Cerrar sesión" link in the drawer until U9 (user decision); removed by U9, logout is in the profile again |
| Member card type label: white on `orange_mes` (2.45:1) | `OnOrangeReadable` text, same label (4.57:1) |
| Member card number: `grey` `#807F7F` on white (3.99:1) | `GreyReadable` (5.08:1) |
| "Socia INACTIVA" banner: white on `red` `#FF0000` (4.00:1) | `RedDark` `#D10000` background (5.66:1) |
| QR code without a quiet zone (QRose draws none; the legacy ZXing bitmap had a 4-module border), so the inactive banner touched it | A 10 % white margin a side (about 4 modules) |
| Member check toolbar buttons described "Buscar" (the scan) and "Comprobar" (the typed id), which did not say what they do | "Comprobar socia" and "Introduce número de socia" (legacy strings) |
| Member check failures as toasts after the progress dialog | Shown in the check dialog itself, with "ATRÁS" (a dialog entry cannot show the home's snackbar) |
| The typed-id dialog's "Aceptar"/"Cancelar" hard-coded in Spanish | Localized "COMPROBAR"/"CANCELAR"; a blank id is marked "Campo obligatorio" and keeps the focus (the server failed with 500 on it) |
| The zxing scanner closed on any code, valid or not | It keeps scanning after a code that is not a member card, saying "El enlace no es válido" once per code |
| The profile's image source was the system chooser ("Cámara", "Fotos"), which has no counterpart on iOS | A "Cambiar imagen" `MesAlertDialog` with "Hacer una foto" / "Elegir de la galería" and "CANCELAR" (U9 design D4) |
| A picker failure showed the raw exception message in a toast | The legacy "Ha habido un error al subir la imagen" (U9) |
| "Subiendo imagen..." could be dismissed with back while the upload went on | Modal until the upload ends (U9) |
| `MesButton` drew no shadow, while every legacy `ButtonMes` has AppCompat's 2 dp elevation (seen in the U9 comparison) | 2 dp elevation, 6 dp pressed, 0 disabled, in every filled `MesButton`; the outlined one stays flat, as the legacy one |
| The map crashed on an entity without coordinates (a null `Double` unboxed into `LatLng`) | Entities without a usable latitude and longitude are left off the map (U5) |
| A single marker (one search result) was fitted at the maximum zoom | Centred at street level, zoom 16 (U5) |
| The Google tiles showed only the Google logo | OpenStreetMap tiles require their attribution: the map shows it, with the MapLibre logo (U5) |
| A marker tap also panned the camera to it (Google's default) | The camera stays; only the bubble appears (U5) |
| Google's map toolbar (directions, open in Google Maps) appeared on a marker tap | Not on the map; the detail's map button opens any maps app (U5) |
| The map ignored the search text and categories: it reloaded the stored list | The map shows the list's entities: search results, categories and local filters (user decision, U5) |
| Every marker was drawn, a dense blob in the city centre | Nearby markers are clustered into a count; a tap zooms in (user decision, U5) |
| The intro ignored the back key (`onBackPressed` empty) | Back goes to the previous page; on the first slide it leaves the app, and the onboarding is shown again on the next launch (U15) |
| The intro's last page meant to highlight the current node, but did it before the list had loaded, so nothing was highlighted | The stored node is highlighted (U15) |
| The intro's node list showed a bare error text, with no retry and no empty state | The app's selector: `UnknownErrorView` with retry, and the empty text (U15) |
| The intro's node list scrolled inside a 350 dp box and clipped its last node above "¡Comenzar!" | The whole page scrolls; every node is visible (U15) |
| "Select a market" as a plain toast | The neutral legacy message (`MesSnackbarHost`, U15) |
| The first-launch node page was drawn on `GreyInfo` (U1 / `ui-legacy-parity`) | The green gradient of `activity_intro` (U15) |
| The update banner's action (29 dp) and close icon (30 dp) were below the 48 dp touch target | Both 48 dp; the row keeps its legacy 50 dp (1 dp around the targets, the message keeps its 10 dp), so the icon is 12 dp from the screen edge instead of 8 (U18) |
| The update banner was in English for Basque users (the library had es/en only) | Basque texts (U18; native review pending, plan item 5) |
| The update banner appeared silently for screen readers, and its close icon had no label | Polite live region; the icon reads "Cerrar el aviso de nueva versión" (U18) |
| The closed update banner came back on every start | Closing remembers the store version; it comes back only for another version (inventory §7.6.7, spec `app-update`) |
| The language dialog had no title, so a screen reader announced only its rows | The same untitled look, announced as "Cambiar idioma" (`paneTitle`); each row is a radio button in a selectable group (U16) |

## Capturing the legacy app

Build the legacy debug app (package `net.mercadosocial.moneda.debug`, staging server) and install it on the
emulator next to the new app (`net.mercadosocial.moneda`): the packages differ, so both coexist. Always target the
emulator with `ANDROID_SERIAL`. Capture each screen with `adb exec-out screencap -p > legacy-<screen>.png`, then the
same screen in the new app with comparable data, and compare them side by side (`magick a.png b.png +append`).
Every visible difference must be a fix in the table above or a user decision; anything else is fixed. Compare
on the same emulator, and measure what looks close (crop both at full size, read pixel rows or the text's bounding
box with ImageMagick): a few dp of height or a size step (14 vs 15 sp) is hard to see at a glance but adds up over a
screen. Read the legacy XML for every size, including the styles a view inherits (`TextBase`, AppCompat's defaults
for a plain `EditText`, `SwitchCompat`, `CheckBox`, `?attr/actionBarSize`). The installed legacy build may predate
the source (its `orange_mes` was `#F78154`): the source wins. Check also
Android 15 (edge-to-edge insets), Basque (long labels) and the system dark mode (the app stays light).
