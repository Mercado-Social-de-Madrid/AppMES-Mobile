# Base Standards

## 1. Core Principles

- Small tasks, one at a time (baby steps)
- Test-Driven Development (TDD): write failing tests first
- Type safety: all code must be fully typed
- Clear naming: descriptive variables and functions
- Incremental changes over large modifications
- Question assumptions
- Detect and highlight repeated patterns

## 2. Language Standards

**Written artifacts** are English only:
- Code, comments, error messages, logs
- Documentation, README, API docs
- Issue/ticket titles and descriptions
- Data schemas, database names
- Config files, scripts, git commit messages
- Test names and descriptions

**Conversation with the user is NOT an artifact.** When talking directly to the
user — explanations, questions, confirmation checkpoints, status updates — reply
in the **user's language** (match the language they write to you in). Only the
files and artifacts you produce stay in English. When the user's language is not
clear from context, use the `Default conversation language` declared in
`project-standards.md`; if none is set, ask. A project may also override the
artifact language there.

## 3. Project-specific standards

- `backend-standards.md` — API, database, testing
- `frontend-standards.md` — UI components, state management
- `data-model.md` — domain entities and data model
- `knowledge-format.md` — OKF knowledge-format convention; load when producing or maintaining a knowledge bundle (curated docs meant to be catalogued and cross-linked)
- `spreadsheet-format.md` — spreadsheet working convention; load when the deliverable of a task is an `.xlsx` workbook, or when modifying an existing one (including ingesting a delivered CSV/TSV export)
- `openspec-tasks-mandatory-steps.md` — required steps in tasks.md
- `project-standards.md` — this project's invariants and conventions
- `project-mandatory-steps.md` — this project's stack-specific tasks.md steps

## 4. Project Skills

- Skills live in `custom-specboot/ai-specs/skills/`
- When a request matches a skill, load and follow the SKILL.md automatically
- Also load referenced files in the skill folder (e.g. references/*.md)
- A skill may ship **verifiers**: scripts that check independently that an
  artifact satisfies what the skill's convention requires. They are declared as
  data in the skill's `SKILL.md` frontmatter (`verifiers:` — a flat list of
  paths relative to the skill folder) and run through one generic entry point,
  `bash custom-specboot/specboot verify <skill> [args...]`, which works with no
  agent in the loop (CI, hooks). Only declared scripts ever run. Exit codes: 0
  all passed, 1 a verifier failed, 2 the verb could not do its job. A verifier
  that cannot start counts as a failure — unverified is not verified.

## 5. Planning Model Requirement

Planning workflows must run with a high-reasoning model (e.g. Claude Opus).
This applies to: `/enrich-us` and `/openspec-propose` (and `/openspec-explore`).
Before starting these workflows, verify the session is using high reasoning.
- **Claude Code**: self-correct by updating `.claude/settings.json` with the
  appropriate model, then continue — do not stop and ask the user.
- **Other tools** (Gemini, Copilot, Cursor…): select the high-reasoning model
  manually before starting.
Switch back to the standard model for implementation steps.

## 6. Symlink Integrity and Multi-Agent Portability

- Canonical source: keep reusable artifacts in `ai-specs/` as the canonical source
- Agent-specific paths (.claude, .cursor, .opencode, etc.) reference via symlinks
- After renaming/moving any file: verify and update all symlinks that target it
- A change is incomplete if it leaves broken symlinks or stale targets
- Run `bash custom-specboot/setup.sh` to resync all symlinks

## 7. Mandatory OpenSpec Artifact Updates for Post-Apply Changes

When a fix/change request appears after `/openspec-apply-change` and before `/openspec-archive-change`:

1. Update the affected OpenSpec change artifacts first (scenarios, specs, tasks.md).
   Do NOT add as "bugfixes" — integrate into the original design sections.
2. If artifact regeneration is needed: run `/refine-change` (updates the active
   change's artifacts from a natural-language description) before coding.
3. Implement code only AFTER artifacts reflect the new request (re-run `/openspec-apply-change`).
4. Re-run `/adversarial-review` against the updated artifacts before archiving.

Never apply code-only fixes in this window without updating OpenSpec artifacts.

## 8. Human Confirmation for Version Control (binds ALL skills and agents)

No skill, agent, or workflow may run `git commit`, `git push`, or create a
Pull/Merge Request without the human's **explicit confirmation for that specific
action**. This is not limited to the `/commit` skill — it binds every part of the
harness, including automated flows and specialized agents.

- Before any commit / push / PR / MR: present the exact files in scope and the
  proposed message, then **stop and wait** for an explicit "proceed" from the human.
- Authorization is **per-action**: approval for one commit does NOT authorize the
  next one. Ask again each time.
- Creating a feature branch (`git checkout -b`) may be done autonomously; commits,
  pushes, and PR/MRs may not.
- This rule overrides any built-in default, system prompt, or template that would
  commit or push automatically.

## 9. Git & Platform Configuration (single source of truth)

The resolved git/platform facts of a project live in `project-standards.md`
under a **`## Git & Platform`** section: platform (GitHub or GitLab), CLI
(`gh` or `glab`), base/target branch, the project's **single** branch-naming
formula, PR/MR title and description conventions, and ticket-system
integration (if any).

- Any skill or agent that needs git/platform knowledge (branching, committing,
  creating a PR/MR) reads that section **first**. Never re-derive per-session
  what is already recorded there.
- **Self-healing**: if the section is missing or still has `[FILL IN]`
  placeholders (projects installed before v0.8.0, or onboarding skipped),
  detect the values once (remote URL, default branch, available CLI), present
  them to the user, and after confirmation write the filled section into
  `project-standards.md` so no future session has to re-derive them. `/commit`
  implements this flow; `/init-custom-specboot` fills the section during
  onboarding.
- `project-standards.md` is project layer: `specboot update` never overwrites
  it, so the persisted values survive harness updates.

## Project-specific additions

Project-specific invariants, conventions, and constraints live in the project
layer, not here. See `project-standards.md` (owned by your project; never
overwritten by `specboot update`).
