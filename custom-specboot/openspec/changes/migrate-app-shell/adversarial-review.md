# Adversarial review

**Scope**: OpenSpec change `migrate-app-shell` (inventory unit U1), branch `migrate-app-shell` (uncommitted
working tree on top of `validate-spec-with-news-feature`).
**Sources**: `proposal.md`, `design.md`, `specs/app-shell/spec.md`, `specs/node-selection/spec.md`, `tasks.md`;
`git diff` of the working tree (61 files) plus the new files under `features/home/`, `util/AppInfo*`,
`util/AppUriHandler*`, tests and docs. Reviewed in the implementing session (not an independent one).

## Spec and task alignment

| Requirement (app-shell) | Implementation | Evidence |
|---|---|---|
| Home screen tabs (order, member card flag, default Entities, card disabled while selected) | `HomeViewModel.tabsFor`, `selectedTab` coercion + reset collector | `HomeViewModelTest` (3 cases); device: Madrid 3 tabs, Navarra 2 |
| Tab contents (news in Highlighted, placeholders, state kept, back leaves) | `HomeScreen` + `SaveableStateProvider("<node>:<tab>")` | device: scroll kept across tabs, detail → back, back leaves the app |
| Navigation drawer (menu button, back closes, item closes) | `ModalNavigationDrawer`, `AppBackHandler`, `closingDrawer` | device |
| Drawer follows the node | `combine(selectedNode, …)` | `drawerFollowsANodeChange`, `aSyncRefreshOfTheSameNodeKeepsTheTab` |
| Account header | `DrawerModel.showAccountHeader` → `Routes.Login` | tests + device (Madrid yes, Navarra no; login placeholder) |
| Info page in the in-app browser | `rememberAppUriHandler` (Custom Tabs) | device: `CustomTabActivity`, close → home |
| Change Social Market (Entities after change, cancel keeps node) | node selection entry + `HomeViewModel` node-id reset | `changingTheNodeReturnsToEntities`; device |
| Contact links, subject, no e-mail app | `mailtoUri`, `tryOpenUri` → message | `mailtoEncodesTheSubject`, `aLinkNothingCanOpenQueuesAMessage`; device with Gmail disabled |
| Social profiles (logo, label, relative path) | `toDomainNode(mediaUrl)`, `AppDrawer.SocialProfiles` | `NodesMappersTest`; device: 5 logos from the media URL, labels in the a11y tree |
| Web links in the in-app browser everywhere | `LocalUriHandler` provided in `App()`; news detail uses `tryOpenUri` | `AppUriHandlerTest`, `aLinkNoAppCanOpenShowsAMessage` |
| What's new (menu) / after update / legacy record | `WhatsNewUseCase`, `versionNotes`, `LegacyDataMigration` | `WhatsNewUseCaseTest`, `HomeViewModelTest`, `legacyVersionChangesRecordIsDropped`; device: menu dialog |
| App version | `AppInfo` | `AndroidAppInfoTest`; device "Versión: 1.0" |
| Localized texts | es + eu strings | `StringResourcesTest`; device in Basque |

`node-selection` deltas: start/relaunch/selection land on `Routes.Home` (`NavigationViewModelTest`, device);
legacy update keeps the menu fields (`legacyNodeKeepsItsMenuFields`). Non-goals respected: no session/logout,
no sign-up, no language picker, no App Links (moved to U12, recorded in the inventory).

## Findings

| Severity | Area | Finding | Evidence | Fix / status |
|---|---|---|---|---|
| Major (fixed during 7.4) | code | Drawer open on every start: empty `drawerContent` while the node loads measures 0 wide | device, first launch and relaunch | `ModalDrawerSheet` always rendered; trap in `frontend-standards.md` |
| Major (fixed during 7.4) | code | After choosing a node from the drawer the home kept the previous tab: same-route `replaceAll` keeps the entry and its ViewModel | device | node-id reset in `HomeViewModel` + tests; doc 04 "Home screen" |
| Minor (fixed during 7.4) | code | "Entrar" button invisible (primary on primary) | device screenshot | `onPrimary` container |
| Minor (fixed here) | code | `HomeTab.valueOf(saved)` crashes on an unknown saved name (enum renamed, restored state) | code reading | `entries.firstOrNull`; test `anUnknownSavedTabFallsBackToEntities` |
| Minor (fixed here) | code | A social profile without logo, or with a broken one, was an invisible button | code reading | `fallback`/`error` placeholder icon |
| Minor (fixed here) | OpenSpec | Proposal Impact said `iosApp` unchanged; `Info.plist` gained `LSApplicationQueriesSchemes` | diff | proposal corrected |
| Minor (accepted) | code | "What's new" is marked seen when the ViewModel is created, so a process death while the dialog is open loses it | `HomeViewModel.init` | Same as the legacy app (marked when shown, dialog not restored) |
| Minor (accepted) | data | A node stored by Phase 0b has default menu fields until the first sync after the update (member-card tab shown, optional items hidden) | `Node` defaults | Internal testers only; design risk |
| Minor (follow-up) | tests | No automated UI test of `HomeScreen`: both device-found bugs are UI-level and only the ViewModel half is covered | no UI test library in the catalog | Propose a Compose UI test library before U3 |
| Question | platform | iOS not run: `SFSafariViewController` presentation from the deprecated `keyWindow` (multi-scene apps may get `nil` and fall back to Safari), `mailto` via `canOpenURL`, `IosAppInfo` | `compileKotlinIosSimulatorArm64` only | Check on a Mac with the Phase 0b iOS items |
| Question | i18n | Basque texts not taken from the legacy app: `coming_soon`, `open_menu`, `no_app_to_open_link`, `contact_email_subject` | `values-eu/strings.xml` | Native review |
| Question | verification | Automatic "What's new" after an update not seen on a device (debug versionCode 1 has no notes) | 7.4 note | Unit-tested; check on the first release candidate |

No security issue found: web links are restricted to `http(s)` before reaching Custom Tabs /
`SFSafariViewController`; other schemes go to `ACTION_VIEW` / `canOpenURL`, and failures become a message.
Node URLs come from the app's own API.

## Verdict

**PASS WITH GAPS** — every scenario is implemented and verified on Android (tests + both emulators); the
gaps are iOS runtime checks, a Basque review and a UI-test follow-up, none blocking for Android.

Archiving is **advisable** once the change is committed; the iOS checks join the pending Phase 0b iOS list.
