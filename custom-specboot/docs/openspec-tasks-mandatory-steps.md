# OpenSpec Tasks — Mandatory Steps

These steps must be present in every `tasks.md` generated or updated via OpenSpec.
The agent reads this file before generating tasks artifacts.

## Step 0 — Feature branches (FIRST, before any implementation)

Create a feature branch in EVERY affected repo before writing a single line of code.

Use the **branch-naming formula** from `project-standards.md § Git & Platform`
(the single source of truth, see `base-standards.md §9`). If that section is
missing or unfilled, fall back to `feature/<change-name>` and let `/commit`
detect and persist the config on first use.

```bash
# In each affected repo:
git checkout -b <branch-naming formula>   # e.g. feature/<change-name>
```

Do not start implementation on the base branch (`main`, `develop`, …).

## Mandatory testing steps

Include these steps for EVERY change, adapted to the tech stack:

- **Unit tests**: run and pass before opening a PR/MR
- **Integration tests**: run against real dependencies (database, API, etc.) — no mocks for critical paths
- **E2E tests** (when applicable): cover the main user workflow(s) of the feature
- **Manual verification**: document the manual check the developer must perform before creating the PR/MR
- **Skill verifiers**: when the change touches an artifact some skill can verify
  (see `base-standards.md §4`), include a step that runs
  `bash custom-specboot/specboot verify <skill> <target>` and pastes its output.
  Run `bash custom-specboot/specboot verify` with no arguments to see what is
  available. Verification is executed and read, never narrated as "should be fine".

## Step N+4 — UI verification (only when the change touches the project's frontend)

If the change modifies the project's frontend (pages, components, flows), include
a step that verifies the affected flows in a real browser via `/ui-verify`.
Build/lint proves it compiles; this proves it works. The agent performs the
navigation itself — never ask the user to click through the app. The full
procedure lives in the `/ui-verify` skill; changes with no frontend impact omit
this step.

## Step N+4b — Spreadsheet verification (only when the change produces or modifies an `.xlsx`)

If a deliverable of the change is a spreadsheet, include a step that runs the
recalculation gate and the semantic assertions and **pastes their output**
(`docs/spreadsheet-format.md` §2 and §7):

```bash
bash custom-specboot/specboot verify xlsx-workbook <workbook.xlsx>
```

A clean gate is not enough on its own: the step is only satisfied when the
assertions sidecar exists and its assertions hold. Structural edits (inserting
or deleting rows and columns) go through the `/xlsx-workbook` skill, never
through `openpyxl`, which does not shift references. Changes with no spreadsheet
deliverable omit this step.

## Step N+5 — Update docs (BEFORE archiving)

Before running `/openspec-archive-change`, run `/update-docs` to update any `docs/` file that
describes behavior changed by this feature.

## Step N+6 — Adversarial review (BEFORE archiving)

Run `/adversarial-review` to catch spec drift, missing edge cases, and test gaps.

## Step N+7 — Archive

Only archive when all above steps are complete and verified.

## Project-specific mandatory steps

Stack-specific mandatory steps live in the project layer, not here. See
`project-mandatory-steps.md` (owned by your project; never overwritten by
`specboot update`). Include those steps in every `tasks.md` as well.
