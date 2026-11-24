# onboarding Specification

## Purpose

The first-launch introduction: a few pages that present the Social Market and what the app offers, ending on
the choice of the user's Social Market, shown until the user completes it once.

## Requirements

### Requirement: Onboarding on first launch

Until the user has completed the onboarding once on the device, the app SHALL open on it instead of the content
screens, whether or not a node is stored. Once it is completed, later launches SHALL NOT show it again.

#### Scenario: First launch shows the onboarding

- **WHEN** the app starts on a device where the onboarding was never completed
- **THEN** the onboarding's first page is shown

#### Scenario: Unfinished onboarding is shown again

- **WHEN** the user leaves the app during the onboarding without completing it, and opens the app again
- **THEN** the onboarding is shown again from its first page

#### Scenario: Completed onboarding is not shown again

- **WHEN** the app starts after the onboarding was completed in an earlier session
- **THEN** the home screen of the stored node is shown directly

### Requirement: Onboarding pages

The onboarding SHALL have seven pages, swiped horizontally, on the legacy green gradient: six slides, each with
the legacy title and text inside a white rounded card and the slide's image overlapping the card's bottom edge,
then a last page with "¿Comenzamos?", the node selector and a "¡Comenzar!" button. The MES logo SHALL be shown
at the top of slides 2 to 6, and not on the first slide or on the last page.

#### Scenario: Spanish slide texts

- **WHEN** the user goes through the six slides in Spanish
- **THEN** they read, in order: "¡Hola!" / "Bienvenida a la app del Mercado Social"; "Somos" / "una red que
  promueve la economía social y solidaria"; "Aquí podrás" / "encontrar las entidades del Mercado Social y sus
  ofertas"; "Accederás" / "a las últimas novedades y convocatorias del Mercado Social"; "Tendrás" / "acceso a tu
  carné de socia digital"; "Para beneficiarte" / "de las ventajas y descuentos de entidades del MES"

#### Scenario: Slide contents

- **WHEN** the onboarding shows its third slide in Spanish
- **THEN** the card reads "Aquí podrás" and "encontrar las entidades del Mercado Social y sus ofertas", and the
  logo is shown above it

#### Scenario: No logo on the first slide and the last page

- **WHEN** the onboarding shows its first slide, or its last page
- **THEN** the MES logo is not shown

#### Scenario: Swiping between slides

- **WHEN** the user swipes from one slide to the next
- **THEN** the white card stays in place and cross-fades into the next slide's card, while the image moves with
  the page

### Requirement: Onboarding navigation

Every page but the last SHALL show a round "next" button at the bottom that moves to the next page; the last
page SHALL NOT show it. The user SHALL also move between pages by swiping. The back action SHALL move to the
previous page, and on the first slide it SHALL leave the app without completing the onboarding.

#### Scenario: Next button

- **WHEN** the user taps the "next" button on the first slide
- **THEN** the second slide is shown

#### Scenario: No next button on the last page

- **WHEN** the onboarding shows its last page
- **THEN** no "next" button is shown

#### Scenario: Back on a later page

- **WHEN** the user goes back on the fourth slide
- **THEN** the third slide is shown

#### Scenario: Back on the first slide

- **WHEN** the user goes back on the first slide
- **THEN** the app is left, and the onboarding is shown again on the next launch

### Requirement: Completing the onboarding

On the last page, tapping a node SHALL only highlight it; tapping "¡Comenzar!" SHALL store the highlighted node
as the selected node, load its content, mark the onboarding as completed and show the home screen on its
"Entities" tab. Back navigation from there SHALL NOT return to the onboarding. Tapping "¡Comenzar!" with no node
highlighted SHALL show "Selecciona el mercado al que quieres acceder" and stay on the page. When a node is already
stored, it SHALL be highlighted when the page opens.

#### Scenario: User completes the onboarding

- **WHEN** the user taps "Madrid" on the last page and then "¡Comenzar!"
- **THEN** Madrid is the selected node, its content is loaded, the home screen is shown on "Entities", and
  pressing back leaves the app instead of reopening the onboarding

#### Scenario: Start without a node

- **WHEN** the user taps "¡Comenzar!" before highlighting any node
- **THEN** the message "Selecciona el mercado al que quieres acceder" is shown and the last page stays open

#### Scenario: Stored node highlighted

- **WHEN** the last page opens on a device that already has Madrid stored as the selected node
- **THEN** Madrid is highlighted, and "¡Comenzar!" keeps Madrid and refreshes its content

### Requirement: Onboarding kept when updating from the legacy app

On Android, when the app is installed as an update of the legacy app and the legacy app recorded that its
introduction was completed, the onboarding SHALL count as completed. The legacy record SHALL be read once and
then removed.

#### Scenario: Update from the legacy app after its intro

- **WHEN** the app starts for the first time on an Android device where the legacy app recorded its intro as
  completed and stored Madrid as the current node
- **THEN** the home screen for Madrid is shown without the onboarding

#### Scenario: Legacy intro not completed

- **WHEN** the legacy app had no record of a completed intro
- **THEN** the onboarding is shown

### Requirement: Localized onboarding texts

Every onboarding text SHALL be available in Spanish and Basque (the legacy translations), following the app
language, with Spanish as the fallback.

#### Scenario: Basque onboarding

- **WHEN** the app language is Basque and the onboarding shows its first slide
- **THEN** it reads "Kaixo!" and "Ongi etorri Gizarte Merkatuaren aplikaziora"

### Requirement: Accessible onboarding

The "next" button SHALL be announced as "Siguiente pantalla de introducción" by screen readers, and the logo as
"Logo del mercado social". The slide images SHALL be treated as decorative. Every page SHALL be reachable without
swiping: through the "next" button for the slides and through the node buttons and "¡Comenzar!" on the last page.

#### Scenario: Screen reader on a slide

- **WHEN** a screen reader user explores the second slide
- **THEN** it reads the logo's description, the slide's title and text, and the "next" button's label, and skips
  the slide image
