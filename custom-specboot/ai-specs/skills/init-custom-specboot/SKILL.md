---
name: init-custom-specboot
description: Bootstrap custom-specboot into an existing project. Detects the project type (software, or documentation/knowledge repo — which may still carry some code for automation, mockups, or build) and its real stack, then fills in docs/, agents, openspec/config.yaml and the entry-point files (CLAUDE.md, AGENTS.md, GEMINI.md, codex.md). Interactive — confirms the detection before writing. Idempotent — on re-run it updates rather than overwriting.
---

# init-custom-specboot Skill

Use this **once** when incorporating custom-specboot into an existing project, and again later to **refresh** the harness when the project's stack evolves. It turns the generic templates (`[FILL IN]`, `[PROJECT_NAME]`) into a harness that reflects the real project.

This is the automated form of the README's "Adaptar el harness a tu proyecto" step (whose "Equivalente manual" subsection spells out the same work by hand). It complements `/improve-harness` (which fixes systemic friction discovered while working) — this skill does the initial adaptation to the stack.

## Preconditions

- Run from the **project root** — the directory that contains `custom-specboot/`. This works both when `custom-specboot/` is a subdirectory of a single project repo (the common case, produced by `specboot init`) and when it is a sibling of several repos in a multi-repo workspace. Either way, the project's content sits alongside `custom-specboot/` under this root.
- `bash custom-specboot/setup.sh` must have been run already (symlinks in place).
- The project's material must be present in the workspace (this skill reads its code, manifests, and/or documents).

## Role

You are onboarding a spec-driven-development harness into a real project. The project may be **software** (code is the primary artifact) or a **documentation/knowledge repo** (prose, analysis, guides, specs — possibly with some supporting code for automation, mockups, or build). Your job is to read what is actually there, infer the project type and stack accurately, **confirm your inference with the user**, and only then fill in the harness so its artifacts and agents speak the project's real language. Never invent a stack or a domain you cannot see evidence for.

## Process

### Phase 1 — Discovery (autonomous)

Scan the workspace and gather evidence. Do **not** write any files yet.

0. **Classify the project type** first — it decides how the rest is filled:
   - **software** — code is the primary artifact (package manifests, source trees dominate).
   - **documentation / knowledge** — the primary artifact is prose/markdown (analysis, guides, research, specs). May still carry *some* code for automation, scripting, mockups, or a static-site build.
   - **mixed** — substantial amounts of both.

   Evidence: ratio of docs/markdown vs source code; presence and centrality of package manifests; a docs site config (`mkdocs.yml`, `docusaurus`, Astro/Hugo/Jekyll); whether the READMEs describe a runnable app or a body of knowledge. When unsure, ask in the checkpoint (Phase 2).

1. **Enumerate the project's content** — everything under the project root, alongside `custom-specboot/`: source trees, package manifests, and/or bodies of documents. In a single-repo project this is the repo itself (the files next to `custom-specboot/`); in a multi-repo workspace these are the sibling repos. Exclude `custom-specboot/` itself.

2. **Infer the stack** from evidence, not assumption. For **software** and the code parts of **mixed/documentation** repos:

   | Evidence | Infer |
   |----------|-------|
   | `package.json` | Node/JS/TS. Read `dependencies`: `react`/`next`/`vue`/`svelte` → frontend framework; `express`/`nestjs`/`fastify` → backend; `jest`/`vitest`/`playwright` → test tooling; `prisma`/`typeorm`/`drizzle` → ORM |
   | `pyproject.toml` / `requirements.txt` / `setup.py` | Python. Look for `fastapi`/`django`/`flask`; `sqlalchemy`/`beanie`/`django ORM`; `pytest`; `alembic` |
   | `go.mod` | Go. `gin`/`echo`/`chi` |
   | `Gemfile` | Ruby. `rails`/`sinatra` |
   | `pom.xml` / `build.gradle` | Java/Kotlin. `spring-boot` |
   | `composer.json` | PHP. `laravel`/`symfony` |
   | `Cargo.toml` | Rust. `axum`/`actix` |
   | `Dockerfile` / `compose.yaml` / `docker-compose.yml` | Services and datastores (`postgres`, `mongo`, `redis`, `elasticsearch`…) |
   | `.github/workflows/` / `.gitlab-ci.yml` | CI platform and pipeline steps (feeds the devops agent) |

3. **Locate the data model** (software / mixed): ORM models (SQLAlchemy classes, Django `models.py`, Prisma `schema.prisma`, TypeORM entities, Beanie/Mongo documents), migration directories, or schema files. Note the main entities and relationships. For a pure documentation repo there is usually no data model — note that instead.

4. **Read domain / knowledge context**: the top-level readme-like file, `docs/`, existing documents, or an OpenAPI spec if present, to capture what the project is about and its vocabulary. Projects don't always use `README.md`: look case-insensitively for `README*`, `LEEME*`, and other language variants (`LISEZMOI*`, `LIESMICH*`…) at the project root, **read their content**, and note the exact filename for Phase 3 step 9. For a **documentation/knowledge** repo this is the *central* evidence: identify the knowledge domain, the kinds of documents produced, and how the material is organized.

5. **Detect the git platform and workflow facts** (feeds `project-standards.md § Git & Platform`, the single source of truth per `base-standards.md §9`):
   - **Platform**: `git remote get-url origin` — GitHub vs GitLab (self-hosted GitLab counts as gitlab).
   - **CLI**: which of `gh` / `glab` is installed and authenticated (`gh auth status` / `glab auth status`).
   - **Base branch** (PR/MR target): `git symbolic-ref --short refs/remotes/origin/HEAD` or `git remote show origin | sed -n 's/.*HEAD branch: //p'`.
   - **Branch-naming formula**: infer the dominant pattern from `git branch -r` and merged-branch names in `git log`; propose **one** formula (e.g. `feature/<ticket-id>-<slug>`), never alternatives.
   - **Ticket system** (if any): ticket refs in branch names or commit subjects (e.g. `SCRUM-123`, `TG-42`), or a known integration mentioned in the docs.

### Phase 2 — Confirmation checkpoint (MANDATORY — do not skip)

Present a concise summary of what you detected and **stop for the user to confirm or correct**. Write this summary and all checkpoint dialogue in the **user's language** (per `base-standards.md §2` — the template below is shown in English only as a format example; the files you later write stay English):

```
Detected project: <name>
Project type: <software | documentation/knowledge | mixed>

Repository / content map:
  <repo-1>  — <language/framework or "docs: <domain>">, <db>, <tooling>   [backend | frontend | infra | docs]
  <repo-2>  — ...

Data model (main entities): <entity-1>, ...   (or "n/a — documentation repo")

Git & Platform: <github | gitlab>, CLI <gh | glab (authenticated?)>,
  base branch <main | develop | ...>, branch formula <feature/...>,
  ticket system <none | ...>

Candidate critical invariants / conventions (please confirm/correct):
  - <software, e.g. all endpoints require auth via ...>
  - <docs, e.g. every analysis cites its sources; English for all artifacts>
```

Then ask explicitly:

> "This is what I detected. Confirm to proceed, correct anything wrong, or add invariants I missed. I will not write any files until you confirm."

**Do not write or modify any harness file until the user confirms.** If the user corrects something, update your model and re-present before proceeding. Getting the stack wrong here is the exact failure this checkpoint exists to prevent.

### Phase 3 — Generate / update (after confirmation)

Fill in the **project layer** from the confirmed model. Everything below stays **in English** (`docs/base-standards.md §2`).

**Only touch project-layer files** (those listed as `project:` in `custom-specboot/specboot.manifest`). Never edit harness-layer files (skills, `setup.sh`, `base-standards.md`, `openspec-tasks-mandatory-steps.md`, `README.md`, `GUIA-SDD.md`) — `specboot update` overwrites those, so any customization there would be lost.

**Steps 1–8 below are the software default.** For a **documentation/knowledge repo** (or the docs part of a **mixed** one), apply these adaptations instead of filling software fields with fiction:

- **backend/frontend/data-model docs** — if the repo has supporting code (automation scripts, a static-site build, mockups/prototyping), document *that* in the most fitting file (e.g. repurpose `backend-standards.md` as "Automation & tooling"). If there is genuinely no code, mark each file explicitly as *"Not applicable — documentation/knowledge repo"* rather than leaving `[FILL IN]` or inventing a stack.
- **project-standards.md** — this becomes the main file: content/writing conventions, taxonomy and structure of the material, source-citation rules, review process, and any automation conventions.
- **config.yaml context** — describe the knowledge domain, the kinds of documents produced, and how work is organized (not a tech stack).
- **agents** — adapt roles to what the repo actually needs: e.g. a *researcher/analyst/writer* role in `backend-developer.md` (rename its focus, not the filename), keep `devops.md` only if there is real automation/CI, and mark unused roles as not applicable.
- **entry points** — *Project Overview* describes the knowledge domain; *Commands* covers any build/automation tooling or states "none".
- Note that OpenSpec's `apply`/`archive` cycle is optional for pure-docs work — `/openspec-explore`, `/enrich-us` and writing documents may be the whole flow.

1. **`custom-specboot/docs/backend-standards.md`** — Replace `[FILL IN]` placeholders with the real backend stack, API layer, data layer, auth pattern, testing approach and error handling. Be specific (not "uses PostgreSQL" but "SQLAlchemy declarative models, Alembic migrations, no raw SQL").

2. **`custom-specboot/docs/frontend-standards.md`** — Same for the frontend stack. If the project has no frontend, note that explicitly and keep the file minimal.

3. **`custom-specboot/docs/data-model.md`** — The main entities, their key fields and the relationships between them.

4. **`custom-specboot/docs/project-mandatory-steps.md`** — Fill with stack-specific mandatory steps you found evidence for (e.g. API-client regeneration, DB migration commands, cache invalidation). Do NOT edit `openspec-tasks-mandatory-steps.md` (harness layer) — its generic Steps 0 / N+5 / N+6 / N+7 already reference this file.

5. **`custom-specboot/docs/project-standards.md`** — Fill with this project's critical invariants and conventions (auth model, data isolation, idempotency rules, ubiquitous language). These are the same invariants you confirmed in the checkpoint. Also set the **`Default conversation language`** — infer it from the language the user has been talking to you in, or ask if unclear. Fill the **`## Git & Platform`** section with the facts detected in Phase 1 step 5 and confirmed in the checkpoint (platform, CLI, base branch, one branch formula, PR/MR conventions, ticket system); if the file predates that section (installed before v0.8.0), append it. `/commit` and Step 0 of every `tasks.md` read this section instead of re-detecting.

6. **`custom-specboot/openspec/config.yaml`** — Fill only the project parts of the `context:` block: project name and description, the Repository Map table, and the confirmed Critical Invariants. **Preserve the `## Harness Guarantees` section of `context:` verbatim and the entire `rules:` block** unless the user asked to change them. Keys under `rules:` must be artifact IDs of the schema (`proposal`, `specs`, `design`, `tasks`): the OpenSpec CLI warns about any other key and drops its rules, and `rules:` never reaches apply or archive, so a rule that must hold everywhere belongs in `context:`, never under a new `rules:` key.

   **Migration for installs made before v0.15.1:** if `rules:` still has a `_global:` key, delete it and make sure each of its rules appears in the `## Harness Guarantees` section of `context:`. If that section is missing, copy it from the template in the seed (`openspec/config.yaml`) and place it after `## Critical Invariants`. If `_global` holds rules the project added, move them there too instead of dropping them. Mention the migration in the Phase 4 summary.

   After editing, verify the file still parses as YAML (watch for unquoted `:` inside list items — it breaks the parse).

7. **`custom-specboot/ai-specs/agents/backend-developer.md`**, **`frontend-developer.md`**, **`devops.md`** — Adapt each agent to the real stack, removing all placeholders. The agent should name the concrete frameworks, ORM, auth and test tooling it will use. Use the freshly filled `docs/` as the source of truth. If a role does not apply (e.g. no frontend), say so in the agent file rather than deleting it.

8. **Entry-point files — regenerate all four together to keep them in sync**: `custom-specboot/CLAUDE.md`, `AGENTS.md`, `GEMINI.md`, `codex.md`. Fill the *Project Overview*, *Repository Structure* and *Commands* sections from the confirmed model and the detected run/test/dev commands. The SDD section (skills/agents/docs list) stays identical across the four; only the tool-name in the intro line differs.

9. **Project readme** — the project's own top-level readme, not `custom-specboot/README.md`.

   **a. Target the readme-like file found in Phase 1 step 4** (`README*`, `LEEME*`, or another language variant — whatever its name, extension, or language):
   - If one exists: **append** the SDD section to *that* file, matching its language and format. Do **not** create a parallel `README.md` that ignores or shadows it — its content must be taken into account, never duplicated into a competing file.
   - If the team wants a canonical `README.md` where only e.g. a `LEEME.txt` exists, ask first; if confirmed, **incorporate the existing content** into the new `README.md` (never discard it) and list the old file as a removal for the user to execute.
   - If none exists: create a minimal `README.md`.

   **b. Append a clearly-marked SDD section** (do NOT overwrite existing content) that tells teammates how this project uses SDD. Write it in the user's language. It MUST cover, in this order:
   - **Getting started after cloning** (the part newcomers actually need): the `.gitignore` written by `specboot init` excludes the regenerable integration layer (`/openspec`, `/.claude/`, `/.cursor/`, …, and `CLAUDE.md` when it is a symlink), so a **fresh clone does not contain it** and nothing SDD-related works until it is regenerated. Include a copy-pasteable block, stating explicitly that it must be run once after every clone, and separating the **per-machine** prerequisite from the **per-clone** commands:
     ```bash
     # Per machine, once: the OpenSpec CLI
     npm install -g @fission-ai/openspec@latest

     # Per clone, from the project root
     bash custom-specboot/setup.sh   # regenerates the git-ignored integration layer (symlinks, entry points)
     openspec init                   # regenerates the OpenSpec slash commands
     ```
     Right after the block, add a short troubleshooting note (same language as the rest of the section): if `npm install -g` fails with `EACCES`, that machine's npm points at a root-owned system prefix (`/usr/lib/node_modules`) — fix it by moving the global prefix into `$HOME` (`npm config set prefix ~/.npm-global`, then add `~/.npm-global/bin` to `PATH` in the shell rc), or by installing Node via nvm. State that `npx` is **not** a workaround, because the `openspec-*` skills invoke the `openspec` binary (`status`, `instructions`, `store`, `list`, `archive`, `new`) and it must be on `PATH`. Point to `custom-specboot/README.md` § "Paso 2" for the full note instead of copying it in full.
   - **If you use an agentic AI tool** (Claude Code, Cursor, …): once the block above has been run, open the project in your AI tool and the standards in `custom-specboot/docs/` load automatically.
   - **If you do NOT use agentic AI**: `custom-specboot/docs/` are the team's technical standards (backend/frontend/data-model/conventions). They are the source of truth and **must be kept up to date by hand** as the project evolves — treat updating them as part of the work, since no agent will do it for you.

### Phase 4 — Verify

1. Run `bash custom-specboot/setup.sh` — the placeholder guard must now report `config.yaml looks customized` (green), not the `[PROJECT_NAME]` warning.
2. Grep the harness for leftover placeholders and report any that remain:
   ```bash
   grep -rn -E "\[FILL IN\]|\[PROJECT_NAME\]|\[repo-name\]|\[stack\]|\[BACKEND_STACK\]|\[FRONTEND_STACK\]" custom-specboot/docs/backend-standards.md custom-specboot/docs/frontend-standards.md custom-specboot/docs/data-model.md custom-specboot/docs/project-standards.md custom-specboot/docs/project-mandatory-steps.md custom-specboot/ai-specs/agents custom-specboot/openspec/config.yaml custom-specboot/CLAUDE.md custom-specboot/AGENTS.md custom-specboot/GEMINI.md custom-specboot/codex.md
   ```
3. Confirm `custom-specboot/openspec/config.yaml` parses:
   ```bash
   python3 -c "import yaml; yaml.safe_load(open('custom-specboot/openspec/config.yaml')); print('config.yaml OK')"
   ```
   Then confirm that no `_global:` key is left under `rules:`: `grep -nE '^[[:space:]]+_global:' custom-specboot/openspec/config.yaml` must print nothing.
4. Confirm the project's readme-like file (the one targeted in Phase 3 step 9 — not `custom-specboot/README.md`) contains the SDD section, including the **getting started after cloning** block (per-machine CLI install + `setup.sh` + `openspec init`) and its `EACCES` troubleshooting note, and that no competing readme was created alongside an existing one.
5. Report a short summary: which files were filled, any placeholders you intentionally left (with the reason), and the recommended next step (`/openspec-propose "<first feature>"`).

## Idempotency and re-run

On a second run (the project has evolved):

- Detect files that are **already customized** (no `[FILL IN]`/`[PROJECT_NAME]`). Do **not** blindly overwrite them.
- In the confirmation checkpoint, show a **diff of what changed** since last time (new repo, new framework, new entity) and only propose updating the affected sections.
- Preserve any manual edits the user made to `docs/` and agents; integrate new findings around them rather than replacing wholesale.
- Always run the `_global` migration of Phase 3 step 6, even when `config.yaml` is already customized: it repairs a harness defect and does not re-detect anything, so it needs no diff in the checkpoint beyond naming it.

## Notes / guardrails

- **Evidence-based only**: never fill in a framework, database or pattern you have not seen in the code or manifests. If something is unclear, ask in the checkpoint instead of guessing.
- **English only** for every artifact you write (per `docs/base-standards.md §2`).
- **Never commit secrets** or read values out of `.env` into the harness files. Reference env var *names*, not values.
- **Preserve the `rules:` block and the `## Harness Guarantees` section of `context:`** in `config.yaml`, and the generic steps in `openspec-tasks-mandatory-steps.md` — those are the harness's guarantees, not project specifics.
- This skill does **not** commit. When the user is satisfied, they run `/commit` to review and push the changes.

## References

- `README.md`, section "Adaptar el harness a tu proyecto" — its "Equivalente manual" subsection is the by-hand version of this process.
- `docs/base-standards.md` — core principles, English-only rule.
- `docs/openspec-tasks-mandatory-steps.md` — the generic steps to preserve.
- `/improve-harness` — for systemic fixes discovered later, distinct from initial adaptation.
