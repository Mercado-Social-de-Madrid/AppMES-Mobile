---
name: web-capture
description: Capture web pages (screenshot PNG + aria snapshot text) as analysis material and dated documentary evidence, for consulting/documentation work. Use when the user asks to look at, analyze, or document external web pages or sites. Public navigation only — no login, no BASE_URL required; integrates with OKF knowledge bundles.
---

# web-capture Skill

Turns web pages into analysis material: for each page, a plain-text
accessibility snapshot (what the page says and exposes) plus a PNG screenshot
(what it looks like). The captures are **dated evidence** — cite them.

Works with zero project configuration: absolute URLs need no `.env`, no
`BASE_URL`, no login.

## Prerequisites

- **Node/npm**: if `npm` is not on PATH, stop with: "Web capture needs
  Node/npm (not installed). Install Node, then run `bash <harness>/setup.sh`."
- **Dependencies**: installed by `bash <harness>/setup.sh` (idempotent), or:
  `cd <harness>/playwright && npm install && npx playwright install chromium`.

## Guardrails — read-only navigation

- The project's login hook (`login.js`) **never runs for third-party targets**:
  `helper.js` only invokes it when the starting target is the project's own app
  (a `/route`, or an absolute URL under `BASE_URL`). Use absolute URLs here, and
  pass `--no-login` to `snapshot.js` if you need to force it off explicitly —
  project credentials must never touch someone else's login form.
- **Never fill in or submit third-party forms**, create accounts, or post data.
- **Never bypass login walls, paywalls, or consent gates.** A page that
  requires authentication is **out of scope**: report it as such and move on.
- Capture an explicit list of pages, or a shallow exploration from a root page
  (follow a handful of links the user cares about) — no crawling, no
  rate-pressure on the target site.

## Procedure

### 1. Establish the page list

From the user: explicit URLs, or a root page plus what to look for. If
exploring, capture the root first, read its aria snapshot, and pick the few
links that matter — confirm the selection if it isn't obvious.

### 2. Capture

```bash
cd <harness>/playwright
node snapshot.js https://example.com/pricing pricing https://example.com/docs docs
```

For long pages where the full content matters (documentation, articles), add
`--full-page`:

```bash
node snapshot.js --full-page https://example.com/guide guide-full
```

Each capture yields `out/<name>.txt` + `out/<name>.png` and prints both paths.

### 3. Analyze — aria first

- Read `out/<name>.txt` (hundreds of tokens): content, structure, navigation,
  claims made by the page. This is the primary source for analysis.
- Open `out/<name>.png` (thousands of tokens) **only** when visual design,
  branding, or layout is part of the question.

### 4. Cite with URL and date

Every conclusion drawn from a capture cites **source URL + capture date**
(today's date). Web pages change; an uncited capture is worthless as evidence.
Example: "(source: https://example.com/pricing, captured 2026-08-13)".

### 5. OKF integration (when the project keeps a knowledge bundle)

If the project uses an OKF bundle (`docs/knowledge-format.md` convention):

1. Propose where the captures belong — typically an `assets/` directory next
   to the concept that will reference them — and move the relevant
   `out/<name>.png`/`.txt` there (out/ is regenerable; the bundle copy is the
   durable one).
2. Propose which concept to create or update with the analysis, citing each
   capture with URL + date.
3. Delegate the bundle bookkeeping (index regeneration, log entry,
   conformance) to `/okf-bundle` — do not hand-edit `index.md`/`log.md`.

Without a bundle, leave captures in `out/` and put the analysis where the user
asked (message, doc, change artifact).
