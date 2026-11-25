# Legacy app inventory (Phase 1)

Inventory of the legacy Java Android app (`AppMES-Android`, local checkout `MES_Android`, read-only),
taken on 2026-11-20 at commit `3438e39` (versionName 4.8.0, versionCode 1002). It is the input for the
per-feature migration loop of `docs/plan.md` (Phase 3). Product and library decisions taken on
2026-11-20 are in section 7, and the settled questions are listed in section 8.

`<host>` below is the Mercado Social site's host: in production the host of both `baseUrl` and `publicUrl` in the
git-ignored `instance.properties` (doc 05); its value is not written in docs.

## 0. Overview

- **Size**: about 13,700 lines of Java (plus 3 small Kotlin files), 12 activities and 11 fragments, 8
  Retrofit APIs, 8 interactors, 40 layouts, 177 strings in Spanish and 176 in Basque.
- **Architecture**: MVP. `Activity`/`Fragment` + `Presenter` per screen; `Interactor`s call Retrofit and
  return results through callbacks; no ViewModel, LiveData or DI.
- **Async**: RxJava 1 (`subscribeOn(newThread)`, `observeOn(mainThread)`) wrapped in callbacks.
- **Storage**: no SQLite database. Everything persistent is a JSON blob or flag in the default
  `SharedPreferences` (section 5).
- **Navigation**: `MainActivity` with a bottom bar (entities, highlighted, member card, fediverse), a left
  drawer (account header and node menu) and a right drawer (entity filter); every other screen is its
  own activity.
- **Error handling**: every interactor checks connectivity first (toast "no connection" and return),
  then maps a failed `Response` to `ApiError.getMessage()` (`message` → `reason` → `error` → "Error"),
  shown as a toast. Network exceptions show `e.getMessage()`.
- **No tests and no CI** (already recorded in `project-standards.md`).

## 1. Features and migration units

Each unit is a vertical slice (data → domain → UI) that becomes one OpenSpec change in Phase 3.
"Node flag" means the feature is shown only when the selected node enables it. Unit numbers are stable:
U13 (invitations) and U14 (fediverse) were removed from the product and are listed under "Removed".

| # | Unit | Legacy screens and classes | API | Behaviour to keep | Status |
|---|---|---|---|---|---|
| U0 | Foundations, nodes, sync, news | `App`, `NodeInteractor`, `SelectMESView`/`DialogSelectMES`, `NewsInteractor`, `NoveltyDetailActivity` (news part) | `nodes/`, `nodes/{id}`, `nodes/{n}/news/`, `.../{id}` | Node picker; content in the app language with the node's fallback (`Accept-Language`) | ✅ Phase 0b (Android) |
| U1 | App shell and node menu | `MainActivity`, `MainPresenter`, `view_header_menu`, `NodeSocialProfileAdapter`, `InfoMesActivity`, `VersionChangesUtil` | none: the `nodes/` list already carries every node field (no `nodes/{id}` refresh) | Bottom bar (member card, entities, highlighted) and drawer; items shown per node flags: member card (`member_card_enabled`), account header (`self_register_allowed`), "The Social Market" page (`info_page_url`, opened in the in-app browser, 7.4), web (`webpage_link`); contact email (`contact_email`), node social profiles, "What's new" (all versions, and once after an update with notes), app version. Dropped: the hidden "user guide" and "open source repository" items, and the info screen's "Where to consume" button. The `/qr…` App Link dialog moved to U12 | ✅ `migrate-app-shell` (Android; iOS pending a Mac) |
| U2 | Categories | `CategoriesInteractor`, `Category` | `nodes/{n}/categories/` | Default set bundled as `assets/data/categories_default.json` until the first sync; categories carry a colour. **Not ported:** the legacy app never read the bundled set (a wrapped object parsed as a list) and its ids are obsolete; categories are synced into Room with the other content, in API order | ✅ `migrate-entities-list` (Android; iOS pending a Mac) |
| U3 | Entities list, search and filters | `EntitiesFragment`, `EntitiesPresenter`, `EntitiesListFragment`, `EntitiesAdapter`, `FilterEntitiesFragment`, `FilterEntitiesPresenter`, `CategoriesFilterAdapter`, `EntityInteractor` | `nodes/{n}/providers/?search=&categories__in=` | Unfiltered list comes from the cache, **shuffled on each load**, and a background sync does not reshuffle the visible list. Text search is server-side semantic search (`similarity`, `exact_match`), shown in the server's order and never cached. Category filter is server-side (comma-separated ids). "Only favourites", "with benefits" and "with balance badge" are local filters. Clearing the filter reloads the cache. **Deliberate differences:** inactive entities are hidden; the order is random per app session and node (stable across tabs, detail, remove filter and syncs; new entities slot in) instead of per load; the filter survives tab switches and is cleared on a node change; a filter with only benefits/badge filters the stored list without a request, so it works offline. The filter panel is the legacy right-hand side panel again since `ui-legacy-parity` (it was a bottom sheet in U3). Favourites wait for U10 | ✅ `migrate-entities-list` (Android; iOS pending a Mac) |
| U4 | Entity detail | `EntityInfoActivity`, `EntityInfoPresenter`, `EntitiyOffersAdapter`, `ProviderSocialProfileAdapter`, gallery (`GalleryPagerFragment`, `GalleryFullScreenActivity`) | none: the entity comes from the cached list (`getEntityById` exists but is unused) | Info, categories, photo gallery with full-screen pager, the entity's offers, social profiles, node balance badge. **"Open in maps" in any maps app** (7.2). **Benefit is public** (7.1): shown to everyone, logged in or not. Benefit link: a web URL opens, an e-mail opens a mail (subject with the member id when logged in), anything else shows "invalid link" | ✅ `migrate-entity-detail` (2026-11-21, Android). Read from storage (the providers list already carries every detail field; stored in one JSON column, Room version 3). **Deliberate differences:** only active offers that have not ended are listed (the legacy app listed expired and inactive ones too), and they are not tappable until U6; the benefit e-mail subject has no member id until U7; the intercoop note reuses `benefits_not_for_intercoop` (7.1); each benefit link button sits under its own text; a website with a doubled scheme (`http://https://…`) is repaired; the phone action dials the first of several numbers |
| U5 | Entities map | `EntitiesMapFragment` (Google Maps) | same list as U3 | Markers for entities with coordinates, camera fitted to all markers, marker → detail. No "my location". Rendered with MapLibre Compose and OpenStreetMap-based tiles (7.3) | ✅ `migrate-map` (2026-11-24, Android, checked on a phone; iOS compiles, pending a Mac). A map/list toolbar action (the view kept while the app runs, a new session on the list), one `ic_marker_mes` per entity with coordinates, the camera fitted with the legacy 20 dp margin when the shown entities change, a marker tap → the legacy-looking bubble → the detail, back to the same camera. Map style from `instance.properties` (`mapStyleUrl`, no API key). **Deliberate differences:** the map shows the list's entities, search and categories included (user decision; the legacy map reloaded the stored list); nearby markers clustered, a tap zooms in (user decision); entities without coordinates skipped (the legacy map crashed); one marker at street level, not the maximum zoom; the OSM attribution and MapLibre logo; no camera pan on a marker tap and no Google map toolbar (directions stay in the detail's map button); the map cannot run on 32-bit x86 devices (no MapLibre build) |
| U6 | Offers and the "Highlighted" list | `OfferInteractor`, `NoveltiesFragment`, `NoveltiesPresenter`, `NoveltiesAdapter`, `NoveltyDetailActivity` (offer part), `Novelty` | `nodes/{n}/offers/?limit=100`, `.../{id}` | One list merging offers and news, newest first by published date; offer detail with discount (% or price), validity dates, banner and provider. Asks for the notification permission (Android 13+) on this tab | ✅ `migrate-offers` (2026-11-22, Android). Offers synced from `nodes/{n}/offers/` into their own table (Room version 4); the Highlighted list merges the news and the offers; the offer detail opens from the list and from the entity detail. **Deliberate differences:** only current offers are listed (active and not ended; the legacy list showed all 96 Madrid offers, 84 of them ended); the detail shows the discount (percentage and discounted price above 0), which the legacy detail never did; an offer without a title shows its entity's name; the notification permission moves to U17, when push exists; `offers/{id}` (open by id) waits for U17 too |
| U7 | Login and session | `LoginActivity`, `LoginPresenter`, `AuthInteractor`, `Data`, `App.saveUserData` | `login/`, `reset_password/` | Login with username and password; server message `incorrect` → "access data incorrect"; reset password by e-mail, then offer to open the mail app; logout clears the session. **Changing node logs the user out** (kept, Q7: an account belongs to one node). After login, the profile is refreshed (`consumer/` or `provider/`) | ✅ `migrate-session` (2026-11-23, Android). Token in `SecureStorage`, account in Settings, refreshed from `consumer/` or `provider/` on start; logout, `401` expiry, logout on node change; the legacy `shared_user_data` migrated. **Deliberate differences:** wrong credentials are recognised by HTTP 400, not by the text `incorrect` (the server now sends `non_field_errors`, so the legacy app showed a bare "Error"); reselecting the same node keeps the session; the refresh keeps the guest fields the profile does not send (the legacy overwrite lost them); both fields are required before sending (an empty login makes the server answer 500); the password is never kept in the saved state; the benefit mail's member number is added only when the account has one (the legacy app crashed when logged out) |
| U8 | Registration | `RegisterWebActivity` | none | Two buttons that open the node's `register_consumer_url` / `register_provider_url` when valid. In-app registration (`register/`, `AuthInteractor.register`) is unused | ✅ `migrate-session` (2026-11-23, Android), folded into U7. One button per valid link; opened from the drawer and the login screen. **Deliberate difference:** back from registration returns to the login screen (the legacy login screen closed itself) |
| U9 | Profile | `ProfileActivity`, `ProfilePresenter`, `UserInteractor` | `profile_image/` (PUT) | "Cuenta": image, name, type (consumer, entity, or the guest notice with its expiry) and market, from the stored account with no request (the legacy refresh was commented out). "Cambiar imagen": the camera permission (with the legacy explanation after a refusal; without it the gallery), camera or gallery, the image turned upright by EXIF, scaled and sent as a base64 JPEG; the returned path replaces the stored image everywhere. "Cerrar sesión". "Eliminar cuenta": the legacy explanation, then an e-mail to the node's contact address. **No field editing**: the legacy `onSaveProfile` (`PUT consumer/`) was never called (user decision, 2026-11-24: image only); `PUT consumer/` moves to U10 | ✅ `migrate-profile` (2026-11-24, Android; iOS pending a Mac; a real upload pending test credentials). FileKit (pickers) and moko-permissions (camera). The drawer's temporary "Cerrar sesión" link is gone. **Deliberate differences:** 800 px wide instead of 400 (user decision, 2026-11-24), scaled after turning it upright (the legacy order left portrait photos narrower), smaller images not enlarged, EXIF flips applied, the photo decoded subsampled; a "Cambiar imagen" dialog with "Hacer una foto" / "Elegir de la galería" instead of the system chooser; the uploading dialog cannot be dismissed; a picker error shows the legacy error text, not the exception; without a member number the deletion e-mail has no body (not "Número de socia: null"); the filled buttons got AppCompat's 2 dp shadow (doc 09) |
| U10 | Favourites | `EntitiesPresenter` (fav part), `EntitiesAdapter` | `PUT consumer/` (`fav_entities`) | Toggle a favourite in the list; saved locally at once and sent to the server when the screen pauses; **persons only** (entities keep local favourites). `PUT consumer/` carries the authorization TODO (7.8); U10 is its only user (U9 edits no fields) | ⏸ Parked (2026-11-24): the feature is not defined yet; the planned change `migrate-favourites` keeps the analysis |
| U11 | Member card | `MemberCardFragment`, `MemberCardPresenter` | none (session data) | Requires login; shows name, member type (entity / intercoop / consumer), member id, date and profile photo; QR of `https://<host>/socia/?city=<node shortname>&member_id=<id>`; "inactive member" banner; one-time intro dialog | ✅ `migrate-member-card` (2026-11-23, Android; iOS pending a Mac). Built from the stored account and the selected node, no request; QR code with QRose, on the public site from the instance config (`PUBLIC_URL`, as the legacy hard-coded production URL). **Deliberate differences:** a login returns to the tab it started from, so from the card to the card (user decision; the legacy app always opened Entities); the inactive banner follows the server's latest `is_active` (user decision; the legacy app read `inactive`, which the start refresh dropped, so it always showed active after a restart); no member number → the legacy "no member data" text instead of "Número de socia: null" and its QR code; no sign-up date (the legacy line was always hidden); contrast fixes (type label, number, banner) and a white quiet zone around the QR code (doc 09); the profile photo opens the profile (U9). The entities' scan menu and member id check are U12 |
| U12 | Member check | `MemberCheckHelper`, `MemberCardFragment` (scan menu, manual id), `MainPresenter.checkIntentUriReceived` | `member_status/?city=&member_id=` | **Entities only**: scan a member's QR (camera, 7.5), or type a member id; also opened from the `/socia/` App Link. Other App Links (`/qr…`, moved from U1) → dialog offering to open the URL in the browser. Both need the manifest intent filters, the App Link host from git-ignored config, and iOS associated domains. Result dialog active/inactive; 404 → "member id not found". Not logged in as an entity → explanatory dialog | ✅ `migrate-member-check` (2026-11-24, Android; iOS without links, pending a Mac). Scanner (EasyQRScan behind `QrScanner`), typed id, `member_status/` and the `/socia` App Link, the check as a dialog entry over any screen. Instance config moved to `instance.properties` (user decision): Gradle generates `InstanceConfig` and the manifest's link host. **Deliberate differences:** `/qr` links no longer caught (user decision: the 2023-removed payment codes, 404 on the site); iOS universal links deferred (user decision: no `apple-app-site-association` yet); a blank id is not sent (500 on the server); the scanner keeps scanning after a non-member code; failures shown in the check dialog instead of toasts; toolbar buttons described "Comprobar socia" / "Introduce número de socia"; the camera permission flow is the library's (no rationale dialog) |
| U15 | Onboarding | `IntroActivity`, `IntroItemFragment`, `IntroLastItemFragment`, `IntroTransformer` | none | Six slides (`intro.xml`, es + eu) shown until completed once | ✅ `migrate-onboarding` (2026-11-24, Android, checked on a phone; iOS compiles, pending a Mac). A 7-page pager on the green gradient (cross-fading cards, logo on slides 2–6, next button), its last page the node choice: a tap highlights, "¡Comenzar!" confirms ("Selecciona el mercado al que quieres acceder" with none); shown until completed, the legacy `shared_intro_seen_3` migrated; intro seen but no node → the last page alone. **Deliberate differences:** back goes to the previous page and leaves the app on the first slide (the legacy intro ignored it); the stored node is highlighted (the legacy pre-selection lost a race); the node list scrolls with the page instead of clipping its last node; the message is the neutral legacy snackbar; first-launch node selection moved from `GreyInfo` to the intro's green gradient |
| U16 | In-app language picker | `MainActivity.showChangeLanguagePicker` | — | es / eu; on change: clear content caches, move push topics, apply the locale | ✅ `migrate-language-picker` (2026-11-24, Android 11 phone and Android 15 emulator; iOS compiles, pending a Mac). The drawer's "Cambiar idioma" opens the legacy untitled single-choice dialog (measured, the same to the pixel). A new language is set through `LanguageProvider.setLanguage` and synced at once by `NavigationViewModel.onLanguageSelected` (the scope change deletes the old language's content first); the current one changes nothing. Android: `MainActivity` is an `AppCompatActivity` with `autoStoreLocales`, so AppCompat keeps the choice below 13 (the same file as the legacy app), and `LocaleManager` on 13+. Deliberate differences: the app is listed in Android 13+'s per-app language setting (`locales_config.xml`, user decision); with no choice made, a phone in Basque gives a Basque app, texts and content (the legacy app showed Basque texts with Spanish content; user decision, as on iOS); the dialog is announced as "Cambiar idioma" with radio rows; iOS stores `AppleLanguages` and rebuilds the UI on the home screen (user decision). Push topics move with the language in U17 |
| U17 | Push notifications | `MyFirebaseMessagingService`, `BaseActivity.processNotification`, `Notification`, `App.updateFirebaseTopics*` | FCM topics | Topics `<shortname>_news_<lang>` and `<shortname>_offers_<lang>`, lang = content language; moved on node or language change. Data payload: `type` (`news`/`offers`), `id`, `title`, `message`, `proveedora` (offers), `event=notification`. Foreground → dialog with "see more"; background → system notification on channel `channel_payments_notifs` that opens the detail. The FCM token is **never sent to the server** (topics only) | ⬜ |
| U18 | App update notice | replaces `SimpleAppUpdate` (App, `activity_main`) | Play in-app updates; iTunes lookup | Banner "new version available" on Android and iOS, ported from Festiverso with the improvements in 7.6. No periodic background check | ✅ `migrate-app-update` (2026-11-25, Android 11 phone; Play flows tested with `FakeAppUpdateManager`, the real ones wait for the internal testing track; iOS compiles, pending a Mac and a published app). The legacy banner's place (below the toolbar, covered by the drawer) and look, 50 dp high, from `AppUpdateBanner` in `HomeLayout`'s `updateBanner` slot; one store check per process (`AppUpdateRepository`), none in debug builds or installs not from Play. **Deliberate differences:** closing remembers the store version (the legacy banner came back on every start); Android uses the flexible flow ("Actualización descargada" / "REINICIAR") and the immediate one only for a release with priority ≥ 4 (the legacy app: immediate, else the store page); Basque texts (the library had es/en); 48 dp targets, a polite live region and a close label; an iOS banner (App Store lookup in the device's region). No background check, notification or notification permission |

### UI parity (`ui-legacy-parity`, 2026-11-23)

Since this change every migrated screen replicates its legacy XML layout (`docs/architecture/09-legacy-ui.md`),
and each new unit includes the "Legacy UI analysis" and "Visual comparison" steps
(`custom-specboot/docs/project-mandatory-steps.md`). The screens of U0–U8 were rebuilt:

| Unit | Legacy layouts replicated | Deviations (recorded in doc 09) |
|---|---|---|
| U0 | `fragment_intro_last_item`, `view_select_mes`, `row_mes_item`, `view_dialog_change_social_market`; `row_novelty`, `activity_novelty_detail` (news) | The node change from the drawer is a dialog again, with the logout warning |
| U1 | `activity_main` (one toolbar, drawer below it), `view_header_menu`, `navigation_drawer`, bottom bar | Header texts dark purple and unselected tab labels `#74428E` (contrast); the version outside the scrolling part; a temporary "Cerrar sesión" link, removed by U9 (logout is in the profile) |
| U3 | `row_entity`, `fragment_entities_list`, `fragment_filter_entities` | — |
| U4 | `activity_entity_info`, `row_entity_offer`, gallery arrows | Opaque title band first in the column; logo below the gallery (no overlap) |
| U6 | `row_novelty`, `activity_novelty_detail` (offers) | No "Oferta" label; the entity is an underlined link |
| U7, U8 | `activity_login`, `activity_register_web` | Login in the standard scaffold with a back arrow; a show-password eye |

Light theme only: the legacy app has no dark theme; a dark version is a later decision.

### Removed from the product

| Code | Decision |
|---|---|
| U13 Invitations: `InvitationsActivity`, `InvitationsPresenter`, `POST invite/` | Removed (2026-11-20): the endpoint is obsolete |
| U14 Fediverse timeline: `FediverseFragment`, `FediversePresenter`, `FediverseAdapter`, `FediverseInteractor`, `FediverseApiClient`, `FediversePost`; node fields `takahe_server`, `takahe_invite_url`; the bottom-bar tab | Removed (2026-11-20). The node DTO ignores both fields |
| `EmojiGetter` (custom emoji images in fediverse posts) | Removed with U14 |
| `SimpleAppUpdate` periodic check (WorkManager every 6 h + notification) | Replaced by U18. The legacy periodic work stays in WorkManager's own database; it is harmless while the KMP app has no WorkManager. If WorkManager is ever added, cancel the legacy work once in `LegacyDataMigration` |
| `WebViewActivity`, `WebViewCustom`, `assets/html/que_es_mes.html` | Dead: `startLocalHtml` is never called, and its only remote use was the fediverse sign-up. No local HTML is migrated |

### Not migrated (dead or obsolete code)

| Code | Reason |
|---|---|
| `BlockActivity` + `shared_valid_test_code` | Never started |
| `AuthApi.register`, `User`, `AuthInteractor.register`, `ApiFormError` | In-app registration unused; registration is on the web (U8) |
| `UserApi.updateEntity` | Never called |
| `Purchase`, `PurchaseResponse`, `DebugHelper.EXIT_AFTER_PAYMENT` | Social-currency payments, removed from the product |
| `Device` | Never sent (push uses topics only) |
| `Profile`, `ProgressDialogMESOLD`, `ApiResponse`, `EasySSLSocketFactory`, `EasyX509TrustManager` | Unused or replaced; the trust-all TLS classes must not be ported (7.9) |
| `DebugHelper` switches | Replaced by `AppConfig` and build types |
| MPAndroidChart, pinentryedittext, `firebase-config`, superrecyclerview, view-pager-transforms | Declared, no usage found |

## 2. Library mapping

Targets come from `docs/architecture/01-project-structure.md` (core + approved catalog). The section 7
choices were approved into the catalog on 2026-11-20.

| Legacy | Used for | KMP target |
|---|---|---|
| Retrofit 2 + converter-gson + adapter-rxjava | HTTP | Ktor client + `safeRequest`/`ApiResult` ✅ |
| Gson | JSON, prefs blobs | kotlinx.serialization ✅ |
| OkHttp 3 logging-interceptor (BODY, always) + OkHttp 2 logging (unused) | Logging | Ktor `Logging` (`INFO` in debug, `NONE` in release) + Kermit ✅ |
| RxJava 1 / RxAndroid | Async | Coroutines + Flow ✅ |
| SharedPreferences (JSON blobs) | Caches, session, flags | Room 3 (content), multiplatform-settings (flags), `SecureStorage` (token) ✅ |
| Picasso + OkHttp3Downloader | Images | Coil 3 ✅ |
| AppCompat, Material Components, RecyclerView, ViewPager, SwipeRefreshLayout, DrawerLayout, BottomNavigationView, view binding | UI | Compose Material 3 (`LazyColumn`, `HorizontalPager`, `PullToRefreshBox`, `ModalNavigationDrawer`, `NavigationBar`) |
| Toasty, toasts | Messages | `UserMessage` queue + snackbar ✅ |
| `Html.fromHtml` | HTML text | htmlconverter ✅ |
| `androidx.browser` (Custom Tabs, `WebUtils.openLink`), WebView (`InfoMesActivity`) | Links, node info page | `InAppBrowser` platform service: Custom Tabs (`androidx.browser`, approved) / `SFSafariViewController` (7.4) |
| Dexter | Camera / notification permissions | moko-permissions (approved) |
| QRGen | Member card QR | QRose (approved) |
| zxing-android-embedded + zxing core | QR scanning | EasyQRScan behind a `QrScanner` composable ✅ approved (7.5) |
| Play services maps + android-maps-utils | Entities map | MapLibre Compose + OpenFreeMap tiles ✅ approved, replaces MapCompose MP in the catalog (7.3) |
| `https://maps.google.com/?q=` | Open in maps | `MapLauncher` platform service: `geo:` on Android, app picker on iOS (7.2) |
| EasyImage | Profile photo from camera/gallery | FileKit (approved; camera capture to confirm) + Krop if cropping is wanted |
| Firebase Messaging | Push | KMPNotifier (approved; Firebase on Android, APNs via Firebase on iOS) |
| Firebase Crashlytics | Crash reports | Measure (approved) once its iOS freeze is fixed; fallback Sentry KMP SDK + GlitchTip (7.7) |
| simpleappupdate (`com.triskelapps`) | Update notification | Play `app-update-ktx` (approved) + iTunes lookup over Ktor (7.6) |
| `java.text.SimpleDateFormat`, `DateUtils` | Dates | kotlinx-datetime ✅ |
| multidex, desugaring, legacy-support, lifecycle-extensions | Platform glue | Not needed |

## 3. Platform-bound code

Each item becomes an interface in `commonMain` with Android and iOS implementations (doc 05), or uses an
approved KMP library.

| Capability | Legacy | Unit | Plan |
|---|---|---|---|
| Camera QR scanning | zxing `IntentIntegrator`, `CaptureActivity` (portrait) | U12 | `QrScanner` composable over EasyQRScan (7.5) ✅ U12 |
| QR generation | QRGen bitmap | U11 | QRose (common) |
| Map with markers | Google Maps SDK + API key (`google_geo_apikey`, git-ignored `secret.xml`) | U5 ✅ | MapLibre Compose (common) + its OpenGL ES runtime on Android; no API key, the style URL in `instance.properties` (7.3) |
| Open a location in a maps app | `maps.google.com` URL | U4 | `MapLauncher` (7.2) |
| Camera / gallery image | EasyImage, EXIF rotation, resize to 400 px | U9 ✅ | FileKit pickers + `ImageProcessor` (`AndroidImageProcessor` / `IosImageProcessor`) with the common `profileImageSize` rule, 800 px |
| Runtime permissions | Dexter: `CAMERA`, `POST_NOTIFICATIONS` | U9 ✅, U12, U17 (U6's notification prompt moved to U17) | moko-permissions (U9: the camera, decided in the ViewModel; U12's scanner asks through EasyQRScan) |
| Push notifications | FCM service, notification channel, foreground broadcast | U17 | KMPNotifier; keep channel id `channel_payments_notifs` |
| App Links | `https://<host>/socia/…` (autoVerify) and `https://<host>/qr…` | U12 | Manifest intent filters + iOS associated domains; parsed by `parseDeepLink` (doc 04) ✅ U12: `/socia` only, host from `instance.properties`; `/qr` dropped; iOS deferred |
| Open mail / web | `Intent.ACTION_SENDTO` / `ACTION_VIEW` | U1, U4, U7 | `LocalUriHandler` with `mailto:` / `https:`; the mail app's inbox through `MailAppLauncher` (U7) |
| Web content | WebView with JavaScript | U1 | In-app browser as Compose's `UriHandler` (`rememberAppUriHandler`, 7.4) ✅ |
| Per-app language | `AppCompatDelegate.setApplicationLocales` + `autoStoreLocales` | U16 ✅ | `LanguageProvider.setLanguage`: AppCompat below 13 (`MainActivity` is an `AppCompatActivity`), `LocaleManager` on 13+, `AppleLanguages` on iOS; see 5.3 |
| App update | WorkManager-based periodic check | U18 ✅ | `AppUpdateChecker` (`features/appupdate/domain`): `AndroidAppUpdateChecker` (Play `app-update-ktx`, the activity from `CurrentActivityHolder`), `IosAppUpdateChecker` (the App Store lookup over its own client); no periodic check |
| Crash reporting | Crashlytics (enabled in release only) | — | 7.7 |

## 4. Dependency order

```mermaid
flowchart LR
    U0[U0 Foundations ✅] --> U1[U1 App shell ✅]
    U0 --> U2[U2 Categories ✅]
    U2 --> U3[U3 Entities list ✅]
    U3 --> U4[U4 Entity detail ✅]
    U3 --> U5[U5 Map ✅]
    U0 --> U6[U6 Offers + Highlighted ✅]
    U1 --> U7[U7 Login/session ✅]
    U7 --> U8[U8 Registration ✅]
    U7 --> U9[U9 Profile ✅]
    U7 --> U10[U10 Favourites ⏸]
    U3 --> U10
    U7 --> U11[U11 Member card ✅]
    U11 --> U12[U12 Member check ✅]
    U1 --> U15[U15 Onboarding ✅]
    U1 --> U16[U16 Language picker ✅]
    U1 --> U18[U18 App update notice ✅]
    U6 --> U17[U17 Push]
```

Proposed order (each step usable on its own):

1. ✅ **U1 App shell**: bottom bar + drawer with the node flags, so every later unit has a place. Brought
   the node's menu fields (the balance badge comes with U4) and the in-app browser.
2. ✅ **U2 + U3 Categories and entities list** (the app's start tab in the legacy app). Brought the first
   Room migration (version 2) and the first Compose UI tests.
3. ✅ **U4 Entity detail** (public benefit, `MapLauncher`, balance badge). Brought Room version 3 (one JSON
   column for display-only fields) and the first platform service with an iOS UI (the maps picker).
4. ✅ **U6 Offers + Highlighted** (the merged list, the offer detail with its discount, the entity detail's
   offers tappable). Brought Room version 4 (offers table) and the first migration covered by
   `room3-testing`.
5. ✅ **U7 Login/session + U8 Registration**: the session (token in `SecureStorage`, account in Settings), its
   refresh, logout, expiry and the legacy session migration (5.2); the first platform service for the mail app.
6. ✅ **U11 Member card** (2026-11-23): the card from the stored account, its QR code (QRose) and the account's
   active state.
7. ✅ **U12 Member check** (2026-11-24): the scanner, the typed id, `member_status/`, the `/socia` App Link and the
   instance config in `instance.properties`.
8. ✅ **U9 Profile** (2026-11-24): the "Cuenta" screen, the profile image (FileKit, moko-permissions,
   `ImageProcessor`), the logout and the deletion e-mail.
   ⏸ **U10 Favourites** parked (2026-11-24): not defined yet at the product level; the planned change
   `migrate-favourites` (not applied) keeps the legacy analysis and the decisions so far.
9. ✅ **U5 Map** (2026-11-24): MapLibre Compose 0.20.0, the map/list toggle, clusters, the bubble and the
   `mapStyleUrl` instance setting.
10. ✅ **U15 Onboarding** (2026-11-24): the legacy intro pager, the choose-then-confirm node page, the
   `shared_intro_seen_3` migration.
11. ✅ **U16 Language picker** (2026-11-24): the drawer item and the legacy dialog, the immediate resync,
   AppCompat's storage kept (5.3), the Android 13+ locale config.
12. ✅ **U18 App update notice** (2026-11-25): the home banner, Play in-app updates (flexible, immediate for high
   priority, the store page), the App Store lookup, dismissal per version. Next: **U17 Push**.
13. **U17 Push** last among features: it needs the news and offer detail routes and deep links, opens an
   offer by id (`offers/{id}`) and asks for the notification permission (moved from U6).
14. Crash reporting before the first release (7.7).

## 5. Data compatibility

The KMP Android app keeps `applicationId` `net.mercadosocial.moneda`, so it installs as an update over
the legacy app and finds its data. There is **no database to migrate**: only the default
`SharedPreferences` file `<package>_preferences`, `allowBackup="false"`.

### 5.1 Preference keys

Prefix `P` = `net.mercadosocial.moneda.`. Every key is either migrated or deliberately dropped by
`LegacyDataMigration` (androidMain), in the unit that owns it.

| Key | Content | Decision | Unit |
|---|---|---|---|
| `P` + `current_node` | Node JSON (the legacy app sets Madrid when empty, so every install has one) | ✅ Migrated to `NodeCacheDS` | U0 |
| `P` + `shared_user_data` | Session JSON: `api_key`, `username`, `person` or `entity` (with `member_id`, `fav_entities`, profile) | ✅ Migrated by `LegacyDataMigration`: `api_key` → `SecureStorage`, the account → Settings (`session_account`), so users stay logged in; the key is removed (readable or not), which deletes the plaintext token. `fav_entities` is not kept (U10 decides) | U7 |
| `P` + `shared_intro_seen_3` | bool | ✅ Migrated by `LegacyDataMigration`: `true` → `onboarding_completed` (`OnboardingLocalDS`), so the onboarding is not shown again; the key is removed whatever its value (a non-boolean is dropped) | U15 |
| `P` + `member_card_intro_seen` | bool | ✅ Migrated by `LegacyDataMigration`: `true` → the app's `member_card_intro_seen` (`MemberCardLocalDS`), so the intro is not shown again; the key is removed whatever its value | U11 |
| `last_version_changes_seen` (no prefix) | int versionCode | ✅ Dropped (removed) by `LegacyDataMigration`; the KMP app keeps `whats_new_seen_version_code` | U1 |
| `pref_last_version_notified` (no prefix) | int, `SimpleAppUpdate`'s last notified versionCode | ✅ Dropped (removed) by `LegacyDataMigration`; the KMP app keeps its own `app_update_dismissed_version` | U18 |
| `P` + `shared_categories_saved` | Category list JSON | ✅ Dropped (removed) by `LegacyDataMigration`; resynced into Room | U2 |
| `P` + `shared_entities_cache` | Entity list JSON | ✅ Dropped (removed) by `LegacyDataMigration`; resynced into Room | U3 |
| `P` + `shared_token_firebase_sent`, `P` + `shared_force_send_token_fcm_device` | bools | Drop (the token is never sent to the server) | U17 |
| `P` + `multilang_topics_updated` | bool | Drop, but U17 must unsubscribe the pre-multilang topics `<shortname>_news` / `<shortname>_offers` once | U17 |
| `shared_valid_test_code` | bool (dead `BlockActivity`) | Drop | — |

### 5.2 Session

The legacy app stores `api_key` in plaintext in `shared_user_data` and sends it as
`Authorization: Token <api_key>` on `consumer/` (GET), `provider/` and `profile_image/` only. The KMP
`SessionHeaders` plugin sends it on every API request (doc 05), `PUT consumer/` included (7.8).

The KMP app allows backup but excludes `mes_secure.xml` (the Keystore key is never backed up). A restore
can therefore bring back session Settings without the token: U7 must treat "session data without a
token" as logged out and clear it.

### 5.3 Language

- Android 13+: the per-app locale is kept by the system, so a legacy user's Basque choice carries over
  (read through `LocaleManager`, Phase 0b).
- Android < 13: AppCompat stored the choice in its own file through `autoStoreLocales`, which only an
  `AppCompatActivity` reads back. ✅ Settled in U16: `MainActivity` is an `AppCompatActivity` and the manifest
  declares `autoStoreLocales`, so the same library reads the same file
  (`androidx.appcompat.app.AppCompatDelegate.application_locales_record_file`). Checked on the Android 11 phone: the
  choice survives a relaunch and an update. The test from a real legacy install needs the release key (Phase 4,
  step 1). With no choice made, the app now follows a Basque system language for the content and the dialog too, not
  only for the texts (U16 design D8).

### 5.4 Things outside SharedPreferences

- **FCM topic subscriptions** live with the Firebase installation and survive the update; U17 must
  re-subscribe idempotently to the current topics.
- **Notification channel** `channel_payments_notifs`: reuse the id so users keep their channel settings.
- **App Links**: `/socia/` is in the new manifest (U12; its host from `instance.properties`); `/qr` was dropped (user
  decision, 2026-11-24). The server's `assetlinks.json` names `net.mercadosocial.moneda` (checked 2026-11-23) and must
  keep matching the release signing key.
- **Signing key and versionCode**: same key, versionCode above 1002 (`devops.md`).
- **WorkManager**: the legacy update-check work (section 1, "Removed").

## 6. Behaviour to lock down (characterization tests)

The legacy app has no tests, so each unit starts with characterization tests in `commonTest` (fixtures
recorded from the live API, as in Phase 0b) for the rules below.

| Unit | Rule |
|---|---|
| U3 | ✅ Pinned (`ProvidersMappersTest`, `EntitiesRulesTest`, `EntitiesViewModelTest`, `ProvidersRepositoryTest`): stored list first, random per session (not per load), sync without reshuffle; search results in server order and never stored; local filters (benefits, badge) applied after server filters; categories joined by id; cover image, active benefit and search-marker rules. Favourites wait for U10 |
| U4 | ✅ Pinned (`EntityDetailRulesTest`, `ProviderDetailsMappersTest`, `EntityDetailViewModelTest`, `MapUrisTest`, `ProviderDetailsConverterTest`): an active benefit is shown without a session; an inactive or missing one shows "no benefit currently"; identical texts shown once; benefit link classification (URL / e-mail / invalid); website, e-mail and phone validation; current offers by end date; `MapLauncher` URI building. The e-mail subject *with* a member id waits for U7 |
| U6 | ✅ Pinned (`HighlightedRulesTest`, `HighlightedViewModelTest`, `OfferRulesTest`, `OffersMappersTest`, `OffersRepositoryTest`, `OfferDetailViewModelTest`): offers and news merged by published date, newest first, both parsed with the API datetime format; undated items last; only current offers; discount and price formatting; a missing title falls back to the entity's name; a failure of the offers sync alone keeps the rest |
| U7 | ✅ Pinned (`AuthMappersTest`, `AuthRepositoryTest`, `LoginViewModelTest`, `ChangeNodeUseCaseTest`, `NavigationViewModelTest`, `LegacyDataMigrationTest`, `HomeViewModelTest`, `EntityDetailViewModelTest`): wrong credentials (HTTP 400) → the localized legacy text, other server messages as sent; a failed login keeps no session; account data without a token counts as logged out and is cleared; a node change logs out (the same node keeps it); the profile refresh keeps the guest fields; the legacy session (Gson `Data`) migrates; the member number in the benefit subject |
| U5 | ✅ Pinned (`MapRulesTest`, `MapStyleTest`, `EntitiesViewModelTest`; on the device `EntitiesMapUiTest`): entities without a usable latitude and longitude (null, NaN, out of range) left off the map, in the list's order; no place keeps the camera, one place (or all at one point) at zoom 16, otherwise their bounds; the camera refits only when the set of shown ids changes; the cluster count uses a font of the loaded style; the view starts on the list, toggles, is restored from the saved state and kept across filters and a node change; the map style must be https |
| U15 | ✅ Pinned (`OnboardingLocalDSTest`, `LegacyDataMigrationTest`, `NavigationViewModelTest`, `DeepLinksTest`, `NodeSelectionViewModelTest`, `OnboardingRulesTest`; on the device `OnboardingContentUiTest`, `IntroStartPageUiTest`): start route onboarding → node selection → home (the onboarding even with a stored node until completed); completion marked before the node change, same node keeps the session, another logs out; legacy flag `true` → completed, the key always removed; a tap highlights, "¡Comenzar!" confirms or queues the neutral `select_market` message; back to the previous page, out on the first; logo on pages 1–5 |
| U10 | Favourites sent only for persons; local save at once, server update on pause |
| U11 | ✅ Pinned (`MemberCardRulesTest`, `ApiEndpointTest`, `AuthMappersTest`, `MemberCardViewModelTest`, `LegacyDataMigrationTest`, `HomeViewModelTest`): QR URL `<public URL>socia/?city=<shortname>&member_id=<id>`, whatever server the app talks to; member type (entity → provider whatever its intercoop flag, then intercoop, then consumer); no or a blank member id → no number and no QR code; active state from `is_active`, else `!inactive`, else kept; the intro flag and its legacy migration (an unreadable value dropped); a login keeps the selected tab |
| U12 | ✅ Pinned (`MemberLinkTest`, `DeepLinksTest`, `MemberCheckRepositoryTest`, `MemberCheckViewModelTest`, `MemberCheckKoinTest`, `NavigationViewModelTest`, `HomeViewModelTest`): member links (https, the public site's host, `/socia` or `/socia/…`; missing or blank `city` / `member_id` → "invalid link"; other hosts and paths, `/qr` included, not member links; the card's own code is valid); deep link → the check over home or node selection; `member_status/` request and 404 → "member id not found"; only entities check; the two ViewModel parameters by position |
| U16 | ✅ Pinned (`NavigationViewModelTest`, `HomeViewModelTest`, `LanguageProviderTest`; on the device `AndroidLanguageProviderTest`, `LanguageDialogUiTest`, `AppDrawerUiTest`): the current language changes nothing; another one is set and synced once in it, and the resume after Android's recreation does not sync again; no node, no sync; the dialog reads the language when it opens; set then read back at once on Android 11 and 15; with no choice, a supported phone language is followed and an unsupported per-app locale gives `es` (`resolveAppLanguage`) |
| U17 | Topic names per node and content language; move on node/language change (legacy `updateFirebaseTopicsLang`, not done by U16); payload parsing (`type`, `id`, `title`, `message`, `proveedora`) |
| U18 | ✅ Pinned (`StoreVersionsTest`, `AppUpdateBannerRulesTest`, `UpdateFlowTest`, `AppStoreLookupRemoteDSTest` with a real lookup answer, `AppUpdateLocalDSTest`, `AppUpdateRepositoryTest`, `AppUpdateViewModelTest`; on the device `AndroidAppUpdateCheckerTest` with `FakeAppUpdateManager`, `CurrentActivityHolderTest`, `AppUpdateBannerUiTest`, `HomeLayoutUiTest`): versions compared part by part (`2.0` > `1.9.9`, `2.0` == `2.0.0`); the minimum iOS; one check per process, none in debug or from another installer; the dismissed version hidden, another shown; downloaded ignores the dismissal; the flow by priority and allowed types, else the store page |
| U9 | ✅ Pinned (`ProfileImageSizeTest`, `LegacyBase64Test`, `ProfileRepositoryTest`, `ChangeProfileImageUseCaseTest`, `ProfileViewModelTest`, `AppUriHandlerTest`; on the device `ImageProcessorAndroidTest`): upright first (90° and 270° swap the sides), then 800 px wide with the ratio rounded, never enlarged; the legacy `Base64.DEFAULT` body (76-character lines, `\n` after each, checked against Android's); `PUT profile_image/` and its path; the answer stored only for the same session; the camera permission branches; the deletion e-mail (no body without a member number) |

## 7. Decisions (2026-11-20)

Library versions and dates below were checked on Maven Central on 2026-11-20. The libraries chosen here
are in the approved catalog of `docs/architecture/01-project-structure.md` (confirmed the same day, Q10).

### 7.1 Benefits are public

The legacy app hid the benefit unless the user was logged in with an active account, hid it from
intercoop persons when `includes_intercoop_members` was false, and showed either the entity text or the
member text depending on the session type. All of that is dropped: an active benefit is shown to everyone.
The detail shows both texts when present (`benefit_for_members`, `benefit_for_entities`, each with its
label), in person / online, the discount code, the matching links, and whether intercoop members are
included (as information, not as a filter). The session is used only to put the member id in the
benefit e-mail subject. `benefits_available_for_active_members` is not migrated. `benefits_not_for_intercoop`
is reused as the information note (decided in U4, because it has a native Basque translation).

### 7.2 "Open in maps" in any maps app

`MapLauncher.open(latitude, longitude, label)`, a platform service:

- **Android**: `ACTION_VIEW` on `geo:<lat>,<lng>?q=<lat>,<lng>(<label>)`. Every installed maps app that
  handles `geo:` (Organic Maps, OsmAnd, OruxMaps, Google Maps, …) is offered, and the system default is
  respected. No handler → open `https://www.openstreetmap.org/?mlat=<lat>&mlon=<lng>#map=17/<lat>/<lng>`
  in the browser.
- **iOS**: iOS has no system handler for `geo:` and no default maps app setting, so the app shows its own
  picker: Apple Maps (`https://maps.apple.com/?ll=<lat>,<lng>&q=<label>`, always present) plus each
  installed app detected with `canOpenURL` (Organic Maps `om://`, OsmAnd `osmandmaps://`, Google Maps
  `comgooglemaps://`), declared in `LSApplicationQueriesSchemes`. The exact URL formats of the
  third-party apps still need a check on an iPhone (U4 built and compiled the picker; no Mac was available).
  Android was verified in U4: Google Maps opens at the place with its label, and with no maps app
  OpenStreetMap opens in the in-app browser.

### 7.3 Map library: MapLibre Compose (replaces Google Maps)

| | MapLibre Compose (`org.maplibre.compose:maplibre-compose`) | MapCompose MP (`ovh.plrapps:mapcompose-mp`) |
|---|---|---|
| Latest | 0.20.0 (2026-10) | 1.1.7 (2026-11-13) |
| Maintainer | MapLibre organisation (the open-source fork of Mapbox GL), several maintainers | One maintainer |
| License | BSD-3-Clause | Apache-2.0 |
| Rendering | MapLibre Native (GPU, vector tiles) on Android and iOS, one shared implementation since 0.15 | Pure Compose, raster tiles drawn by the library |
| Tiles | Any vector or raster style URL; OpenFreeMap gives free OSM vector tiles with no API key | You supply tiles through a `TileStreamProvider` and convert lat/lng to normalized coordinates yourself |
| Markers | Symbol layers over a GeoJSON source; clustering done by the renderer | Composables; clustering built in, with open bugs on cluster clicks and callouts (issues #43, #56–#58) |
| Gestures, attribution, camera fit | Built in (camera to bounds, attribution UI) | Built in for gestures; camera fit and attribution by hand |
| Risks | Pre-1.0: breaking API changes in 0.15 and 0.16; native binaries add size per ABI; iOS integration to verify on a Mac | Single maintainer; raster tiles look blurrier and use more data; projection and tile URLs are our code |

**Decision: MapLibre Compose with OpenFreeMap tiles**, replacing MapCompose MP in the catalog. It is
the one with an organisation behind it, renders the same vector map on both platforms, and gives fitting
and clustering for free. The Google Maps API key in `secret.xml` disappears. Pin the version and read the
release notes on each bump. Tiles must show the OpenStreetMap attribution; confirm OpenFreeMap's terms
(or self-host the tiles) before the release.

In use since U5 (2026-11-24): **0.20.0**, whose metadata requires exactly the project's Compose 1.12.1 and Kotlin
2.4.20. Since 0.20 the engine comes through `maplibre-native-ffi`, and Android also needs a renderer at runtime:
`maplibre-compose-runtime-opengl-android` (`runtimeOnly`; OpenGL ES works on every Android ≥ 7). iOS needs nothing
in Xcode: the klibs bundle the static library and link system frameworks. The style URL is the instance setting
`mapStyleUrl` (doc 05); development uses OpenFreeMap's "liberty". Costs measured: the debug APK grows by 41 MB
(native code per ABI: arm64 +14.4 MB, armeabi-v7a +9.8 MB, x86_64 +15.0 MB), and there is no 32-bit x86 build, so
the map cannot run on x86 devices or the project's x86 Android 8.1 emulators. A trap: a symbol layer whose font
the tile server lacks stops the whole GeoJSON source from rendering, so the cluster count takes its font from the
loaded style. Left for the release: OpenFreeMap's terms or self-hosting, and the size review (plan).

### 7.4 Web content: in-app browser, no WebView library

The only local HTML (`que_es_mes.html`) is dead code, and the fediverse sign-up is gone, so what remains
is the node's remote info page (`info_page_url`).

| | Custom Tabs / `SFSafariViewController` | compose-webview-multiplatform (`io.github.kevinnzou`) |
|---|---|---|
| Local HTML | Not possible: Custom Tabs only load `http(s)` URLs | Yes (`rememberWebViewStateWithHTMLFile`; on Android the file may also need to be in `androidMain/assets`) |
| Remote pages | The user's browser: cookies, autofill, password manager, its security updates | An embedded WebView with JavaScript, inside our process |
| Maintenance | Platform APIs; `androidx.browser` already approved | 2.0.3, last release 2025-08-30, more than a year without a release against CMP 1.12 |
| Integration | One `InAppBrowser.open(url)` per platform | A composable, plus WebView settings, navigation callbacks and process-death handling |

**Decision: `InAppBrowser` over Custom Tabs (Android) and `SFSafariViewController` (iOS)**; no WebView
library. The legacy info screen had a "Where to consume" button under the WebView: the drawer item opens
the page, and closing it returns to the entities tab. If local HTML is ever needed, render it as Compose
text with htmlconverter from `composeResources` strings (es + eu), not in a WebView.

### 7.5 QR scanner: EasyQRScan behind `QrScanner`

| Option | Latest | Notes |
|---|---|---|
| EasyQRScan (`io.github.kalinjul.easyqrscan:scanner`) | 0.7.2 (2026-08-11) | Apache-2.0, Compose Multiplatform composable, camera permission handling, torch; Android on CameraX + ML Kit barcode, iOS on AVFoundation; a version table per Compose release |
| QRKit (`network.chaintech:qr-kit`) | 3.1.3 (2025-08-25) | Scanner + generator; no release for 15 months; generation is already covered by QRose |
| BelZSpeedScan | 2026 | New, little use so far |
| Own implementation | — | Android CameraX + zxing-cpp (Apache-2.0), iOS `AVCaptureMetadataOutput`: fully open source, more code to own |

**Decision: EasyQRScan**, wrapped in our own `QrScanner` composable (`onCode: (String) -> Unit`) so
it can be swapped. Its Android side uses Google's ML Kit, which is free but not open source; if the app
must be fully open source (for example for F-Droid), use the own implementation with zxing-cpp instead,
behind the same `QrScanner`. Checked in U12 (2026-11-24): 0.7.2 depends on the bundled ML Kit model
(`com.google.mlkit:barcode-scanning`, no Play Services) and runs with CMP 1.12.1; its native code makes the universal
APK 23 MB larger (about 5–6 MB per device from a Play app bundle).

### 7.6 App update notice: Festiverso's logic, improved

✅ Done in U18 (`migrate-app-update`, 2026-11-25). Deviations from the points below: the interface is
`check(): StoreUpdate?` / `startUpdate(update)` plus `downloadStatus`, `completeUpdate()` and `onResumed()` (D1);
Android starts the flows with the `Task`-returning `startUpdateFlow` and the current activity, not an
`ActivityResultLauncher` (D5); "Restart" is the banner's "REINICIAR", not a snackbar; the banner is on the home
screen only (the legacy place) with its state in `AppUpdateViewModel` and `AppUpdateRepository`, not in
`AppScaffold` / `NavigationViewModel` (D3).

Festiverso (`util/app_update_checker/`) shows a banner on two screens: Android asks Play in-app updates
whether an immediate update is allowed and launches the immediate flow; iOS calls
`https://itunes.apple.com/lookup?bundleId=` and compares the store version with
`CFBundleShortVersionString`. Port it with these changes:

1. **Interface, not `expect object`**: `AppUpdateChecker { suspend fun check(): AvailableUpdate?; fun start(update) }`
   in `commonMain`, bound in `platformModule`. Festiverso's object keeps a `lateinit` context and a launch
   lambda set from `MainActivity`; here the Android implementation gets the current activity from an
   activity holder and launches through an `ActivityResultLauncher`.
2. **Android, flexible by default**: Festiverso only offers the immediate (full-screen, blocking) flow.
   Use the flexible flow (download in the background, then a "Restart" snackbar that calls
   `completeUpdate()`), and the immediate one only when the Play release sets a high `updatePriority`.
   Use `app-update-ktx`'s suspend `requestAppUpdateInfo()` once (Festiverso queries twice), and resume an
   interrupted immediate update in `onResume` (`DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS`).
3. **iOS, correct version comparison**: Festiverso removes the dots and compares integers, so `2.0`
   (20) is older than `1.9.9` (199). Compare component by component, padding with zeros.
4. **iOS, lookup details**: send `country` (the lookup searches the US store by default and returns
   nothing for apps only in the Spanish store), open `trackViewUrl` from the response instead of a
   hard-coded store URL, and skip the notice when `minimumOsVersion` is above the device's iOS.
5. **iOS, its own HTTP client**: the lookup uses a plain `HttpClient`, without the app's `ApiEndpoint`,
   `Accept-Language` and session plugins (`SessionHeaders` already sends the token to the API host only;
   the plain client keeps it that way if that check ever changes).
6. **Errors**: return `null` on failure but rethrow `CancellationException` (Festiverso catches every
   `Exception`). Kermit instead of Napier.
7. **One check per app start, state in a ViewModel**: Festiverso's banner keeps its state in `remember`
   and checks again each time either screen is shown. Check once from `NavigationViewModel` (or a small
   `AppUpdateViewModel`), show the banner in `AppScaffold`, and store the dismissed store version in
   Settings so the banner comes back only for a newer version. Strings in `composeResources` (es + eu).
8. Debug builds and installs outside Play (`installerPackageName` not Play) return `null`.

### 7.7 Crash reporting (replaces Firebase Crashlytics)

| Option | SDK | Backend | Notes |
|---|---|---|---|
| Measure (`sh.measure:measure-kmp`) | 0.4.0 (2026-11-13), Apache-2.0, KMP-first | Apache-2.0, self-hosted with Docker Compose | Already in the catalog. Crashes, ANRs, traces, iOS symbolication of Kotlin frames. **Open bug** measure-sh/measure#5009 (2026-11-19): on iOS, KSCrash's `__cxa_throw` swap freezes the main thread about 1.2 s in KMP apps; Android unaffected |
| Sentry KMP SDK (`io.sentry:sentry-kotlin-multiplatform`) + GlitchTip | 0.30.0 (2026-11-17), MIT | GlitchTip: MIT, Sentry-protocol compatible, light to self-host | Mature SDK over sentry-android / sentry-cocoa. GlitchTip's support for KMP events and dSYM symbolication is not confirmed. Sentry's own self-hosted server is FSL (source-available, not open source) and heavy |
| ACRA + Acrarium | Apache-2.0 | Self-hosted | Android only: no iOS |
| CrashKiOS / NSExceptionKt | Apache-2.0 / MIT | None of their own | Improve iOS reports for another backend; not a replacement |

**Decision: Measure**, self-hosted, once #5009 is fixed (or the `__cxa_throw` swap can be turned
off); until then it can be enabled on Android only. Fallback: Sentry KMP SDK against GlitchTip, after a
test crash on both platforms. Firebase stays in the app only for push (KMPNotifier). Crash reporting is
enabled in release builds only, as in the legacy app.

### 7.8 `PUT consumer/` and `POST invite/`

- `POST invite/` is obsolete and removed with U13.
- `PUT consumer/` (U10 favourites; U9 edits no fields, 2026-11-24) is ported as is; the KMP client sends the
  `Authorization` header on it like on every request. Its RemoteDS function carries
  `// TODO(auth): the legacy app sent PUT consumer/ without Authorization; check that the server rejects
  unauthenticated requests.` until that is checked against the API.

### 7.9 Legacy security issues, fixed in the KMP app

| Legacy issue | KMP app |
|---|---|
| Trust-all hostname verifier (`ApiClient`) and trust-all TLS classes | Not ported: Ktor's OkHttp (Android) and Darwin (iOS) engines use the platform's certificate and hostname checks |
| Request bodies logged in every build | Ktor `Logging` at `INFO` (request line and status, no headers or bodies) in debug, `NONE` in release |
| Cleartext HTTP allowed for `<host>` and `ngrok.io` (`networkSecurityConfig`) | No network security config and no cleartext exception; the manifest sets `usesCleartextTraffic="false"` explicitly; iOS keeps App Transport Security without exceptions. Local servers for development use HTTPS (for example an ngrok `https` URL) |
| `api_key` in plaintext SharedPreferences | `SecureStorage` (Keystore / Keychain); the plaintext key is removed by the U7 migration |
| `PUT consumer/` without `Authorization` | Sent with it; server-side check pending (7.8) |
| Remote pages in a JavaScript WebView | In-app browser instead (7.4) |
| Google Maps API key in the APK | No key needed (7.3) |
| Release APK committed under `app/release/` | `androidApp/.gitignore` ignores `/release/`, `*.apk` and `*.aab` |

## 8. Questions settled

All questions were settled on 2026-11-20:

- Q1 map (7.3), Q2 QR scanner (7.5), Q3 web content (7.4), Q4 update notice (7.6), Q5 crash reporting
  (7.7), Q6 `PUT consumer/` / `invite/` (7.8), Q9 security (7.9), Q10 catalog additions (MapLibre Compose,
  EasyQRScan, Measure).
- **Q7 — node change logs out: kept.** A member account belongs to one node: the member card QR carries
  the node (`city=<shortname>`), so a session kept across nodes would show a card no entity of the new
  node can validate.
- **Q8 — one release at parity, no strangler.** The legacy app stays in the store unchanged while the
  KMP app is built to parity and tested on a closed track; then it replaces the legacy app as an update
  with the same package and signing key. No `:legacyApp` module and no Java bridges (`docs/plan.md`).
