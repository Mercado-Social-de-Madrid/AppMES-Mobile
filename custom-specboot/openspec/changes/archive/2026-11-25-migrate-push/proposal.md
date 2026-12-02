# Proposal

## Why

The legacy app tells members about new news and offers with Firebase push notifications. The KMP app has none:
it would stop receiving them when it replaces the legacy app. U17 is the last feature unit in the inventory's
order (§4): it needs the news and offer details (U6) and the language picker (U16), both done.

The server (`appMES`, `helpers/fcm.py`) broadcasts a **notification + data** message whenever a news item or an
offer is created, to the topics `<shortname>_<news|offers>_<lang>` (one per language the node enables) and to the
pre-multilanguage topics `<shortname>_<news|offers>`. The data carries `event=notification`, `type`
(`news`/`offers`), `id` and, for offers, `proveedora`. The title and body are in the notification block. The
device token is never sent to the server.

## What Changes

- **Topic subscriptions.** The app subscribes to the selected node's two topics in the content language
  (`<shortname>_news_<lang>`, `<shortname>_offers_<lang>`), and moves them when the node or the content language
  changes (U16 left the language move to U17). Once, it also drops the legacy pre-multilanguage topics and any
  other language variant of the node's topics, so a migrated user does not get each push twice.
- **Foreground push → the legacy dialog.** "Noticia del MES" / "Nueva oferta de <entity>" (or "Nueva oferta"),
  the push title in bold over its body, with "Ver noticia completa" / "Ver oferta completa" and "Cerrar".
- **Background push → a system notification**, which opens the news or offer detail when tapped.
- **Opening an item that is not stored yet.** The detail fetches it by id (`news/{id}/`, `offers/{id}/`) and
  stores it. U6 left this to U17.
- **Notification permission (Android 13+)** requested when the Highlighted tab opens, with the legacy rationale
  dialog, as the legacy app did. U6 moved this prompt to U17.
- **A named notification channel**, `channel_news_offers` "Noticias y ofertas" (new Basque text), as FCM's
  default channel, with a monochrome small icon. *Deliberate difference:* the legacy background pushes landed
  in FCM's fallback "Miscellaneous" channel. The legacy `channel_payments_notifs` was only created for
  data-only messages, which the server never sends, so it is deleted if present.
- **Legacy preferences dropped:** `shared_token_firebase_sent`, `shared_force_send_token_fcm_device`,
  `multilang_topics_updated`.
- **Firebase configuration per instance:** a git-ignored `androidApp/google-services.json` (the legacy
  `app-mes` file locally; a fork brings its own), and the build fails with the reason when it is missing.
- **iOS:** the shared code and the iOS initialisation, compiled on Linux. The Xcode, Firebase and APNs setup is
  documented as a Mac follow-up.

## Capabilities

### New Capabilities

- `push-notifications`: topic subscriptions per node and content language, the payload, the foreground dialog,
  the system notification and its channel, opening the detail, the permission request, and the legacy
  migration of topics and preferences.

### Modified Capabilities

- `news`: the detail opened for an item that is not stored fetches it by id before saying it is not found.
- `offers`: the same for the offer detail.

## Non-goals

- Sending the FCM token to the server (`devices/`) or per-user pushes: the server's `notify_user` has no caller.
- Showing the push image (banner thumbnail) in the foreground dialog; the legacy dialog had none.
- A notifications on/off setting in the app (the system settings cover it).
- Real iOS delivery: it needs a Mac, an iOS app in the Firebase project, an APNs key and the Xcode setup.
- Sending pushes to topics from tests: debug builds share the production Firebase project. Test pushes go to
  one device token, sent by the user from the Firebase console.

## Impact

- **`:shared`**: a new `features/push/{data,domain,ui}` (the subscribed-topics LocalDS, the topic rules, the
  payload parser, the push service interface with its KMPNotifier implementations, the dialog);
  `NavigationViewModel` and `Navigation` (dialog and detail routes from pushes); `NewsRepository` /
  `OffersRepository` and their RemoteDSs (by id); the detail ViewModels; `HighlightedScreen` (permission);
  `LegacyDataMigration`; `di.kt` and both `platformModule`s; strings (es + eu).
- **`:androidApp`**: the google-services plugin, `MesApp` (KMPNotifier init, the channel), `MainActivity`
  (notification intents), the manifest (the default channel and icon meta-data), a notification icon, and
  `.gitignore`.
- **`iosApp`**: no project edit. The steps are documented in `docs/plan.md`.
- **Dependencies**: KMPNotifier 2.0.0 (`kmpnotifier-push-firebase`, in doc 01's catalog), the
  `com.google.gms.google-services` plugin, and moko-permissions `permissions-notifications` 0.20.1.
- **No** Room schema change and no server change.
