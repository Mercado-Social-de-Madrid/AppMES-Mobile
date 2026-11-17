#!/usr/bin/env python3
"""Structural edits that preserve references — `docs/spreadsheet-format.md` §5.

Inserts and deletes rows and columns through a real spreadsheet engine, so that
all four reference kinds shift with the data: own-sheet formulas, cross-sheet
formulas, data validations, and named ranges (including table extents).

`openpyxl.insert_rows` / `insert_cols` / `delete_rows` / `delete_cols` do NOT do
this — they move cells and leave every reference pointing at the coordinates the
data used to occupy — which is why this operation exists as a separate tool
rather than as a line of calling code.

Every run takes a timestamped snapshot beside the workbook first and prints its
path (§6), and refuses the result if the post-edit recalculation is not clean,
pointing back at that snapshot.

Usage:
    python3 structural.py <workbook.xlsx> <operation> <sheet> <index> [count]
    python3 structural.py <workbook.xlsx> append-rows  <sheet> [count]
    python3 structural.py <workbook.xlsx> move-rows|move-cols <sheet> <from> <count> <to>

      operation : insert-rows | delete-rows | insert-cols | delete-cols
                  append-rows | move-rows | move-cols
      sheet     : sheet name
      index     : 1-based row number, or column letter / 1-based column number
      count     : how many (default 1)

`move-rows` / `move-cols` take positions as they are **before** the move, and
`<to>` names the row or column the band is inserted *before*. Moving row 2 to 4
in a three-row list therefore lands it at row 3, because removing it from above
pulls everything up — the same result as dragging it there by hand.

`append-rows` exists because adding an entry at the end of a list — the most
common thing anyone does to a catalogue — is the one case a plain write does not
handle: a row typed *below* a table is outside it, so the table extent, the named
ranges over it and the validations sourced from it all stay where they were, and
the formulas that read the list quietly go on ignoring the new entry. Appending
through this operation grows all of them.

Exit codes: 0 done and clean, 1 rejected (restored path printed), 2 could not run.
"""

from __future__ import annotations

import argparse
import json
import shutil
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import _interpreter  # noqa: E402  (path set just above)
from recalc import _scan_errors  # noqa: E402
from uno_session import UnoSession, UnoUnavailable  # noqa: E402

OPERATIONS = (
    "insert-rows",
    "delete-rows",
    "insert-cols",
    "delete-cols",
    "append-rows",
    "move-rows",
    "move-cols",
)
MOVE_OPERATIONS = ("move-rows", "move-cols")


def snapshot(path: Path) -> Path:
    """Copy the workbook to a timestamped sidecar and return its path.

    Reversibility is a file copy, deliberately independent of version control:
    a consulting deliverable is frequently not in a repository at all, and the
    damage guarded against here is usually noticed later than the run that
    caused it.
    """
    stamp = time.strftime("%Y%m%dT%H%M%S")
    backup = path.with_name(f"{path.stem}.{stamp}.bak{path.suffix}")
    n = 1
    while backup.exists():  # two runs inside the same second must not collide
        backup = path.with_name(f"{path.stem}.{stamp}-{n}.bak{path.suffix}")
        n += 1
    shutil.copy2(path, backup)
    return backup


def parse_index(raw: str) -> int:
    """Accept a column letter or a 1-based number; return a 0-based index."""
    raw = raw.strip()
    if raw.isdigit():
        value = int(raw)
        if value < 1:
            raise ValueError(f"index must be 1-based, got {raw}")
        return value - 1
    if raw.isalpha():
        index = 0
        for char in raw.upper():
            index = index * 26 + (ord(char) - ord("A") + 1)
        return index - 1
    raise ValueError(f"not a row number or column letter: {raw!r}")


def used_extent(sheet) -> tuple[int, int]:
    """Last used (row, column) of a sheet, both 0-based."""
    cursor = sheet.createCursor()
    cursor.gotoEndOfUsedArea(False)
    address = cursor.RangeAddress
    return address.EndRow, address.EndColumn


def _range_address(sheet, start_row: int, end_row: int, start_col: int, end_col: int):
    from com.sun.star.table import CellRangeAddress

    address = CellRangeAddress()
    address.Sheet = sheet.RangeAddress.Sheet
    address.StartRow, address.EndRow = start_row, end_row
    address.StartColumn, address.EndColumn = start_col, end_col
    return address


def _cell_address(sheet, row: int, column: int):
    from com.sun.star.table import CellAddress

    address = CellAddress()
    address.Sheet = sheet.RangeAddress.Sheet
    address.Row, address.Column = row, column
    return address


def append_rows(sheet, count: int) -> int:
    """Add `count` blank rows at the end of the sheet's data, growing every
    reference over it. Returns the 1-based number of the first appended row.

    The trick is that the insertion happens *inside* the extent, not past it: a
    row inserted at the last data row pushes that row down, so the table, the
    named ranges and the validations all stretch to cover it. The previously
    last row is then moved back up into the blank, which leaves the blank rows
    at the bottom where an append belongs — and the references grown.
    """
    last_row, last_column = used_extent(sheet)
    sheet.getRows().insertByIndex(last_row, count)
    sheet.moveRange(
        _cell_address(sheet, last_row, 0),
        _range_address(sheet, last_row + count, last_row + count, 0, last_column),
    )
    return last_row + 2  # 0-based last row -> 1-based first appended row


def move_band(sheet, is_row: bool, source: int, count: int, destination: int) -> None:
    """Move `count` rows or columns to a new position, preserving references.

    Cut-and-insert semantics, the way dragging with Shift behaves: a gap is
    opened at the destination, the band is moved into it, and the vacated band
    is removed. Doing it as a plain overwrite would destroy whatever was already
    at the destination.
    """
    last_row, last_column = used_extent(sheet)
    band = sheet.getRows() if is_row else sheet.getColumns()

    band.insertByIndex(destination, count)
    # Opening the gap shifts the source down/right when the gap is before it.
    shifted = source + count if destination <= source else source

    if is_row:
        source_range = _range_address(sheet, shifted, shifted + count - 1, 0, last_column)
        target = _cell_address(sheet, destination, 0)
    else:
        source_range = _range_address(sheet, 0, last_row, shifted, shifted + count - 1)
        target = _cell_address(sheet, 0, destination)

    sheet.moveRange(target, source_range)
    band.removeByIndex(shifted, count)


def apply_operation(
    doc,
    sheet_name: str,
    operation: str,
    index: int,
    count: int,
    destination: int | None = None,
) -> dict:
    sheets = doc.getSheets()
    if not sheets.hasByName(sheet_name):
        raise KeyError(
            f"no sheet named {sheet_name!r} (have: {', '.join(sheets.getElementNames())})"
        )
    sheet = sheets.getByName(sheet_name)
    detail: dict = {}

    if operation == "insert-rows":
        sheet.getRows().insertByIndex(index, count)
    elif operation == "delete-rows":
        sheet.getRows().removeByIndex(index, count)
    elif operation == "insert-cols":
        sheet.getColumns().insertByIndex(index, count)
    elif operation == "delete-cols":
        sheet.getColumns().removeByIndex(index, count)
    elif operation == "append-rows":
        detail["first_appended_row"] = append_rows(sheet, count)
    elif operation in MOVE_OPERATIONS:
        if destination is None:  # pragma: no cover — main() enforces this
            raise ValueError(f"{operation} needs a destination")
        move_band(sheet, operation == "move-rows", index, count, destination)
        detail["destination"] = destination + 1
    else:  # pragma: no cover — argparse constrains this
        raise ValueError(f"unknown operation: {operation}")
    return detail


def edit(
    path: Path,
    operation: str,
    sheet_name: str,
    index: int,
    count: int = 1,
    destination: int | None = None,
) -> dict:
    report: dict = {
        "workbook": str(path),
        "operation": operation,
        "sheet": sheet_name,
        "index": index + 1,
        "count": count,
        "status": "could_not_edit",
        "snapshot": None,
    }

    if not path.is_file():
        report["reason"] = f"workbook not found: {path}"
        return report

    backup = snapshot(path)
    report["snapshot"] = str(backup)

    try:
        with UnoSession() as session:
            doc = session.load(path)

            # Baseline the errors BEFORE touching anything. A workbook that
            # arrives already broken must still be repairable: judging the edit
            # by the absolute error count would make every structural fix
            # impossible on exactly the files that need one, and would blame the
            # edit for damage it did not do.
            doc.calculateAll()
            before_grouped, before_total = _scan_errors(doc)
            pre_existing = {
                cell for cells in before_grouped.values() for cell in cells
            }
            report["pre_existing_error_cells"] = sorted(pre_existing)

            detail = apply_operation(doc, sheet_name, operation, index, count, destination)
            report.update(detail)

            doc.calculateAll()
            grouped, total = _scan_errors(doc)
            report["errors"] = {k: sorted(v) for k, v in sorted(grouped.items())}
            report["total_error_cells"] = total

            introduced = {
                kind: [cell for cell in cells if cell not in pre_existing]
                for kind, cells in grouped.items()
            }
            introduced = {kind: cells for kind, cells in introduced.items() if cells}
            introduced_total = sum(len(cells) for cells in introduced.values())
            report["introduced_errors"] = introduced
            report["total_introduced_error_cells"] = introduced_total

            if introduced_total:
                # Rejected: nothing is written back, so the file on disk is
                # still the pre-edit workbook and the snapshot is a second copy
                # of it. Both are stated, because "rejected" has to be
                # unambiguous about what is now on disk.
                report.update(
                    status="rejected_recalculation_not_clean",
                    reason=(
                        f"the edit introduced {introduced_total} new error "
                        f"cell(s) ("
                        + "; ".join(
                            f"{kind} at {', '.join(cells)}"
                            for kind, cells in sorted(introduced.items())
                        )
                        + f"); it was NOT saved. The workbook on disk is "
                        f"unchanged, and the pre-edit snapshot is at {backup}."
                    ),
                )
                session.close_doc(doc)
                return report

            session.save(doc)
            session.close_doc(doc)

            if before_total:
                report["note"] = (
                    f"the workbook already had {before_total} error cell(s) "
                    f"before this edit ({', '.join(sorted(pre_existing))}); the "
                    "edit introduced none, but the workbook is still not clean "
                    "and does not pass the gate"
                )
    except UnoUnavailable as exc:
        report["reason"] = f"structural engine unavailable: {exc}"
        return report
    except Exception as exc:  # noqa: BLE001
        report["reason"] = f"{type(exc).__name__}: {exc}"
        return report

    report["status"] = "ok"
    return report


EXIT_CODES = {
    "ok": 0,
    "rejected_recalculation_not_clean": 1,
    "could_not_edit": 2,
}


def main(argv: list[str] | None = None) -> int:
    # Before anything else, make sure this interpreter can do the work.
    _interpreter.ensure("uno", "openpyxl")

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("workbook")
    parser.add_argument("operation", choices=OPERATIONS)
    parser.add_argument("sheet")
    parser.add_argument(
        "rest",
        nargs="*",
        help=(
            "insert/delete: <index> [count]; append-rows: [count]; "
            "move-rows/move-cols: <from> <count> <to> "
            "(positions as they are before the move; <to> is inserted before)"
        ),
    )
    args = parser.parse_args(argv)

    index, count, destination = 0, 1, None
    try:
        if args.operation == "append-rows":
            if len(args.rest) > 1:
                raise ValueError("append-rows takes at most a count")
            count = int(args.rest[0]) if args.rest else 1
        elif args.operation in MOVE_OPERATIONS:
            if len(args.rest) != 3:
                raise ValueError(f"{args.operation} needs <from> <count> <to>")
            index = parse_index(args.rest[0])
            count = int(args.rest[1])
            destination = parse_index(args.rest[2])
            if destination == index:
                raise ValueError("source and destination are the same position")
        else:
            if not args.rest:
                raise ValueError(f"{args.operation} needs an index")
            if len(args.rest) > 2:
                raise ValueError(f"{args.operation} takes <index> [count]")
            index = parse_index(args.rest[0])
            count = int(args.rest[1]) if len(args.rest) > 1 else 1
    except ValueError as exc:
        print(f"structural: {exc}", file=sys.stderr)
        return 2
    if count < 1:
        print("structural: count must be at least 1", file=sys.stderr)
        return 2

    report = edit(
        Path(args.workbook), args.operation, args.sheet, index, count, destination
    )
    print(json.dumps(report, indent=2))

    if report["snapshot"]:
        print(f"snapshot: {report['snapshot']}", file=sys.stderr)
    if report["status"] == "ok":
        where = (
            f"first appended row {report['first_appended_row']}"
            if args.operation == "append-rows"
            else f"at {args.rest[0]}"
        )
        print(
            f"structural: {args.operation} on {args.sheet} {where} — done, "
            "no error introduced",
            file=sys.stderr,
        )
        if report.get("note"):
            print(f"  note: {report['note']}", file=sys.stderr)
    else:
        print(f"structural: FAILED — {report.get('reason', report['status'])}", file=sys.stderr)

    return EXIT_CODES[report["status"]]


if __name__ == "__main__":
    sys.exit(main())
