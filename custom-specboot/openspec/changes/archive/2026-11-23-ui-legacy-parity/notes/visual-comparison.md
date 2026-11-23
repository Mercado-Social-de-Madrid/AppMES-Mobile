# Visual comparison (task 6.3)

Both apps on the same Android 8.1 emulator (Pixel 4, 1080 × 2280, 2.75 density): the legacy debug app
(`net.mercadosocial.moneda.debug`, staging) on the left, the new app (test server, Madrid, logged out) on the right.
The images are in `visual/`. The two servers hold different entities, news and offers, so contents differ; the
comparison is of the layout, sizes, fonts and colours, measured in pixels where the eye was not enough.

Logged-in screens were not recaptured: the test credentials are no longer valid (2026-11-23), so
`10-drawer-logged-in-new` is still the earlier capture checked against `view_header_menu`.

| Pair | Differences left | Verdict |
|---|---|---|
| `01-entities` | The legacy toolbar has the map icon. No member-card tab in the legacy capture: both apps follow the node's `member_card_enabled`, and the two servers differ | Map is U5 (non-goal); data |
| `02-drawer` | No "Cambiar idioma". Header texts dark purple, not white. Social row shown in full, the version below it. Header about 4 dp shorter (see the font note below) | U16 non-goal; D9 contrast fix; D9 (the version covered the row); within tolerance |
| `03-node-dialog` | "REGIÓN DE MURCIA" fits on one line (the legacy dialog wraps it although it fits: a first-pass measure of the AppCompat dialog). Node order and the selected node are data. Since the review (7.3), the names are black, not white (not in this capture) | Kept on one line; D9 contrast fix (user decision) |
| `04-filter` | The hint is darker grey. Everything else within about 3 dp | D9 contrast fix |
| `05-entity-detail` | The opaque purple title band first and the logo below the gallery. The legacy description ends with an empty paragraph (`Html.fromHtml` keeps the trailing `<p>` break), so its contact section starts lower | User decision; legacy artifact, not copied |
| `06-highlighted` | None in the rows, line spacing, fonts or colours | Parity |
| `07-news-detail` | The opaque purple title band | User decision |
| `08-login` | The standard toolbar with a back arrow; the hint is darker grey | User decision; D9 contrast fix |
| `09-register` | None | Parity |
| `10-drawer-logged-in-new` | Earlier capture (no valid credentials now) | D9 / user decision |
| `11-android15-dark-and-basque` | Android 15: system dark mode on, the app stays light. Basque: long labels wrap cleanly | Parity |
| `12-offer-detail` | The opaque purple title band; the entity is an underlined purple link. The legacy staging offer has no image | User decision; D9; data |

Differences found by the comparison and fixed in this change:

- **Toolbar:**
  - 56 dp high, not Material's 64 (`LegacyToolbarHeight`, `?attr/actionBarSize`);
  - the title at 32 sp, starting at 72 dp after a navigation icon (`contentInsetStartWithNavigation`);
  - the search icon at its own 28.5 dp.
- **Text line height** (all SinkinSans styles):
  - SinkinSans' natural line height is 1.0 em, so a legacy `TextBase` line is the font size + 5 dp, not 1.2 em + 5;
  - Compose's default trim made each text block about 5 dp shorter than Android's padded lines. Now `Trim.None`;
  - every block is within 3 dp of the legacy one.
- **Buttons:** `ButtonMes` 52 dp high (League Gothic 24 sp in a 32 dp line).
- **Login fields:** `BoxedTextField` rebuilt as the legacy `EditTextAuth`:
  - 42 dp high, a 1 dp grey frame, 10 dp padding (Material's field is 56 dp);
  - 30 dp from the card's top and bottom.
- **Drawer:** 280 dp wide (`NavigationView`'s maximum), not 290.
- **Filter panel:**
  - 94 dp start margin;
  - the search field in the system font at 17 sp (a plain `EditText`), compact;
  - switch and checkbox labels at 14 sp (AppCompat's compound-button text);
  - the legacy row heights and checkbox insets;
  - "Categorías" at 13 sp (`TextBase`);
  - a 60 % scrim.
- **Dialogs:** as wide as the screen less 26 dp on each side (AppCompat's dialog inset); Material's wraps its content.
- **Node blobs:** the text plus 10 dp, at least 145 × 48 dp (the nine-patch), 50 dp high.
- **Registration:** "Selecciona tu perfil" at 13 sp (`TextBase`).
- **Drawer labels** in the system font; **login** logo at 288 dp, links with the legacy line breaks, the pill 20 dp lower.
- **System bars:** the status bar in `purple_dark` with white icons; a black navigation bar on 3-button navigation.
- **Basque logo** (`drawable-eu-xhdpi`).

Checked and not changed:

- **The legacy capture's orange is `#F78154`; ours is `#FF841D`.** The installed legacy APK was built on 2026-03-16. The legacy repo changed `orange_mes` to `#FF841D` the next day (commit `762c531`). We follow the current source.
- **The entity rows' category text looked smaller.** It measured the same: cap height 29 px in both.
