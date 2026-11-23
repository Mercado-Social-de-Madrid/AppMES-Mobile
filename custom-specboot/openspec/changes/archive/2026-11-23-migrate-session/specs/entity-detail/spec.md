# Spec Delta

## MODIFIED Requirements

### Requirement: Benefit link

Tapping a benefit link SHALL act on the link's content, after trimming spaces: a web address SHALL open in
the in-app browser; an e-mail address SHALL open a new mail to it whose subject requests the Social Market
benefit or discount, followed by the member number when the logged-in account has one; anything else SHALL
show "The link is not valid".

#### Scenario: Web benefit link

- **WHEN** the benefit link is `https://shop.example.org/discount`
- **THEN** that page opens in the in-app browser

#### Scenario: E-mail benefit link

- **WHEN** the benefit link is `shop@example.org`
- **THEN** a new mail to `shop@example.org` opens with the subject "Solicitud de ventaja o descuento
  Mercado Social" (in Spanish)

#### Scenario: E-mail benefit link with a member number

- **WHEN** a logged-in member with member id `1234` taps the e-mail benefit link `shop@example.org`
- **THEN** the mail's subject is "Solicitud de ventaja o descuento Mercado Social. Número de socia: 1234"

#### Scenario: Invalid benefit link

- **WHEN** the benefit link is `call us`
- **THEN** a message says the link is not valid
