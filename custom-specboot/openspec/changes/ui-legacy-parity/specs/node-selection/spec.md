# Spec Delta

## MODIFIED Requirements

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
