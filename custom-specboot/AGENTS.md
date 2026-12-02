# AGENTS.md

This file provides guidance to AI agents (Codex, generic agents) when working with code in this repository.

> **Seed checkout?** If `custom-specboot/DEVELOPMENT.md` exists in this
> workspace, you are working on the custom-specboot seed itself: read it first
> (layer model, sandbox testing methodology, self-development workflow). In
> adopted projects that file does not exist and this note does not apply.

## Spec-Driven Development (SDD) — custom-specboot

This workspace uses **custom-specboot** for spec-driven development with OpenSpec.

- **Technical standards**: `custom-specboot/docs/` — load before any implementation task
  - `custom-specboot/docs/base-standards.md` — core principles (read first, always applies)
  - `custom-specboot/docs/backend-standards.md` — `:shared` data/domain layers (Ktor, Room 3, Settings, Koin)
  - `custom-specboot/docs/frontend-standards.md` — Compose Multiplatform UI (ViewModel, Screen, navigation, resources)
  - `custom-specboot/docs/data-model.md` — domain entities and data model
  - `custom-specboot/docs/openspec-tasks-mandatory-steps.md` — mandatory steps for tasks.md
  - `custom-specboot/docs/project-standards.md` — this project's invariants (project layer)
  - `custom-specboot/docs/project-mandatory-steps.md` — this project's stack-specific steps (project layer)
- **Agents**: `custom-specboot/ai-specs/agents/` (→ `.agent/agents/`)
  - `backend-developer` — `:shared` data & domain layers (RemoteDS, Dao, CacheDS, Repository, UseCase)
  - `frontend-developer` — Compose Multiplatform UI (ViewModel, Screen, navigation)
  - `devops` — Gradle/AGP build, iOS project, CI, signing and store releases
- **Skills**: `custom-specboot/ai-specs/skills/` (→ `.agent/skills/`)
  - `/init-custom-specboot` — adapt this harness to the project's real stack (run first, on onboarding)
  - `/commit` — commit + PR/MR workflow (GitHub or GitLab, per the Git & Platform section of project-standards.md; detected and persisted on first use)
  - `/enrich-us` — enrich feature description before proposing
  - `/ui-verify` — verify implemented UI in a real browser with capture evidence
  - `/adversarial-review` — verify before archiving a change
  - `/update-docs` — update docs/ after implementing
  - `/refine-change` — update change artifacts from feedback after reviewing/testing
  - `/improve-harness` — improve SDD system based on observed friction
  - `/show-spec-working` — live demo of a spec (browser or API)
  - `/explain` — explain a concept or codebase area
  - `/meta-prompt` — improve a prompt or skill
  - `/code-auditing` — comprehensive code quality audit
  - `/using-git-worktrees` — isolate feature work in a git worktree
  - `/writing-skills` — create or improve technical documentation and diagrams
  - `/xlsx-workbook` — spreadsheet deliverables: recalculate, edit structure safely, ingest CSV/TSV, assert key values
  - `/okf-bundle` — maintain an OKF knowledge bundle: index, log, conformance checks
  - `/web-capture` — capture public web pages (screenshot + aria snapshot) as dated evidence
- **OpenSpec workflow**: `openspec/` (→ `custom-specboot/openspec/`) — skills `/openspec-propose`, `/openspec-apply-change`, `/openspec-archive-change` (also `/openspec-explore`, `/openspec-sync-specs`, `/openspec-update-change`; OpenSpec 2.x has no `/opsx:*` commands, that was the 1.x syntax)

## Project Overview

MES Mobile App is the Kotlin Multiplatform (Android + iOS, Compose Multiplatform) app of the
**Mercado Social** network of the Social and Solidarity Economy. Members and provider entities use it
to browse the network's entities (list, map, category filters, semantic search, social-balance
badge), read news and offers, show their digital member card (QR) to get discounts, manage their
profile and send invitations — all scoped to a territorial node (Madrid, Euskadi…), in Spanish and Basque.

It is an **incremental migration** of the legacy Java Android app
(`/home/julio/AndroidstudioProjects/MES_Android`, GitHub `Mercado-Social-de-Madrid/Etics-Android`,
read-only reference). The architecture spec in `docs/architecture/` (normalized from the Festiverso
KMP project) is **binding**; the migration phases and status are in `docs/plan.md`.

## Repository Structure

| Path | Role |
|---|---|
| `shared/` | KMP library with **all** app code: `features/<feature>/{data,domain,ui}`, `api/`, `database/`, `di.kt`, `shared/ui`, `theme/` (commonMain / androidMain / iosMain + tests) |
| `androidApp/` | Android entry point only: `Application`, `MainActivity`, manifest, launcher resources |
| `iosApp/` | Xcode project; Swift entry point calling `MainViewController()` |
| `docs/architecture/` | Binding architecture spec (01–08; 07 = golden feature to copy) |
| `docs/plan.md` | Migration plan and phase status |
| `gradle/libs.versions.toml` | Only place for dependency versions |
| `custom-specboot/` | SDD harness: standards, agents, OpenSpec specs and changes |

## Commands

```bash
./gradlew :androidApp:assembleDebug        # build the Android app
./gradlew :androidApp:installDebug         # install on a running emulator/device
./gradlew :shared:testAndroidHostTest      # shared tests on the JVM
./gradlew :shared:iosSimulatorArm64Test    # shared tests on the iOS simulator (macOS only)
```

iOS app: open `iosApp/` in Xcode and run it from there.
