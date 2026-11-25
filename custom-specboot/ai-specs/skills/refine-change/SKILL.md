---
name: refine-change
description: Update OpenSpec change artifacts based on natural language feedback after reviewing or testing the implementation — before committing. Use when /openspec-apply-change has finished, you test the result, and find gaps, missing steps, wrong assumptions, or new constraints. Determines which artifact to update (tasks.md, specs, design.md, proposal.md) without the user having to specify.
---

# refine-change Skill

Use after `/openspec-apply-change` completes, once you have reviewed the implementation or run tests and found something missing, wrong, or incomplete. Describe the gap in plain language — the skill identifies the right artifact and updates it so the next apply cycle starts from an accurate baseline.

## Instructions

### Step 1 — Identify the active change

Read `openspec/` to find the active change:

```bash
openspec list
```

If multiple changes are active, ask which one this feedback applies to.

### Step 2 — Understand the gap

From the user's description, classify what kind of gap was found:

| Symptom | Artifact to update |
|---------|-------------------|
| A task step is missing or needs to be added | `tasks.md` |
| A task step is wrong, unfeasible, or needs reordering | `tasks.md` |
| A test or verification step was missing | `tasks.md` |
| A technical requirement or constraint not captured | `specs/<area>.md` (delta spec) |
| The approach or architecture needs adjustment | `design.md` |
| The scope or intent needs clarification | `proposal.md` |
| Multiple artifacts are affected | Update all affected ones, starting from proposal → specs → design → tasks |

When in doubt, read the existing artifacts before deciding — the gap may already be partially there.

### Step 3 — Read the relevant artifact(s)

Before editing, read the current state of the artifact to understand context and avoid duplication.

For `tasks.md`: identify which step is affected and what is already marked complete (`[x]`). Do not modify completed steps.

### Step 4 — Apply the update

Update the artifact with the minimum change that captures the gap:

**For `tasks.md`**:
- Add missing steps in the right position (before uncompleted steps they depend on)
- Mark newly-added steps as `[ ]`
- If a step needs to be corrected, update it in place — do not delete completed steps
- Keep the step numbering consistent

**For `specs/`**:
- Add to the existing delta spec for the relevant area, or create a new one
- Use the ADDED / MODIFIED / REMOVED structure
- Be precise: document the constraint or requirement, not the story behind it

**For `design.md`**:
- Update the affected section
- If the approach changed significantly, add a "Decision updated" note with the reason

**For `proposal.md`**:
- Update scope, non-goals, or affected repos if the understanding has changed
- Keep it brief — proposal documents intent, not implementation detail

### Step 5 — Resume

After updating the artifact:
1. Confirm with the user what was changed and why
2. Ask if a new `/openspec-apply-change` cycle is needed to address the gap, or if the user wants to continue reviewing first

### Notes

- This skill enforces the **artifacts-first** rule: changes to understanding must be captured in artifacts before continuing implementation
- Never silently fix code without updating the corresponding artifact first
- If the gap reveals a significant scope change, consider whether the current change should be split
- For gaps that reveal a missing harness standard (not just this change), also flag it so `/improve-harness` can be run afterward
