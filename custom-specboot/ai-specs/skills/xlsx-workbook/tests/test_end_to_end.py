"""The full cycle, headless and repeatable — acceptance criterion 4.

Edit -> recalculate -> assert, with no interactive step and no graphical
application, on a workbook carrying two sheets, a cross-sheet formula, a data
validation and a table. Run twice against an unchanged input, it reports the
same thing.
"""

from __future__ import annotations

import json
import shutil
import subprocess
import sys
from pathlib import Path

from conftest import SKILL_DIR, needs_libreoffice
from fixture import EXPECTED
from openpyxl import load_workbook

pytestmark = needs_libreoffice

ASSERTIONS = {
    "Report!B1": EXPECTED["total_price"],
    "Report!B2": EXPECTED["total_price"],
    "Report!B3": EXPECTED["total_price"],
    "Report!B4": EXPECTED["row_count"],
    "Report!B6": {"expected": EXPECTED["total_with_vat"], "tolerance": 1e-6},
}


def _cycle(workbook: Path, run_script) -> dict:
    gate = run_script("recalc.py", workbook)
    verification = run_script("verify.py", workbook)
    lint = run_script("lint_refs.py", workbook)
    return {
        "gate": (gate.returncode, json.loads(gate.stdout)["status"]),
        "verify": (verification.returncode, json.loads(verification.stdout)["status"]),
        "lint": (lint.returncode, json.loads(lint.stdout)["total_findings"]),
    }


def test_the_full_cycle_runs_headless_and_repeats_identically(workbook: Path, run_script):
    workbook.with_name(workbook.stem + ".assertions.json").write_text(
        json.dumps({"assertions": ASSERTIONS}), encoding="utf-8"
    )

    first = _cycle(workbook, run_script)
    assert first == {"gate": (0, "clean"), "verify": (0, "verified"), "lint": (0, 1)}

    # Same input, second run: same outcome. Nothing about the cycle depends on
    # state left behind by the previous one.
    second = _cycle(workbook, run_script)
    assert second == first


def test_the_cycle_catches_a_structural_edit_that_would_have_been_silent(
    workbook: Path, run_script
):
    """The failure this whole capability exists for, end to end: a column
    inserted into a sheet that another sheet references by a fixed range."""
    workbook.with_name(workbook.stem + ".assertions.json").write_text(
        json.dumps({"assertions": ASSERTIONS}), encoding="utf-8"
    )

    # Done the wrong way — openpyxl moves the cells and nothing else.
    book = load_workbook(workbook)
    book["Data"].insert_cols(2)
    book.save(workbook)

    broken = _cycle(workbook, run_script)
    assert broken["gate"][1] == "clean"          # it still opens, it still computes
    assert broken["verify"][0] != 0              # and the numbers are wrong
    assert broken["verify"][1] == "assertions_failed"

    # Done through the tool, from the original, the same edit is safe.
    from fixture import build

    rebuilt = build(workbook)
    assert run_script("structural.py", rebuilt, "insert-cols", "Data", "B", "1").returncode == 0
    fixed = _cycle(rebuilt, run_script)
    assert fixed["gate"] == (0, "clean")
    assert fixed["verify"] == (0, "verified")


def test_the_cycle_runs_through_the_generic_verify_verb(workbook: Path, tmp_path):
    """`specboot verify xlsx-workbook <workbook>` — the no-agent-in-the-loop
    entry point declared in this skill's frontmatter (base-standards.md §4)."""
    specboot = SKILL_DIR.parents[2] / "specboot"
    if not specboot.is_file():
        import pytest

        pytest.skip("not running from a harness checkout")

    workbook.with_name(workbook.stem + ".assertions.json").write_text(
        json.dumps({"assertions": ASSERTIONS}), encoding="utf-8"
    )
    # The gate has to have run before the assertions can read calculated values.
    subprocess.run(
        [sys.executable, str(SKILL_DIR / "scripts" / "recalc.py"), str(workbook)],
        capture_output=True,
    )

    import os

    result = subprocess.run(
        ["bash", str(specboot), "verify", "xlsx-workbook", str(workbook)],
        capture_output=True,
        text=True,
        env=dict(os.environ, PATH=f"{Path(sys.executable).parent}:{os.environ['PATH']}"),
    )
    assert result.returncode == 0, result.stdout + result.stderr
    assert "3/3 passed" in result.stdout
