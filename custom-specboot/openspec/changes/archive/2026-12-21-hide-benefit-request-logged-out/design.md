# Design

## Context

`EntityDetailViewModel` builds `UiState.detail` from `ProvidersRepository.observeProviderDetail(id)` and
already holds `AuthRepository.account`, but only to read the member number for the benefit mail.
`EntityDetailScreen.ActiveBenefit` renders whatever `BenefitInfo.Active` holds: a link button for each
non-null `membersLink` / `entitiesLink`, the code when `discountCode` is non-null, and the "Benefits for
entities" heading when there is an entities text **or** an entities link. Why the change is needed:
see proposal.md, "Why".

## Goals / Non-Goals

**Goals:**

- The rule ("what a visitor may see of a benefit") is a pure domain function, covered by `commonTest`.
- The screen stays unaware of the session: it renders the `BenefitInfo` it receives.
- The state follows logins and logouts live.

**Non-Goals:**

- A new `UiState.loggedIn` flag: nothing on this screen besides the benefit depends on the session.

## Decisions

### D1. Strip the member-only fields in the domain, applied by the ViewModel

A new function in `EntityDetailRules.kt`:

```kotlin
/** What a user without a session sees of a benefit: no link buttons, no discount code (spec `entity-detail`). */
fun BenefitInfo.forVisitor(): BenefitInfo =
    if (this is BenefitInfo.Active) copy(membersLink = null, entitiesLink = null, discountCode = null) else this
```

The ViewModel adds `authRepository.account` to its `combine` and maps
`detail.copy(benefit = if (account == null) benefit.forVisitor() else benefit)`.

Because the screen hides the entities heading when there is neither text nor link, it falls into place with
no screen change: without a link, the heading depends on the text only.

*Alternatives considered:*

- *`loggedIn` in `UiState` plus `if`s in `ActiveBenefit`*: the rule would live in a composable, testable only
  with a Compose UI test, and the heading condition would need its own branch.
- *Filtering in `ProvidersRepository`*: the repository would depend on the session, and the stored detail
  would stop being the same for every user.

```mermaid
flowchart LR
    R[ProvidersRepository.observeProviderDetail] --> C{{combine}}
    N[NodesRepository.selectedNode] --> C
    A[AuthRepository.account] --> C
    M[messages] --> C
    C -->|account == null| V["benefit.forVisitor()"]
    C -->|account != null| F[full benefit]
    V --> S[UiState.detail]
    F --> S
    S --> UI[ActiveBenefit renders as is]
```

### D2. "Logged in" = `AuthRepository.account != null`

This is the same signal the ViewModel already uses for the member number. It is null without a token and
with a stored account missing its token, so a broken session counts as logged out, consistently with the
rest of the app.

*Alternative:* `isLoggedIn()` is a one-shot check, so the state would not update on login or logout.

### D3. Account flow shared once

The `account` `stateIn(Eagerly)` already in the ViewModel stays and is the flow fed to `combine`, so the
mail's member number and the visible benefit read the same value.

## Risks / Trade-offs

- [An existing ViewModel test taps a benefit link logged out] → It still passes: `onBenefitLinkClick` does
  not check the session. Tests that assert `detail.benefit` while logged out must expect the visitor view. Each
  is updated to log in first, or to assert the stripped fields.
- [A visitor sees an entities heading with no button under it, when the entities text is the only
  difference] → Intended: the text is public.
- [Inventory §7.1 says the benefit is fully public] → Updated in the docs step: the description stays public
  and only the claim parts need a session (user decision 2026-12-21).

## Migration Plan

UI-only and stateless: no data, settings or schema change. Rollback = revert the commit.
