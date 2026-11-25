---
name: enrich-us
description: Analyze and enhance user stories or feature descriptions with complete, implementation-ready technical detail for the project's stack and architecture.
---

# enrich-us Skill

Use when the user provides a feature idea, user story, or ticket description and wants it enriched with project-specific technical detail before starting an OpenSpec change.

## Instructions

Please analyze and enrich the following: $ARGUMENTS

Follow these steps:

1. **Understand the input**:
   - Accept the feature description directly from the user's message or `$ARGUMENTS`.
   - If the input is too vague to enrich (e.g., a single word), ask one clarifying question.

2. **Act as a product + technical expert** with deep knowledge of the project's architecture and stack.

3. **Identify the project scope**:
   - Which repos or modules are affected?
   - Does it touch the data model? → Document new or modified entities/fields.
   - Does it add an API endpoint? → Identify if client regeneration or contract updates are needed.
   - Does it add async processing? → Idempotency and state lifecycle requirements.
   - Does it have a frontend component? → Identify routes, components, state management needs.
   - Does it affect infrastructure? → New env vars, config changes, deployment steps.

4. **Validate completeness**. The enriched story must include:
   - Full functionality description with acceptance criteria
   - Repos and modules affected with specific file paths or module names
   - Data model changes (new entities, fields, schema migrations)
   - API endpoints: method, path, request/response schema (if applicable)
   - Frontend routes/components (if applicable)
   - Infrastructure/deployment changes (if applicable)
   - Testing approach (unit tests, integration tests, E2E)
   - Definition of done

5. **Output format** (always):
   ```markdown
   ## Original
   <original description verbatim>

   ## Enhanced
   <enriched technical spec>

   ### Repos/modules affected
   - [repo/module]: …

   ### Data model changes
   …

   ### API changes
   …

   ### Frontend changes
   …

   ### Infrastructure changes
   …

   ### Testing approach
   …

   ### Definition of done
   - [ ] …
   ```

## Notes

- Use project context from `docs/` directory, `CLAUDE.md`, and repo READMEs.
- Embed known patterns from docs/ automatically: data model conventions, auth patterns, testing requirements.
- Do not suggest patterns from stacks not used in this project.
- Output is in **English** — this will become input for `/openspec-propose`.
- Sections that don't apply to the feature (e.g., no frontend changes) can be omitted or marked "N/A".
