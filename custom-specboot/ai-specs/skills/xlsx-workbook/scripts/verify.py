#!/usr/bin/env python3
"""Semantic verification — `docs/spreadsheet-format.md` §7.

A zero-error recalculation proves the formulas evaluate. It does not prove they
are right: a reference pointing one row off recalculates perfectly and returns a
plausible, wrong number. This runner closes that gap by checking **expected
values at key cells**, declared in a file rather than narrated by whoever
authored the workbook.

Assertions file — JSON (always) or YAML (when PyYAML is installed). Either the
flat form:

    {"Report!B1": 60, "Report!D1": "Widget"}

or the form with a default tolerance and per-assertion overrides:

    {
      "tolerance": 1e-9,
      "assertions": {
        "Report!B1": 60,
        "Report!B6": {"expected": 72.6, "tolerance": 0.001},
        "Report!D1": "Widget"
      }
    }

Usage:
    python3 verify.py <workbook.xlsx> [assertions-file]

With no assertions file, the sidecar `<workbook-stem>.assertions.json` (or
`.yaml` / `.yml`) beside the workbook is used. A workbook with no assertions at
all is reported as **not verified**, not as passing: §7 makes the assertions the
thing that qualifies a workbook, so their absence cannot be a pass.

Exit codes: 0 all assertions passed, 1 at least one failed, 2 could not run.
"""

from __future__ import annotations

import argparse
import json
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import _interpreter  # noqa: E402  (path set just above)

DEFAULT_TOLERANCE = 1e-9
SIDECAR_SUFFIXES = (".assertions.json", ".assertions.yaml", ".assertions.yml")


class AssertionsError(RuntimeError):
    """The assertions could not be read — a "could not run", not a failure."""


def find_sidecar(workbook: Path) -> Path | None:
    for suffix in SIDECAR_SUFFIXES:
        candidate = workbook.with_name(workbook.stem + suffix)
        if candidate.is_file():
            return candidate
    return None


def load_assertions(path: Path) -> tuple[dict, float]:
    text = path.read_text(encoding="utf-8")
    if path.suffix in (".yaml", ".yml"):
        try:
            import yaml
        except ImportError as exc:
            raise AssertionsError(
                f"{path} is YAML but PyYAML is not installed "
                "(pip install pyyaml, or write the assertions as JSON)"
            ) from exc
        data = yaml.safe_load(text)
    else:
        try:
            data = json.loads(text)
        except json.JSONDecodeError as exc:
            raise AssertionsError(f"{path} is not valid JSON: {exc}") from exc

    if not isinstance(data, dict):
        raise AssertionsError(f"{path}: expected a mapping at the top level")

    if "assertions" in data:
        assertions = data["assertions"]
        tolerance = float(data.get("tolerance", DEFAULT_TOLERANCE))
    else:
        assertions = data
        tolerance = DEFAULT_TOLERANCE

    if not isinstance(assertions, dict):
        raise AssertionsError(f"{path}: 'assertions' must be a mapping of cell -> expected")
    if not assertions:
        raise AssertionsError(f"{path}: no assertions declared")
    return assertions, tolerance


def parse_target(key: str) -> tuple[str, str]:
    if "!" not in key:
        raise AssertionsError(
            f"assertion key {key!r} must be 'Sheet!Cell' — the sheet is not optional"
        )
    sheet, _, coordinate = key.partition("!")
    sheet = sheet.strip().strip("'")
    if not sheet or not coordinate.strip():
        raise AssertionsError(f"assertion key {key!r} is not a 'Sheet!Cell' reference")
    return sheet, coordinate.strip().replace("$", "")


def compare(actual, expected, tolerance: float) -> tuple[bool, str]:
    if isinstance(expected, bool) or isinstance(actual, bool):
        return (actual == expected), "exact"
    if isinstance(expected, (int, float)) and isinstance(actual, (int, float)):
        if math.isnan(float(expected)) or math.isnan(float(actual)):
            return False, "NaN"
        return abs(float(actual) - float(expected)) <= tolerance, f"±{tolerance:g}"
    if isinstance(expected, (int, float)) and not isinstance(actual, (int, float)):
        return False, "type mismatch: expected a number"
    return (str(actual) == str(expected)), "exact"


def run(workbook: Path, assertions_path: Path | None) -> dict:
    report: dict = {
        "workbook": str(workbook),
        "assertions_file": None,
        "status": "could_not_verify",
        "passed": 0,
        "failed": 0,
        "results": [],
    }

    if not workbook.is_file():
        report["reason"] = f"workbook not found: {workbook}"
        return report

    if assertions_path is None:
        assertions_path = find_sidecar(workbook)
    if assertions_path is None:
        report["reason"] = (
            "no assertions file given and no sidecar found "
            f"({', '.join(workbook.stem + s for s in SIDECAR_SUFFIXES)}). "
            "A zero-error recalculation is not verification "
            "(spreadsheet-format.md §7): this workbook is NOT verified."
        )
        return report
    report["assertions_file"] = str(assertions_path)

    try:
        assertions, default_tolerance = load_assertions(assertions_path)
    except (AssertionsError, OSError) as exc:
        report["reason"] = str(exc)
        return report

    try:
        from openpyxl import load_workbook
    except ImportError as exc:
        report["reason"] = f"openpyxl is not importable: {exc}"
        return report

    # data_only=True reads the values an engine cached into the file. A workbook
    # straight out of openpyxl has none, which is exactly why the recalculation
    # gate runs first and saves.
    try:
        book = load_workbook(workbook, data_only=True)
    except Exception as exc:  # noqa: BLE001
        report["reason"] = f"could not open workbook: {type(exc).__name__}: {exc}"
        return report

    results = []
    for key, raw in assertions.items():
        tolerance = default_tolerance
        expected = raw
        if isinstance(raw, dict):
            if "expected" not in raw:
                report["reason"] = f"assertion {key!r} has no 'expected' value"
                book.close()
                return report
            expected = raw["expected"]
            tolerance = float(raw.get("tolerance", default_tolerance))

        try:
            sheet_name, coordinate = parse_target(key)
        except AssertionsError as exc:
            report["reason"] = str(exc)
            book.close()
            return report

        entry = {"cell": key, "expected": expected}
        if sheet_name not in book.sheetnames:
            entry.update(
                passed=False,
                actual=None,
                detail=f"no sheet named {sheet_name!r} (have: {', '.join(book.sheetnames)})",
            )
            results.append(entry)
            continue

        try:
            actual = book[sheet_name][coordinate].value
        except Exception as exc:  # noqa: BLE001 — a bad coordinate is a failed assertion
            entry.update(passed=False, actual=None, detail=f"{type(exc).__name__}: {exc}")
            results.append(entry)
            continue

        if actual is None:
            entry.update(
                passed=False,
                actual=None,
                detail=(
                    "no cached value in the file — run recalc.py first so an "
                    "engine writes the calculated values"
                ),
            )
            results.append(entry)
            continue

        ok, how = compare(actual, expected, tolerance)
        entry.update(passed=ok, actual=actual, detail=how)
        results.append(entry)

    book.close()

    report["results"] = results
    report["passed"] = sum(1 for r in results if r["passed"])
    report["failed"] = sum(1 for r in results if not r["passed"])
    report["status"] = "verified" if report["failed"] == 0 else "assertions_failed"
    return report


EXIT_CODES = {"verified": 0, "assertions_failed": 1, "could_not_verify": 2}


def main(argv: list[str] | None = None) -> int:
    # Before anything else, make sure this interpreter can do the work.
    _interpreter.ensure("openpyxl")

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("workbook")
    parser.add_argument("assertions", nargs="?", default=None)
    parser.add_argument("--quiet", action="store_true")
    args = parser.parse_args(argv)

    report = run(
        Path(args.workbook),
        Path(args.assertions) if args.assertions else None,
    )
    print(json.dumps(report, indent=2, default=str))

    if not args.quiet:
        if report["status"] == "verified":
            print(
                f"verify: {report['passed']}/{report['passed']} assertions passed",
                file=sys.stderr,
            )
        elif report["status"] == "assertions_failed":
            print(
                f"verify: FAILED — {report['failed']} of "
                f"{report['failed'] + report['passed']} assertions did not hold:",
                file=sys.stderr,
            )
            for entry in report["results"]:
                if not entry["passed"]:
                    print(
                        f"  {entry['cell']}: expected {entry['expected']!r}, "
                        f"got {entry['actual']!r} ({entry['detail']})",
                        file=sys.stderr,
                    )
        else:
            print(f"verify: COULD NOT VERIFY — {report.get('reason')}", file=sys.stderr)

    return EXIT_CODES[report["status"]]


if __name__ == "__main__":
    sys.exit(main())
