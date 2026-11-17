"""Structural integrity against real LibreOffice — spreadsheet-format.md §5.

These are integration tests on purpose. The requirement they cover is that all
four reference kinds shift with the data, and that is a property of the engine,
not of this code: nothing short of running LibreOffice proves it, and a
LibreOffice upgrade is exactly the thing that could take it away.
"""

from __future__ import annotations

import filecmp
import json
from pathlib import Path

import pytest
from conftest import needs_libreoffice
from openpyxl import load_workbook

pytestmark = needs_libreoffice


def _read(path: Path):
    """Formulas, cached values, table extents, named ranges and validations."""
    formulas = load_workbook(path, data_only=False)
    values = load_workbook(path, data_only=True)
    tables = {
        table.displayName: table.ref
        for sheet in formulas.worksheets
        for table in sheet._tables.values()
    }
    names = {key: value.value for key, value in formulas.defined_names.items()}
    validations = [
        (str(v.sqref), v.formula1)
        for v in formulas["Report"].data_validations.dataValidation
    ]
    return formulas, values, tables, names, validations


def _normalise(reference: str) -> str:
    """`'Data'!$C$2:$C$4` and `Data!$C$2:$C$4` are the same reference."""
    return reference.replace("'", "").lstrip("=")


# ── insertion at an intermediate position ────────────────────────────────────


def test_intermediate_column_insertion_keeps_all_four_reference_kinds(
    workbook: Path, run_script
):
    """R2's core scenario: insert between the columns, break nothing."""
    before_formulas, before_values, before_tables, _, _ = _read(workbook)
    assert before_tables["Items"] == "A1:C4"
    assert before_values["Report"]["B1"].value is None  # no cached values yet

    result = run_script("structural.py", workbook, "insert-cols", "Data", "B", "1")
    report = json.loads(result.stdout)
    assert result.returncode == 0, result.stderr
    assert report["status"] == "ok"
    assert report["total_error_cells"] == 0

    formulas, values, tables, names, validations = _read(workbook)

    # 1. the cross-sheet formula with fixed bounds followed the column
    assert _normalise(formulas["Report"]["B2"].value) == "SUM(Data!$C$2:$C$300)"
    # 2. the named range followed it too
    assert _normalise(names["PriceCol"]) == "Data!$C$2:$C$4"
    # 3. the table absorbed the new column
    assert tables["Items"] == "A1:D4"
    # 4. every one of them still evaluates to the same number as before
    assert values["Report"]["B1"].value == 60   # structured reference
    assert values["Report"]["B2"].value == 60   # fixed-bound cross-sheet
    assert values["Report"]["B3"].value == 60   # named range
    assert values["Report"]["B4"].value == 3    # row count over the table


def test_insertion_before_the_validation_source_shifts_the_validation(
    workbook: Path, run_script
):
    """The insertion has to happen BEFORE the validation's source column, or the
    shift is never exercised: inserting after it leaves the range untouched and
    the test passes without proving anything."""
    _, _, _, _, before = _read(workbook)
    assert _normalise(before[0][1]) == "Data!$A$2:$A$4"

    result = run_script("structural.py", workbook, "insert-cols", "Data", "A", "1")
    assert result.returncode == 0, result.stderr

    formulas, values, tables, names, validations = _read(workbook)

    assert _normalise(validations[0][1]) == "Data!$B$2:$B$4"   # shifted A -> B
    assert tables["Items"] == "B1:D4"                          # whole table moved
    assert _normalise(names["PriceCol"]) == "Data!$C$2:$C$4"
    assert _normalise(formulas["Report"]["B2"].value) == "SUM(Data!$C$2:$C$300)"
    assert values["Report"]["B1"].value == 60

    # The validation still points at the item names, not at the blank column.
    items = load_workbook(workbook, data_only=True)["Data"]
    assert [items[f"B{r}"].value for r in (2, 3, 4)] == ["Widget", "Gadget", "Doohickey"]


def test_row_deletion_inside_a_named_range_keeps_it_covering_the_data(
    workbook: Path, run_script
):
    result = run_script("structural.py", workbook, "delete-rows", "Data", "3", "1")
    assert result.returncode == 0, result.stderr

    formulas, values, tables, names, validations = _read(workbook)

    assert _normalise(names["PriceCol"]) == "Data!$B$2:$B$3"  # shrank with the data
    assert tables["Items"] == "A1:C3"
    assert _normalise(validations[0][1]) == "Data!$A$2:$A$3"
    # Gadget (20) is gone: 10 + 30.
    assert values["Report"]["B1"].value == 40
    assert values["Report"]["B3"].value == 40   # the named range agrees
    assert values["Report"]["B4"].value == 2
    # And no formula referencing any of it is in error.
    assert json.loads(run_script("recalc.py", workbook).stdout)["status"] == "clean"


def test_row_insertion_inside_the_table_extends_every_reference(workbook: Path, run_script):
    result = run_script("structural.py", workbook, "insert-rows", "Data", "3", "1")
    assert result.returncode == 0, result.stderr

    _, _, tables, names, validations = _read(workbook)
    assert tables["Items"] == "A1:C5"
    assert _normalise(names["PriceCol"]) == "Data!$B$2:$B$5"
    assert _normalise(validations[0][1]) == "Data!$A$2:$A$5"


# ── positional robustness (acceptance criterion 3) ───────────────────────────


def test_growing_the_table_needs_no_edit_to_its_consumers(workbook: Path, run_script):
    """Columns and rows are added to the referenced table; the formulas on the
    other sheet are not touched and still return the right numbers."""
    before = load_workbook(workbook)["Report"]
    original = {c: before[c].value for c in ("B1", "B3", "B4")}

    # A column in the middle of the table, then a row inside its extent.
    assert run_script("structural.py", workbook, "insert-cols", "Data", "C", "1").returncode == 0
    assert run_script("structural.py", workbook, "insert-rows", "Data", "3", "1").returncode == 0

    # Fill the new row with real data through the SAME reference forms.
    book = load_workbook(workbook)
    data = book["Data"]
    data["A3"] = "Thingummy"
    data["B3"] = 40
    data["E3"] = 5
    book.save(workbook)

    assert json.loads(run_script("recalc.py", workbook).stdout)["status"] == "clean"

    after_formulas = load_workbook(workbook)["Report"]
    after_values = load_workbook(workbook, data_only=True)["Report"]

    # Not one of the consuming formulas needed an edit...
    assert after_formulas["B1"].value == original["B1"]
    assert after_formulas["B3"].value == original["B3"]
    assert after_formulas["B4"].value == original["B4"]
    # ...and they address the grown data.
    assert after_values["B1"].value == 100   # 10 + 40 + 20 + 30
    assert after_values["B3"].value == 100
    assert after_values["B4"].value == 4


def test_appending_to_the_source_list_grows_the_dropdown_range(workbook: Path, run_script):
    """A grown source list is fully offered, with no truncated or orphaned range."""
    assert run_script("structural.py", workbook, "insert-rows", "Data", "4", "1").returncode == 0

    book = load_workbook(workbook)
    book["Data"]["A4"] = "Whatsit"
    book["Data"]["B4"] = 40
    book.save(workbook)

    _, _, tables, _, validations = _read(workbook)
    assert _normalise(validations[0][1]) == "Data!$A$2:$A$5"   # covers the new entry
    assert tables["Items"] == "A1:C5"


# ── reversibility (spreadsheet-format.md §6) ─────────────────────────────────


def test_the_snapshot_is_reported_and_restores_the_workbook_byte_for_byte(
    workbook: Path, run_script
):
    original = workbook.with_name("original.xlsx")
    original.write_bytes(workbook.read_bytes())

    result = run_script("structural.py", workbook, "insert-cols", "Data", "B", "1")
    report = json.loads(result.stdout)
    assert result.returncode == 0, result.stderr

    snapshot = Path(report["snapshot"])
    assert snapshot.is_file()
    assert str(snapshot) in result.stderr          # the path back is stated explicitly
    assert ".bak" in snapshot.name
    assert snapshot.parent == workbook.parent      # beside the workbook

    # The edit really changed the file...
    assert not filecmp.cmp(workbook, original, shallow=False)
    # ...and the snapshot is the pre-edit workbook, byte for byte.
    assert filecmp.cmp(snapshot, original, shallow=False)

    # Recovery is a copy back.
    workbook.write_bytes(snapshot.read_bytes())
    assert filecmp.cmp(workbook, original, shallow=False)


def test_a_snapshot_is_taken_even_when_the_edit_is_rejected(workbook: Path, run_script):
    """Deleting the column the formulas depend on produces #REF!; the edit must
    be refused, the file left alone, and the snapshot still pointed at."""
    before = workbook.read_bytes()

    result = run_script("structural.py", workbook, "delete-cols", "Data", "A", "3")
    report = json.loads(result.stdout)

    assert result.returncode == 1
    assert report["status"] == "rejected_recalculation_not_clean"
    assert report["total_error_cells"] > 0
    assert Path(report["snapshot"]).is_file()
    assert report["snapshot"] in report["reason"]
    assert workbook.read_bytes() == before          # nothing was written


def test_two_snapshots_in_the_same_second_do_not_collide(workbook: Path):
    import structural

    first = structural.snapshot(workbook)
    second = structural.snapshot(workbook)
    assert first != second
    assert first.is_file() and second.is_file()


# ── argument handling ────────────────────────────────────────────────────────


@pytest.mark.parametrize(
    "raw,expected", [("1", 0), ("7", 6), ("A", 0), ("B", 1), ("z", 25), ("AA", 26)]
)
def test_index_accepts_row_numbers_and_column_letters(raw, expected):
    import structural

    assert structural.parse_index(raw) == expected


def test_an_unknown_sheet_is_reported_not_guessed(workbook: Path, run_script):
    result = run_script("structural.py", workbook, "insert-cols", "Nope", "A", "1")
    report = json.loads(result.stdout)
    assert result.returncode == 2
    assert "Nope" in report["reason"]
    assert "Data" in report["reason"]   # says what the sheets actually are


# ── appending at the end of a list ───────────────────────────────────────────
#
# These cover the case the earlier tests missed: they all inserted *inside* the
# table's extent, which works, and so gave no signal about the far more common
# operation of adding an entry at the bottom.


def test_writing_past_the_table_extent_does_not_grow_anything(workbook: Path, run_script):
    """The failure `append-rows` exists to prevent, pinned down so it cannot
    quietly come back: a row written below the table is outside it."""
    book = load_workbook(workbook)
    book["Data"]["A5"] = "Whatsit"
    book["Data"]["B5"] = 40
    book.save(workbook)
    assert run_script("recalc.py", workbook).returncode == 0

    _, values, tables, names, validations = _read(workbook)

    assert tables["Items"] == "A1:C4"                          # did NOT grow
    assert _normalise(names["PriceCol"]) == "Data!$B$2:$B$4"   # did NOT grow
    assert _normalise(validations[0][1]) == "Data!$A$2:$A$4"   # did NOT grow
    assert values["Report"]["B1"].value == 60                  # missed the new row
    assert values["Report"]["B3"].value == 60


def test_append_rows_grows_the_table_the_named_range_and_the_validation(
    workbook: Path, run_script
):
    """Acceptance: a grown source list is fully offered, and the formulas that
    read it address the appended entry with no edit."""
    result = run_script("structural.py", workbook, "append-rows", "Data", "1")
    report = json.loads(result.stdout)
    assert result.returncode == 0, result.stderr
    assert report["first_appended_row"] == 5

    book = load_workbook(workbook)
    book["Data"]["A5"] = "Whatsit"
    book["Data"]["B5"] = 40
    book["Data"]["C5"] = 1
    book.save(workbook)
    assert run_script("recalc.py", workbook).returncode == 0

    formulas, values, tables, names, validations = _read(workbook)

    assert tables["Items"] == "A1:C5"
    assert _normalise(names["PriceCol"]) == "Data!$B$2:$B$5"
    assert _normalise(validations[0][1]) == "Data!$A$2:$A$5"

    # The existing rows kept their order — the appended row is at the bottom.
    assert [book["Data"].cell(r, 1).value for r in (2, 3, 4, 5)] == [
        "Widget", "Gadget", "Doohickey", "Whatsit",
    ]

    # Not one consuming formula was touched, and all of them see the new entry.
    assert formulas["Report"]["B1"].value == "=SUM(Items[Price])"
    assert values["Report"]["B1"].value == 100   # 10 + 20 + 30 + 40
    assert values["Report"]["B3"].value == 100   # via the named range
    assert values["Report"]["B4"].value == 4


def test_append_rows_can_add_several_at_once(workbook: Path, run_script):
    assert run_script("structural.py", workbook, "append-rows", "Data", "3").returncode == 0
    _, _, tables, names, validations = _read(workbook)
    assert tables["Items"] == "A1:C7"
    assert _normalise(names["PriceCol"]) == "Data!$B$2:$B$7"
    assert _normalise(validations[0][1]) == "Data!$A$2:$A$7"


# ── moving rows and columns ──────────────────────────────────────────────────
#
# R2 names inserting, deleting *and moving*; move is the third one.


def test_moving_a_row_preserves_every_reference(workbook: Path, run_script):
    result = run_script("structural.py", workbook, "move-rows", "Data", "2", "1", "4")
    assert result.returncode == 0, result.stderr

    formulas, values, tables, names, validations = _read(workbook)

    # Positions are pre-move and `to` inserts before, so Widget lands at row 3.
    assert [formulas["Data"].cell(r, 1).value for r in (2, 3, 4)] == [
        "Gadget", "Widget", "Doohickey",
    ]
    assert tables["Items"] == "A1:C4"
    assert _normalise(names["PriceCol"]) == "Data!$B$2:$B$4"
    assert _normalise(validations[0][1]) == "Data!$A$2:$A$4"
    assert values["Report"]["B1"].value == 60
    assert values["Report"]["B2"].value == 60
    assert values["Report"]["B3"].value == 60


def test_moving_a_column_preserves_every_reference(workbook: Path, run_script):
    """Qty moves out of the middle to the front; the table's extent follows the
    columns that remain contiguous, and every formula still reads its own data."""
    result = run_script("structural.py", workbook, "move-cols", "Data", "C", "1", "A")
    assert result.returncode == 0, result.stderr

    formulas, values, tables, names, validations = _read(workbook)

    assert [formulas["Data"].cell(1, c).value for c in (1, 2, 3)] == ["Qty", "Item", "Price"]
    assert _normalise(names["PriceCol"]) == "Data!$C$2:$C$4"
    assert _normalise(validations[0][1]) == "Data!$B$2:$B$4"
    assert values["Report"]["B1"].value == 60
    assert values["Report"]["B2"].value == 60
    assert values["Report"]["B3"].value == 60
    assert values["Report"]["B4"].value == 3


def test_a_move_needs_a_source_a_count_and_a_destination(workbook: Path, run_script):
    assert run_script("structural.py", workbook, "move-rows", "Data", "2").returncode == 2
    assert run_script("structural.py", workbook, "move-rows", "Data", "2", "1", "2").returncode == 2


# ── pre-existing errors ──────────────────────────────────────────────────────


def test_a_workbook_that_is_already_broken_can_still_be_edited(workbook: Path, run_script):
    """Judging the edit by the absolute error count would make every structural
    fix impossible on exactly the files that need one, and would blame the edit
    for damage it did not do."""
    book = load_workbook(workbook)
    book["Report"]["B20"] = "=1/0"          # broken before anyone touches the shape
    book.save(workbook)

    result = run_script("structural.py", workbook, "insert-cols", "Data", "B", "1")
    report = json.loads(result.stdout)

    assert result.returncode == 0, result.stderr
    assert report["status"] == "ok"
    assert report["pre_existing_error_cells"] == ["Report!B20"]
    assert report["total_introduced_error_cells"] == 0
    assert report["total_error_cells"] == 1          # still there, not hidden
    assert "already had 1 error cell" in report["note"]
    assert "does not pass the gate" in report["note"]

    # The edit really was applied, and the pre-existing error still fails the gate.
    _, _, _, names, _ = _read(workbook)
    assert _normalise(names["PriceCol"]) == "Data!$C$2:$C$4"
    assert json.loads(run_script("recalc.py", workbook).stdout)["status"] == "errors_found"


def test_an_edit_that_introduces_an_error_is_still_rejected_on_a_broken_workbook(
    workbook: Path, run_script
):
    """Baselining must not become a way to smuggle new damage in behind old."""
    book = load_workbook(workbook)
    book["Report"]["B20"] = "=1/0"
    book.save(workbook)

    result = run_script("structural.py", workbook, "delete-cols", "Data", "A", "3")
    report = json.loads(result.stdout)

    assert result.returncode == 1
    assert report["status"] == "rejected_recalculation_not_clean"
    assert report["total_introduced_error_cells"] > 0
    assert "Report!B20" not in json.dumps(report["introduced_errors"])
