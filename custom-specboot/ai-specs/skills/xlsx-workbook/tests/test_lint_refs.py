"""Positional-robustness linter — spreadsheet-format.md §4. Advisory only."""

from __future__ import annotations

import json
from pathlib import Path

from openpyxl import load_workbook


def test_the_fixed_bound_cross_sheet_range_is_flagged(workbook: Path, run_script):
    result = run_script("lint_refs.py", workbook)
    report = json.loads(result.stdout)

    findings = {f["location"]: f for f in report["findings"]}
    assert "Report!B2" in findings
    assert findings["Report!B2"]["range"] == "Data!$B$2:$B$300"
    assert findings["Report!B2"]["references_sheet"] == "Data"


def test_structured_and_named_references_are_not_flagged(workbook: Path, run_script):
    """`=SUM(Items[Price])` and `=SUM(PriceCol)` are the recommended and the
    accepted forms; flagging them would train people to ignore the linter."""
    report = json.loads(run_script("lint_refs.py", workbook).stdout)
    flagged = {f["location"] for f in report["findings"]}

    assert "Report!B1" not in flagged   # structured table reference
    assert "Report!B3" not in flagged   # named range
    assert "Report!B4" not in flagged
    assert report["total_findings"] == 1


def test_the_available_alternatives_are_named(workbook: Path, run_script):
    report = json.loads(run_script("lint_refs.py", workbook).stdout)
    assert report["alternatives"]["tables"] == {"Data": ["Items"]}
    assert "PriceCol" in report["alternatives"]["named_ranges"]


def test_a_same_sheet_fixed_range_is_out_of_scope(tmp_path, run_script):
    """The rule is about formulas that cross sheets."""
    from openpyxl import Workbook

    book = Workbook()
    sheet = book.active
    sheet.title = "Only"
    sheet["A1"] = "=SUM(Only!$B$1:$B$50)"
    path = tmp_path / "same.xlsx"
    book.save(path)

    report = json.loads(run_script("lint_refs.py", path).stdout)
    assert report["findings"] == []


def test_the_linter_never_blocks(workbook: Path, run_script):
    """Advisory means advisory: exit 0 with findings, exit 0 with none, exit 0
    on a file it cannot even read."""
    with_findings = run_script("lint_refs.py", workbook)
    assert with_findings.returncode == 0
    assert json.loads(with_findings.stdout)["total_findings"] == 1

    clean = load_workbook(workbook)
    clean["Report"]["B2"] = "=SUM(PriceCol)"
    clean.save(workbook)
    without = run_script("lint_refs.py", workbook)
    assert without.returncode == 0
    assert json.loads(without.stdout)["total_findings"] == 0


def test_an_unreadable_file_is_skipped_not_failed(tmp_path, run_script):
    missing = run_script("lint_refs.py", tmp_path / "absent.xlsx")
    assert missing.returncode == 0
    assert "advisory, not a failure" in missing.stderr

    junk = tmp_path / "junk.xlsx"
    junk.write_text("not a workbook")
    broken = run_script("lint_refs.py", junk)
    assert broken.returncode == 0
    assert "advisory, not a failure" in broken.stderr


def test_the_linter_never_rewrites_a_formula(workbook: Path, run_script):
    before = workbook.read_bytes()
    run_script("lint_refs.py", workbook)
    assert workbook.read_bytes() == before
