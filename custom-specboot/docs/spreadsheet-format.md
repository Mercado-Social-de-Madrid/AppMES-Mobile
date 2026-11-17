# Spreadsheet Format

This document defines the working convention adopting projects apply to
**spreadsheet work products** — `.xlsx` workbooks delivered as part of the work:
pricing models, catalogues, scoring grids, budget sheets. It fixes the
convention only: when a workbook may be called verified, how derived values are
persisted, how references survive a change of shape, how a structural edit is
made reversible, and how correctness is proven. It does **not** prescribe any
project's palette, fonts, sheet names, column layout, or business parameters —
those are project-layer decisions (§8).

Load this document whenever the deliverable of a task is a spreadsheet, or
whenever an existing workbook is being modified — including the case where the
starting point is a delivered CSV/TSV export rather than an existing workbook.
The `xlsx-workbook` skill implements the executable parts of this convention;
this document is the source of truth for the rules, the skill applies them.

## 1. Why the convention exists

A damaged spreadsheet does not announce itself. A workbook whose cross-sheet
range was shifted by one column still opens, still shows numbers, and still
prints — it is simply wrong. The failure that motivated this convention was
exactly that: a column inserted into a sheet referenced elsewhere by a
fixed range, the workbook opening cleanly afterwards, and the numbers silently
addressing the wrong data.

Every rule below exists to make one class of silent corruption loud.

## 2. The recalculation gate

**A workbook is not done until its formulas have been recalculated by a real
formula engine and the result read.** This is a gate, not a recommendation: no
workbook is offered as a deliverable without it.

The gate has exactly **three outcomes**, and they must stay distinguishable:

| Outcome | Meaning | May the workbook be called verified? |
|---|---|---|
| **clean** | Recalculation ran, and no cell evaluates to an error | Yes — provided §7 also passes |
| **errors found** | Recalculation ran, and at least one cell holds an error value | No |
| **could not recalculate** | The engine was unavailable, failed to start, or the document never round-tripped | No |

The third outcome is the one that matters most. An exit code that folds "could
not recalculate" into "clean" is how an unverified workbook reaches a client.
Absence of evidence is not evidence of correctness: a run that produced no error
report because it produced nothing at all MUST be reported distinctly and MUST
NOT present as success.

The error values the gate looks for are the seven Excel error literals:
`#VALUE!`, `#DIV/0!`, `#REF!`, `#NAME?`, `#NULL!`, `#NUM!`, `#N/A`. Each is
reported with its location as `sheet!coordinate`.

**Why a gate is necessary at all.** The recalculation engine used here is
LibreOffice, and its function coverage is not identical to Excel's. A function
LibreOffice cannot evaluate does not fail loudly at authoring time — it becomes
a `#NAME?` baked into the file that is delivered. Prefer functions with broad
support across engines, and treat the gate as the thing that catches the rest.
A workbook authored with a function only one engine understands is a workbook
whose value depends on which application opens it.

**External links.** A workbook that pulls values from *another* workbook holds
those values only as cached results. If a tool rewrites the file without
preserving that cache, recalculation resolves the links to `#NAME?` and destroys
data that was previously correct. The gate therefore **refuses to run** on a
workbook whose external-link cells have lost their cached values, and reports
the affected cells, rather than recalculating them into errors.

## 3. Derived values are formulas, never precomputed results

Any value the workbook is supposed to compute SHALL be persisted as a **sheet
formula**, not as a number computed elsewhere and written in as a literal. A
discounted price, a ratio, a margin, a running total, a count — each lives in
the sheet as the expression that produces it.

The reason is not elegance. A workbook whose derived values are frozen numbers
cannot be checked, cannot be adjusted by the person who receives it, and gives
no signal when its inputs change. The formula *is* the documentation of how the
number was reached.

**Business parameters live in labelled, identifiable cells** — a discount rate,
a VAT percentage, a threshold — and the formulas that use them reference those
cells. A parameter inlined as a literal inside a formula (`=B2*0.79`) is a
parameter nobody can find and nobody can change safely. The same parameter in a
labelled cell referenced by every formula that needs it (`=B2*(1-$Params.$B$3)`)
is a workbook that can be re-run under a different assumption.

**Data arriving from an external tabular source is no exception.** A CSV export
frequently carries a column the workbook is meant to compute — a total, a
subtotal, a percentage. Ingesting it as values freezes someone else's arithmetic
into the deliverable. Source data is written as values; anything the workbook is
supposed to derive is **re-authored as a formula** over the ingested table, so
it recalculates when its inputs change.

## 4. Cross-sheet references are positionally robust

Formulas that cross sheets SHALL NOT depend on column letters or on fixed-size
ranges. A reference must survive the two things that routinely happen to a live
workbook: a column being inserted, and the row count growing.

- **Recommended form — structured table references.** Put the data in a real
  table and reference it by name and column: `=SUM(Items[Price])`. It follows
  the column wherever it moves and grows with the rows.
- **Accepted equivalent — named ranges.** A named range referenced by name is
  equally robust, and is the practical option when a table cannot be imposed on
  a file that already exists.
- **Non-conformant — fixed bounds.** `$S$2:$S$300` and its relatives are the
  pattern this rule names as a defect. The bound is a guess about the data's
  size, the column letter is a guess about its position, and both stop being
  true the first time the sheet changes shape.

Not every fixed range is a mistake — a genuinely fixed 12-cell month row is
fine. The rule targets ranges that stand in for "this column of this dataset".
The skill's linter flags candidates and reports them; it never rewrites a
formula, because silently rewriting a client's workbook is a worse failure than
a warning that turns out not to apply.

## 5. Structural integrity

Inserting, deleting, or moving rows and columns SHALL preserve **all four** of:

1. formulas on the edited sheet,
2. formulas on other sheets that reference it,
3. data validations (dropdowns and their source ranges),
4. named ranges, and the extent of any table.

An operation that cannot preserve all four MUST fail rather than produce a
workbook that is silently wrong.

**`openpyxl`'s `insert_rows` / `insert_cols` / `delete_rows` / `delete_cols` do
not do this, and MUST NOT be used for structural edits.** They move cells and
nothing else: every formula, validation and named range keeps pointing at the
coordinates the data used to occupy. This is not a bug to work around — it is a
documented limitation of a library that was never a spreadsheet application.

Structural edits therefore go through a real spreadsheet engine (LibreOffice via
UNO), which shifts references the way a human pressing Ctrl+Plus does.
Cell-level authoring — writing values, formulas, styles, validations, tables —
stays with `openpyxl`, which does it well and needs no running process.

**Adding an entry at the end of a list is a structural edit too**, and it is the
one most often mistaken for a plain write. A row written *below* a table is
outside it: the table extent does not grow, nor do the named ranges over it or
the validations sourced from it, and every formula reading the list goes on
returning the old answer — with no error anywhere. Growing a list means growing
its extent, through the same engine, not typing past the bottom of it.

## 6. Reversibility

**A recoverable prior state SHALL be taken before every structural edit, and the
path back to it stated explicitly.**

The state is a copy of the workbook made before the edit and kept beside it; the
tool that takes it prints where it is. "Explicitly" is the operative word: a
snapshot whose location the operator has to guess is not a path back. The
recovery procedure is a file copy, with no re-authoring and no reconstruction
from memory.

This is deliberately independent of version control. A consulting deliverable is
frequently not in a repository at all, and the damage guarded against here is
usually noticed later than the run that caused it.

## 7. Verification is semantic, and it is executed

**A zero-error recalculation proves the formulas evaluate. It does not prove
they are right.** A reference pointing one row off recalculates perfectly and
returns a plausible, wrong number. §2 is necessary and not sufficient.

Verification therefore requires **expected values asserted at key cells**: a
declarative list of `sheet!cell` → expected value (with a tolerance where floats
demand one), checked against the workbook read with its calculated values. The
assertions live in a file, not in an agent's narration, so the check is
reproducible and re-runnable by whoever receives the workbook.

**The check is executed and its output read — never asserted from narration.**
An agent that authored a workbook and then states in the same breath that it
conforms has verified nothing. This is not a stylistic preference: the same
failure is already on record in this harness — `knowledge-format.md` §6 documents
an agent authoring a non-conformant link and self-certifying it as conformant in
the same turn, which is why that convention likewise requires an independent
executable check. Verification that costs nothing to claim is worth what it cost.

## 8. Style is project-owned

This document defines mechanism. **Visual style is declared per project**, in
`project-standards.md` § Spreadsheet Conventions — which is project layer and is
never overwritten by `specboot update`.

The contract a project fills in:

- the **font** used across its workbooks, and
- a **colour per cell role**, for at least these roles: editable input, formula,
  cross-sheet reference, header, and borders.

The roles are what matters: a reader must be able to tell, by looking, which
cells they may type into and which hold formulas that would be destroyed by
typing. A project that declares nothing has no such signal.

**A file being edited overrides the project defaults with its own conventions.**
When an existing workbook already distinguishes its cell roles some other way,
that file's conventions win — restyling a client's workbook to match a house
palette is not part of editing it. In that situation the agent writes **only
into the cells the file marks as inputs**, and leaves every other cell alone.

## 9. Verified toolchain baseline

The behaviour this convention relies on — that a real engine shifts all four
reference kinds, that structured table references evaluate and are maintained —
was verified against:

| Component | Version |
|---|---|
| LibreOffice (`soffice`) | 24.2.7.2 |
| `python3-uno` | 4:24.2.7-0ubuntu0.24.04.6 (Ubuntu 24.04) |
| `openpyxl` | 3.1.5 |
| Python | 3.12.3 |

These are recorded as the versions the behaviour was observed on, not as minimum
requirements. A future release could change how a structural edit treats table
extents or validations; the `xlsx-workbook` skill ships the probes as tests so a
regression surfaces as a test failure rather than as a corrupted deliverable.

## 10. The dependencies are detected, not assumed

The components above are not present in every environment. The capability
**probes for them before doing anything** and, when one is missing, stops with
the component named and its installation route, exiting non-zero.

It does not degrade gracefully. A missing recalculation engine means the gate in
§2 cannot run, and a workbook that skipped the gate must never be handed over
looking finished. "Could not verify" is a failure, not a caveat.
