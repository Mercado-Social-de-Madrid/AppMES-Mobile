# node-selection Specification

## Purpose

Lets the user choose the territorial node (Madrid, Navarra/Euskadi, La Rioja, Aragón, Murcia…) that scopes
all the content the app shows, keeps that choice across launches, and lets the user change it later.

## Requirements

### Requirement: Node selection on first launch

When no node has been selected yet, the app SHALL open on a node-selection screen instead of the content
screens. The screen SHALL list the nodes returned by the API that are marked visible, as the legacy node
buttons with their names in capitals, in the order the API returns them. There is no default node.

#### Scenario: First launch shows the node list

- **WHEN** the app starts and no node has ever been selected
- **THEN** the node-selection screen is shown with every visible node from the API

#### Scenario: Hidden nodes are not offered

- **WHEN** the API returns a node with `visible: false`
- **THEN** that node does not appear in the list

#### Scenario: Node list cannot be loaded

- **WHEN** the node-selection screen is shown and the node list request fails (no connection or server
  error)
- **THEN** an error message is shown with a retry action, and retrying requests the list again

### Requirement: Selecting a node

Selecting a node SHALL persist it on the device and take the user to the node's content (the home screen,
on its "Entities" tab). Back navigation from there SHALL NOT return to the node-selection screen.

#### Scenario: User picks a node

- **WHEN** the user selects "Madrid" on the node-selection screen
- **THEN** Madrid is stored as the selected node, the home screen for Madrid is shown on "Entities", and
  pressing back leaves the app instead of reopening node selection

### Requirement: Selected node persists across launches

Once a node is selected, later launches SHALL open directly on the node's content, including when the
device is offline.

#### Scenario: Relaunch with a selected node

- **WHEN** the app starts and a node was selected in a previous session
- **THEN** the home screen for that node is shown without passing through node selection

#### Scenario: Relaunch offline

- **WHEN** the app starts offline and a node was selected in a previous session
- **THEN** the home screen for that node is shown, and its "Highlighted" tab shows the stored news

### Requirement: Changing the node

The user SHALL be able to open node selection again from the drawer's "Change Social Market" item, as a
dialog with the legacy node buttons and the warning that changing node logs the user out, and choose a
different node. After a change, no content of the previous node SHALL be shown.

#### Scenario: User switches from Madrid to Navarra

- **WHEN** the user opens node selection from the drawer and selects "Navarra" while Madrid was selected
- **THEN** Navarra becomes the selected node, Madrid's news is no longer shown, and Navarra's news is
  loaded

#### Scenario: User reselects the same node

- **WHEN** the user opens node selection and selects the node that is already selected
- **THEN** the stored content of that node is kept and the home screen is shown

#### Scenario: Logout warning

- **WHEN** the user opens node selection from the drawer
- **THEN** the dialog warns that changing the Social Market logs the user out

### Requirement: Selected node kept when updating from the legacy app

On Android, when the app is installed as an update of the legacy app and the legacy app had a node
selected, that node SHALL be taken as the selected node, so the user does not see node selection again.
The legacy value SHALL be migrated once, including the node's contact e-mail, website, information page,
self-registration and member-card settings and social profiles.

#### Scenario: Update from the legacy app

- **WHEN** the app starts for the first time on an Android device where the legacy app stored Madrid as
  the current node
- **THEN** Madrid is the selected node and the home screen is shown directly, with Madrid's drawer items
  before the first sync finishes

#### Scenario: Unreadable legacy value

- **WHEN** the legacy stored node cannot be read
- **THEN** it is ignored and the node-selection screen is shown
