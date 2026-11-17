"""The recalculation gate — spreadsheet-format.md §2."""

from __future__ import annotations

import json
import shutil
from pathlib import Path

import pytest
from conftest import SCRIPTS, needs_libreoffice
from openpyxl import load_workbook


@needs_libreoffice
def test_clean_fixture_reports_zero_errors(workbook: Path, run_script):
    result = run_script("recalc.py", workbook)
    report = json.loads(result.stdout)

    assert result.returncode == 0
    assert report["status"] == "clean"
    assert report["total_error_cells"] == 0
    assert report["errors"] == {}


@needs_libreoffice
def test_deliberate_error_is_caught_and_clears_after_the_fix(workbook: Path, run_script):
    """Acceptance criterion 1: the error is named, and the fix clears it."""
    book = load_workbook(workbook)
    book["Report"]["B8"] = "=B1/0"
    book.save(workbook)

    failing = json.loads(run_script("recalc.py", workbook).stdout)
    assert failing["status"] == "errors_found"
    assert failing["total_error_cells"] == 1
    assert failing["errors"]["#DIV/0!"] == ["Report!B8"]

    # The offending cell is named specifically, not just counted.
    assert "Report!B8" in json.dumps(failing)

    book = load_workbook(workbook)
    book["Report"]["B8"] = "=B1/2"
    book.save(workbook)

    fixed = run_script("recalc.py", workbook)
    assert fixed.returncode == 0
    assert json.loads(fixed.stdout)["status"] == "clean"


@needs_libreoffice
def test_every_error_kind_is_grouped_by_its_excel_literal(workbook: Path, run_script):
    book = load_workbook(workbook)
    report_sheet = book["Report"]
    report_sheet["B10"] = "=1/0"
    report_sheet["B11"] = "=NOSUCHFUNCTION(1)"
    report_sheet["B12"] = '=SUM("text")+1'
    report_sheet["B13"] = "=NA()"
    book.save(workbook)

    result = run_script("recalc.py", workbook)
    grouped = json.loads(result.stdout)["errors"]

    assert result.returncode == 1
    assert grouped["#DIV/0!"] == ["Report!B10"]
    assert grouped["#NAME?"] == ["Report!B11"]
    assert grouped["#VALUE!"] == ["Report!B12"]
    assert grouped["#N/A"] == ["Report!B13"]


@needs_libreoffice
def test_error_detection_does_not_depend_on_the_locale(workbook: Path, run_script):
    """LibreOffice localizes the displayed error text (`#¡DIV/0!` in Spanish).

    The gate reads numeric error codes for exactly this reason; a run under a
    different locale must still report the Excel literal.
    """
    import os

    book = load_workbook(workbook)
    book["Report"]["B9"] = "=1/0"
    book.save(workbook)

    import subprocess
    import sys

    environment = dict(os.environ, LANG="C", LC_ALL="C")
    result = subprocess.run(
        [sys.executable, str(SCRIPTS / "recalc.py"), str(workbook)],
        capture_output=True,
        text=True,
        env=environment,
    )
    assert json.loads(result.stdout)["errors"]["#DIV/0!"] == ["Report!B9"]


def test_a_run_that_never_recalculated_is_not_reported_as_clean(
    workbook: Path, run_script, tmp_path, monkeypatch
):
    """The third status is the point: absence of an error report is not a pass.

    The engine is made unreachable, so recalculation cannot have happened. The
    result must be distinguishable from `clean` in both the status and the exit
    code, and must never present the workbook as verified.
    """
    import os
    import subprocess
    import sys

    empty_bin = tmp_path / "empty-bin"
    empty_bin.mkdir()
    environment = dict(os.environ, PATH=str(empty_bin))

    result = subprocess.run(
        [sys.executable, str(SCRIPTS / "recalc.py"), str(workbook)],
        capture_output=True,
        text=True,
        env=environment,
    )
    report = json.loads(result.stdout)

    assert report["status"] == "could_not_recalculate"
    assert report["status"] != "clean"
    assert result.returncode == 2
    assert result.returncode != 0
    assert report["total_error_cells"] == 0  # zero errors, and yet NOT clean
    assert "unavailable" in report["reason"]
    assert "not a pass" in result.stderr


def test_a_missing_workbook_is_could_not_recalculate_not_clean(tmp_path, run_script):
    result = run_script("recalc.py", tmp_path / "absent.xlsx")
    report = json.loads(result.stdout)

    assert report["status"] == "could_not_recalculate"
    assert result.returncode == 2


def test_external_links_without_cached_values_are_refused(tmp_path, run_script):
    """The guard exists so the gate does not destroy data it cannot restore."""
    from openpyxl import Workbook

    book = Workbook()
    sheet = book.active
    sheet.title = "Main"
    sheet["A1"] = "=[1]Prices!$B$2"      # external reference, no cached value
    sheet["A2"] = "=SUM(Items[Price])"   # a structured ref must NOT be mistaken for one
    path = tmp_path / "linked.xlsx"
    book.save(path)

    result = run_script("recalc.py", path)
    report = json.loads(result.stdout)

    assert report["status"] == "external_links_stale"
    assert report["external_link_cells"] == ["Main!A1"]
    assert result.returncode != 0
    assert report["saved"] is False


@needs_libreoffice
def test_a_workbook_without_external_links_is_not_refused(workbook: Path, run_script):
    report = json.loads(run_script("recalc.py", workbook).stdout)
    assert report["status"] == "clean"
