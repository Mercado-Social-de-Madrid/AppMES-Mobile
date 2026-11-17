#!/usr/bin/env python3
"""CSV/TSV ingestion — `docs/spreadsheet-format.md` §3, and the entry point of
Decision 8 in this change's design.

Turns a delivered export into a conformant workbook: the rows in a real table
with a real header row and typed columns. It is deliberately *only* an entry
point — the workbook it produces goes through the same pipeline as any other
edit (recalculation gate, then assertions, then lint), with no laxer path.

Two guardrails come from the convention rather than from convenience:

**Ambiguous types are reported, never resolved silently.** A column that parses
plausibly under more than one reading — day-first and month-first dates, or a
column that is equally a number and a date — is written as **text**, with the
competing readings named. A silently coerced column is exactly the kind of
wrong-but-plausible result the semantic assertions exist to catch.

**Derived values are not frozen.** Source data is written as values. A column
the workbook is supposed to *compute* is declared with --formula and authored as
a row formula over the ingested table, so it recalculates when its inputs
change. A column that merely looks computed is reported, not rewritten.

Usage:
    python3 ingest.py <source.csv> <workbook.xlsx>
        [--sheet NAME] [--table NAME]
        [--delimiter CHAR] [--encoding ENC]
        [--formula 'Column=[@A]*[@B]']   (repeatable)

Exit codes: 0 ingested, 2 could not ingest.
"""

from __future__ import annotations

import argparse
import csv
import json
import re
import sys
from datetime import date, datetime
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import _interpreter  # noqa: E402  (path set just above)

# Date readings tried, in order. Two readings that accept every value of a
# column but disagree about what any one of them *means* make the column
# ambiguous — `03/04/2026` is 3 April to half the world and 4 March to the rest,
# and picking one silently is how a delivered model ends up off by a month.
DATE_FORMATS = [
    ("ISO date (YYYY-MM-DD)", "%Y-%m-%d"),
    ("day-first (DD/MM/YYYY)", "%d/%m/%Y"),
    ("month-first (MM/DD/YYYY)", "%m/%d/%Y"),
    ("day-first dashed (DD-MM-YYYY)", "%d-%m-%Y"),
    ("month-first dashed (MM-DD-YYYY)", "%m-%d-%Y"),
    ("dotted day-first (DD.MM.YYYY)", "%d.%m.%Y"),
    ("compact (YYYYMMDD)", "%Y%m%d"),
]

ENCODING_CANDIDATES = ("utf-8-sig", "utf-8", "cp1252", "latin-1")
NULLISH = {"", "na", "n/a", "null", "none", "-"}

IDENTIFIER = re.compile(r"[^0-9A-Za-z_]")

# The `[@Column]` shorthand for "this row, that column". Convenient to type,
# but only Excel understands it: LibreOffice rejects it (Err:507) and needs the
# fully-qualified `Table[[#This Row],[Column]]`, which Excel also accepts. So
# the shorthand is accepted on the command line and expanded on the way in —
# there is no point shipping a workbook whose formulas depend on which
# application opens it.
THIS_ROW_SHORTHAND = re.compile(r"\[@([^\[\]]+)\]")


class IngestError(RuntimeError):
    pass


def expand_row_formula(expression: str, table: str, headers: list[str]) -> str:
    """`[@Price]*[@Qty]` -> `Sales[[#This Row],[Price]]*Sales[[#This Row],[Qty]]`."""

    def replace(match: re.Match) -> str:
        column = match.group(1).strip()
        if column not in headers:
            raise IngestError(
                f"--formula references column {column!r}, which the source does "
                f"not have (have: {', '.join(headers)})"
            )
        return f"{table}[[#This Row],[{column}]]"

    return THIS_ROW_SHORTHAND.sub(replace, expression)


# ── reading the source ───────────────────────────────────────────────────────


def detect_encoding(path: Path, override: str | None) -> str:
    if override:
        return override
    raw = path.read_bytes()
    for candidate in ENCODING_CANDIDATES:
        try:
            raw.decode(candidate)
        except UnicodeDecodeError:
            continue
        return candidate
    raise IngestError(
        f"could not decode {path} as any of {', '.join(ENCODING_CANDIDATES)}; "
        "pass --encoding"
    )


def detect_delimiter(sample: str, override: str | None) -> str:
    if override:
        return "\t" if override in ("\\t", "tab") else override
    try:
        return csv.Sniffer().sniff(sample, delimiters=",;\t|").delimiter
    except csv.Error:
        # Sniffer gives up on short or single-column files; fall back to
        # whichever candidate appears consistently on the first line.
        first = sample.splitlines()[0] if sample.splitlines() else ""
        counts = {d: first.count(d) for d in ",;\t|"}
        best = max(counts, key=lambda d: counts[d])
        return best if counts[best] else ","


def read_source(path: Path, delimiter: str | None, encoding: str | None):
    enc = detect_encoding(path, encoding)
    text = path.read_text(encoding=enc)
    if not text.strip():
        raise IngestError(f"{path} is empty")
    delim = detect_delimiter(text[:8192], delimiter)
    rows = list(csv.reader(text.splitlines(), delimiter=delim))
    rows = [r for r in rows if any(cell.strip() for cell in r)]
    if not rows:
        raise IngestError(f"{path} has no non-empty rows")
    return rows[0], rows[1:], delim, enc


# ── type inference ───────────────────────────────────────────────────────────


def _try_number(text: str):
    cleaned = text.strip().replace(" ", "")
    if not cleaned or cleaned in "+-":
        return None
    try:
        value = int(cleaned)
        return value
    except ValueError:
        pass
    try:
        return float(cleaned)
    except ValueError:
        return None


def _try_date(text: str, fmt: str):
    try:
        return datetime.strptime(text.strip(), fmt).date()
    except ValueError:
        return None


def infer_column(values: list[str]) -> dict:
    """Decide one column's type, conservatively.

    A reading is only accepted if it accounts for **every** non-empty value.
    When two or more readings do, the column is ambiguous and stays text.
    """
    present = [v for v in values if v.strip().lower() not in NULLISH]
    if not present:
        return {"type": "text", "readings": []}

    readings: list[tuple[str, object]] = []

    numbers = [_try_number(v) for v in present]
    if all(n is not None for n in numbers):
        kind = "integer" if all(isinstance(n, int) for n in numbers) else "number"
        readings.append((kind, numbers))

    date_results: list[tuple[str, list[date]]] = []
    for label, fmt in DATE_FORMATS:
        parsed = [_try_date(v, fmt) for v in present]
        if all(p is not None for p in parsed):
            date_results.append((label, parsed))  # type: ignore[arg-type]

    # Two date formats that always agree (a column of `07/07/2026`s) are one
    # reading, not two — ambiguity means the readings actually disagree.
    distinct_dates: list[tuple[str, list[date]]] = []
    for label, parsed in date_results:
        if all(parsed != other for _, other in distinct_dates):
            distinct_dates.append((label, parsed))
    readings.extend(distinct_dates)  # type: ignore[arg-type]

    if len(readings) == 1:
        kind, parsed = readings[0]
        return {"type": "date" if kind not in ("integer", "number") else kind,
                "reading": kind, "readings": [kind], "parsed": parsed}

    if len(readings) > 1:
        return {
            "type": "text",
            "ambiguous": True,
            "readings": [label for label, _ in readings],
            "resolution": "source text preserved — no reading was chosen",
        }

    return {"type": "text", "readings": []}


def detect_possibly_derived(headers: list[str], columns: dict[str, dict],
                            rows: list[list[str]], index: dict[str, int]) -> list[dict]:
    """Name columns whose values are exactly a product or sum of two others.

    Reported, never rewritten: only the author knows whether a column is data
    that happens to correlate or a computation that arrived precomputed. The
    point is that it does not slip through unnoticed and get frozen as values.
    """
    numeric = [h for h in headers if columns[h]["type"] in ("integer", "number")]
    findings = []

    def match_for(target: str) -> dict | None:
        target_values = [_try_number(r[index[target]]) if index[target] < len(r) else None
                         for r in rows]
        if any(v is None for v in target_values) or not target_values:
            return None
        for a in numeric:
            for b in numeric:
                if target in (a, b) or a == b:
                    continue
                left = [_try_number(r[index[a]]) if index[a] < len(r) else None for r in rows]
                right = [_try_number(r[index[b]]) if index[b] < len(r) else None for r in rows]
                if any(v is None for v in left + right):
                    continue
                for op, symbol in (("*", "[@{}]*[@{}]"), ("+", "[@{}]+[@{}]")):
                    computed = [
                        x * y if op == "*" else x + y for x, y in zip(left, right)
                    ]
                    if all(abs(c - t) < 1e-9 for c, t in zip(computed, target_values)):
                        return {
                            "column": target,
                            "matches": f"{a} {op} {b}",
                            "note": (
                                "this column's values are exactly "
                                f"{a} {op} {b} in every row. If the workbook is "
                                "supposed to compute it, declare it as a formula "
                                f"(--formula '{target}={symbol.format(a, b)}') "
                                "instead of ingesting someone else's arithmetic "
                                "as values."
                            ),
                        }
        return None

    for target in numeric:
        # One finding per column: the first arithmetic that accounts for it is
        # enough to make the point.
        found = match_for(target)
        if found:
            findings.append(found)
    return findings


# ── writing ──────────────────────────────────────────────────────────────────


def sanitize_headers(raw: list[str]) -> tuple[list[str], list[str]]:
    """Table columns must be non-empty and unique; say what was changed."""
    headers, notes, seen = [], [], set()
    for position, name in enumerate(raw, start=1):
        clean = name.strip()
        if not clean:
            clean = f"Column{position}"
            notes.append(f"column {position} had an empty header; named {clean!r}")
        base, n = clean, 2
        while clean in seen:
            clean = f"{base}_{n}"
            n += 1
        if clean != base:
            notes.append(f"duplicate header {base!r} renamed to {clean!r}")
        seen.add(clean)
        headers.append(clean)
    return headers, notes


def table_name(raw: str) -> str:
    name = IDENTIFIER.sub("_", raw.strip()) or "Data"
    if name[0].isdigit():
        name = f"T_{name}"
    return name


def ingest(
    source: Path,
    workbook: Path,
    sheet_name: str = "Data",
    table: str = "Data",
    delimiter: str | None = None,
    encoding: str | None = None,
    formulas: dict[str, str] | None = None,
) -> dict:
    from openpyxl import Workbook
    from openpyxl.utils import get_column_letter
    from openpyxl.worksheet.table import Table, TableStyleInfo

    formulas = formulas or {}
    raw_headers, rows, delim, enc = read_source(source, delimiter, encoding)
    headers, header_notes = sanitize_headers(raw_headers)
    index = {name: position for position, name in enumerate(headers)}

    unknown = [name for name in formulas if name not in index]
    if unknown:
        raise IngestError(
            f"--formula names column(s) not present in {source.name}: "
            f"{', '.join(unknown)} (have: {', '.join(headers)})"
        )

    resolved_table = table_name(table)
    formulas = {
        name: expand_row_formula(expression, resolved_table, headers)
        for name, expression in formulas.items()
    }

    columns: dict[str, dict] = {}
    for name in headers:
        position = index[name]
        values = [row[position] if position < len(row) else "" for row in rows]
        columns[name] = infer_column(values)

    possibly_derived = detect_possibly_derived(headers, columns, rows, index)
    # A column declared as a formula is not data; the advisory about it is moot.
    possibly_derived = [f for f in possibly_derived if f["column"] not in formulas]

    book = Workbook()
    sheet = book.active
    sheet.title = sheet_name
    sheet.append(headers)

    for row_number, row in enumerate(rows, start=2):
        for name in headers:
            position = index[name]
            cell = sheet.cell(row=row_number, column=position + 1)
            if name in formulas:
                # A derived column is authored as a row formula over the table,
                # not written as the value the source happened to carry.
                cell.value = "=" + formulas[name].lstrip("=")
                continue
            text = row[position] if position < len(row) else ""
            info = columns[name]
            if text.strip().lower() in NULLISH:
                cell.value = None
                continue
            if info["type"] in ("integer", "number"):
                cell.value = _try_number(text)
            elif info["type"] == "date":
                cell.value = _try_date(text, dict(DATE_FORMATS)[info["reading"]])
                cell.number_format = "YYYY-MM-DD"
            else:
                cell.value = text

    last_column = get_column_letter(len(headers))
    last_row = len(rows) + 1
    excel_table = Table(displayName=resolved_table, ref=f"A1:{last_column}{last_row}")
    excel_table.tableStyleInfo = TableStyleInfo(
        name="TableStyleMedium2", showRowStripes=True
    )
    sheet.add_table(excel_table)
    book.save(workbook)

    ambiguous = [
        {"column": name, "readings": info["readings"], "resolution": info["resolution"]}
        for name, info in columns.items()
        if info.get("ambiguous")
    ]

    return {
        "source": str(source),
        "workbook": str(workbook),
        "encoding": enc,
        "delimiter": "\\t" if delim == "\t" else delim,
        "sheet": sheet_name,
        "table": resolved_table,
        "rows": len(rows),
        "columns": [
            {
                "name": name,
                "type": "formula" if name in formulas else columns[name]["type"],
                **({"formula": "=" + formulas[name].lstrip("=")} if name in formulas else {}),
                **({"ambiguous": True, "readings": columns[name]["readings"]}
                   if columns[name].get("ambiguous") else {}),
            }
            for name in headers
        ],
        "ambiguous_columns": ambiguous,
        "possibly_derived_columns": possibly_derived,
        "header_notes": header_notes,
        "status": "ingested",
        "next": (
            "verification runs next in this same command (recalculation gate, "
            "then the assertions sidecar if there is one) — spreadsheet-format.md "
            "§2 and §7"
        ),
    }


def run_pipeline(workbook: Path) -> tuple[dict, dict | None, int]:
    """Put a freshly ingested workbook through the same gate as any other edit.

    This is the whole of Decision 8's "entry point, not a second engine": there
    is no ingestion-specific verification and no laxer path. The gate runs, and
    when the workbook has an assertions sidecar the assertions run too.
    """
    import recalc
    import verify

    gate = recalc.recalculate(workbook, save=True)
    if gate["status"] != "clean":
        return gate, None, recalc.EXIT_CODES[gate["status"]]

    sidecar = verify.find_sidecar(workbook)
    if sidecar is None:
        # Not a failure of ingestion — but it must not read as "verified"
        # either, so the caller is told plainly what is still missing.
        return gate, None, 0

    assertions = verify.run(workbook, sidecar)
    return gate, assertions, verify.EXIT_CODES[assertions["status"]]


def main(argv: list[str] | None = None) -> int:
    # Before anything else, make sure this interpreter can do the work.
    _interpreter.ensure("openpyxl")

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", help="the .csv or .tsv to ingest")
    parser.add_argument("workbook", help="the .xlsx to write")
    parser.add_argument("--sheet", default="Data")
    parser.add_argument("--table", default="Data")
    parser.add_argument("--delimiter", default=None, help="override detection (use 'tab' for TSV)")
    parser.add_argument("--encoding", default=None, help="override detection")
    parser.add_argument(
        "--formula",
        action="append",
        default=[],
        metavar="COLUMN=EXPR",
        help="author COLUMN as a row formula over the table, e.g. 'Total=[@Price]*[@Qty]'",
    )
    parser.add_argument(
        "--no-gate",
        action="store_true",
        help=(
            "write the workbook without running the recalculation gate; the "
            "result is explicitly NOT a deliverable"
        ),
    )
    args = parser.parse_args(argv)

    formulas = {}
    for item in args.formula:
        if "=" not in item:
            print(f"ingest: --formula needs COLUMN=EXPR, got {item!r}", file=sys.stderr)
            return 2
        column, _, expression = item.partition("=")
        if not column.strip() or not expression.strip():
            print(f"ingest: --formula needs COLUMN=EXPR, got {item!r}", file=sys.stderr)
            return 2
        formulas[column.strip()] = expression.strip()

    try:
        report = ingest(
            Path(args.source),
            Path(args.workbook),
            sheet_name=args.sheet,
            table=args.table,
            delimiter=args.delimiter,
            encoding=args.encoding,
            formulas=formulas,
        )
    except (IngestError, OSError) as exc:
        print(json.dumps({"status": "could_not_ingest", "reason": str(exc)}, indent=2))
        print(f"ingest: FAILED — {exc}", file=sys.stderr)
        return 2
    except ImportError as exc:
        print(json.dumps({"status": "could_not_ingest", "reason": str(exc)}, indent=2))
        print(f"ingest: FAILED — {exc} (run preflight.py)", file=sys.stderr)
        return 2

    exit_code = 0
    if args.no_gate:
        report["gate"] = {
            "status": "skipped",
            "note": (
                "--no-gate was passed: this workbook has NOT been through the "
                "recalculation gate and is not a deliverable "
                "(spreadsheet-format.md §2)"
            ),
        }
    else:
        gate, assertions, exit_code = run_pipeline(Path(args.workbook))
        report["gate"] = gate
        if assertions is not None:
            report["assertions"] = assertions
        if exit_code != 0:
            report["status"] = "ingested_not_verified"
        elif assertions is None:
            # The gate passed and nothing failed, but §7 is explicit that a
            # zero-error recalculation is not verification. Saying "verified"
            # here would be the exact claim the convention forbids.
            report["status"] = "ingested_gate_clean_no_assertions"
            report["next"] = (
                "gate clean, but NOT verified: write an assertions sidecar "
                f"({Path(args.workbook).stem}.assertions.json) with the expected "
                "values at the key cells and re-run — spreadsheet-format.md §7"
            )
        else:
            report["status"] = "ingested_and_verified"

    print(json.dumps(report, indent=2, default=str))

    print(
        f"ingest: {report['rows']} row(s) into table {report['table']} "
        f"({report['delimiter']!r}, {report['encoding']})",
        file=sys.stderr,
    )
    for entry in report["ambiguous_columns"]:
        print(
            f"  AMBIGUOUS  {entry['column']}: parses as "
            + " and as ".join(entry["readings"])
            + " — source text preserved, no reading chosen",
            file=sys.stderr,
        )
    for entry in report["possibly_derived_columns"]:
        print(f"  DERIVED?   {entry['column']}: {entry['note']}", file=sys.stderr)
    print(f"  {report['next']}", file=sys.stderr)
    return exit_code


if __name__ == "__main__":
    sys.exit(main())
