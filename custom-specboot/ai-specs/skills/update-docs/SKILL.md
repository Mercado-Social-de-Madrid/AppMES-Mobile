---
name: update-docs
description: Identify and update required technical documentation in docs/ based on implemented changes. Use after completing implementation tasks, before archiving an OpenSpec change.
---

# update-docs Skill

Use after implementing changes to identify which `docs/` files need updating and apply the updates.

## Instructions

1. **Inspect the changes** made in this session or change (git diff, task log, or user description).

2. **Identify affected documentation** using this mapping:

   | Change type | Doc to update |
   |-------------|--------------|
   | New domain entity or data model field | `docs/data-model.md` |
   | New API endpoint pattern or ORM/ODM pattern | `docs/backend-standards.md` |
   | New UI pattern, component convention, or data-fetching approach | `docs/frontend-standards.md` |
   | New cross-cutting principle or invariant | `docs/base-standards.md` |
   | New mandatory step in tasks.md | `docs/openspec-tasks-mandatory-steps.md` |
   | New infrastructure or deployment pattern | `docs/` (create new file if needed) |

3. **Update docs** with the new pattern or information:
   - Keep English throughout
   - Be concise: document the pattern, not the specific feature that introduced it
   - Update examples if the existing example is now outdated
   - Do not delete existing content unless it is factually wrong

4. **Update OpenSpec specs** if applicable:
   - If a spec in `openspec/specs/` describes the affected area, update it to reflect the current state

5. **Report** which files were updated and what changed.

## Scope Rule

Document the pattern, not the ticket. A docs update should be useful for the next feature, not just a record of this one.

**Good**: "Added pattern for optional field access to `backend-standards.md`"
**Bad**: "Added note that ticket #42 added a new field"
