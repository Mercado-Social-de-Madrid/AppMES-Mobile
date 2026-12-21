# entity-detail Specification

## Purpose

The entity detail: everything the app knows about one entity of the selected node — its photos,
descriptions, contact details and location, social-balance badge, benefit for members and current offers —
read from the device so it can be browsed offline.

## Requirements

### Requirement: Entity detail content

The entity detail SHALL show the stored entity: its logo (profile image), name, category names, short
description, description and products and services. Texts the API sends as HTML SHALL be shown formatted,
with their links tappable. A text that is missing or blank SHALL be left out together with its heading. The
screen title SHALL be "Entity information", and back SHALL return to where the detail was opened.

#### Scenario: Entity with all texts

- **WHEN** the user opens an entity with a short description, an HTML description and products and services
- **THEN** the detail shows its logo, name, categories, the short description, the formatted description
  and the "Products and services" section

#### Scenario: Entity without products and services

- **WHEN** the entity's services text is missing or blank
- **THEN** neither the "Products and services" heading nor its text is shown

#### Scenario: Entity without logo

- **WHEN** the entity has no profile image
- **THEN** no logo is shown and the rest of the detail is unchanged

#### Scenario: Link in a description

- **WHEN** the user taps a web link inside the description
- **THEN** the page opens in the in-app browser

### Requirement: Detail from stored data

The detail SHALL be read from the entities stored on the device, so it opens offline and makes no request
of its own. When a sync changes the entity, the open detail SHALL show the new data. When the entity is
not stored (it was removed by a sync, or never stored), the detail SHALL say the entity is not available.

#### Scenario: Offline detail

- **WHEN** the device is offline and the user opens a stored entity
- **THEN** its full detail is shown

#### Scenario: Entity removed while open

- **WHEN** a sync removes the entity whose detail is open
- **THEN** the detail says the entity is not available, and back returns to the list

### Requirement: Photo gallery

The detail SHALL show the entity's gallery photos in API order as pages the user can swipe, with
previous and next buttons. Tapping a photo SHALL open the gallery full screen at that photo, where the user
can also swipe between photos; back SHALL return to the detail. An entity without gallery photos SHALL
show the default banner instead, which does not open the full-screen gallery. A photo that cannot be
loaded SHALL show the default banner.

#### Scenario: Swipe the gallery

- **WHEN** the entity has three photos and the user taps "next" twice
- **THEN** the third photo is shown

#### Scenario: Full-screen gallery

- **WHEN** the user taps the second photo
- **THEN** the gallery opens full screen at the second photo, and back returns to the detail

#### Scenario: Entity without photos

- **WHEN** the entity's gallery is missing or empty
- **THEN** the default banner is shown in its place

### Requirement: Contact actions

The detail SHALL offer a "Contact" section with an action for each contact detail the entity has:
visit the website, send an e-mail, dial its phone and see its location in a maps app. An action SHALL be
shown only when its data is valid. A website without a scheme SHALL open with `https://`, and a phone
field with several numbers SHALL dial the first one. When no app can open an action, the detail SHALL say
so.

#### Scenario: Website

- **WHEN** the entity's website is `https://example.org` and the user taps "Visit website"
- **THEN** the page opens in the in-app browser

#### Scenario: Website without a scheme

- **WHEN** the entity's website is `www.example.org` and the user taps "Visit website"
- **THEN** `https://www.example.org` opens in the in-app browser

#### Scenario: Missing contact data

- **WHEN** the entity has no phone number and no valid website
- **THEN** neither the phone nor the website action is shown

#### Scenario: E-mail

- **WHEN** the user taps "Send e-mail" on an entity with a valid e-mail address
- **THEN** a new mail to that address opens in the user's mail app

#### Scenario: Two phone numbers

- **WHEN** the phone field is `910000000 / 610000000` and the user taps "Dial"
- **THEN** the dialler opens with `910000000`

#### Scenario: No app for an action

- **WHEN** no installed app can open the e-mail or phone action
- **THEN** a message says no app can open the link

### Requirement: Entity social profiles

The detail SHALL show the entity's social profiles as their logos, and tapping one SHALL open its page in
the in-app browser. Relative logo paths SHALL be resolved against the server's media URL.

#### Scenario: Social profile

- **WHEN** the user taps the logo of one of the entity's social profiles
- **THEN** that profile's page opens in the in-app browser

#### Scenario: Entity without social profiles

- **WHEN** the entity has no social profiles
- **THEN** no social profile logos are shown

### Requirement: Open the location in a maps app

The map action SHALL be shown when the entity has a location, and SHALL open it in a maps app of the
user's choice, with the entity's name as the place label. On Android every installed maps app SHALL be
offered (the system default is respected); with none, the location SHALL open on OpenStreetMap in the
in-app browser. On iOS the app SHALL offer Apple Maps and each supported maps app that is installed
(Organic Maps, OsmAnd, Google Maps).

#### Scenario: Maps app installed (Android)

- **WHEN** the user taps the map action on Android with maps apps installed
- **THEN** the system opens the location in the default maps app, or lets the user choose one

#### Scenario: No maps app (Android)

- **WHEN** the user taps the map action on Android and no installed app opens locations
- **THEN** the location opens on OpenStreetMap in the in-app browser

#### Scenario: Maps picker (iOS)

- **WHEN** the user taps the map action on iOS with Google Maps installed
- **THEN** a picker offers Apple Maps and Google Maps, and the chosen app opens at the location

#### Scenario: Entity without location

- **WHEN** the entity has no latitude or longitude
- **THEN** the map action is not shown

### Requirement: Balance badge

When the entity has a social-balance URL, the detail SHALL show the node's balance badge image with its
explanation, and tapping the badge SHALL open that URL in the in-app browser. When the node's badge image
is missing or cannot be loaded, the app's default badge image SHALL be shown. An entity without a balance
URL SHALL show no badge.

#### Scenario: Entity with a social balance

- **WHEN** the entity has a balance URL and the user taps the badge
- **THEN** the balance page opens in the in-app browser

#### Scenario: Entity without a social balance

- **WHEN** the entity has no balance URL
- **THEN** no badge is shown

### Requirement: Public benefit

The entity's active benefit SHALL be shown to every user, whether logged in or not and whatever their
membership. A user who is not logged in SHALL see its public part: its texts for members and for entities,
whether it applies in person and online, and the note when it does not include intercoop members. An entity
without a benefit, or with an inactive one, SHALL show "This entity offers no benefits at the moment".

#### Scenario: Benefit shown without a session

- **WHEN** a user who is not logged in opens an entity with an active benefit that has both texts, a discount
  code and a link for members
- **THEN** both texts and the in-person and online marks are shown

#### Scenario: Intercoop note without a session

- **WHEN** a user who is not logged in opens an entity whose benefit does not include intercoop members
- **THEN** the note that it is not available to intercoop members is shown

#### Scenario: No active benefit

- **WHEN** the entity has no benefit, or its benefit is inactive
- **THEN** the benefit section says the entity offers no benefits at the moment

### Requirement: Benefit contents

For a logged-in user (person or entity), an active benefit SHALL show its text for members and its text for
entities, each with its heading, when present; the entities text only when it differs from the members text.
It SHALL show whether it applies in person and online, the discount code when present, a button with the
benefit's link text for each distinct link, under the text it belongs to, and a note when it does not include
intercoop members.

#### Scenario: Full benefit

- **WHEN** a logged-in user opens an entity whose benefit has both texts, applies online only, has a discount
  code and a link for members
- **THEN** both texts, "online" marked as available and "in person" as not, the code and the link
  button are shown

#### Scenario: Different links for members and entities

- **WHEN** a logged-in user opens an entity whose benefit has the same text for both but a different link for
  entities
- **THEN** the members link button follows the text, and the entities link button follows a "Benefits for
  entities" heading

#### Scenario: Same text for members and entities

- **WHEN** the benefit's text for entities is the same as its text for members
- **THEN** the text is shown once, under the members heading

#### Scenario: Benefit not for intercoop members

- **WHEN** the benefit does not include intercoop members
- **THEN** the benefit is shown with a note that it is not available to intercoop members

### Requirement: Benefit link

Tapping a benefit link, which only a logged-in user sees, SHALL act on the link's content, after trimming
spaces: a web address SHALL open in the in-app browser; an e-mail address SHALL open a new mail to it whose
subject requests the Social Market benefit or discount, followed by the member number when the account has
one; anything else SHALL show "The link is not valid".

#### Scenario: Web benefit link

- **WHEN** a logged-in user taps the benefit link `https://shop.example.org/discount`
- **THEN** that page opens in the in-app browser

#### Scenario: E-mail benefit link

- **WHEN** a logged-in entity without a member id taps the e-mail benefit link `shop@example.org`
- **THEN** a new mail to `shop@example.org` opens with the subject "Solicitud de ventaja o descuento
  Mercado Social" (in Spanish)

#### Scenario: E-mail benefit link with a member number

- **WHEN** a logged-in member with member id `1234` taps the e-mail benefit link `shop@example.org`
- **THEN** the mail's subject is "Solicitud de ventaja o descuento Mercado Social. Número de socia: 1234"

#### Scenario: Invalid benefit link

- **WHEN** a logged-in user taps the benefit link `call us`
- **THEN** a message says the link is not valid

### Requirement: Entity offers

The detail SHALL list the entity's current offers: those that are active and whose end date is today or
later, or that have no end date. Each offer SHALL show its image (or the default image), its title and, when
it has an end date, "Valid until: <dd/MM/yyyy>". With no current offers, the section SHALL say "This
entity has no active offers right now". Tapping an offer SHALL open its offer detail (capability `offers`).

#### Scenario: Current and expired offers

- **WHEN** the entity has one active offer ending in the future, one that ended yesterday and one inactive
  offer
- **THEN** only the first offer is listed

#### Scenario: Offer ending today

- **WHEN** an active offer's end date is today
- **THEN** it is listed with "Valid until" and today's date

#### Scenario: No current offers

- **WHEN** all the entity's offers have ended
- **THEN** the section says the entity has no active offers right now

#### Scenario: Tap an offer

- **WHEN** the user taps one of the entity's offers
- **THEN** its offer detail opens, and back returns to the entity detail

#### Scenario: Offer not stored yet

- **WHEN** the user taps an offer that the stored offers do not contain (the offers sync has not run or
  failed)
- **THEN** the offer detail says the offer is not available

### Requirement: Localized entity detail texts

The detail's own texts SHALL be shown in the app language (Spanish or Basque), reusing the legacy
app's texts where they exist.

#### Scenario: Basque app

- **WHEN** the app language is Basque
- **THEN** the detail shows "Entitatearen informazioa", "Kontaktua" and "Bazkideentzako abantailak"

### Requirement: Member-only benefit parts

The benefit link buttons and the discount code SHALL be shown only to a logged-in user (person or entity).
Without a session, the "Benefits for entities" heading SHALL be shown only when there is an entities text.
The section SHALL follow the session while the detail is open.

#### Scenario: Link and code hidden without a session

- **WHEN** a user who is not logged in opens an entity whose benefit has a discount code and a link for members
- **THEN** neither the link button nor the code is shown

#### Scenario: Entities link only, without a session

- **WHEN** a user who is not logged in opens an entity whose benefit has the same text for both and a different
  link for entities
- **THEN** the text is shown once, under the members heading, with no "Benefits for entities" heading and no
  button

#### Scenario: Logging in while the detail is open

- **WHEN** a user who is not logged in has an entity with a benefit link and a discount code open, and logs in
- **THEN** the link button and the code appear without reopening the detail; logging out hides them again
