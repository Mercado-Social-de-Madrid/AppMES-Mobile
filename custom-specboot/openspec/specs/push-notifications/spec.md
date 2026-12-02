# push-notifications Specification

## Purpose

Tells the user about the selected node's new news and offers with push notifications: which topics the device
listens to, how a push is shown with the app open or closed, how it opens the item, the notification permission,
and how a legacy install's subscriptions and settings carry over.

## Requirements

### Requirement: Topics follow the node and the content language

While a node is selected, the device SHALL be subscribed to exactly two push topics for it:
`<shortname>_news_<language>` and `<shortname>_offers_<language>`. Here `<shortname>` is the node's shortname in
lower case, and `<language>` is the content language (capability `content-sync`: the app language when the node
enables it, `es` otherwise). When the node or the content language changes, the device SHALL unsubscribe from
the previous topics and subscribe to the new ones. This includes a language change made outside the app and a
sync that changes the node's enabled languages. With no node selected, the device SHALL be subscribed to none.
A subscription that fails (for example, offline) SHALL be retried the next time the app starts or the topics
change, and SHALL NOT be reported to the user.

#### Scenario: First node chosen

- **WHEN** the user chooses the node `mad` with the app in Spanish
- **THEN** the device subscribes to `mad_news_es` and `mad_offers_es`

#### Scenario: Node change

- **WHEN** the user moves from `mad` to `nav` with the content language `es`
- **THEN** the device unsubscribes from `mad_news_es` and `mad_offers_es` and subscribes to `nav_news_es` and
  `nav_offers_es`

#### Scenario: Language change in a node that enables it

- **WHEN** the selected node enables `es` and `eu`, and the user switches the app to Basque
- **THEN** the device moves from `<shortname>_news_es` / `<shortname>_offers_es` to `<shortname>_news_eu` /
  `<shortname>_offers_eu`

#### Scenario: Language the node does not enable

- **WHEN** the app is in Basque and the selected node enables only `es`
- **THEN** the device is subscribed to the node's `_es` topics

#### Scenario: Subscription failed offline

- **WHEN** the topics could not be changed because the device was offline
- **THEN** no message is shown, and the next app start subscribes to the current topics and drops the old ones

### Requirement: Legacy subscriptions are cleaned up once

The first time the app runs on a device, whether it is new or updated from the legacy app, it SHALL unsubscribe
the selected node's pre-multilanguage topics (`<shortname>_news`, `<shortname>_offers`). It SHALL also
unsubscribe that node's topics in every supported language other than the current content language. The
subscriptions of a legacy install survive the update, so this keeps a migrated user from getting each push
twice. It SHALL happen once; if it fails it SHALL be retried on the next start.

#### Scenario: Legacy user from before multilanguage topics

- **WHEN** a legacy install subscribed to `mad_news` and `mad_offers` is updated, with the content language
  `es`
- **THEN** the app unsubscribes `mad_news`, `mad_offers`, `mad_news_eu` and `mad_offers_eu`, and is subscribed
  to `mad_news_es` and `mad_offers_es`

### Requirement: Push contents

A push SHALL be read from its data: `type` (`news` or `offers`), `id`, and, for offers, `proveedora` (the
entity's name). The title and the message SHALL be the notification's title and body, or the data's `title`
and `message` when the push has no notification block. A push without a known `type` or without an `id` SHALL
be ignored: no dialog, and nothing opens when it is tapped. It SHALL be logged and SHALL NOT crash the app.

#### Scenario: Offer push

- **WHEN** a push arrives with the title "2x1 en pan", the body "Solo este mes" and the data `type=offers`,
  `id=42`, `proveedora=La Panadera`
- **THEN** it is read as the offer 42 by "La Panadera", titled "2x1 en pan" with the message "Solo este mes"

#### Scenario: Unknown type

- **WHEN** a push arrives with `type=other`
- **THEN** it is ignored

### Requirement: Push received with the app open

When a push arrives while the app is in the foreground, the app SHALL NOT post a system notification. It SHALL
show the legacy dialog over the current screen:
- the title: "Noticia del MES" for news, "Nueva oferta de <entity>" for an offer with an entity name, "Nueva
  oferta" otherwise;
- the message: the push title in bold, then its message;
- the buttons: "Ver noticia completa" or "Ver oferta completa", which opens the item's detail, and "Cerrar".

Back SHALL close the dialog. A push that arrives while a dialog is shown SHALL replace it.

#### Scenario: News push in the foreground

- **WHEN** a news push titled "Feria de la ESS" arrives while the user browses the entities
- **THEN** a dialog titled "Noticia del MES" shows "Feria de la ESS" in bold over the message, with "Ver noticia
  completa" and "Cerrar"

#### Scenario: See the full offer

- **WHEN** the user presses "Ver oferta completa" in an offer push dialog
- **THEN** the dialog closes and the offer's detail opens; back returns to the screen under the dialog

### Requirement: Push received with the app in the background or closed

When a push arrives while the app is in the background or closed, the system SHALL show it as a notification on
the app's channel "Noticias y ofertas" (id `channel_news_offers`), with the app's monochrome notification icon.
Tapping it SHALL open the app on the item's detail, over the screen that was shown (or over the home screen
when the app was closed); back SHALL return to that screen. A tap SHALL open the detail once, even when the
screen is recreated afterwards (rotation, language change). When no node is selected, a tap SHALL only open
the app.

#### Scenario: Tap an offer notification with the app closed

- **WHEN** the app is closed and the user taps the notification of offer 42
- **THEN** the app opens on the detail of offer 42, and back shows the home screen

#### Scenario: Rotation after opening from a notification

- **WHEN** the detail opened from a notification and the device rotates
- **THEN** the same detail stays open and no second detail is added

### Requirement: Notification channel

On Android 8 and later, the app SHALL create the channel `channel_news_offers` at startup, named "Noticias y
ofertas" / "Albisteak eta eskaintzak" with the description "Avisos de nuevas noticias y ofertas del Mercado
Social" / "Merkatu Sozialeko albiste eta eskaintza berrien abisuak". It SHALL be the channel the system uses for
the app's pushes. Its name and description SHALL follow the app language the next time the app starts. The
app SHALL delete the legacy channel `channel_payments_notifs` and FCM's fallback channel
`fcm_fallback_notification_channel` ("Miscellaneous", where the legacy app's background pushes landed) when they
exist.

#### Scenario: Legacy channel present

- **WHEN** a legacy install that had `channel_payments_notifs` or `fcm_fallback_notification_channel` is updated
  and started
- **THEN** those channels are deleted and the app's notification settings list only "Noticias y ofertas"

### Requirement: Notification permission

On Android 13 and later, the app SHALL ask for the notification permission when the Entities tab is opened (the
first screen after the intro) and the permission is not granted. The legacy app asked on its novelties tab. When the system says a rationale should be shown, the
app SHALL first show the legacy dialog "Permiso de notificaciones" with its message and "Aceptar" / "Cancelar".
"Aceptar" SHALL ask the system; "Cancelar" SHALL close it. Once the permission is denied for good, the app SHALL
NOT ask again. Below Android 13 nothing SHALL be asked. On iOS, which has no rationale step, the system prompt
SHALL be shown the first time the Entities tab opens, and never again once answered.

#### Scenario: First Entities visit on Android 13+

- **WHEN** a user who never answered opens the Entities tab, right after the intro screens
- **THEN** the system asks for the notification permission

#### Scenario: Asked again after a denial

- **WHEN** the user denied once and opens the Entities tab again
- **THEN** the "Permiso de notificaciones" dialog is shown, and "Aceptar" asks the system again

### Requirement: Legacy push preferences are dropped

On the first start after the update, the app SHALL remove the legacy preferences
`net.mercadosocial.moneda.shared_token_firebase_sent`,
`net.mercadosocial.moneda.shared_force_send_token_fcm_device` and
`net.mercadosocial.moneda.multilang_topics_updated`. The device token SHALL NOT be sent to the server.

#### Scenario: Update from the legacy app

- **WHEN** the app starts for the first time over a legacy install that has these preferences
- **THEN** they are removed, and the topics are cleaned up as in "Legacy subscriptions are cleaned up once"

### Requirement: Push texts in both languages

Every text of the push dialog, the permission dialog and the channel SHALL be available in Spanish and Basque,
reusing the legacy app's texts where they exist.

#### Scenario: Dialog in Basque

- **WHEN** a news push arrives with the app in Basque
- **THEN** the dialog is titled "MESen albistea" with "Albiste osoa ikusi" and the Basque close label
