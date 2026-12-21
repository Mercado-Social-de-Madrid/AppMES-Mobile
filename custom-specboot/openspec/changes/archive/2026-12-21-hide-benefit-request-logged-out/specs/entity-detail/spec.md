# Spec Delta

## MODIFIED Requirements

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

## ADDED Requirements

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
