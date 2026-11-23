# visual-style Specification

## Purpose
The app-wide look the users know from the legacy app: its fonts, colours, icons and shared components, on
every screen. A legacy layout is only departed from to fix a UX or accessibility problem, minor ones without
changing the look and important ones by the user's decision.

## Requirements

### Requirement: Legacy look on every screen

Every migrated screen SHALL replicate its legacy layout (the XML of the screen it replaces): the same
elements, in the same order and position, with the same colours, fonts, icons and proportions. A difference
SHALL exist only when a decision of the user or a recorded UX fix asks for it.

#### Scenario: Screen compared with the legacy app

- **WHEN** a migrated screen and its legacy counterpart are shown side by side with the same data
- **THEN** they show the same elements in the same layout, and every difference is a recorded decision or fix

### Requirement: Light theme only

The app SHALL always use its light theme, as the legacy app does, whatever the system's dark mode setting.

#### Scenario: Device in dark mode

- **WHEN** the device's dark mode is on and the app opens
- **THEN** the app shows the same light colours as with dark mode off

### Requirement: Legacy typography

Body text SHALL use the legacy body font (SinkinSans). Entity names and the titles of news and offers SHALL
use Comfortaa Bold. The toolbar title and the main buttons SHALL use League Gothic.

#### Scenario: Entities list

- **WHEN** the entities list is shown
- **THEN** each entity's name is in Comfortaa Bold, its categories in SinkinSans, and the toolbar title in
  League Gothic

### Requirement: Legacy colours

The app SHALL use the legacy palette: a purple toolbar and status bar, an off-white content background, a
yellow-green bottom bar with a purple selected tab, an orange drawer account header, purple and green pill
buttons, and purple section banners.

#### Scenario: Home screen

- **WHEN** the home screen is shown
- **THEN** the toolbar is purple, the content background off-white and the bottom bar yellow-green, with the
  selected tab in purple

### Requirement: Detail title band

The entity, news and offer details SHALL show their title (the entity's name, or the news or offer title) in
an opaque band in the primary purple, as the first element of the screen's column, followed by the image and
the rest of the content. Nothing SHALL overlap the band or the image, and the band SHALL scroll with the
content.

#### Scenario: Scroll a detail

- **WHEN** the user scrolls an entity's detail
- **THEN** the title band scrolls away with the content, and no text ever shows through it

### Requirement: Legacy messages

Short messages (a welcome, an error, a confirmation) SHALL look like the legacy app's coloured messages: green
for success, red for errors, and neutral for information.

#### Scenario: Wrong password

- **WHEN** a login fails with wrong credentials
- **THEN** "Access data incorrect" is shown as a red message

### Requirement: Readable and usable legacy layouts

Text SHALL keep a contrast of at least 4.5:1 against its background (3:1 for large text), tappable elements
SHALL look tappable, and no element SHALL cover another. A legacy layout that breaks this SHALL be fixed with
the smallest change that keeps its look, and each fix SHALL be recorded in the change that makes it.

#### Scenario: Unselected tab label

- **WHEN** the bottom bar shows an unselected tab
- **THEN** its label is readable against the yellow-green bar (contrast at least 4.5:1)

#### Scenario: Link in a detail

- **WHEN** an offer detail shows the name of its entity, which opens the entity
- **THEN** the name is styled as a link
