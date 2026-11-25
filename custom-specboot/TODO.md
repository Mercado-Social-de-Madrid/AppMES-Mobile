# TODO / Backlog — custom-specboot

Small pending improvements to the harness. Add items as they come up; move them
to **Done** when shipped (note the version). This is harness-layer, so it travels
to adopted projects via `specboot update`.

## Open

- **`/init-custom-specboot` does not know the spreadsheet capability exists.**
  It fills every other project-layer document but never mentions
  `## Spreadsheet Conventions`, so on a fresh install the six `[FILL IN]`
  placeholders survive unprompted, and re-running it on a project installed
  before v0.12.0 does not append the section at all. The convention
  (`spreadsheet-format.md` §8) tells agents the font and the colour per cell
  role are declared there — in those projects, at a section that does not
  exist. `README.md` documents the manual fix on all three paths (install,
  clone, update) as of v0.12.1; this item is about closing it in the skill so
  the manual step stops being needed.

  Three specific spots, all in `ai-specs/skills/init-custom-specboot/SKILL.md`:
  Phase 3 step 5 (fills `project-standards.md`, and already carries the
  append-if-missing pattern for `Git & Platform` on pre-v0.8.0 projects — the
  same pattern is what this needs); Phase 3 step 8 (regenerates the four
  entry points, whose skills list should therefore stay in sync by itself);
  and Phase 4's `[FILL IN]` grep, which today reports the untouched
  spreadsheet placeholders with no guidance on whether leaving them is correct.

  Prompt for a future `/improve-harness` session:

  > `/init-custom-specboot` fills the project layer but ignores the
  > `## Spreadsheet Conventions` section of `docs/project-standards.md`, added
  > in v0.12.0. Read `docs/spreadsheet-format.md` §8 for what the section is
  > for, then make the skill handle it the way it already handles
  > `## Git & Platform`: detect whether the project actually produces
  > spreadsheet deliverables, ask in the Phase 2 checkpoint rather than
  > guessing, fill the section when it does, and append it when the project
  > predates v0.12.0 and lacks it entirely. Decide explicitly what should
  > happen for a project that does NOT deliver spreadsheets — leaving six
  > `[FILL IN]` placeholders forever is one answer, removing the section is
  > another; whichever you choose, Phase 4's placeholder grep must not report
  > it as unfinished work. While in there, check that Phase 3 step 8 keeps the
  > entry points' skills list in sync with `ai-specs/skills/`, since that list
  > had drifted by three skills until v0.12.0. Do not touch the dependencies:
  > LibreOffice, `python3-uno` and `openpyxl` are per-machine, the skill has no
  > business installing them, and `preflight.py` already reports them.


- **OpenSpec 2.x has no `/opsx:*` commands: port the rename to the seed.**
  OpenSpec 2.0 retired command delivery (`openspec config list` on 2.1.0:
  "delivery: skills (retired in 2.0, ignored)"); it installs only the skills
  `openspec-propose`, `openspec-apply-change`, `openspec-archive-change`,
  `openspec-explore`, `openspec-sync-specs` and `openspec-update-change`. The
  harness still told users and agents to type `/opsx:propose`, `/opsx:apply`,
  `/opsx:archive`, and in Claude Code `/opsx:archive` answered "Unknown
  command" (MES Mobile App, 2026-11-24). Fixed there in place: `README.md`,
  `GUIA-SDD.md`, `THIRD-PARTY-NOTICES.md`, `docs/base-standards.md`,
  `docs/openspec-tasks-mandatory-steps.md`, the skills `enrich-us`,
  `init-custom-specboot`, `okf-bundle` and `refine-change`, and the project's
  entry points. Those harness files must get the same change in the seed, or
  the next `specboot update` brings `/opsx:*` back; projects installed before
  the fix also need their `CLAUDE.md` / `AGENTS.md` OpenSpec line corrected by
  hand (project layer). Keep one sentence saying `/opsx:*` was the 1.x syntax,
  so readers of old notes are not lost.

- **OpenCode loads the harness agents as primary agents.** The agent files
  in `ai-specs/agents/` carry Claude Code frontmatter (`name`,
  `description`). OpenCode accepts them through `.opencode/agents` but, with
  no `mode` field, treats them as primary agents, while in Claude Code they
  are subagents. Adding `mode: subagent` to the three templates would align
  both; OpenCode accepts the field, but that Claude Code ignores it was not
  checked. The templates are project layer, so the change reaches fresh
  installs only and existing ones need a note.

- **Two OpenCode behaviours are documented but not observed.** That OpenCode
  loads the root `AGENTS.md` when it is a symlink into the harness, and
  whether it expands `@path` lines inside `AGENTS.md`, can only be checked
  in a session that calls a model. v0.15.2 was checked with OpenCode 2.0.12
  through its debug and API commands only (skills through symlinks and agents
  through the directory symlink load). Check both in the first project that
  uses OpenCode and record the result here.

## Done

- **v0.15.2** — OpenCode gets its entry points. OpenCode v2 reads only
  `AGENTS.md` as project instructions (no `CLAUDE.md` fallback) and loads
  agents from `.opencode/agents/`, not `.claude/agents/`, so in an adopted
  project it saw the skills but neither the harness guide nor the agents.
  `setup.sh` now links the root `AGENTS.md` the way it links `CLAUDE.md`, and
  `.opencode/agents` the way it links `.claude/agents` (a directory symlink,
  checked with OpenCode 2.0.12). A project's own `AGENTS.md` is never
  overwritten: setup appends once a plain-language line telling the agent to
  read `custom-specboot/AGENTS.md`, not an `@` import, because AGENTS.md
  readers are not known to expand imports. The `.gitignore` block treats the
  root `AGENTS.md` like `CLAUDE.md`: ignored while it is the generated
  symlink, left tracked when it is the project's own file, and backfilled on
  existing installs only in the symlink case. The `AGENTS.md` template pointed
  at `.agent/agents/` and `.agent/skills/`, retired in 0.15.0; it now names
  the paths setup really creates. That template is project layer, so existing
  installs fix the two lines by hand (README, "Lo que `update` no puede
  traerte"). `THIRD-PARTY-NOTICES.md` joins the harness layer, so `update`
  delivers the notices the MIT licences of the derived sources require, and
  the README acknowledges those sources and OpenSpec.
  The `description` of `init-custom-specboot` was not valid YAML (a colon
  followed by a space inside an unquoted value), so OpenCode did not
  advertise the skill a new project runs first; the colon is gone.

- **v0.15.1** — The three `_global` rules in `openspec/config.yaml` reach
  agents again. The OpenSpec CLI (checked on 1.12.0 and on 1.13.0, the latest
  release) accepts only artifact IDs as keys under `rules:`: it warned about
  `_global` on every `openspec instructions <artifact>` call and dropped its
  rules, and no release offers a key for cross-artifact rules. `rules:` also
  never reaches `openspec instructions apply` or `archive`, which is where
  commits happen, so copying the rules into each artifact would have missed
  the one moment the commit-confirmation rule matters. The rules now live in a
  `## Harness Guarantees` section of `context:`, which the CLI injects into the
  instructions of every artifact and of apply and archive; the commit rule is
  stated there as well as in `base-standards.md` §8. `/init-custom-specboot`
  preserves that section and, on re-run, migrates a leftover `_global` key even
  when `config.yaml` is already customized. `setup.sh`, which `specboot update`
  re-runs, warns while an install still carries the key, because
  `config.yaml` is project layer and `update` cannot rewrite it.
  `/improve-harness` now routes rules that must hold everywhere to `context:`.

- **v0.13.0** — The `xlsx-workbook` scripts pick their own interpreter. They
  need `uno`, which exists only in the system Python, and they are invoked four
  ways — the `specboot verify` verb, an agent, a person in a terminal, CI — of
  which only the verb could have been told which interpreter to use. With a
  project virtualenv activated, the normal state in a uv or poetry project,
  `python3` is the virtualenv's and cannot see `uno` however often
  `python3-uno` is installed. Each entry point now declares what it needs and
  re-executes under an interpreter that can provide it, announcing the hop;
  when none qualifies, nothing runs and the failure names every interpreter
  tried and what each lacked. `preflight.py` never relocates, because it exists
  to describe the environment it was called in. `specboot` stays generic: no
  hardcoded interpreter path, and no future skill's verifiers forced out of
  their project's venv.
- **v0.12.0** — Spreadsheet capability. New harness convention
  `docs/spreadsheet-format.md` (mandatory recalculation gate with three
  distinguishable outcomes, derived values as formulas, positionally robust
  cross-sheet references, reversible structural edits, semantic verification)
  and the `xlsx-workbook` skill that executes it: a UNO-driven recalculation
  gate that reports error cells by `sheet!coordinate`, a structural editor that
  shifts formulas, cross-sheet formulas, data validations and named ranges
  (which `openpyxl` does not), CSV/TSV ingestion into a typed table, an
  assertions runner, and an advisory reference linter. First executable code in
  the harness layer, so it carries its own tests (67, including integration
  tests against real LibreOffice). Verifiers declared through the `verifiers:`
  contract, so `specboot verify xlsx-workbook <book.xlsx>` runs the gate and the
  assertions with no agent in the loop. Visual style stays project layer, in a
  new `## Spreadsheet Conventions` section of the `project-standards.md`
  template. Dependencies (LibreOffice, `python3-uno`, `openpyxl`) are probed and
  named, never assumed.
- **v0.11.0** — `specboot verify`: one generic entry point for running the
  verifiers a skill ships, with no agent in the loop (CI, hooks, terminal).
  Discovery is declarative — a skill lists its scripts under `verifiers:` in its
  `SKILL.md` frontmatter, and only what is declared ever runs — so a new
  capability plugs in without editing `specboot`. Exit codes never conflate the
  three outcomes: 0 all passed, 1 a verifier failed, 2 the verb could not do its
  job. First wired verifier: `okf-bundle`'s OKF conformance checklist, now
  executable (`scripts/check_conformance.sh`), with `docs/knowledge-format.md` §6
  remaining the normative definition.
- **v0.7.0** — `specboot update` now reconciles the project integration layer on
  installed projects: backfills the recommended `.gitignore` block (fixes projects
  installed before v0.5.0) and auto-runs `setup.sh` when skills changed, instead of
  only printing a reminder. Both are idempotent and gated on the `.specboot.source`
  install marker, so running `update` inside the seed checkout does neither.
  `update` copies harness files atomically (temp + rename), so `specboot` updating
  itself mid-run no longer risks corrupting the running process. Also ignore
  `.vscode/` in the seed's own `.gitignore`. README documents how to adopt `update`
  on a project carrying an older harness (fresh-clone vs two-pass self-update).
- **v0.6.0** — adopt the OKF (Open Knowledge Format) knowledge-format convention
  as a harness capability: `docs/knowledge-format.md` (frontmatter contract,
  language rule, link rule, executable conformance checklist), classified harness
  in `specboot.manifest`, referenced from `base-standards.md` and
  `openspec/config.yaml`, plus the `okf-bundle` bundle-maintenance skill.
- **v0.5.0** — auto-write `.gitignore` on `init` (greenfield/brownfield);
  "¿Qué versionar?" README section; team-facing SDD section written to the
  project's README (init step 9).
- **v0.4.2** — per-project default conversation language.
- **v0.4.1** — clearer 3-step install flow; model-agnostic init skill.
- **v0.4.0** — `init-custom-specboot` supports documentation/knowledge repos.
- **v0.3.0** — brownfield-safe entry-point linking in `setup.sh`.
- **v0.2.0** — two-layer separation (harness/project) + `specboot init`/`update`.
