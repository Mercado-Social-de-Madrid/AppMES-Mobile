# Project-specific Standards

> **Project layer** — owned by your project. `specboot update` never overwrites
> this file. Extend it freely. Referenced from `base-standards.md`.

**Default conversation language**: English — used when the user's language isn't clear from
context (see `base-standards.md §2`). Written artifacts and commit messages stay English.

## Git & Platform

> Single source of truth for this project's git/platform facts (see
> `base-standards.md §9`). Filled by `/init-custom-specboot` during onboarding,
> or by `/commit` on first use (detect once → confirm → persist). Skills and
> agents read this section instead of re-deriving these facts every session.

- **Repository**: new git repo rooted at the project folder (`MES_Mobile_App/`), separate from the
  legacy `Mercado-Social-de-Madrid/Etics-Android` repo. Not yet initialised at onboarding
  (2026-11-17): `git init -b main` before the first `/commit`; the GitHub remote is added when created.
- **Platform**: github
- **CLI**: gh (installed; run `gh auth login` before opening PRs)
- **Base branch** (PR/MR target): main
- **Branch naming** (one formula, no alternatives): `<issue>-<slug>` — GitHub issue number + kebab-case slug, e.g. `12-entities-list`
- **PR/MR title format**: `#<issue> <commit subject>`
- **PR/MR description sections**: Summary + Test plan (default)
- **Ticket system**: GitHub Issues — `#<n>` in branch name and commit subject
- **Commit messages**: English, imperative, subject ≤ 72 chars (e.g. `#12 Add entities list screen`)

## Spreadsheet Conventions

> This project's **visual style** for `.xlsx` deliverables. The rules — the
> recalculation gate, formulas-not-values, positional robustness, reversibility,
> semantic verification — live in `base-standards.md` → `spreadsheet-format.md`
> and are not repeated here. This section fixes only what that convention leaves
> to each project. It is project layer: `specboot update` never overwrites it.
>
> When editing an **existing** workbook, that file's own conventions win over
> the defaults below, and only the cells it marks as inputs are written to.

Not applicable so far — this project produces no spreadsheet deliverables. If one appears, use
the `spreadsheet-format.md` defaults and record the chosen style here.

## Project invariants

1. **Architecture spec is binding.** `docs/architecture/` (project root) defines structure, layers,
   naming and libraries; the root `CLAUDE.md` lists the hard rules. Where Festiverso
   (`~/KMPProjects/Festiverso`) differs, the spec wins (doc 08). Changing a normalization decision
   requires asking the user.
2. **Incremental migration with behavior parity.** The legacy Java app
   (`/home/julio/AndroidstudioProjects/MES_Android`, read-only) is the behavioral reference. Each
   feature is re-implemented from the spec (no IDE Java→Kotlin conversion of shared code), keeps
   the legacy behavior unless the change says otherwise, and pins it with characterization tests.
   Follow the phases in `docs/plan.md`.
3. **All app code in `:shared`.** `:androidApp` holds only `Application`, `MainActivity` and the
   manifest; `iosApp/` only the Swift entry point. No `android.*`/`java.*`/`platform.*` in `commonMain`.
4. **Node scoping (multi-tenant).** All content is scoped to the current Node. Switching nodes clears
   node content and moves FCM topics `<shortname>_news_<lang>` / `<shortname>_offers_<lang>`.
   On first run the user picks the node (no default node); it can be changed later from the menu.
   Users updating from the legacy app keep their `current_node` (migrated).
5. **Language.** App locales `es` (default) and `eu`. `Accept-Language` is sent on every request. If
   the current language is not in the node's `enabled_langs`, fall back to `es` (topics included).
6. **Auth.** The `login/` api key is stored in `SecureStorage` and exposed through the injected
   `SessionHolder`; no global mutable token, no refresh tokens (a `401` sends the user to login).
   Session is consumer (`Person`) xor provider (`Entity`).
7. **Device data compatibility.** Same `applicationId` (`net.mercadosocial.moneda`) as the legacy app,
   so the KMP build installs as an update: legacy SharedPreferences keys are migrated or dropped
   deliberately, never silently (`data-model.md` invariant 4). Room: no destructive migration, ever.
8. **Offline-first.** The UI observes local storage via `Flow`; network data is synced into it first.
   Repositories return `ApiResult` and never throw on API errors.
9. **Libraries.** Only the core stack and the approved-when-needed catalog (doc 01). Legacy features
   without an approved KMP library — **Google Maps** (entities map; catalog has MapCompose),
   **QR scanning** (member card; catalog only has QRose for generation), **Firebase Crashlytics**,
   **in-app updates on iOS** — need a recorded decision before they are ported.
10. **Secrets.** Base URLs, Maps API key, `google-services.json` and iOS service configs live in
    git-ignored files with committed templates. Never commit them, never copy their values into docs.

## Ubiquitous language

| Term | Meaning |
|---|---|
| Node | A territorial Mercado Social instance (Madrid, Euskadi…), API `nodes/{id}` |
| Entity / provider | An ESS organisation in the network (API `providers/`, `provider/`) |
| Person / consumer / member (*socia*) | An individual member account (API `consumer/`) |
| Novelty | Umbrella for Offer and News items in the feed |
| Benefit | An entity's discount/advantage for members and/or other entities |
| Member card (*carné*) | Digital card with QR (`https://mercadosocial.app/socia/<uuid>`) used to get discounts |
| Social balance | An entity's social audit (`balance_url`); its presence grants the guarantee badge |
| Intercoop | Members of partner networks that also get benefits |
| Fediverse | The node's Mastodon-compatible (Takahē) server timeline |
