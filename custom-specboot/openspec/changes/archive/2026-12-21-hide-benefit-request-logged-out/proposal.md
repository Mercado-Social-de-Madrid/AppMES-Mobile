# Proposal

## Why

The entity detail shows the whole benefit to everyone (spec `entity-detail`, "Public benefit"). A user who
is not logged in also sees the request buttons ("Solicitar descuento" or the benefit's link text) and the
discount code. They cannot use either: the discount is for members of the Mercado Social, and the request
mail is built for a member. The section should show a visitor only what describes the benefit, not the
member-only parts.

## What Changes

- **Logged out → public benefit only.** Without a session, an active benefit shows:
  - its text for members and its text for entities (with their headings);
  - the in-person and online marks;
  - the note when it does not include intercoop members.
  
  It hides:
  - every benefit link button (members and entities);
  - the discount code.
- **Logged in → unchanged.** Any session, person or entity, sees the full benefit as today.
- **Entities heading.** Without a session, the "Benefits for entities" heading shows only when there is an
  entities text. Today it also shows for an entities link with no text of its own, and that would leave a
  heading over nothing.
- **Follows the session.** The section updates live when the user logs in or out while the detail is open
  (the session is a `Flow`).
- **Refines inventory §7.1 "Benefits are public".** The legacy app hid the whole benefit unless the user was
  logged in with an active account. U4 made the whole benefit public instead. This change keeps the
  description public and puts only the parts used to claim the discount behind the session. This is a user
  decision (2026-12-21).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `entity-detail`: "Public benefit" now lists the public part of the benefit. "Benefit contents" applies in
  full only to a logged-in user. A new requirement, "Member-only benefit parts", hides the link buttons and
  the code without a session. "Benefit link" states that only a logged-in user can tap a link, so its
  e-mail scenario without a member number is now a logged-in entity.

## Affected modules

- `shared` only (`features/entities/domain`, `features/entities/ui/detail`, their tests). No change to
  `androidApp` or `iosApp`, no new strings, no Room or API change.

## Non-goals

- Membership-based gating: an inactive account, an expired guest or an intercoop member still sees the full
  benefit while logged in.
- A "log in to request the discount" hint or button for visitors.
- Hiding benefit links that are inside the benefit's HTML texts: they are part of the public text.
- Changing the benefit mail (subject, member number) or how a link is classified.
- The highlighted list, offers, map or entities list (the list's benefit filter stays public).
