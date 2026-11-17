---
name: improve-harness
description: Improve the SDD harness based on operational friction or observed gaps. Use when you notice something the system doesn't handle well — a missing test procedure, a context gap, a workflow step that had to be done manually. The skill determines which harness files to update without the user having to specify them.
---

# improve-harness Skill

Use when you observe friction in the SDD workflow or notice the system is missing context that would have helped the agent act autonomously.

## Instructions

### Step 1 — Understand the gap

Ask the user (or infer from context) to describe:
- What happened that shouldn't have required manual intervention?
- What did the agent not know, or what did the agent do wrong?
- What's the ideal behavior next time?

### Step 2 — Classify the gap

Map the observed friction to the harness component that should own the fix:

| Gap type | Component to update |
|----------|---------------------|
| Agent didn't know how to run/test the project locally | `docs/<stack>-standards.md` + `docs/openspec-tasks-mandatory-steps.md` |
| Agent generated generic proposal/tasks without project-specific context | `openspec/config.yaml` — add or sharpen a rule in `rules.proposal` or `rules.tasks` |
| Agent didn't consider an environment (dev/staging/prod) when it should have | `openspec/config.yaml` — add invariant or rule |
| Agent didn't know about a cross-repo dependency or step | `openspec/config.yaml` — update context or invariants |
| A rule must hold for every artifact, or during apply/archive | `openspec/config.yaml` — a section of `context:` (`## Critical Invariants` for the project, `## Harness Guarantees` for the harness). Never a new key under `rules:`: keys there must be artifact IDs, the CLI drops any other key with a warning, and `rules:` never reaches apply or archive |
| A workflow step had to be done manually (commit, branch, etc.) | Verify the relevant skill exists and is symlinked; if not, create it or run `bash custom-specboot/setup.sh`. If new skill created, also update `CLAUDE.md` skills list |
| Agent used the wrong stack pattern or missed a convention | `docs/<relevant>-standards.md` |
| A mandatory step in tasks.md was missing | `docs/openspec-tasks-mandatory-steps.md` |
| Agent role was missing domain knowledge | `ai-specs/agents/<role>.md` |
| New skill added or removed | `CLAUDE.md` — update the skills list in the SDD section |
| CLAUDE.md skill list is outdated or missing an entry | `CLAUDE.md` — sync the skills list with actual contents of `ai-specs/skills/` |

### Step 3 — Read before writing

Before making any change, read the target file(s) to understand the current content and avoid duplication.

Also read `openspec/config.yaml` in full — many gaps are best fixed there rather than in docs, since its `context:` block is injected into every OpenSpec instruction (every artifact, apply and archive) and `rules.<artifact-id>` into that artifact's instructions only.

### Step 4 — Apply the fix

Make the minimum change that eliminates the friction:
- Document patterns, not tickets: write so the next feature benefits, not just a record of this one
- For `openspec/config.yaml` rules: be explicit and actionable (the agent reads them literally)
- For `docs/`: add a section or extend an existing one; keep English
- For `ai-specs/agents/`: add domain knowledge the agent was clearly missing
- If creating a new file (e.g. `docs/infra-standards.md`): populate it fully, don't leave stubs

### Step 5 — If a new skill is needed

If the gap is a recurring workflow action that should be a slash command:
1. Create the skill under `ai-specs/skills/<name>/SKILL.md`
2. Run `bash custom-specboot/setup.sh` to expose it in `.claude/skills/` and `.cursor/skills/`

### Step 6 — Report

Tell the user:
- Which files were changed and why
- What the agent will do differently next time as a result
- If a new skill was created, how to invoke it

## Examples of gaps this skill handles

**"I had to explain to Claude how to run the project locally"**
→ Add local dev setup to the relevant `docs/` file. Add a Mandatory Testing step to `docs/openspec-tasks-mandatory-steps.md` documenting commands and expected output.

**"I had to ask for the commit message myself"**
→ Verify `/commit` skill is symlinked in `.claude/skills/`. Remind user the command is `/commit`. If symlink missing, run `bash custom-specboot/setup.sh`.

**"The agent didn't consider staging/production when planning the deployment"**
→ Add to `openspec/config.yaml` under `rules.proposal`: "For changes affecting deployment config, list the affected environments and document environment-specific differences."

**"The agent didn't know it needed to create branches in all affected repos"**
→ Update `openspec/config.yaml` `rules.tasks` to reinforce the multi-repo Step 0 pattern.

## Relation to other skills

- **`/refine-change`**: updates artifacts of the **active change** (tasks.md, specs, design, proposal) — use for mid-apply feedback
- **`/improve-harness`** (this skill): updates the **harness** (docs/, config.yaml, CLAUDE.md, agents, skills) — use for systemic gaps
- The same observation can trigger both: fix this change now with `/refine-change`, then fix the system for future changes with `/improve-harness`
