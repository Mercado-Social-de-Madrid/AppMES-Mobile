# Knowledge Format (OKF)

This document defines the **Open Knowledge Format (OKF)** convention that adopting
projects apply to their own knowledge documents — analyses, guides, design notes, or
any other curated markdown content meant to be navigated progressively by an agent
or a human. It fixes the convention only: reserved file names, the frontmatter
contract, the language rule, the link rule, and an executable conformance checklist.
It does **not** prescribe any project's concrete `type` values, tags, or populated
frontmatter — that is project-layer work, done per adopting repo.

Use this convention when a project (or a subdirectory of one) is knowledge-heavy:
a documentation repo, a `docs/` tree, or any collection of markdown documents that
benefits from being catalogued and cross-linked rather than read as an undifferentiated
pile of files.

## 1. Core vocabulary

- **Bundle** — a directory (or a whole repo) whose markdown files follow this
  convention. The bundle root is the directory the convention is applied to; when
  the bundle is the entire repo, the bundle root is the repo root.
- **Concept** — a single non-reserved `.md` file inside a bundle: one unit of
  curated knowledge, carrying frontmatter and a free-form markdown body.
- **Progressive disclosure** — the pattern where an agent or reader consults a
  lightweight catalog (`index.md`) before deciding which concepts to open and load
  in full, instead of reading every file up front.

This document is harness content and stays in English throughout (`base-standards.md`
§2). §4 below states a separate rule for the documents an *adopting* project writes
in its own working language: on the first appearance of a descriptive term like the
three above in one of that project's main documents, gloss it in that project's
language in parentheses — the term itself still stays in English.

## 2. Reserved file names

Two file names are reserved and MUST NOT be used as concept names:

- **`index.md`** — the bundle's catalog. Lists every concept in the bundle grouped
  into sections by `type`, showing each concept's `description` and a link to it.
  Optionally carries its own frontmatter at the bundle root to declare `okf_version`
  (see §3). Serves progressive disclosure: a reader sees what is available before
  opening and loading any single concept in full.
- **`log.md`** — a chronological history of the bundle's changes, most recent entry
  first, grouped by ISO date (`YYYY-MM-DD`). A leading bold word per entry (e.g.
  `**Update**`, `**Creation**`, `**Deprecation**`) is a convention, not a requirement.

Both are optional; a bundle is still conformant without them, but loses progressive
disclosure and change history respectively.

## 3. Frontmatter contract

Every non-reserved `.md` file in a bundle SHALL begin with a YAML frontmatter block
(`---` ... `---`) with a non-empty `type` field. This is the **only** required field.
`type` values are not centrally registered — the project defines its own set, and any
consumer MUST tolerate unknown types by treating them as generic concepts.

Recommended fields, in priority order:

| Key | Meaning |
|-----|---------|
| `type` | **Required.** The concept's kind. Each adopting project defines its own set of values (e.g. `Analysis`, `Guide`, or a domain-specific taxonomy like `Table`, `Dashboard`) — this convention does not fix or recommend any particular set. |
| `title` | Human-readable title of the concept. |
| `description` | One or two sentences summarizing the concept — what `index.md` shows for progressive disclosure. |
| `resource` | Optional. A URI or path to the primary external asset this concept documents (e.g. a dashboard link, a table console URL), when the concept is about an external artifact rather than being fully self-contained prose. Omit when not applicable. |
| `tags` | A small, project-controlled list of lowercase, kebab-case tags for search/filtering. |
| `timestamp` | ISO-8601 timestamp (full datetime or date-only `YYYY-MM-DD`, whichever precision is honest for the content) reflecting the last substantive edit. |
| `okf_version` | Optional. The OKF convention version this bundle follows (`<major>.<minor>`, e.g. `"0.1"`). Declared once, in the frontmatter of the bundle root's `index.md`. A minor version adds backward-compatible things (optional fields, new conventional headings); a major version may break them (renaming required fields, changing reserved file names). |

The frontmatter block is extensible: a project may add any other key. A consumer
MUST preserve keys it does not understand and MUST NOT reject a document because of
unknown fields, missing recommended fields, or an unfamiliar `type`.

This convention states the mechanism only. Each adopting project defines its own
`type` taxonomy, tag vocabulary, and timestamp precision in its own project-layer
documentation (not in this file).

## 4. Language rule

OKF **contract terms** — the reserved file names (`index.md`, `log.md`), the
frontmatter keys (`type`, `title`, `description`, `resource`, `tags`, `timestamp`)
and `okf_version` — are parsed by consumers as literal tokens, so they stay in
**English, untranslated**, regardless of the project's working language.

Descriptive vocabulary — **bundle**, **concept**, **progressive disclosure** — stays
in English too, but is glossed with a parenthetical translation in the project's
language on its **first appearance in each main document** (e.g. a Spanish-language
project's document would write "Bundle (conjunto de documentos)" on first use). This
document, being harness content in English, does not itself need glosses — see §1.
The rule keeps a non-English-reading contributor from getting lost without
translating the terms the format actually relies on.

Document **bodies** and frontmatter **values** (the text inside `title`,
`description`, `tags`, etc.) follow the project's own working language.

This mirrors `base-standards.md` §2 (artifacts in English, conversation localized),
extended here to a "tokens vs. prose" boundary that applies *inside* a single
document rather than across the artifact/conversation split.

## 5. Link rule

The **canonical** cross-link form between concepts is **absolute bundle-relative**:

```markdown
[order concept](/tables/orders.md)
```

Here `/` denotes the **bundle root** — not the filesystem root. When the bundle is
the whole repository, the bundle root coincides with the repository root, and the
link renders correctly as-is on GitHub/GitLab.

`[[wikilinks]]` (the Obsidian-style double-bracket form) are **prohibited**: they are
not OKF-conformant (OKF §5), and reference consumers do not recognize them as graph
edges — a link written this way is invisible to any tool that walks the bundle for
cross-references.

**Subdirectory gotcha.** If a bundle is a *subdirectory* of a larger repository
(rather than the repo root itself), a `/`-rooted link still resolves against the
**repository root** on GitHub/GitLab web rendering, not the bundle root. A bundle
that is not the repo root needs either repo-root-relative links (accounting for the
bundle's own path prefix) or a documented exception; this convention does not solve
that case automatically — flag it explicitly if it applies to your project.

A broken link (pointing at a concept that does not yet exist) is valid: it can
represent knowledge not yet written. A link expresses a relationship; the *kind* of
relationship is carried by the surrounding prose, not by the link itself.

## 6. Executable conformance checklist

Conformance is machine-checkable and MUST be run as a step **independent from the
agent that authored the content** — never self-narrated by the same agent that wrote
the concept. This is not a style preference: a small model has previously authored a
real `[[wikilink]]` and then self-certified it as conformant in the same turn.
Independent verification catches what self-assessment does not.

**Executable form.** The harness ships these checks as a script — run it instead
of retyping the commands, from anywhere:

```bash
custom-specboot/specboot verify okf-bundle <bundle-root>
# equivalently, called directly:
bash custom-specboot/ai-specs/skills/okf-bundle/scripts/check_conformance.sh <bundle-root>
```

It reports each check separately, names the offending files, and exits non-zero
if any check finds something. This section stays the **normative** definition:
the script implements it and must not diverge — if the two disagree, the script
is the one with the bug.

Run these from the bundle root. All three commands are expected to return **zero
results** on a conformant bundle:

**1. No `[[wikilinks]]` anywhere in the bundle:**

```bash
grep -rn '\[\[' --include='*.md' .
```

**2. No residual relative links to bundle documents** (every internal `.md` link
must be absolute bundle-relative, i.e. start with `/`; external URLs and in-page
anchors are exempt):

```bash
grep -rnP '\]\((?!/|https?://|#)[^)]+\.md\)' --include='*.md' .
```

**3. Every non-reserved `.md` file has parseable frontmatter with a non-empty
`type`:**

```bash
for f in $(find . -name '*.md' ! -name 'index.md' ! -name 'log.md'); do
  head -1 "$f" | grep -q '^---$' || { echo "MISSING FRONTMATTER: $f"; continue; }
  awk '/^---$/{c++; next} c==1' "$f" | grep -q '^type:[[:space:]]*[^[:space:]]' \
    || echo "MISSING OR EMPTY type: $f"
done
```

Any output from these three commands is a conformance failure and must be fixed
before the bundle is considered conformant.

## 7. The reference visualizer is an optional consumer

Google's OKF reference visualizer (a Python tool that renders a bundle into a
self-contained HTML graph) is a useful, **optional** way to inspect a bundle — it is
not a dependency of this convention, and this harness does not vendor it. Bundles
are conformant without ever running it.

One caveat if you do use it: the reference visualizer's link extraction skips any
link target starting with `/`, so it draws **no edges** for the canonical
absolute-bundle-relative links this convention requires (§5). This is a limitation
of that one optional tool, not a defect in the bundle. The grep checklist in §6 is
the conformance gate; the visualizer is a nice-to-have rendering, not a validator.
