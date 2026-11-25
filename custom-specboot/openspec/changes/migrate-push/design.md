# Design

## Context

See proposal.md for the motivation and `specs/push-notifications/spec.md` for the behaviour.

**Server** (`Mercado-Social-de-Madrid/appMES`, `helpers/fcm.py`, read 2026-11-25):

- `broadcast_notification` sends `Message(notification=Notification(title, body, image), data=data)` with
  `silent=False`. When a news item or offer is created it sends to `<shortname.lower()>_<prefix>` (kept for
  pre-multilanguage installs) and to `<shortname.lower()>_<prefix>_<lang>` for each of the node's
  `enabled_langs`, with the title and body translated into each language. `prefix` is `news` or `offers`.
- The data is `event=notification`, `type=<prefix>`, `id` (a string), and `proveedora` (the entity's name, offers
  only). The data carries `title` and `message` only on silent (data-only) sends, which nothing triggers today.
- `devices/` (`FCMDeviceAuthorizedViewSet`) and `notify_user` exist but have no caller, and no client registers a
  token.
- `nodes/{n}/news/{id}/` and `nodes/{n}/offers/{id}/` are `ReadOnlyModelViewSet` retrieves, which the legacy
  app called without the trailing slash.

**Legacy app** (`MES_Android`):

- `MyFirebaseMessagingService.handleNow`: in the foreground it broadcasts the data to `BaseActivity`, which shows
  the dialog. In the background it posts its own notification on `channel_payments_notifs`, but only for
  messages that reach `onMessageReceived` in the background, which are data-only messages. Notification
  messages in the background are shown by the FCM SDK on its fallback channel, because the manifest declares
  no default channel. They use the launcher icon, and the tap opens `MainActivity` with the data as extras.
  `MainPresenter.onCreate` sees `event=notification` and opens the detail.
- Topics: `App.updateFirebaseTopicsNode` / `updateFirebaseTopicsLang` use the node's shortname as stored and
  `LangUtils.getCurrentLang()`, falling back to `es` when the node does not enable it.
  `updateTopicsForMultilang` unsubscribes `<sn>_news` / `<sn>_offers` once (`multilang_topics_updated`).
- Permission: `NoveltiesFragment.onViewCreated` uses Dexter for `POST_NOTIFICATIONS` (API 33+), with the
  rationale dialog `notifications_permission` / `notifications_permission_rationale_msg`, "Aceptar" and "Cancelar".

**Current app:**

- `ContentLanguageProvider.current()` gives the content language. `NodeCacheDS.selectedNode` is a Settings
  `Flow`. The language is not observable: `NavigationViewModel` detects language changes (`onLanguageSelected`,
  `onResumed`).
- Every node or language change goes through `RefreshAllDataUseCase`, whose first step (`syncNodes`) can change
  the node's enabled languages.
- `DeepLinkHolder` and its `pending` / `consume` pattern feed `NavigationViewModel`. Dialog routes use
  `DialogSceneStrategy` (member check).
- The detail ViewModels observe the stored item (`observeNews(id)`, `observeOffer(id)`). The offer detail already
  opens offers that are not current, so a push can point at one.
- `ProfileViewModel` + `ProfileScreen` decide the moko-permissions camera prompt (state in the ViewModel; the
  `PermissionsController` in the screen).

**KMPNotifier 2.0.0** (read from its sources, 2026-10-22; the app uses **2.0.2**, the split modules' current patch, whose sources were re-read at apply time):

- `MyFirebaseMessagingService` (library manifest) calls `onMessageReceived`. With
  `showPushNotification = false` it emits `onPushNotificationWithPayloadData(title, body, data)` and posts
  nothing.
- `KMPNotifier.onCreateOrOnNewIntent(intent)` emits `onNotificationClicked(extras)` for a tapped FCM
  notification (intent key `google.message_id` …).
- On iOS, the `UNUserNotificationCenter` delegate emits the same events, with no presentation when
  `showPushNotification = false`.
- Topics: `KMPNotifier.firebasePushNotifier.subscribeToTopic` / `unSubscribeFromTopic` (suspend). The API is in
  `commonMain`.

## Goals / Non-Goals

**Goals:**

- The topic rules, the payload parsing and the dialog texts are pure `commonMain` code with JVM tests.
  KMPNotifier sits behind one interface, so no test needs Firebase.
- Topic changes never block or fail a sync, and a lost change heals on the next start.

**Non-Goals:**

- A generic notification framework for future push types.
- Push analytics or delivery tracking.

## Decisions

### D1. Feature `features/push`, KMPNotifier behind `PushService`

```mermaid
flowchart LR
    subgraph common[commonMain]
        Sync[RefreshAllDataUseCase] -- after syncNodes --> Topics[PushTopicsSync<br/>single, own scope]
        Topics --> Rules[pushTopics&#40;node, lang&#41;<br/>cleanupTopics&#40;…&#41;]
        Topics --> LDS[PushTopicsLocalDS<br/>Settings]
        Topics --> Svc{{PushService}}
        Svc -.impl.-> K[KmpNotifierPushService]
        K -- listeners --> Hub[PushEventsHolder<br/>foreground / opened]
        Hub --> NavVM[NavigationViewModel]
        NavVM --> Nav[Navigation: PushDialog / detail routes]
    end
    A[MesApp + MainActivity] -.android init, intents.-> K
    I[iosMain initPush&#40;&#41;] -.ios init.-> K
```

- `domain/PushService`: `suspend subscribe(topic)`, `suspend unsubscribe(topic)`, `suspend token(): String?`.
  Each returns `Boolean` success and never throws except `CancellationException`.
- `data/KmpNotifierPushService` implements it in `commonMain` (the KMPNotifier API is common). Its `start()`
  registers one `PushListener` (`onPushNotificationWithPayloadData`) and one `KMPNotifier.Listener`
  (`onNotificationClicked`). Both parse with D3 and hand the result to `PushEventsHolder`. Android and iOS call
  `start()` right after `KMPNotifier.initialize`.
- `PushEventsHolder` (single), like `DeepLinkHolder`: `foreground: StateFlow<PushMessage?>` and
  `opened: StateFlow<PushTarget?>`, each with a compare-and-clear `consume`. It also holds `uiStarted`
  (D5).
- *Found at apply time:* KMPNotifier reports a **tapped** notification as a received push too, just before the click:
  Android's `onCreateOrOnNewIntent` replays the launch intent's extras (which carry `google.sent_time`), and iOS's
  delegate emits the push events on a tap. So `onPushReceived` ignores data with `google.sent_time`; with no UI
  started it never reposts data carrying `aps` (an APNs notification the system already showed); and
  `holder.onOpened(target)` drops a pending dialog of the same item. Covered by `KmpNotifierPushServiceTest`.
- Alternative: an `expect`/`actual` push object. Rejected, because doc 05 binds platform services as interfaces
  and the API is already common. Another alternative: Firebase Messaging directly on Android. Rejected,
  because KMPNotifier is the approved catalog entry and covers iOS.

### D2. Topics: reconciled from storage, triggered by the sync

- Pure rules in `domain/PushTopics.kt`:
  - `pushTopics(shortname, language) = setOf("${sn}_news_$language", "${sn}_offers_$language")`, with
    `sn = shortname.lowercase()` (the server lowercases); no node → `emptySet()`.
  - `cleanupTopics(shortname, language)`: the node's `_news` / `_offers` plus both topics in every
    `SUPPORTED_LANGUAGES` entry other than `language`.
- `PushTopicsLocalDS` (Settings): `push_subscribed_topics` (a JSON string set) and `push_cleanup_done`
  (Boolean).
- `PushTopicsSync.request()` is non-suspend. It launches on its own `CoroutineScope(SupervisorJob() + Default)`,
  injected for tests, with a `Mutex`. `reconcile()` works as follows:
  1. Compute the desired topics from `NodeCacheDS.getSelectedNode()` and `ContentLanguageProvider.current()`.
  2. Unsubscribe every stored topic that is not desired, and on the first run (`!cleanupDone`) also the cleanup
     topics.
  3. Subscribe every desired topic: on the first reconcile of the process, again, so a subscription lost by
     Firebase heals and §5.4's idempotent re-subscription holds; afterwards, only the missing ones.
  4. Write the stored set after each successful operation, so a failure leaves the stored set telling the truth.
     Set `cleanupDone` only when every cleanup unsubscribe succeeded.
- **Trigger:** `RefreshAllDataUseCase` calls `pushTopicsSync.request()` right after the `syncNodes` step, whatever
  its result. At that point the node and its enabled languages are final. This covers the start, a node change
  (`ChangeNodeUseCase`), the in-app language dialog, a language changed in the system settings (`onResumed`),
  and the node's enabled languages changing. The sync never waits for it: Firebase's topic tasks can stay pending
  for a long time offline.
- Alternative: observe `selectedNode` plus the language. Rejected, because the language is not observable on
  either platform. The sync is already the single place where the scope changes.

### D3. Payload parsing in `domain/PushMessage.kt`

```kotlin
enum class PushType { News, Offer }                         // "news", "offers"
data class PushTarget(val type: PushType, val id: String)
data class PushMessage(val target: PushTarget, val title: String?, val message: String?, val entityName: String?)
fun parsePush(data: Map<String, Any?>, title: String?, body: String?): PushMessage?
```

- `type` and `id` come from the data. A blank `id` or an unknown `type` returns `null`, which is logged with
  Kermit (spec "Push contents").
- `title` and `message` are the notification's, or the data's `title` / `message` when the notification has
  none.
- `entityName` is `proveedora`, blank → null.
- Values are read with `toString()`, because KMPNotifier's payload is `Map<String, *>`: Android extras and iOS
  `userInfo`.

### D4. Foreground: a `PushDialog` route over the current screen

- `NavigationViewModel` collects `holder.foreground` and emits `UiAction.ShowPushDialog(route)`, where
  `Routes.PushDialog(type, id, title, message, entityName)` is serializable, so it survives rotation.
  `Navigation` replaces the top entry when it is already a `PushDialog` (spec "replace it"), otherwise it
  appends (`showPushDialog`, a plain back-stack function in `features/push/ui/navigation.kt` with its own JVM test,
  pulled out of `Navigation` by the adversarial review).
- `features/push/ui/navigation.kt` declares `entry<Routes.PushDialog>(metadata = dialog)` with `PushDialog`, a
  stateless composable with no ViewModel. Its texts depend only on the route. "Ver … completa" removes the
  dialog and appends `NewsDetail(id)` / `OfferDetail(id)`; "Cerrar" and back remove it.
- The texts come from a pure function `pushDialogTexts(message)`: the title resource with the entity name,
  and the button resource. The message is an `AnnotatedString`: the bold title, a blank line, then the message.
  This matches the legacy `<b>%s</b><p>%s`, where `<p>` adds a paragraph break.
- Look: measured against the legacy dialog on the Android 8.1 emulator. The legacy "Cerrar" is AppCompat's
  *neutral* button, at the dialog's left edge with "Ver … completa" on the right. *Corrected at apply time:* the
  entry is a back-stack dialog, which doc 04 ("Dialog entries") draws with **`MesDialogPanel`**, not
  `MesAlertDialog` (that would open a second window). `MesDialogPanel` gets an optional `neutralButton` (declared
  before `text`, so callers keep the text as a trailing lambda), laid out with `SpaceBetween` so a long label stays
  on one line; the other dialogs do not change.

### D5. Data-only pushes with no UI started → a local notification

The server sends notification messages, so in the background Android and iOS show them without our code. A
data-only push (legacy-supported, not sent today) reaches the listener even in the background. `Navigation`
sets `holder.uiStarted` from a `LifecycleStartEffect`. When the UI is not started, `KmpNotifierPushService` posts
the push itself with `KMPNotifier.localNotifier.notify { title; body; payloadData = data }`, which uses the
configured channel. Otherwise it sets `foreground`. This keeps the legacy branch with no new screen state.

### D6. Opening from a notification

- Android: `MainActivity.onCreate` calls `KMPNotifier.onCreateOrOnNewIntent(intent)` only when
  `savedInstanceState == null`, and `onNewIntent` always calls it. A recreated activity therefore does not open
  the detail again (spec "Rotation after opening").
- iOS: the delegate emits `onNotificationClicked`.
- `holder.opened` ← `parsePush(...)?.target`. `NavigationViewModel` collects it. When no node is selected
  (onboarding or node selection), it only consumes. Otherwise it emits `UiAction.OpenOnTop(route)`, and
  `Navigation` appends the detail to the current back stack. On a cold start that back stack is `[Home]`, so
  back returns home (spec).
- Alternative: `replaceAll(base + detail)`, as deep links do. Rejected, because the legacy tap opened the detail
  over whatever was shown, and keeping it is less surprising.

### D7. Details fetch an item that is not stored

- RemoteDS: `getNewsItem(nodeId, id)` → `GET nodePath(nodeId, "news/$id/")`, and `getOffer(nodeId, id)` →
  `"offers/$id/"`. They reuse `NewsResponse` / `OfferResponse`.
- Repository: `fetchNews(id)` / `fetchOffer(id): ApiResult<Boolean>` upsert the mapped row (the DAO's existing
  `@Upsert`, no schema change). As in the list syncs, the answer is discarded when the node changed in flight; the
  `Boolean` says whether the row was stored (false also with no node selected).
- The ViewModels get a fetch state (`NotStarted` / `Running` / `Done`). When the first stored emission is `null`,
  they show loading and call the fetch once. After a stored row they end the loading only once their own `state`
  shows it: Room re-emits a moment after the write, so ending it when the fetch returns flashed "not found" for a
  frame (adversarial review). A 404, a failure or a discarded answer ends it at once. The existing `notFound` /
  `notAvailable` follow. The next sync's
  `replaceAll` keeps the item, because the server lists it. Every detail open gets this, not only pushes, which
  is harmless: a removed item just costs one 404.
- Alternative: run a full sync on a push tap. Rejected, because it is slower (it downloads every entity) and
  the detail would wait for unrelated content.

### D8. Notification permission on the Highlighted tab

- `HighlightedViewModel` gets `onPermissionState(NotificationPermission)`, using
  `enum { Granted, NotDetermined, Denied, DeniedAlways }` as in `CameraPermission`. `NotDetermined` gives
  `UiAction.RequestNotificationPermission`, `Denied` sets `rationaleShown` (the legacy dialog), and
  `Granted` / `DeniedAlways` do nothing. "Aceptar" emits the request action, "Cancelar" closes the dialog.
- `HighlightedScreen` binds a `PermissionsController` (`BindEffect`). On each first composition of the tab it
  reads `getPermissionState(Permission.REMOTE_NOTIFICATION)` (moko `permissions-notifications`) and passes it to
  the ViewModel. Moko reports `Granted` below API 33. On iOS a first `NotDetermined` asks, and
  `Denied` / `DeniedAlways` is never re-asked (spec).
- KMPNotifier on iOS: `askNotificationPermissionOnStart = false`, so the tab decides on both platforms.

### D9. Android setup

- `androidApp`:
  - the `com.google.gms.google-services` plugin, latest (4.6.0 at proposal time; check it works with AGP 9.4.1);
  - `google-services.json` in `.gitignore`, documented next to `instance.properties` in the README. It is
    copied locally from the legacy `app/src/release/google-services.json` (project `app-mes`, which contains
    `net.mercadosocial.moneda`). The plugin's own error names the missing file.
- Manifest meta-data:
  - `com.google.firebase.messaging.default_notification_channel_id` = `channel_news_offers`;
  - `default_notification_icon` = `@drawable/ic_notification`. *At apply time:* no vector of the MES mark exists
    (the launcher's vector foreground is the template's), so it is a white PNG per density generated from the alpha
    of the legacy `ic_mes_v3_green`, the small icon of the legacy app's own notifications;
  - `default_notification_color` = the legacy `colorPrimary`.
- `shared/androidMain/features/push/data/AndroidPushSetup.kt`, called from `MesApp.onCreate` after Koin, with
  the icon id from `androidApp`:
  1. delete `channel_payments_notifs` and FCM's fallback channel `fcm_fallback_notification_channel`
     ("Miscellaneous") when they exist (user decision, 2026-11-25: the settings list only "Noticias y ofertas";
     a user's choice to silence the fallback channel is not carried over);
  2. create or update `channel_news_offers` (`IMPORTANCE_DEFAULT`, the same as FCM's fallback channel, which is
     what legacy users actually had), with the name and description read from `composeResources` with
     `runBlocking`, before the first notification is possible. *Corrected by the adversarial review:* those texts
     follow `Locale.getDefault()`, and below Android 13 AppCompat makes the in-app language the default locale
     only when it creates the activity, so at app start they are in the phone's language. `MainActivity.onCreate`
     therefore calls `refreshChannelTexts()` after `super.onCreate`, which renames the channel in the app language
     (also right after an in-app language change, which recreates the activity). Checked on the Android 8.1
     emulator (Spanish system, Basque app): "Noticias y ofertas" with only the process started, "Albisteak eta
     eskaintzak" once the activity starts;
  3. `KMPNotifier.initialize(context, NotificationPlatformConfiguration.Android(iconId, showPushNotification = false, notificationChannelData = NotificationChannelData(id = "channel_news_offers", …)), FirebasePush)`;
  4. `KmpNotifierPushService.start()`;
  5. debug builds (`AppConfig.isDebug`) log the FCM token with Kermit at info level (user decision 2: test sends
     go to this token from the Firebase console).
- `LegacyDataMigration` removes the three legacy keys (spec), with tests as for the other keys.

### D10. iOS: code compiled on Linux, Xcode left to the Mac

- Dependencies: `api(kmpnotifier-push-firebase)` in `commonMain`, plus `export(...)` of `kmpnotifier-core`,
  `-local` and `-push-firebase` in the framework, as the README requires.
- `iosMain/features/push/data/IosPushSetup.kt`: `fun initPush()` (exposed in the framework). It runs
  `KMPNotifier.initialize(NotificationPlatformConfiguration.Ios(showPushNotification = false, askNotificationPermissionOnStart = false), listOf(FirebasePush))`,
  then `start()`. It is not called from Swift yet.
- `docs/plan.md` action 1 lists the Mac steps:
  - an iOS app in the Firebase project and its `GoogleService-Info.plist` (git-ignored);
  - the APNs key uploaded to Firebase;
  - the `firebase-ios-sdk` SPM package (FirebaseMessaging ≥ 12.14.0) in Xcode;
  - the Push Notifications and Background Modes (remote notifications) capabilities;
  - in `iOSApp.swift`, an `AppDelegate` that calls `FirebaseApp.configure()` and `initPush()`, sets
    `Messaging.messaging().apnsToken`, and forwards `didReceiveRemoteNotification`;
  - then the device checks.
- Verified on Linux: `compileKotlinIosSimulatorArm64` and `compileTestKotlinIosSimulatorArm64`.

### D11. Tests

- **JVM (`commonTest`):**
  - `PushTopicsTest`: names, lower case, cleanup set, no node;
  - `PushTopicsSyncTest`, with a fake `PushService` that records calls and can fail: first run, node change,
    language change, failure keeps the stored set and retries, cleanup once, re-subscribe once per process;
  - `PushMessageTest`: news, offer with and without `proveedora`, data-only title, unknown type, blank id,
    non-string values;
  - `PushDialogTextsTest`;
  - `NavigationViewModelTest`: foreground → dialog action, opened → detail action, no node → consumed only;
  - `RefreshAllDataUseCaseTest`: the request after the nodes step, also when it fails;
  - `NewsRepositoryTest` / `OffersRepositoryTest` with `MockEngine`: by-id path with trailing slash, upsert,
    404, node changed in flight;
  - the detail ViewModel tests: fetch once when missing, loading, then found or not found;
  - `HighlightedViewModelTest`: the four permission states;
  - `LegacyDataMigrationTest`: the three keys.
- **Device (`androidDeviceTest`):**
  - `PushDialogUiTest`: texts, buttons, the neutral position, back;
  - `AndroidPushSetupTest`: channel created with its name, legacy channel deleted;
  - the `MesAlertDialog` neutral slot.
- **Manual, on the phone** (user decision 2): the user sends to the logged token from the Firebase console.
  The checks:
  - foreground news and offer dialogs;
  - background and closed notifications with the channel and icon;
  - tap → detail, including an item not yet synced;
  - rotation;
  - the permission prompt on the Android 15 emulator (the phone is Android 11, below 13).
- **iOS:** compile only (D10).

## Risks / Trade-offs

- [The google-services plugin may not support AGP 9.4.1] → Check it first (task 1). Fallback: a small
  `androidApp` Gradle task that reads `google-services.json` and generates the same `resValue`s (`google_app_id`,
  `gcm_defaultSenderId`, `google_api_key`, `project_id`), which are all Firebase needs at runtime.
- [Debug builds use the production Firebase project] → No test ever subscribes a test topic or sends to a topic.
  Console sends go to the logged token only. The phone stays subscribed to the real topic of its node, as a
  legacy user's phone is.
- [After U17 the iOS app needs the Firebase package to link] → The iOS app cannot be built here anyway (no
  Mac). The first Mac step in `docs/plan.md` is adding the package, so nobody builds the app without the
  instructions.
- [The legacy subscription state is unknown on update] → The one-off cleanup (D2) unsubscribes every other
  variant of the current node's topics. A legacy install whose topics belonged to a *different* node than the
  one migrated cannot happen: the legacy app moved them with each node change.
- [Translated channel names change only when the app's screen opens] → Accepted (spec). A process started by a
  push alone keeps the previous name; Android shows the name only in the system settings.
- [Opening a detail always fetches when the item is missing, even outside pushes] → At most one request per
  open. Offline it fails fast to the existing "not found" / "not available" message.
- [KMPNotifier 2.0.0 is a new major] → Its sources were read for the three paths used (foreground listener,
  click intent, topics). The device checks above exercise each one.

## Migration Plan

- First start after the update:
  - `LegacyDataMigration` removes the three keys;
  - `AndroidPushSetup` deletes `channel_payments_notifs` and creates `channel_news_offers`;
  - the first sync triggers the reconcile, which cleans up the legacy topics once and subscribes the current two.
- Rollback (reinstalling the legacy app is a downgrade, outside Play): the legacy app subscribes on its next node
  change, and its own multilanguage cleanup flag is gone, so it would unsubscribe `<sn>_news` again. Harmless.
- Forks: their own `google-services.json`, and topics named after their nodes' shortnames.

## Open Questions

- The Basque channel texts ("Albisteak eta eskaintzak", "Merkatu Sozialeko albiste eta eskaintza berrien
  abisuak") go to the native review list (plan item 5). This doesn't change the design.
