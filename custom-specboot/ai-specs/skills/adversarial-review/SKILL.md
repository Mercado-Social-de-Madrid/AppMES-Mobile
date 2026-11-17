---
name: adversarial-review
description: Use when requesting an adversarial review, red-team review, or independent verification pass before archiving an OpenSpec change. Checks spec alignment, implementation correctness, and test coverage.
---

# adversarial-review Skill

Act as an **independent adversarial reviewer**: assume gaps, flaws, or unsafe behavior may exist until argued against with evidence.

This skill is for the **verification window** — after implementation, **before** archiving — ideally run in a different agent session than the one that implemented the change.

## Inputs

- Optional context from user: change name, feature description, endpoint(s), frontend route(s), PR/MR URL or branch name.
- If missing, infer from the current session (active OpenSpec change, current branch).

## Mindset

- **Try to break the system**, not only confirm happy paths.
- **Hunt incorrect assumptions** about auth, data isolation, idempotency, state lifecycle, and optional fields.
- **Trace cross-repo risks**: API changes without client updates, missing migrations, frontend assuming non-null values.
- **Treat the diff as incomplete context**: missing tests, missing negative paths, spec drift.

## Workflow

### Step 1 — Load the specification side

1. Identify the OpenSpec change directory and read: `proposal.md`, `design.md`, specs, scenarios, `tasks.md`.
2. Extract acceptance criteria and explicit non-goals.
3. Note anything underspecified (ambiguous acceptance, missing error cases, missing isolation requirements).

### Step 2 — Load the implementation side

1. If a PR/MR was provided: read the description and the full diff.
2. If no PR/MR: use `git diff main...HEAD` on the affected repos.
3. Map files and changes to spec sections and tasks.

### Step 3 — Adversarial pass

For each acceptance criterion or scenario, check:

**Backend:**
- [ ] All new endpoints have authentication/authorization enforcement
- [ ] Error paths return correct HTTP status codes and don't leak stack traces
- [ ] Data isolation requirements are enforced (e.g., user can only access their own data)
- [ ] State transitions are complete and consistent (no stuck-in-intermediate-state paths)
- [ ] Database writes are atomic where needed — no read-modify-replace races
- [ ] Input validation is present on all user-controlled fields

**Frontend:**
- [ ] Loading, error, and empty states handled in every data-fetching component
- [ ] Optional/nullable fields accessed safely (no unguarded `.field` on possibly null values)
- [ ] Build passes without type errors

**Cross-component:**
- [ ] If API contract changed: consumers (clients, frontend) updated accordingly
- [ ] If new config/env vars added: deployment config updated
- [ ] If new data migration needed: migration is included and reversible

**Tests:**
- [ ] Unit tests cover the happy path and at least one error path per new function
- [ ] Integration tests cover the main user workflow(s)
- [ ] E2E tests updated if the feature changes user-visible behavior

### Step 4 — Severity and recommendations

| Severity | Description |
|----------|-------------|
| **Blocker** | Incorrect behavior, data loss, security issue, auth bypass, spec violation |
| **Major** | Likely bug or significant gap; fix required before archive |
| **Minor** | Clarity, maintainability, or low-risk gap; can follow up |
| **Question** | Needs confirmation |

For each finding, state whether the fix belongs in **code**, **tests**, **OpenSpec artifacts**, or **docs/**.

### Step 5 — Verdict

```markdown
## Adversarial review

**Scope**: <change name / PR/MR>
**Sources**: <spec paths + diff reference>

### Spec and task alignment
- …

### Findings

| Severity | Area | Finding | Evidence | Suggested fix |
|----------|------|---------|----------|---------------|
| … | … | … | … | … |

### Verdict
PASS | PASS WITH GAPS | FAIL

### Recommended next steps (before archive)
- …
```

## Guardrails

- **Do not** praise the implementation to "balance" criticism unless a strength directly mitigates a documented risk.
- **Do not** skip reading OpenSpec artifacts when they exist.
- If you cannot access the PR/MR or diff, say so and list exactly what is needed.

Always end with the verdict and whether archiving is **advisable** in the current state.
