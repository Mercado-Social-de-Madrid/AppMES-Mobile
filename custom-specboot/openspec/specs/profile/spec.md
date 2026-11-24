# profile Specification

## Purpose
The logged-in member's own profile (legacy "Cuenta" screen): who they are in the selected Social Market, a new
profile image, logout, and the request to delete their account.

## Requirements

### Requirement: Opening the profile

The profile SHALL open from the drawer's logged-in account header and from the profile image on the member
card. It SHALL be a screen of its own, titled "Cuenta", with a back arrow that returns to where it was opened
from. It SHALL only be reachable while logged in.

#### Scenario: From the drawer

- **WHEN** a logged-in member taps the account header in the drawer
- **THEN** the "Cuenta" screen opens, and back returns to the home screen on the same tab

#### Scenario: From the member card

- **WHEN** a logged-in member taps their profile image on the member card
- **THEN** the "Cuenta" screen opens, and back returns to the member card

#### Scenario: Session ends while the profile is open

- **WHEN** the session ends while the profile is shown (expiry or a 401 on a request)
- **THEN** the profile is left, as every logged-in screen is on expiry

### Requirement: Profile contents

The profile SHALL show, from the stored account and without a request: the round profile image (or the
default avatar), "Cambiar imagen", the display name (a person's name and surnames, an entity's name), "Tipo"
with the member type, and "Mercado" with the selected node's name, followed by "Cerrar sesión" and "Eliminar
cuenta".

#### Scenario: Person

- **WHEN** a logged-in person "Ana Pérez" of Madrid opens the profile
- **THEN** it shows their image, "Ana Pérez", "Tipo" "Consumidora" and "Mercado" "Madrid"

#### Scenario: Entity

- **WHEN** a logged-in entity "La Colmena" opens the profile
- **THEN** it shows its image, "La Colmena" and "Tipo" "Entidad"

#### Scenario: No profile image

- **WHEN** the account has no profile image, or it cannot be loaded
- **THEN** the default avatar is shown in its place

#### Scenario: Account refreshed

- **WHEN** the stored account changes while the profile is open (the start refresh, or a new image)
- **THEN** the profile shows the new data without being reopened

### Requirement: Guest account type

For a guest account, "Tipo" SHALL show the legacy notice with the account's expiry date ("Cuenta invitada.
Válida hasta: <dd/MM/yyyy>") instead of "Consumidora".

#### Scenario: Guest with an expiry date

- **WHEN** a guest account valid until 2027-01-31 opens the profile
- **THEN** "Tipo" shows "Cuenta invitada." and "Válida hasta: 31/01/2027"

#### Scenario: Guest without a date

- **WHEN** a guest account for which the API sent no expiry date opens the profile
- **THEN** "Tipo" shows "Consumidora"

### Requirement: Camera permission for the profile image

"Cambiar imagen" SHALL ask for the camera permission when it is not granted. When the user refused it before
and the system still allows asking, the legacy explanation SHALL be shown first, with "Adelante" (ask) and
"Cancelar" (go on without the camera). Without the permission, the gallery SHALL open directly.

#### Scenario: Permission granted

- **WHEN** the member taps "Cambiar imagen" and grants the camera permission (or had granted it)
- **THEN** they can choose between taking a photo and picking an image from the gallery

#### Scenario: Permission refused

- **WHEN** the member refuses the camera permission
- **THEN** the gallery picker opens

#### Scenario: Asked again after a refusal

- **WHEN** the member, who refused the permission once, taps "Cambiar imagen" again
- **THEN** "Se necesita acceder a la cámara de tu móvil para hacer foto de perfil…" is shown with "Adelante"
  and "Cancelar"; "Adelante" asks for the permission, "Cancelar" opens the gallery picker

#### Scenario: Permission permanently refused

- **WHEN** the system no longer allows asking for the camera permission
- **THEN** the gallery picker opens without a prompt

### Requirement: Choosing the image

The member SHALL be able to take a photo with the camera or pick an existing image from the gallery. Closing
the camera or the picker without an image SHALL change nothing and show nothing.

#### Scenario: Photo taken

- **WHEN** the member takes a photo and accepts it
- **THEN** that photo is processed and uploaded

#### Scenario: Image picked

- **WHEN** the member picks an image from the gallery
- **THEN** that image is processed and uploaded

#### Scenario: Cancelled

- **WHEN** the member closes the camera or the picker without choosing
- **THEN** the profile stays as it was, with no message

### Requirement: Image processing

Before the upload, the image SHALL be turned upright according to its EXIF orientation, then scaled to 800 px
wide keeping its proportions (an image narrower than 800 px SHALL keep its size), and encoded as a JPEG.

#### Scenario: Landscape photo

- **WHEN** the chosen image is 4000 × 3000 px with no rotation
- **THEN** the uploaded image is 800 × 600 px

#### Scenario: Portrait camera photo

- **WHEN** the chosen image is stored as 4000 × 3000 px with an EXIF orientation of 90°
- **THEN** the uploaded image is upright and 800 × 1067 px

#### Scenario: Small image

- **WHEN** the chosen image is 300 × 200 px
- **THEN** the uploaded image is 300 × 200 px

#### Scenario: Unreadable image

- **WHEN** the chosen file cannot be decoded as an image
- **THEN** nothing is uploaded and "Ha habido un error al subir la imagen" is shown

### Requirement: Profile image upload

The processed image SHALL be sent, base64-encoded, as `profile_image` in an authenticated `PUT profile_image/`.
While it is sent, "Subiendo imagen..." SHALL be shown. On success, the image path the server returns SHALL
replace the account's stored image, so every screen showing it updates.

#### Scenario: Upload succeeds

- **WHEN** the upload answers with a new `profile_image`
- **THEN** the profile, the drawer header and the member card show the new image

#### Scenario: Upload fails

- **WHEN** the upload fails (server error or unreadable answer)
- **THEN** "Ha habido un error al subir la imagen" is shown and the stored image is unchanged

#### Scenario: Offline

- **WHEN** the device has no connection when the upload is sent
- **THEN** the no-connection message is shown and the stored image is unchanged

#### Scenario: Session ended during the upload

- **WHEN** the session ends (logout, node change, expiry) while the upload is in flight
- **THEN** its answer is not stored

### Requirement: Logout from the profile

"Cerrar sesión" SHALL end the session (capability `session`) and close the profile, returning to where it was
opened from.

#### Scenario: Logout

- **WHEN** a logged-in member taps "Cerrar sesión" in the profile opened from the drawer
- **THEN** the session is removed and the home screen shows, with the drawer's logged-out buttons

### Requirement: Account deletion request

"Eliminar cuenta" SHALL show the legacy explanation with "Abrir email" and "Cancelar". "Abrir email" SHALL open
the mail app with a new message to the node's contact address, the subject "Solicitar baja y eliminar cuenta"
and, when the account has a member number, "Número de socia: <id>" as its body.

#### Scenario: Request sent from the mail app

- **WHEN** a member with member number 1234 of a node whose contact address is set taps "Eliminar cuenta",
  then "Abrir email"
- **THEN** the mail app opens a message to that address, subject "Solicitar baja y eliminar cuenta", body
  "Número de socia: 1234"

#### Scenario: No member number

- **WHEN** the account has no member number
- **THEN** the message has the same address and subject and an empty body

#### Scenario: No contact address

- **WHEN** the selected node has no contact address
- **THEN** the message opens with no recipient, the same subject and body

#### Scenario: Cancelled

- **WHEN** the member taps "Cancelar" in the explanation
- **THEN** the dialog closes and nothing else happens

### Requirement: Accessible profile

The profile image SHALL be described as "Imagen de perfil" for screen readers, and the screen's buttons SHALL
be announced as buttons with their texts.

#### Scenario: Screen reader

- **WHEN** a screen reader reads the profile
- **THEN** it announces "Imagen de perfil", the name, the type and market lines, and the buttons "Cambiar
  imagen", "Cerrar sesión" and "Eliminar cuenta"

### Requirement: Localized profile texts

Every profile text SHALL be shown in the app's language (Spanish or Basque), using the legacy app's texts.

#### Scenario: Basque

- **WHEN** the app language is Basque and the member opens the profile
- **THEN** the screen shows "Kontua", "Irudia aldatu", "Mota", "Merkatua", "Saioa itxi" and "Kontua ezabatu"
