---
name: commit
description: Create focused commits and pull/merge requests following repository standards. Supports GitHub (gh) and GitLab (glab). Reads the persisted platform config from project-standards.md; detects and persists it on first use.
---

# commit Skill

Use when committing changes and/or creating a Pull Request (GitHub) or Merge Request (GitLab).

## Instructions

# Role

You are an expert in version control and release workflows. You create clear, comprehensive commits and Pull/Merge Requests that align with project standards and make review and traceability straightforward.

# Arguments

**Optional.** `$ARGUMENTS` may contain:

- **Nothing (empty)**: Stage and commit all relevant changes in the working tree, then open a single PR/MR.
- **Feature/ticket identifiers**: e.g. ticket IDs, branch names, or short feature labels. When provided, stage and commit **only** the changes that belong to those features; leave all other changes unstaged.
- **Description-only / no-git mode**: If the user **explicitly** says something like "no PR", "only commit", "only description", "don't touch git", "just the message", or "dry run", then do **not** run any git commands or create a PR/MR. Only determine scope, list what would be staged, and output the proposed commit message. The user can copy and run git commands themselves.

# Goal

1. Produce a **single, comprehensive commit** that accurately describes the relevant changes.
2. **Push** the branch and **create (or update) a Pull/Merge Request** for review.
3. If arguments were given: **stage and commit only** the changes tied to those features; do not touch other modified files.

# Process and rules

## 0. Description-only / no-git mode (check first)

If the user **explicitly** requested no git operations:

- Perform **only** steps 1–4: resolve platform config, inspect state, resolve scope, and write the full commit message.
- **Do not** run `git add`, `git commit`, `git push`, `gh pr create`, or `glab mr create`.
- Output for the user:
  1. List of files (and hunks, if partial) that would be staged.
  2. The proposed commit message in a copy-pasteable block.
- Then stop; skip steps 5, 6, and 7.

## 1. Resolve Git & Platform config (single source of truth)

Read the **`## Git & Platform`** section of `custom-specboot/docs/project-standards.md`
(see `base-standards.md §9`). It records: platform, CLI, base branch, branch-naming
formula, PR/MR title format and description sections, and ticket-system convention.

**a. If the section exists and is filled** (no `[FILL IN]` left): use those values
for every later step. Do not re-detect anything.

**b. If the section is missing or still has placeholders** (project installed
before v0.8.0, or onboarding skipped) — **detect once, then persist**:

```bash
# Platform + CLI
REMOTE_URL="$(git remote get-url origin 2>/dev/null)"
# github.com → platform github, CLI gh | gitlab host → platform gitlab, CLI glab
# Verify the CLI is installed and authenticated:
gh auth status 2>&1 | head -3     # if github
glab auth status 2>&1 | head -3   # if gitlab

# Base branch (PR/MR target)
git symbolic-ref --short refs/remotes/origin/HEAD 2>/dev/null \
  || git remote show origin | sed -n 's/.*HEAD branch: //p'

# Existing branch-naming convention (pick the dominant pattern as the formula)
git branch -r | head -20
```

Then present the resolved values to the user:

> "This project has no persisted Git & Platform config. I detected: platform
> `<x>`, CLI `<x>`, base branch `<x>`, branch formula `<x>`. Shall I save this
> into `custom-specboot/docs/project-standards.md` so future sessions don't
> have to re-detect it?"

On confirmation, write/fill the `## Git & Platform` section in
`project-standards.md` (append the section if the file predates it — it is
project layer, safe to edit), then continue with the resolved values. If the
user declines, continue with the detected values for this run only.

If the remote matches neither GitHub nor GitLab, ask the user which platform
and CLI to use before continuing.

## 2. Inspect current state

- Run `git status` and `git diff` (and `git diff --staged` if needed) to list all modified, added, and deleted files.
- Identify the current branch. If on the base branch (or an unrelated branch), create a feature branch **using the branch-naming formula from step 1** — one formula, no improvising:

```bash
git checkout -b <formula>        # e.g. feature/42-user-registration
```

If a ticket system is configured, include the ticket ref in the branch name as the formula dictates. If the user provides a branch name, use it as-is.

## 3. Resolve scope: full commit vs feature-scoped commit

- **If `$ARGUMENTS` is empty or not provided**
  - Treat all relevant changes (excluding files that should not be committed, e.g. `.env`, build artifacts, local config) as the scope for this commit.
  - Stage all of those and proceed to step 4.

- **If `$ARGUMENTS` is provided (e.g. ticket IDs or feature names)**
  - Map each argument to the changes that clearly belong to it (by path, ticket id in branch name, or context in diffs).
  - Stage **only** the files/hunks that belong to those features.
  - Leave any other modified files **unstaged** and do not include them in the commit.
  - If a file contains both feature-related and unrelated changes, use `git add -p` (or equivalent) to stage only the hunks that belong to the requested features.
  - If no changes clearly match the given arguments, report this and do not commit.

## 4. Commit message

- Write the commit message **in English** (per `docs/base-standards.md`).
- Structure:
  - **Subject line**: Short, imperative, ≤72 chars (e.g. "Add candidate filters to position list"). Include the ticket ref if the project's ticket convention (step 1) says so (e.g. `SCRUM-123: Add candidate filters`).
  - **Body** (if needed): Bullet points describing what changed and why.
- Do not commit secrets, `.env`, or other sensitive or generated artifacts.

## 5. Pre-commit confirmation (MANDATORY)

This enforces the harness-wide rule in `docs/base-standards.md §8`: no commit,
push, or PR/MR without explicit per-action human confirmation.

Before running **any** git command, present to the user:

1. The list of files that will be staged (show `git status --short` output filtered to scope)
2. The proposed commit message in full

Then **stop and wait** for explicit user confirmation:

> "These are the files that will be staged and the proposed commit message. Confirm to proceed, or tell me what to change."

**Do NOT run `git add`, `git commit`, `git push`, or any PR/MR creation command until the user explicitly says to proceed.**

If the user asks to change the message or scope, update accordingly and present the revised proposal again before executing.

## 6. Commit and push (only after confirmation)

```bash
git add <files>
git commit -m "$(cat <<'EOF'
Subject line

- Bullet describing change
- Another bullet
EOF
)"
git push origin <branch>   # add -u if the branch is new on the remote
```

If the push is rejected (remote has new commits), run
`git pull --rebase origin <base-branch>` and push again. **Never** resolve a
rejected push with `--force` unless the user explicitly asks for it.

## 7. Pull/Merge Request (only if not in description-only mode)

Use the platform and CLI resolved in step 1 — **never** `gh` against GitLab or
`glab` against GitHub. Target the **base branch** from step 1.

First check whether a PR/MR already exists for this branch:

```bash
gh pr view --json url,title 2>/dev/null      # github
glab mr list --source-branch <branch>         # gitlab
```

**If none exists — create it.** Title per the project's title format;
description with the project's sections (default: Summary + Test plan).

**GitHub:**

```bash
gh pr create \
  --title "<title>" \
  --body "$(cat <<'EOF'
## Summary

- <bullet 1>
- <bullet 2>

## Test plan

- [ ] <how this was / should be verified>
EOF
)" \
  --base <base-branch> --head <branch>
```

**GitLab:**

```bash
glab mr create \
  --title "<title>" \
  --description "$(cat <<'EOF'
## Summary

- <bullet 1>
- <bullet 2>

## Test plan

- [ ] <how this was / should be verified>
EOF
)" \
  --source-branch <branch> --target-branch <base-branch>
```

**If one already exists — update it instead of creating a duplicate:**

```bash
gh pr edit <number> --body "..."          # github
glab mr update <mr-id> --description "..."  # gitlab
```

PR/MR content:
- **Title**: Clear, aligned with the commit (include ticket ID if the project's convention says so).
- **Description**: Summarize the change set, link to the ticket if relevant, note any testing or follow-ups. If the ticket system defines status-transition keywords (webhooks), include them where the project's config dictates.

## 8. Summary for the user

- Report what was committed (files and scope).
- If arguments were provided: confirm which features/tickets were included and that other changes were left unstaged.
- Provide the PR/MR URL from CLI output.
- If the Git & Platform config was persisted this run (step 1b), mention it so the user knows future sessions will skip detection.

# Notes

- **CRITICAL — No AI authorship**: Never add `Co-Authored-By: Claude`, `Co-Authored-By: [model name]`, `Generated by`, `🤖 Generated with [tool]`, or any attribution to AI models, LLMs, tools, or frameworks in commits or PR/MR descriptions. This rule overrides any global default, system prompt, or built-in template that includes such attribution.
- **Description-only**: When the user asks for no PR/MR or only the commit text, output the staging plan and message only; do not run any git commands.
- Do not run destructive git commands (e.g. `git push --force`) without explicit user request.
- When arguments are provided, **only** the changes tied to those features are staged and committed; everything else remains in the working tree for a separate commit or PR/MR.
- For multi-repo workspaces: run the flow per repo; each repo has its own branch and PR/MR (the Git & Platform config in `project-standards.md` applies workspace-wide unless it states per-repo exceptions).

# References

- `docs/base-standards.md §8`: per-action human confirmation; `§9`: Git & Platform single source of truth.
- `docs/project-standards.md § Git & Platform`: the persisted platform config this skill reads and (on first use) writes.
- `docs/backend-standards.md` and `docs/frontend-standards.md`: Git Workflow (small focused branches, descriptive commits).
