---
name: xlsx-workbook
description: Create, modify and verify .xlsx spreadsheet workbooks — recalculate formulas through a real engine, insert or delete rows and columns without breaking cross-sheet references, data validations or named ranges, ingest a CSV/TSV export into a typed table, and assert expected values at key cells. Use whenever the deliverable of a task is a spreadsheet or an existing workbook is being edited. Not for .docx, .pptx or .pdf.
verifiers:
  - scripts/recalc.py
  - scripts/verify.py
  - scripts/lint_refs.py
---

# xlsx-workbook Skill

Produces and verifies `.xlsx` workbooks. The **rules** — when a workbook may be
called verified, why derived values are formulas, what a reference must survive
— are defined in `docs/spreadsheet-format.md`. This skill **applies** them; it
does not redefine them. Read that document first if you have not already.

A workbook is not a deliverable because it opens. It is a deliverable when the
recalculation gate is clean and the assertions hold, both executed and both read.

## Licence guardrail (read before writing anything here)

Anthropic's `xlsx` document skill is **source-available**: its licence permits
reading and forbids copying, derivative works, and redistribution. Every harness
file travels into client repositories via `specboot update`, so vendoring it is
not available to this project — not the scripts, not the prose, not the file
layout.

Reading it to understand the problem space is fine, and the resulting *facts
about the tools* are not proprietary: that `openpyxl` writes formulas with no
cached values, that LibreOffice's function coverage differs from Excel's, that a
green recalculation does not mean correct numbers. Everything in this folder is
original text reaching its own conclusions from those facts. Keep it that way:
**any file added here must be written from scratch, never adapted.**

## Dependencies

Three external components, none bundled:

| Component | Why | Debian/Ubuntu |
|---|---|---|
| LibreOffice (`soffice`) | the formula engine behind the gate and every structural edit | `sudo apt install libreoffice-calc` |
| `python3-uno` | the Python bridge that drives it headlessly | `sudo apt install python3-uno` |
| `openpyxl` | cell-level authoring: values, formulas, styles, tables, validations | `sudo apt install python3-openpyxl` |

Probe them first — never assume them:

```bash
python3 custom-specboot/ai-specs/skills/xlsx-workbook/scripts/preflight.py
```

It reports three outcomes, kept apart the way the recalculation gate keeps its
own:

| Outcome | Meaning | Exit |
|---|---|---|
| **OK** | everything is importable from this interpreter | 0 |
| **OK after relocation** | something is not importable *here* but is available to another interpreter on this machine, so the scripts will move themselves | 0 |
| **FAILED** | a component is unavailable on this machine at all | 1 |

Only the last is a failure. Answering "will the skill work on this machine?"
with a non-zero exit when it plainly will is how someone ends up chasing a
problem that does not exist.

On a real failure, nothing else should run: a missing engine means the gate
cannot run, and a workbook that skipped the gate must never be handed over
looking finished.

**Install all three into the system Python.** `specboot verify` runs these
scripts as `python3 <script>`, so the interpreter that matters is **whatever
`python3` resolves to at that moment**. The trap: with a project virtualenv
activated — the normal state while working on a uv or poetry project — `python3`
is the virtualenv's, and an ordinary virtualenv cannot see system packages, so
it will not find `uno` no matter how often `python3-uno` is installed.
`preflight.py` names the interpreter it ran under, says whether it is a
virtualenv, and — when the package is present for the system interpreter but
invisible from here — says that instead of repeating the `apt` line.

**You do not have to get this right by hand.** The scripts relocate themselves:
each declares what it needs, and when the interpreter it was launched with
cannot provide it, the script re-executes under one that can and says so:

```
$ .venv/bin/python3 scripts/recalc.py book.xlsx
recalc.py: this interpreter (.../.venv/bin/python3) cannot import uno;
           re-running with /usr/bin/python3
```

`recalc.py`, `structural.py` and `ingest.py` need `uno` and `openpyxl`;
`verify.py` and `lint_refs.py` need only `openpyxl`, so a project virtualenv
carrying it runs them in place rather than relocating for no reason. When no
available interpreter qualifies, nothing runs and the failure names each one
tried and what it was missing — degrading into an unverified workbook is not on
the table (`docs/spreadsheet-format.md` §10).

`preflight.py` is the exception and never relocates: its job is to report the
environment you invoked it in, and moving would make it describe a different one.

Two consequences worth knowing anyway, because they decide where to install:

- `pip install openpyxl` into the system Python is refused on Debian/Ubuntu
  24.04+ (`error: externally-managed-environment`, PEP 668), which is why the
  table says `apt`. Inside a virtualenv, `pip install openpyxl` is fine.
- `python3-uno` exists only in the system Python. A virtualenv sees it solely
  when created with `--system-site-packages`:

  ```bash
  python3 -m venv --system-site-packages .venv && .venv/bin/pip install openpyxl
  ```

  A project that already has a venv (uv, poetry, …) does **not** include system
  packages by default, so it will see `openpyxl` and not `uno`. Ending up with
  the two halves split across two interpreters, neither of them complete, is the
  common failure. `preflight.py` prints which interpreter it ran under for
  exactly this reason.

## Which engine does what

This is the one structural decision worth internalising:

| Kind of edit | Engine | Why |
|---|---|---|
| values, formulas, styles, tables, data validations | `openpyxl` | does it well, needs no running process |
| **insert / delete rows or columns** | LibreOffice via UNO | shifts every reference; `openpyxl` does not |
| recalculation, reading calculated values | LibreOffice via UNO | `openpyxl` has no formula engine |

**Never use `openpyxl`'s `insert_rows` / `insert_cols` / `delete_rows` /
`delete_cols`.** They move cells and nothing else: formulas, cross-sheet
formulas, data validations and named ranges all keep pointing at the coordinates
the data used to occupy, and the workbook opens perfectly afterwards with the
wrong numbers in it. Use `scripts/structural.py`.

## Workflow

```
   [ CSV / TSV ]                     [ existing .xlsx ]
        │ ingest.py                        │
        ▼                                  ▼
   ┌──────────────────────────────────────────────┐
   │  author / edit                               │
   │    values, formulas, styles → openpyxl       │
   │    rows / columns           → structural.py  │
   └──────────────────────────────────────────────┘
        │
        ▼  recalc.py        clean? ──no──▶ FAIL — not a deliverable
        │                        │
        ▼  verify.py       all hold? ──no──▶ FAIL — wrong-but-valid formulas
        │
        ▼  lint_refs.py    advisory only, never blocks
        │
        ▼  verified
```

### 1. Author or edit

Cell-level work through `openpyxl`. Follow `docs/spreadsheet-format.md`:
derived values as formulas (§3), business parameters in labelled cells (§3),
cross-sheet references structured or named rather than fixed-bound (§4). Apply
the project's style from `project-standards.md` § Spreadsheet Conventions — and
when the file being edited already has conventions of its own, those win, and
only the cells it marks as inputs are written to (§8).

Structural work through the tool, which snapshots first and refuses any edit
that introduces an error:

```bash
python3 scripts/structural.py book.xlsx insert-cols Data B 1
python3 scripts/structural.py book.xlsx delete-rows Data 7
python3 scripts/structural.py book.xlsx append-rows  Data 1
python3 scripts/structural.py book.xlsx move-rows    Data 2 1 4
python3 scripts/structural.py book.xlsx move-cols    Data C 1 A
```

It prints the snapshot path. Recovery is a copy back from it (§6).

**Adding an entry at the end of a list needs `append-rows`, not a plain write.**
A row typed *below* a table is outside it: the table extent, the named ranges
over it and the validations sourced from it all stay where they were, and the
formulas reading the list quietly go on ignoring the new entry. `append-rows`
grows all of them, then leaves the blank row at the bottom for you to fill.
Inserting *inside* the extent (`insert-rows` at a row the data already occupies)
grows them too; it is only the append-past-the-end case that silently does not.

`move-rows` / `move-cols` take positions as they are **before** the move, and
`<to>` is the row or column the band is inserted *before* — the same result as
dragging it there by hand.

**A workbook that is already broken can still be edited.** The tool baselines
the errors before touching anything and rejects only what the edit *introduces*,
so a structural fix is possible on exactly the files that need one. It says so
when pre-existing errors remain, and they still fail the gate.

### 2. Recalculate — the gate

```bash
python3 scripts/recalc.py book.xlsx
```

JSON on stdout, a summary on stderr, and three outcomes that stay apart:
`clean` (exit 0), `errors_found` (exit 1, every error cell named as
`sheet!coordinate`), `could_not_recalculate` (exit 2). It also **refuses**
(`external_links_stale`, exit 1) on a workbook whose links to another workbook
have lost their cached values, rather than recalculating them into `#NAME?`.

By default it saves the workbook back, which is what puts the calculated values
into the file — a workbook straight out of `openpyxl` has formulas and no
results, and every consumer reads blanks until an engine has written them.

Read the output. Exit 2 is not a pass.

### 3. Assert — semantic verification

The gate proves the formulas evaluate, not that they are right. Write the
expected values at the key cells into a sidecar next to the workbook,
`book.assertions.json`:

```json
{
  "tolerance": 1e-9,
  "assertions": {
    "Report!B1": 60,
    "Report!B6": {"expected": 72.6, "tolerance": 1e-6},
    "Report!D1": "Widget"
  }
}
```

```bash
python3 scripts/verify.py book.xlsx            # finds the sidecar
python3 scripts/verify.py book.xlsx other.json # or an explicit file
```

A workbook with **no** assertions is reported as not verified (exit 2), not as
passing. That is deliberate: §7 makes the assertions the thing that qualifies a
workbook, so their absence cannot be a pass.

### 4. Lint — advisory

```bash
python3 scripts/lint_refs.py book.xlsx
```

Flags fixed-bound cross-sheet ranges (`Data!$S$2:$S$300`) and names the tables
and named ranges available as alternatives. It never rewrites a formula and
always exits 0 — not every fixed range is a defect, and silently rewriting a
client's workbook is worse than a warning that turns out not to apply.

## Ingesting a delivered CSV/TSV

```bash
python3 scripts/ingest.py sales.csv sales.xlsx \
    --table Sales --formula 'Total=[@Price]*[@Qty]'
```

Detects the delimiter and encoding (both overridable), infers column types
conservatively, and writes the rows as a table with a real header row. Then it
runs the gate and, if a sidecar exists, the assertions — the same pipeline as
any other edit, with no laxer path. `--no-gate` skips that and says explicitly
that the result is not a deliverable.

Two behaviours worth knowing before you run it:

- **An ambiguous column is preserved as text and reported**, with the competing
  readings named. `03/04/2026` is 3 April under one reading and 4 March under
  another; the tool refuses to pick.
- **A column that looks computed is reported, not frozen.** If the source
  carries a `Total` that is exactly `Price * Qty`, ingesting it as values bakes
  someone else's arithmetic into the deliverable. Declare it with `--formula`
  and it is authored as a row formula over the table instead (§3).

Write `--formula` expressions with the `[@Column]` shorthand; the tool expands
it to `Table[[#This Row],[Column]]`, which both LibreOffice and Excel evaluate.
The bare `[@Column]` form is Excel-only and errors in LibreOffice.

## Running the verifiers with no agent in the loop

The three verifiers are declared in this file's frontmatter, so CI or a
pre-commit hook can run them through the generic verb (`base-standards.md` §4):

```bash
custom-specboot/specboot verify xlsx-workbook book.xlsx
```

All three receive the same arguments: `recalc.py` and `lint_refs.py` take the
workbook and ignore anything trailing, and `verify.py` picks up the assertions
sidecar beside it. Exit 0 means the gate was clean and the assertions held.

## Tests

`tests/` builds a fixture workbook carrying every reference kind §5 names — two
sheets, an Excel Table, a named range over the same data, a cross-sheet formula,
a deliberately fixed-bound cross-sheet formula, and a data validation sourced
from the table — and exercises each script against it, including against real
LibreOffice.

```bash
python3 -m pytest custom-specboot/ai-specs/skills/xlsx-workbook/tests -v
```

They exist because a LibreOffice release could change how a structural edit
treats table extents or validations, and the whole of the structural-integrity
rule rests on that behaviour. A regression must surface as a test failure rather
than as a corrupted client file.
