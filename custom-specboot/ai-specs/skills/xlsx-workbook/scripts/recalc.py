#!/usr/bin/env python3
"""The recalculation gate — `docs/spreadsheet-format.md` §2.

Recalculates every formula in a workbook with a real engine and reports what
evaluated to an error. Three outcomes, kept distinguishable on purpose:

    clean                  recalculation ran, no cell is in error   -> exit 0
    errors_found           recalculation ran, some cell is in error -> exit 1
    external_links_stale   refused: external links lost their cache -> exit 1
    could_not_recalculate  the engine never ran                     -> exit 2

The third is the one that matters. An exit code that folds "could not
recalculate" into "clean" is how an unverified workbook reaches a client, so it
gets its own status and its own exit code, and neither is 0.

By default the recalculated workbook is saved back, because that is what puts
cached values in the file: a workbook authored by `openpyxl` carries formulas
with no results, and every downstream consumer — `verify.py` included — reads
blanks until an engine has written them. Pass --no-save to recalculate without
touching the file.

Usage:
    python3 recalc.py <workbook.xlsx> [--no-save] [--quiet]
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import _interpreter  # noqa: E402  (path set just above)
from uno_session import UnoSession, UnoUnavailable  # noqa: E402

# LibreOffice error code -> the Excel error literal it corresponds to.
#
# The displayed string is NOT usable for this: LibreOffice localizes it (a
# Spanish profile shows `#¡DIV/0!`, `#¿NOMBRE?`, `#N/D`), so matching on text
# makes the gate silently locale-dependent. The numeric code is stable.
ERROR_CODE_TO_LITERAL = {
    521: "#NULL!",     # NoCode — e.g. an empty range intersection
    532: "#DIV/0!",    # DivisionByZero
    519: "#VALUE!",    # NoValue
    524: "#REF!",      # NoRef
    525: "#NAME?",     # NoName — includes an unresolvable external link
    503: "#NUM!",      # IllegalFPOperation
    32767: "#N/A",     # NotAvailable
}

# A formula referencing another workbook, in either dialect a saved file can
# carry: the OOXML index form `[1]Sheet1!$A$1`, and the URL form LibreOffice
# writes, `'file:///.../other.xlsx'#$Sheet.A1`.
EXTERNAL_REF_PATTERNS = (
    re.compile(r"\[\d+\]"),
    re.compile(r"'[^']*\.(?:xlsx|xlsm|xls|ods|csv)'\s*#"),
)


def _classify(code: int) -> str:
    """Group key for an error code: an Excel literal, or `Err:NNN` when the
    engine raised something Excel has no equivalent for (Err:502 from an
    out-of-domain argument, Err:522 from a circular reference). Both fail the
    gate — an error cell is an error cell — but they are reported apart, so a
    tool-specific divergence is not mistaken for an authoring mistake."""
    return ERROR_CODE_TO_LITERAL.get(code, f"Err:{code}")


def check_external_links(path: Path) -> list[str]:
    """Return the cells whose external-workbook link has lost its cached value.

    A workbook that pulls values from another workbook holds them only as a
    cache. Recalculating after that cache is gone resolves the links to
    `#NAME?` and destroys data that was correct — so the gate refuses rather
    than performing that conversion.
    """
    try:
        from openpyxl import load_workbook
    except ImportError:  # preflight is the place that reports this properly
        return []

    formulas = load_workbook(path, data_only=False)
    linked: list[tuple[str, str]] = []
    for sheet in formulas.worksheets:
        for row in sheet.iter_rows():
            for cell in row:
                value = cell.value
                if not isinstance(value, str) or not value.startswith("="):
                    continue
                if any(p.search(value) for p in EXTERNAL_REF_PATTERNS):
                    linked.append((sheet.title, cell.coordinate))
    formulas.close()
    if not linked:
        return []

    cached = load_workbook(path, data_only=True)
    stale = [
        f"{title}!{coord}"
        for title, coord in linked
        if cached[title][coord].value is None
    ]
    cached.close()
    return stale


def _scan_errors(doc) -> tuple[dict[str, list[str]], int]:
    """Locate every formula cell in error, grouped by kind.

    Uses the engine's own query for error-valued formula cells rather than
    walking the grid: it cannot miss a cell outside a guessed used-range, and
    it never mistakes a text cell that merely *contains* `#REF!` for an error.
    """
    from com.sun.star.sheet.FormulaResult import ERROR as FORMULA_RESULT_ERROR

    grouped: dict[str, list[str]] = {}
    total = 0
    sheets = doc.getSheets()
    for name in sheets.getElementNames():
        sheet = sheets.getByName(name)
        ranges = sheet.queryFormulaCells(FORMULA_RESULT_ERROR)
        for address in ranges.getRangeAddresses():
            for row in range(address.StartRow, address.EndRow + 1):
                for col in range(address.StartColumn, address.EndColumn + 1):
                    cell = sheet.getCellByPosition(col, row)
                    code = cell.getError()
                    if not code:
                        continue
                    total += 1
                    location = f"{name}!{cell.AbsoluteName.split('.')[-1].replace('$', '')}"
                    grouped.setdefault(_classify(code), []).append(location)
    return grouped, total


def recalculate(path: Path, save: bool = True) -> dict:
    report: dict = {
        "workbook": str(path),
        "status": "could_not_recalculate",
        "total_error_cells": 0,
        "errors": {},
        "saved": False,
    }

    if not path.is_file():
        report["reason"] = f"workbook not found: {path}"
        return report

    stale = check_external_links(path)
    if stale:
        report.update(
            status="external_links_stale",
            reason=(
                "this workbook links to another workbook and those cells have "
                "lost their cached values; recalculating would resolve them to "
                "#NAME? and destroy data. Reopen it with the linked workbook "
                "available, or break the links deliberately, before running the "
                "gate."
            ),
            external_link_cells=stale,
        )
        return report

    try:
        with UnoSession() as session:
            doc = session.load(path)
            doc.calculateAll()
            grouped, total = _scan_errors(doc)
            if save:
                session.save(doc)
                report["saved"] = True
            session.close_doc(doc)
    except UnoUnavailable as exc:
        report["reason"] = f"recalculation engine unavailable: {exc}"
        return report
    except Exception as exc:  # noqa: BLE001 — any failure here means "did not run"
        report["reason"] = f"recalculation failed: {type(exc).__name__}: {exc}"
        return report

    report["errors"] = {kind: sorted(cells) for kind, cells in sorted(grouped.items())}
    report["total_error_cells"] = total
    report["status"] = "clean" if total == 0 else "errors_found"
    return report


EXIT_CODES = {
    "clean": 0,
    "errors_found": 1,
    "external_links_stale": 1,
    "could_not_recalculate": 2,
}


def main(argv: list[str] | None = None) -> int:
    # Before anything else, make sure this interpreter can do the work.
    _interpreter.ensure("uno", "openpyxl")

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("workbook", help="path to the .xlsx to recalculate")
    parser.add_argument(
        "--no-save",
        action="store_true",
        help="recalculate without writing the cached values back to the file",
    )
    parser.add_argument("--quiet", action="store_true", help="JSON only, no summary line")
    # `specboot verify <skill> [args...]` hands every declared verifier the same
    # arguments. Trailing ones meant for another verifier are accepted and
    # ignored rather than turned into a usage error.
    args, _ignored = parser.parse_known_args(argv)

    report = recalculate(Path(args.workbook), save=not args.no_save)
    print(json.dumps(report, indent=2))

    if not args.quiet:
        status = report["status"]
        if status == "clean":
            summary = "recalculation gate: clean — no cell evaluates to an error"
        elif status == "errors_found":
            summary = (
                f"recalculation gate: FAILED — {report['total_error_cells']} error "
                f"cell(s): "
                + "; ".join(
                    f"{kind} at {', '.join(cells)}"
                    for kind, cells in report["errors"].items()
                )
            )
        elif status == "external_links_stale":
            summary = "recalculation gate: REFUSED — " + report["reason"]
        else:
            summary = (
                "recalculation gate: COULD NOT RECALCULATE — "
                + report.get("reason", "unknown")
                + "  (this is not a pass)"
            )
        print(summary, file=sys.stderr)

    return EXIT_CODES[report["status"]]


if __name__ == "__main__":
    sys.exit(main())
