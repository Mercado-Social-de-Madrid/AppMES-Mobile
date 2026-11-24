# Proposal

## Why

Users of the legacy app switch between Spanish and Basque from the drawer ("Cambiar idioma"). The KMP app
follows the app language, but nothing in it can change that language. On Android below 13 it would also lose a
legacy user's Basque choice, because AppCompat's stored locale is only read by an `AppCompatActivity`
(inventory §5.3). U16 is next in the inventory's order (§4).

## What Changes

- **Drawer item "Cambiar idioma"** (legacy `menuItem_change_language`, `ic_language`), always visible, right
  after "Cambiar de Mercado Social".
- **The legacy picker dialog** (`MainActivity.showChangeLanguagePicker`): an untitled single-choice list,
  "Castellano" / "Euskara", with the current language checked and no buttons. A tap closes it. Choosing the
  current language does nothing. Choosing the other one:
  - switches every text at once, keeping the home screen, the node and the session;
  - resyncs the content in the new content language (the node's fallback to Spanish still applies), deleting the
    old language's content first.
- **The choice persists** across launches, on Android and iOS.
- **Android:**
  - Below 13 the per-app locale goes through AppCompat: `MainActivity` becomes an `AppCompatActivity` with
    `autoStoreLocales`, so a legacy user's choice carries over (same storage). On 13+ it goes to `LocaleManager`,
    where the system already kept it.
  - **Improvement over the legacy app (user decision, 2026-11-24):** the app declares `es` and `eu` in a locale
    config, so Android 13+ lists it under Settings → Apps → Language. A change made there resyncs on resume,
    which the app already does.
- **iOS (user decision, 2026-11-24):** the same drawer item and dialog. The choice is stored as the app's
  `AppleLanguages`, which is also what iOS Settings' per-app language writes. The UI is rebuilt in-process, on
  the home screen. This cannot be verified without a Mac.
- **No choice made follows the phone (user decision, 2026-11-24, review Q1):** on both platforms, a phone in
  Basque gives a Basque app (texts, content, dialog) and any other phone language gives Spanish. A per-app choice
  always wins. The legacy Android app showed Basque texts with Spanish content there.
- **Minor accessibility fix** (recorded in doc 09): the untitled dialog announces "Cambiar idioma" to screen
  readers, and each row is a radio button.

## Capabilities

### New Capabilities

- `app-language`: choosing the app language. It covers the drawer item and dialog, the immediate switch and
  resync, persistence and the legacy carry-over, and the Android system setting.

### Modified Capabilities

- `content-sync`: "Stored content matches the current node and language". A change from the in-app picker
  resyncs at once. A change made outside the app (system settings) still resyncs when the app resumes.

## Non-goals

- Push topics per language (legacy `updateFirebaseTopicsLang`). They belong to U17, which subscribes to the
  current node's topics in the content language.
- Languages beyond `es` and `eu` (the legacy Catalan and Galician entries are commented out).
- The app update notice (U18), dark mode, and tablet or landscape layouts.

## Impact

- **`:shared`**:
  - `util/LanguageProvider` gains `setLanguage` (Android: AppCompat / `LocaleManager`; iOS: `AppleLanguages`).
  - `features/home/ui`: the drawer item, the dialog and its state in `HomeViewModel`.
  - `shared/navigation/NavigationViewModel`: `onLanguageSelected` (app-wide scope).
  - `iosMain/MainViewController`: rebuilds the UI when the language changes.
  - `composeResources`: `change_language` (es + eu, from the legacy app), the two language names, and the
    `ic_language` icon.
- **`:androidApp`**:
  - `MainActivity` becomes an `AppCompatActivity`, with an AppCompat theme.
  - The manifest gets AppCompat's `AppLocalesMetadataHolderService` and `android:localeConfig`, backed by a new
    `res/xml/locales_config.xml`.
  - The `androidx-appcompat` dependency, already in the catalog.
- **`iosApp`**: `CFBundleLocalizations` (`es`, `eu`) in `Info.plist`.
- **No new library**, and no Room, API or legacy-preference change.
