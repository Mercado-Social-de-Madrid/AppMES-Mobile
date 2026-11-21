# Design

## Context

See `proposal.md` (Why) and the specs (`app-shell`, `node-selection`). Current state after Phase 0b:

- `NavigationViewModel.startRoute` is `Routes.NodeSelection` or `Routes.News`; the news list is a route
  with its own `AppScaffold` and a "change node" action.
- `Node` (domain, `@Serializable`, stored as JSON by `NodeCacheDS`) has `id`, `name`, `shortname`,
  `enabledLangs`. `NodesRepository.syncNodes()` already refreshes the stored selected node from the
  `nodes/` list, and the live `nodes/` list carries every node field (checked 2026-11-20), so no
  `nodes/{id}` call is needed.
- `LegacyDataMigration` decodes the legacy `current_node` with `NodeResponse` and `toDomainNode()`.
- Web links go through Compose's `LocalUriHandler` (doc 05, Festiverso difference #8).
- Legacy reference (read-only): `ui/main/MainActivity.java` (bottom bar, drawer, `updateMenuViewsByNode`),
  `ui/main/MainPresenter.java` (`checkLastVersionChanges`), `res/menu/navigation_{bottom,drawer}.xml`,
  `res/layout/view_header_menu.xml`, `ui/main/NodeSocialProfileAdapter.java`, `ui/info/InfoMesActivity.java`,
  `util/VersionChangesUtil.kt`, `model/Node.java`, `model/SocialProfile.java`.

## Goals / Non-Goals

**Goals:**
- One home route that owns the tabs and the drawer, so later units only plug a tab body or a drawer item in.
- Web links open in an in-app browser everywhere without changing any caller.
- Every new node field survives the stored-JSON round trip and the legacy migration.

**Non-Goals:**
- Per-tab back stacks: details are pushed on the single app back stack above `Home`.
- Generic "feature flag" infrastructure: visibility comes straight from node fields.

## Decisions

### D1. `Routes.Home` hosts the tabs; tabs are not routes

```mermaid
flowchart TB
    Nav[Navigation / NavDisplay] --> NS[Routes.NodeSelection]
    Nav --> Home[Routes.Home: HomeScreen]
    Nav --> ND[Routes.NewsDetail]
    Nav --> Login[Routes.Login]
    Home --> Drawer[ModalNavigationDrawer: AppDrawer]
    Home --> Bar[Scaffold + NavigationBar]
    Bar --> T1[MemberCard tab: placeholder]
    Bar --> T2[Entities tab: placeholder]
    Bar --> T3[Highlighted tab: NewsScreen]
```

`HomeScreen(viewModel, onNewsClick, onLoginClick, onChangeNodeClick)` renders the drawer, the bottom bar and
the selected tab's body. Each tab body is wrapped in `rememberSaveableStateHolder().SaveableStateProvider(tab)`,
so its scroll state survives tab switches; tab ViewModels (`NewsViewModel`) live in the `Home` entry's
`ViewModelStore`. `Routes.News` is removed (the news list is no longer a destination); `NewsDetail` stays.

*Alternative*: one route per tab with `replaceAll` on tab change — loses tab state, and back behaviour
becomes "previous tab" instead of "leave the app" (legacy).

### D2. `HomeViewModel` owns tab visibility and the drawer model (reactive, style A)

```kotlin
data class HomeUiState(
    val tabs: List<HomeTab>,            // MemberCard only when node.memberCardEnabled
    val selectedTab: HomeTab,           // coerced to Entities when no longer in tabs
    val drawer: DrawerModel?,           // null until a node is stored
    val versionNotesDialog: VersionNotesDialog?,
    val messages: List<UserMessage>,
)
```

`state` = `combine(nodesRepository.selectedNode, selectedTab, dialog, messages)`. `DrawerModel` holds the
node name, `showAccountHeader`, `infoPageUrl`, `contactEmail`, `webpageLink`, `socialProfiles` and
`appVersion` — the screen only renders it. The selected tab is kept in `SavedStateHandle` (survives
process death); `KoinGraphTest` gets `SavedStateHandle` as an extra type. If Koin's `viewModelOf` cannot
inject `SavedStateHandle` on this setup, fall back to `rememberSaveable` in `HomeScreen` for the tab and keep
the coercion in the ViewModel (`visibleTab(selected)`).

### D3. In-app browser as Compose's `UriHandler`

`expect @Composable fun rememberAppUriHandler(): UriHandler` (`util/`), provided at the root:
`App()` = `AppTheme { CompositionLocalProvider(LocalUriHandler provides rememberAppUriHandler()) { Navigation() } }`.

- **Android**: `http`/`https` → `CustomTabsIntent.Builder().build().launchUrl(LocalContext activity, uri)`;
  other schemes → `ACTION_VIEW`. `ActivityNotFoundException` is rethrown as `IllegalArgumentException`,
  the same contract as Compose's default handler. Launching needs no `<queries>` entry.
- **iOS**: `http`/`https` → present `SFSafariViewController` from the top-most presented view controller of
  the key window; others → `UIApplication.openURL`, with `IllegalArgumentException` when `canOpenURL` is false.

Callers keep using `LocalUriHandler.current.openUri()`. Drawer callbacks catch `IllegalArgumentException` and
queue a `UserMessage` ("No app can open this link").

*Alternatives*: an `InAppBrowser` Koin service (needs the current activity, so an activity holder — more
moving parts); `LinkOpener` `expect object` (rejected by doc 08 #8).

### D4. Node fields and logo URLs

`Node` gains `contactEmail`, `webpageLink`, `infoPageUrl` (`String?`), `selfRegisterAllowed` (default
`false`), `memberCardEnabled` (default `true`, as the legacy model) and `socialProfiles: List<SocialProfile>`
(`name`, `url`, `logoUrl`), all with defaults so a node stored by Phase 0b still decodes.
`NodeResponse` gains the matching `@SerialName`s; blank strings map to `null`. `toDomainNode(mediaUrl)` resolves
a relative logo path against `ApiEndpoint.mediaUrl` (absolute `http…` kept), like news banners;
`NodesRepository` and `LegacyDataMigration` receive `ApiEndpoint`. Other API fields (`balance_badge`,
`register_*_url`, coordinates) are added by the units that use them.

### D5. "What's new"

```mermaid
sequenceDiagram
    participant VM as HomeViewModel
    participant UC as WhatsNewUseCase
    participant C as WhatsNewCacheDS (Settings)
    VM->>UC: pendingVersion(versionNotes.codes)
    UC->>C: seenVersionCode
    alt current code has notes and > seen
        UC-->>VM: current code
        VM->>UC: markSeen(code)
        VM->>VM: show dialog (current version notes)
    else
        UC-->>VM: null
    end
```

- Notes data: `features/home/ui/VersionNotes.kt`, `val versionNotes: List<VersionNotes>` (`versionCode`,
  `versionName`, `StringResource`), newest first, seeded with the legacy 4.8.0 (1002) and 4.7.4 (474) texts
  (es + eu). Resources stay in the UI layer; the use case only sees version codes.
- `WhatsNewCacheDS` key `whats_new_seen_version_code`. Marked seen when shown, as the legacy app did.
- Legacy `last_version_changes_seen` is removed by `LegacyDataMigration` and never read: the KMP release is
  a new app with its own notes.

### D6. `AppInfo` platform service

`interface AppInfo { val versionName: String; val versionCode: Long }` in `util/`, bound in both
`platformModule`s: Android `PackageManager` + `PackageInfoCompat.getLongVersionCode`; iOS
`CFBundleShortVersionString` / `CFBundleVersion` (`toLongOrNull() ?: 0`).

### D7. Scaffold layering and the menu button

Outer `Scaffold` (bottom bar, `contentWindowInsets` for the navigation bar only) wraps each tab's own
`AppScaffold` (top bar). `AppScaffold` gains `onMenu: (() -> Unit)?` (menu icon in place of the back arrow)
and `contentWindowInsets`, so insets are not applied twice. `NewsScreen` drops `onChangeNodeClick` and takes
`onMenu`. Drawer back: `AppBackHandler(enabled = drawerState.isOpen) { close }`.

### D8. Contact e-mail

`mailto:<address>?subject=<url-encoded localized subject>` through the `UriHandler` (D3). Subject string
`contact_email_subject` = "Contacto desde la app" / "Aplikaziotik kontaktua" (legacy text without "Android").

## Risks / Trade-offs

- [Nested `Scaffold`s double the insets] → explicit `contentWindowInsets` (D7); checked on the Android 15
  emulator (edge-to-edge) and Android 8.1.
- [`SavedStateHandle` injection with Koin on KMP] → fallback described in D2.
- [`SFSafariViewController` presentation can't be tested on Linux] → iOS compiles here; behaviour checked
  on a Mac with the other pending iOS checks.
- [Phase 0b installs have a stored node without the new fields until the first sync] → defaults hide the
  optional items; the start sync fills them (internal testers only).
- [Fixture from the live API contains the server host in `info_page_url`] → rewrite it with `TEST_HOST`.

## Migration Plan

No server change. On update: the stored node decodes with defaults, the start sync fills the fields; legacy
installs get the fields from `current_node` and lose `last_version_changes_seen`. Rollback: revert the change;
the extra fields in the stored JSON are ignored by the older `Node` (`ignoreUnknownKeys`).
