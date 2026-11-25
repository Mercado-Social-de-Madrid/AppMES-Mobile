---
name: okf-bundle
description: Maintain an OKF (Open Knowledge Format) knowledge bundle — regenerate index.md, append log.md entries, and run the conformance checklist. Use after adding, editing, or removing a concept in a bundle that follows docs/knowledge-format.md. Bookkeeping and validation only — it does not author concept content.
verifiers:
  - scripts/check_conformance.sh
---

# okf-bundle Skill

Maintains the bookkeeping of an OKF knowledge bundle: the `index.md` catalog, the
`log.md` history, and conformance validation. The convention itself — frontmatter
contract, language rule, link rule, conformance checklist — is defined in
`docs/knowledge-format.md`; this skill applies it, it does not redefine it. Read
that file first if you have not already.

This skill does not invent or edit concept content. If no bundle exists yet, or the
user wants concepts authored, that is separate work — ask before assuming this
skill should create them.

## Instructions

### Step 1 — Identify the bundle

Determine the bundle root (the directory `docs/knowledge-format.md` is being
applied to — often the repo root, sometimes a `docs/` subtree). Confirm with the
user if it is ambiguous.

### Step 2 — Regenerate `index.md`

1. List every non-reserved `.md` file in the bundle (excluding `index.md`,
   `log.md`, and anything outside the bundle root).
2. Read each file's frontmatter (`type`, `description`, and its path).
3. Group concepts into sections by `type`. Within each section, list concepts
   alphabetically by title (or filename if `title` is absent).
4. For each concept, render one line: an absolute bundle-relative link
   (`[title](/path.md)`, per `docs/knowledge-format.md` §5) followed by its
   `description`.
5. Write the result to `index.md` at the bundle root, overwriting the previous
   catalog. Preserve any hand-written prose above the generated sections if the
   file has one (e.g. a short intro) — only regenerate the catalog sections.

### Step 3 — Append to `log.md`

1. Determine what changed since the last `log.md` entry (new concept, edited
   concept, removed concept) — from the current session's edits or from git
   status/diff if unclear.
2. Prepend a new entry grouped under today's ISO date (`YYYY-MM-DD`), most recent
   date first. Use a leading bold word per entry (`**Creation**`, `**Update**`,
   `**Deprecation**`) per the convention in `docs/knowledge-format.md` §2 — this is
   a convention, not a strict requirement.
3. Do not rewrite or reorder past entries.

### Step 4 — Run the conformance checklist (independent step)

Run the checklist script against the bundle root and show its output:

```bash
bash custom-specboot/ai-specs/skills/okf-bundle/scripts/check_conformance.sh <bundle-root>
# or, equivalently, through the harness verb:
custom-specboot/specboot verify okf-bundle <bundle-root>
```

It executes the three checks `docs/knowledge-format.md` §6 defines — no
`[[wikilinks]]`, no residual relative links to bundle documents, and parseable
frontmatter with a non-empty `type` on every non-reserved `.md` — and exits
non-zero if any of them finds something.

This step MUST be run and reported as an independent verification, not narrated
as "should be fine" — actually run the script and paste its output. A non-zero
exit is a conformance failure: report the files it names and stop before
treating the bundle as maintained.

### Step 5 — Report

Tell the user:
- What `index.md` and `log.md` changes were made
- The conformance checklist result (pass, or the specific failures found)
- If checklist failures were found, do not claim the bundle is up to date — list
  the failing files and let the user decide whether to fix now or later

## Scope

This skill is bookkeeping and validation for an existing bundle. It does not:
- Decide a project's `type` taxonomy or tag vocabulary (project-layer decision)
- Author or edit concept bodies
- Set up a bundle from scratch on content with no frontmatter yet (that's a
  one-time migration, closer to `/openspec-propose` + `/openspec-apply-change` than to routine
  maintenance)
