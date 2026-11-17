#!/usr/bin/env python3
"""Positional-robustness linter — `docs/spreadsheet-format.md` §4.

Flags cross-sheet formulas whose ranges carry fixed bounds — `Data!$S$2:$S$300`
and its relatives. The bound is a guess about how much data there is, the column
letter is a guess about where it sits, and both stop being true the first time
the sheet changes shape.

**Advisory only.** It reports and it exits 0, always. It never rewrites a
formula: silently rewriting a client's workbook is a worse failure than a
warning that turns out not to apply — not every fixed range is a defect, and a
genuinely fixed twelve-cell month row is fine.

Usage:
    python3 lint_refs.py <workbook.xlsx> [--quiet]

Exit code: 0, unconditionally.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import _interpreter  # noqa: E402  (path set just above)

# Sheet-qualified range with an explicit end row on both sides:
#   Data!$B$2:$B$300   'Sales 2026'!B2:B300   Data.$B$2:$B$300 (LibreOffice dialect)
FIXED_CROSS_SHEET_RANGE = re.compile(
    r"""
    (?P<sheet>'[^']+'|[A-Za-z_][\w.]*)   # sheet name, quoted or bare
    [!.]                                  # ! in OOXML, . in the LibreOffice dialect
    \$?(?P<c1>[A-Z]{1,3})\$?(?P<r1>\d+)   # start cell
    :
    \$?(?P<c2>[A-Z]{1,3})\$?(?P<r2>\d+)   # end cell — an explicit row bound
    """,
    re.VERBOSE,
)


def lint(path: Path) -> dict:
    report: dict = {"workbook": str(path), "findings": [], "alternatives": {}}

    from openpyxl import load_workbook

    book = load_workbook(path, data_only=False)

    # What a non-conformant formula could be rewritten to, if its author wants
    # to. Reported as context, never applied.
    tables_by_sheet: dict[str, list[str]] = {}
    for sheet in book.worksheets:
        names = [t.displayName for t in sheet._tables.values()]
        if names:
            tables_by_sheet[sheet.title] = names
    defined = sorted(book.defined_names.keys())
    report["alternatives"] = {"tables": tables_by_sheet, "named_ranges": defined}

    for sheet in book.worksheets:
        for row in sheet.iter_rows():
            for cell in row:
                formula = cell.value
                if not isinstance(formula, str) or not formula.startswith("="):
                    continue
                for match in FIXED_CROSS_SHEET_RANGE.finditer(formula):
                    referenced = match.group("sheet").strip("'")
                    # A same-sheet range is out of scope: the rule is about
                    # formulas that cross sheets.
                    if referenced == sheet.title:
                        continue
                    if referenced not in book.sheetnames:
                        continue
                    report["findings"].append(
                        {
                            "location": f"{sheet.title}!{cell.coordinate}",
                            "formula": formula,
                            "range": match.group(0),
                            "references_sheet": referenced,
                            "note": (
                                "fixed-bound cross-sheet range; a structured table "
                                "reference or a named range survives a change of shape"
                            ),
                        }
                    )

    book.close()
    report["total_findings"] = len(report["findings"])
    return report


def main(argv: list[str] | None = None) -> int:
    # Before anything else, make sure this interpreter can do the work.
    _interpreter.ensure("openpyxl")

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("workbook")
    parser.add_argument("--quiet", action="store_true")
    # Same-args-to-every-verifier: tolerate arguments meant for another script.
    args, _ignored = parser.parse_known_args(argv)

    path = Path(args.workbook)
    if not path.is_file():
        # Even "cannot read it" does not block: this linter's contract is that
        # it never fails a pipeline. It says so and returns 0.
        print(
            json.dumps({"workbook": str(path), "findings": [], "total_findings": 0,
                        "note": f"not read: {path} is not a file"}, indent=2)
        )
        print(f"lint_refs: skipped — {path} is not a file (advisory, not a failure)",
              file=sys.stderr)
        return 0

    try:
        report = lint(path)
    except Exception as exc:  # noqa: BLE001
        print(json.dumps({"workbook": str(path), "findings": [], "total_findings": 0,
                          "note": f"not read: {type(exc).__name__}: {exc}"}, indent=2))
        print(f"lint_refs: skipped — {type(exc).__name__}: {exc} (advisory, not a failure)",
              file=sys.stderr)
        return 0

    print(json.dumps(report, indent=2))

    if not args.quiet:
        if not report["findings"]:
            print("lint_refs: no fixed-bound cross-sheet ranges found", file=sys.stderr)
        else:
            print(
                f"lint_refs: {report['total_findings']} advisory finding(s) "
                "— reported, nothing rewritten, nothing blocked:",
                file=sys.stderr,
            )
            for finding in report["findings"]:
                print(
                    f"  {finding['location']}: {finding['range']}  in  {finding['formula']}",
                    file=sys.stderr,
                )
    return 0


if __name__ == "__main__":
    sys.exit(main())
