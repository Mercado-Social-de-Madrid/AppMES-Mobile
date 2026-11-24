# member-card Specification

## Purpose
The digital member card that a logged-in member of the selected Social Market shows to get the network's
discounts: who they are, their member type and number, whether they are active, and a QR code that entities scan.

## Requirements

### Requirement: Member card for a logged-out user

When no one is logged in, the "Member card" tab SHALL show the legacy text asking the user to log in or register,
an "Enter" button that opens the login screen and a "Register" button that opens the registration screen.

#### Scenario: Logged out

- **WHEN** a logged-out user selects "Member card"
- **THEN** the tab shows "Para ver tu carné de socia tienes que entrar con tu cuenta…", "Ya tengo cuenta" with
  "Entrar", and "No tengo cuenta" with "Registrarse"

#### Scenario: Enter

- **WHEN** the logged-out user taps "Entrar"
- **THEN** the login screen opens, and after logging in the home screen shows the "Member card" tab with the
  member's card (the legacy app opened "Entities")

#### Scenario: Back from the login screen

- **WHEN** the logged-out user taps "Entrar" and then leaves the login screen without logging in
- **THEN** the "Member card" tab is shown again

#### Scenario: Register

- **WHEN** the logged-out user taps "Registrarse"
- **THEN** the registration screen opens

### Requirement: Member card contents

When a member is logged in, the tab SHALL show their card: the profile image (round, or the default avatar when
there is none or it fails to load), the name (name and surnames for a person), the member type, "Número de
socia: <member id>", the QR code and the MES logo. The card SHALL update when the stored account changes.

#### Scenario: Person with a profile image

- **WHEN** a logged-in person with a profile image and member id 1234 selects "Member card"
- **THEN** the card shows their round profile image, their name and surnames, their member type,
  "Número de socia: 1234", a QR code and the MES logo

#### Scenario: No profile image

- **WHEN** the logged-in member has no profile image, or it cannot be loaded
- **THEN** the card shows the default avatar

#### Scenario: Account refreshed

- **WHEN** the card is shown and the start refresh brings a new name
- **THEN** the card shows the new name without leaving the tab

#### Scenario: New profile image

- **WHEN** the member opens the profile from the card, uploads a new profile image and goes back
- **THEN** the card shows the new image

#### Scenario: Logout while on the card

- **WHEN** the user opens the profile from the card and taps "Cerrar sesión"
- **THEN** the card tab is shown again, with the logged-out view

### Requirement: Member type

The card SHALL label an entity "socia proveedora", a person in an intercooperation agreement
"socia intercooperación" and any other person "socia consumidora", in lowercase, in the app language.

#### Scenario: Entity

- **WHEN** an entity is logged in
- **THEN** the member type reads "socia proveedora"

#### Scenario: Intercooperation person

- **WHEN** a person whose account is marked intercoop is logged in
- **THEN** the member type reads "socia intercooperación"

#### Scenario: Consumer person

- **WHEN** a person whose account is not marked intercoop is logged in
- **THEN** the member type reads "socia consumidora"

#### Scenario: Basque app

- **WHEN** the app language is Basque and a consumer person is logged in
- **THEN** the member type reads "kontsumitzaile bazkidea"

### Requirement: Member QR code

The QR code SHALL encode `<public URL>socia/?city=<shortname of the selected node>&member_id=<member id>`, where
the public URL is the instance's public website set in the app's configuration (for the Mercado Social network,
`https://mercadosocial.app/`), whatever server the app is built against.

#### Scenario: Member of Madrid

- **WHEN** member 1234 is logged in on Madrid (shortname `mad`)
- **THEN** the QR code reads `https://mercadosocial.app/socia/?city=mad&member_id=1234`

#### Scenario: Build against the test server

- **WHEN** the app is built against the test server and member 1234 is logged in on Madrid
- **THEN** the QR code still reads `https://mercadosocial.app/socia/?city=mad&member_id=1234`

### Requirement: Member without a member number

When the logged-in account has no member id, the card SHALL show the name, the member type and the profile image,
and, instead of the member number and the QR code, the text "Error. No se ha encontrado información de soci@".

#### Scenario: No member id

- **WHEN** a logged-in account without a member id selects "Member card"
- **THEN** no QR code and no member number are shown, and the error text is shown in their place

### Requirement: Inactive member banner

When the logged-in member is not active, the card SHALL show the banner "Socia INACTIVA" between the member data
and the QR code. An active member SHALL see no banner. The active state SHALL be the one the server last sent.

#### Scenario: Inactive member

- **WHEN** the stored account says the member is not active
- **THEN** the card shows "Socia INACTIVA" above the QR code, and still shows the QR code

#### Scenario: Active member

- **WHEN** the stored account says the member is active
- **THEN** no banner is shown

#### Scenario: Became inactive on the server

- **WHEN** the member was active at login and the start refresh reports `is_active: false`
- **THEN** the card shows the banner

### Requirement: Member card intro

The first time the "Member card" tab opens, logged in or not, the app SHALL show a dialog titled "Carnet soci@"
with the legacy intro text and an "Aceptar" button. Once dismissed, it SHALL never be shown again on that device.

#### Scenario: First visit

- **WHEN** the user selects "Member card" for the first time
- **THEN** the intro dialog is shown over the tab

#### Scenario: Later visits

- **WHEN** the user dismissed the intro and selects "Member card" again, also after restarting the app
- **THEN** no dialog is shown

### Requirement: Intro kept when updating from the legacy app

On the first launch after updating from the legacy app, the legacy record that the member card intro was seen
SHALL be migrated, then deleted.

#### Scenario: Intro seen in the legacy app

- **WHEN** a user who saw the intro in the legacy app updates and opens "Member card"
- **THEN** no intro dialog is shown, and the legacy record is gone

#### Scenario: Intro not seen in the legacy app

- **WHEN** a user who never opened the legacy member card updates and opens "Member card"
- **THEN** the intro dialog is shown

### Requirement: Profile from the member card

Tapping the profile image on the card SHALL open the profile, as the drawer's "My profile" does.

#### Scenario: Photo tapped

- **WHEN** the logged-in member taps their profile image on the card
- **THEN** the same screen as the drawer's "My profile" opens

### Requirement: Accessible member card

The profile image and the QR code SHALL have the legacy descriptions ("Imagen de perfil", "Código QR de carné de
socia") for screen readers, and the profile image SHALL be announced as a button.

#### Scenario: Screen reader

- **WHEN** a screen reader reads the card
- **THEN** it announces the profile image as a button labelled "Imagen de perfil" and the QR code as "Código QR de
  carné de socia"

### Requirement: Localized member card texts

The member card texts SHALL be shown in the app language (Spanish or Basque), reusing the legacy app's texts.

#### Scenario: Basque logged-out view

- **WHEN** the app language is Basque and a logged-out user selects "Member card"
- **THEN** the tab shows "Zure bazkide txartela ikusteko…", "Sartu" and "Izena eman"
