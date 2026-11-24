# member-check Specification

## Purpose
Lets an entity of a Social Market confirm, at the counter, whether a person is an active member, by scanning the
member's QR code, typing the member id, or opening a member card link, before giving the network's discount.

## Requirements

### Requirement: Member check entry points

When an entity is logged in, the "Member card" tab's toolbar SHALL show a "scan QR code" button and a "check
member id" button. A logged-out user or a logged-in person SHALL see neither.

#### Scenario: Entity on the card tab

- **WHEN** an entity is logged in and selects "Member card"
- **THEN** the toolbar shows the scan button and the member id button

#### Scenario: Person on the card tab

- **WHEN** a person is logged in and selects "Member card"
- **THEN** the toolbar shows neither button

#### Scenario: Other tabs

- **WHEN** an entity selects "Entities" or "Highlighted"
- **THEN** neither button is shown

### Requirement: Scan a member's QR code

The scan button SHALL open a full-screen camera scanner with the text "Enfoca al código QR de la socia" and a way
back. A member card code SHALL close the scanner and start the check with the code's node and member id. Any other
code SHALL show "El enlace no es válido" and the scanner SHALL keep scanning.

#### Scenario: Member card code

- **WHEN** the entity scans a code reading `<public site>socia/?city=ara&member_id=1234`
- **THEN** the scanner closes and member 1234 of Aragón is checked

#### Scenario: Another code

- **WHEN** the entity scans a code that is not a member card link of this app's public site
- **THEN** "El enlace no es válido" is shown and the scanner stays open

#### Scenario: Leave the scanner

- **WHEN** the entity presses back or the top bar's back arrow in the scanner
- **THEN** the scanner closes and nothing is checked

### Requirement: Camera permission

The scanner SHALL ask for the camera permission when it opens without it. While the permission is refused, the
scanner SHALL show "Se necesita acceder a la cámara de tu móvil para escanear el código" and a button that opens
the app's system settings.

#### Scenario: First scan

- **WHEN** the entity opens the scanner for the first time
- **THEN** the system asks for the camera permission, and the camera starts once it is granted

#### Scenario: Permission refused

- **WHEN** the camera permission is refused
- **THEN** the scanner shows the legacy text and a settings button, and no camera

### Requirement: Check a typed member id

The member id button SHALL open a dialog titled "Introduce número de socia" with a text field, "Comprobar" and
"Cancelar". "Comprobar" SHALL check that member id in the selected node. An empty or blank id SHALL not be sent:
the field SHALL be marked as required.

#### Scenario: Typed id

- **WHEN** an entity of Madrid types 1234 and taps "Comprobar"
- **THEN** member 1234 of Madrid is checked

#### Scenario: Empty id

- **WHEN** the field is empty or blank and the entity taps "Comprobar"
- **THEN** no request is sent and the field is marked as required

### Requirement: Keyboard closes on submit

Submitting the member id dialog, with "Comprobar" or the keyboard's action, SHALL close the software keyboard.

#### Scenario: Comprobar

- **WHEN** the keyboard is open in the member id dialog and the entity taps "Comprobar"
- **THEN** the keyboard closes and the check starts

#### Scenario: Keyboard action

- **WHEN** the entity presses the keyboard's action in the member id field
- **THEN** the keyboard closes and the check starts

### Requirement: Member status check

A check SHALL ask the server for the member's status in the given node and show "Comprobando socia: <id>" with a
progress indicator meanwhile. The result SHALL be a dialog with a green check and "Socia ACTIVA" for an active
member, or a red cross and "Socia INACTIVA" for an inactive one, the text "Número de socia: <id>" and a "Atrás"
button that closes it.

#### Scenario: Active member

- **WHEN** the server answers that member 1234 is active
- **THEN** the dialog shows the green check, "Socia ACTIVA" and "Número de socia: 1234"

#### Scenario: Inactive member

- **WHEN** the server answers that member 1234 is not active
- **THEN** the dialog shows the red cross, "Socia INACTIVA" and "Número de socia: 1234"

#### Scenario: Close the result

- **WHEN** the entity taps "Atrás" or presses back on the result
- **THEN** the dialog closes and the screen below is shown again

### Requirement: Member status errors

An unknown member SHALL show "No se ha encontrado el número de socia". Without a connection the app SHALL show
"No hay conexión a Internet". Any other failure SHALL show the server's message, or the generic error.

#### Scenario: Unknown member

- **WHEN** the server answers 404 for the member id
- **THEN** "No se ha encontrado el número de socia" is shown

#### Scenario: Offline

- **WHEN** the check runs without a connection
- **THEN** "No hay conexión a Internet" is shown

### Requirement: Member card links open the app

On Android, a link to `<public site>socia/…` SHALL open the app (App Link verified against the public site). The
link's `city` and `member_id` SHALL be checked as a scan is, over the screen the app shows. A link without
`city` or `member_id` SHALL show "El enlace no es válido". The public site SHALL be the one the app's instance
configuration sets, so a fork's links open the fork's app.

#### Scenario: Camera scan of a card

- **WHEN** an entity scans a member card with the phone's camera app and opens the link
- **THEN** the app opens and checks that member

#### Scenario: Link without member id

- **WHEN** the app is opened with `<public site>socia/?city=mad`
- **THEN** "El enlace no es válido" is shown

#### Scenario: Other links of the site

- **WHEN** a link to `<public site>qr/…` or any other path than `socia` is opened
- **THEN** it opens in the browser, not in the app

### Requirement: Only entities check members

When a member card link opens the app and the user is not logged in as an entity, the app SHALL show "Solo las
entidades registradas en la app pueden comprobar el estado de una socia" with an "Entendido" button, and check
nothing.

#### Scenario: Person opens a link

- **WHEN** a logged-in person, or a logged-out user, opens a member card link
- **THEN** the explanatory dialog is shown and no request is sent

### Requirement: Localized member check texts

The member check texts SHALL be shown in the app language (Spanish or Basque), reusing the legacy app's texts.

#### Scenario: Basque result

- **WHEN** the app language is Basque and an active member is checked
- **THEN** the dialog shows "Bazkidea AKTIBOA" and "Bazkide zenbakia: 1234"
