# registration Specification

## Purpose

Joining the selected Social Market: the app has no registration form of its own, so it sends the user to
the node's web registration for a consumer or an entity.

## Requirements

### Requirement: Registration links

The registration screen, titled "New registration", SHALL show "Select your profile" and one button for
each web registration link the selected node has: "Consumer" and "Entity". Tapping a button SHALL open its
link in the in-app browser. A link that is missing or not a web address SHALL hide its button.

#### Scenario: Node with both links

- **WHEN** the node has a consumer and an entity registration link and the user opens the registration
  screen
- **THEN** "Consumer" and "Entity" are shown, and tapping "Entity" opens the entity registration page

#### Scenario: Node with only the consumer link

- **WHEN** the node's entity registration link is empty
- **THEN** only "Consumer" is shown

### Requirement: Open the registration screen

The registration screen SHALL open from "Register" in the drawer's account header and from the login
screen's "Don't have an account? Register!". Back SHALL return to where it was opened.

#### Scenario: From the login screen

- **WHEN** the user taps "Don't have an account? Register!" on the login screen
- **THEN** the registration screen opens, and back returns to the login screen

#### Scenario: From the drawer

- **WHEN** a logged-out user taps "Register" in the drawer
- **THEN** the registration screen opens

### Requirement: Localized registration texts

The registration texts SHALL be shown in the app language (Spanish or Basque), reusing the legacy app's
texts.

#### Scenario: Basque app

- **WHEN** the app language is Basque
- **THEN** the screen shows "Erregistro berria", "Kontsumitzailea" and "Entitatea"
