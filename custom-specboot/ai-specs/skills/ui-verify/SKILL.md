---
name: ui-verify
description: Verify implemented UI in a real browser (Playwright, headless Chromium) instead of stopping at build/lint. Use after implementing frontend work, when a change's tasks require UI verification, or when the user asks to check that a flow actually works. Exercises the flow, verifies from aria snapshots, and reports with capture evidence.
---

# ui-verify Skill

Closes the loop after UI implementation: `npm run build` proves the code compiles;
this proves it works. You drive the project's real app in a headless browser,
verify what the page actually exposes, and report with evidence.

**You do the navigating — never ask the user to click through the app for you.**

## Prerequisites (check in this order)

1. **Node/npm**: if `npm` is not on PATH, stop with: "UI verification needs
   Node/npm (not installed). Install Node, then run `bash <harness>/setup.sh`."
   Do not improvise an alternative.
2. **Dependencies**: `<harness>/playwright/node_modules/` and Chromium install
   via `bash <harness>/setup.sh` (idempotent). If missing, run setup or:
   `cd <harness>/playwright && npm install && npx playwright install chromium`.
3. **Config**: routes and login need `<harness>/playwright/.env` (git-ignored).
   If it is missing or incomplete for what the flow needs (`BASE_URL`,
   credentials), **ask the user once** for the missing values, pointing at
   `.env.template` — then stop until provided. Never guess or invent
   credentials, and never fall back to asking the user to navigate.
4. **Project knowledge**: read the "UI traps" section of the project's
   `docs/frontend-standards.md` (project layer) before writing any script.
   Login specifics live in `<harness>/playwright/login.js` (project layer) —
   if it still has `[FILL IN]` and the app requires login, ask the user to
   fill it (the file has worked examples) or offer to fill it together.
   If `login.js` does not exist at all (installations that received this
   capability via `specboot update` — project-layer files only ship on fresh
   installs), create it yourself from the frozen contract:

   ```js
   module.exports = {
     async loginIfNeeded(page, cfg) {
       // your app's login; read .env keys with cfg.get('KEY')
     },
   };
   ```

   `helper.js` invokes it after the initial navigation, only for own-app
   targets (a `/route`, or an absolute URL under `BASE_URL`). Likewise, if
   `.env` is missing, `.env.template` (harness, always present) documents the
   keys — copy it to `.env`.

## Procedure

### 1. Identify the flows to verify

From the change's tasks/specs or the user's request: which routes, forms,
dialogs, state transitions? Prefer complete user flows (create → see it listed
→ delete) over isolated page loads.

### 2. Quick route captures first

For "does the page render what it should" checks, no script is needed:

```bash
cd <harness>/playwright
node snapshot.js /some/route name [/other/route name2]
```

### 3. Ad-hoc script for interactive flows

Write a throwaway script over `helper.js` (keep it in `playwright/`, name it
after the change; it is regenerable, don't commit it unless it has lasting value):

```js
const { withBrowser, capture } = require('./helper');
withBrowser('/data/items', async (page, { goto }) => {
  await capture(page, '01-list');
  await page.getByRole('button', { name: /add/i }).click();
  await capture(page, '02-create-dialog');
  // fill, submit, assert…
});
```

Run it with `node <script>.js`.

### 4. Verify from the aria snapshots

**Token discipline — this is the core of the skill:**

- Read `out/<name>.txt` (aria snapshot, hundreds of tokens) to verify
  structure, texts, roles, and states. This is your primary evidence.
- Open `out/<name>.png` (thousands of tokens) **only** when visual appearance
  itself is what's being verified (layout breakage, theming, imagery).

Assert real outcomes: the element exists with the right role/name, the row
appeared after creation, the error message shows on invalid input. A page that
merely "didn't crash" is not verified.

### 5. Report with evidence

Every claim cites its capture: "the dialog opens with the three fields
(out/02-create-dialog.txt)". State what was verified, what wasn't, and any
mismatch against the spec. If you discovered a new UI trap (something that
broke naive automation), append it to the project's `docs/frontend-standards.md`
UI traps section using its annotation pattern.

## Rules

- **One flow, one session**: authenticated sessions rarely survive a browser
  restart (session cookies, tokens in sessionStorage). Group the whole flow in
  a single `withBrowser` call.
- **Aria first**: `.txt` before `.png`, always.
- **Never guess credentials**; ask once, then wait.
- **Clean up test data through the UI** when the flow created any — deleting
  via the UI verifies that path too.
- **Read-only toward anything that is not the project's app**: this skill
  verifies the project's own UI; for capturing third-party pages use
  `/web-capture`.
