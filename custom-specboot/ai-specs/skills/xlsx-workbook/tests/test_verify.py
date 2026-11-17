"""Semantic verification — spreadsheet-format.md §7."""

from __future__ import annotations

import json
from pathlib import Path

import pytest
from conftest import needs_libreoffice
from fixture import EXPECTED
from openpyxl import load_workbook

ASSERTIONS = {
    "Report!B1": EXPECTED["total_price"],
    "Report!B2": EXPECTED["total_price"],
    "Report!B3": EXPECTED["total_price"],
    "Report!B4": EXPECTED["row_count"],
    "Report!B6": {"expected": EXPECTED["total_with_vat"], "tolerance": 1e-6},
    "Report!D1": "Widget",
}


def _sidecar(workbook: Path, assertions=None) -> Path:
    path = workbook.with_name(workbook.stem + ".assertions.json")
    path.write_text(json.dumps({"assertions": assertions or ASSERTIONS}), encoding="utf-8")
    return path


@needs_libreoffice
def test_a_correct_workbook_passes_every_assertion(workbook: Path, run_script):
    _sidecar(workbook)
    assert run_script("recalc.py", workbook).returncode == 0

    result = run_script("verify.py", workbook)
    report = json.loads(result.stdout)

    assert result.returncode == 0
    assert report["status"] == "verified"
    assert report["failed"] == 0
    assert report["passed"] == len(ASSERTIONS)


@needs_libreoffice
def test_a_wrong_but_valid_formula_is_caught_by_the_assertion_not_the_gate(
    workbook: Path, run_script
):
    """The acceptance criterion for R7, and the reason §7 exists at all.

    An off-by-one reference is a perfectly valid formula. It recalculates
    cleanly and returns a plausible number. Only the assertion knows it is the
    wrong number.
    """
    book = load_workbook(workbook)
    book["Report"]["B1"] = "=SUM(Data!B2:B3)"   # one row short of the data
    book.save(workbook)
    _sidecar(workbook)

    gate = run_script("recalc.py", workbook)
    assert gate.returncode == 0
    assert json.loads(gate.stdout)["status"] == "clean"
    assert json.loads(gate.stdout)["total_error_cells"] == 0

    verification = run_script("verify.py", workbook)
    report = json.loads(verification.stdout)

    assert verification.returncode == 1
    assert report["status"] == "assertions_failed"

    failures = {r["cell"]: r for r in report["results"] if not r["passed"]}
    assert "Report!B1" in failures
    assert failures["Report!B1"]["expected"] == 60
    assert failures["Report!B1"]["actual"] == 30
    # And the value derived from it fails too, rather than being reported alone.
    assert "Report!B6" in failures


@needs_libreoffice
def test_a_float_within_tolerance_passes_and_outside_it_fails(workbook: Path, run_script):
    assert run_script("recalc.py", workbook).returncode == 0

    inside = workbook.with_name(workbook.stem + ".assertions.json")
    inside.write_text(json.dumps(
        {"assertions": {"Report!B6": {"expected": 72.600000001, "tolerance": 1e-6}}}
    ))
    assert run_script("verify.py", workbook).returncode == 0

    inside.write_text(json.dumps(
        {"assertions": {"Report!B6": {"expected": 72.7, "tolerance": 1e-6}}}
    ))
    assert run_script("verify.py", workbook).returncode == 1


def test_a_workbook_with_no_assertions_is_not_verified(workbook: Path, run_script):
    """Absence of assertions cannot be a pass: §7 makes them the thing that
    qualifies a workbook."""
    result = run_script("verify.py", workbook)
    report = json.loads(result.stdout)

    assert result.returncode == 2
    assert report["status"] == "could_not_verify"
    assert "NOT verified" in report["reason"]


def test_formulas_with_no_cached_values_fail_rather_than_passing_silently(
    workbook: Path, run_script
):
    """Straight out of openpyxl a formula cell has no result. Reading `None` and
    calling it a pass would make the whole check vacuous — it must say the gate
    has not run."""
    _sidecar(workbook)
    result = run_script("verify.py", workbook)
    report = json.loads(result.stdout)

    assert result.returncode == 1
    assert report["status"] == "assertions_failed"
    failing = [r for r in report["results"] if not r["passed"]]
    assert any("recalc.py first" in r["detail"] for r in failing)


def test_an_explicit_assertions_path_overrides_the_sidecar(workbook: Path, run_script, tmp_path):
    _sidecar(workbook, {"Report!B4": 999})              # a sidecar that would fail
    other = tmp_path / "good.json"
    other.write_text(json.dumps({"Report!B5": 0.21}))   # a literal, no recalc needed

    assert run_script("verify.py", workbook, other).returncode == 0
    assert run_script("verify.py", workbook).returncode == 1


def test_a_malformed_assertions_file_is_could_not_verify_not_a_failure(
    workbook: Path, run_script, tmp_path
):
    bad = tmp_path / "bad.json"
    bad.write_text("{not json")
    result = run_script("verify.py", workbook, bad)
    assert result.returncode == 2
    assert json.loads(result.stdout)["status"] == "could_not_verify"


def test_an_assertion_key_without_a_sheet_is_rejected(workbook: Path, run_script, tmp_path):
    """`B1` is ambiguous across sheets; the convention writes `Sheet!Cell`."""
    bad = tmp_path / "nosheet.json"
    bad.write_text(json.dumps({"B1": 60}))
    result = run_script("verify.py", workbook, bad)
    assert result.returncode == 2
    assert "Sheet!Cell" in json.loads(result.stdout)["reason"]


def test_an_assertion_on_a_missing_sheet_fails_with_the_sheets_named(
    workbook: Path, run_script, tmp_path
):
    bad = tmp_path / "missing.json"
    bad.write_text(json.dumps({"Nope!A1": 1}))
    report = json.loads(run_script("verify.py", workbook, bad).stdout)
    assert report["status"] == "assertions_failed"
    assert "Report" in report["results"][0]["detail"]
