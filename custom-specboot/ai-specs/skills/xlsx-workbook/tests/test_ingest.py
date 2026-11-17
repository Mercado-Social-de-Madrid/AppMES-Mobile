"""Tabular ingestion — spreadsheet-format.md §3, design Decision 8."""

from __future__ import annotations

import json
from datetime import datetime
from pathlib import Path

import pytest
from conftest import needs_libreoffice
from openpyxl import load_workbook

SALES_CSV = """Item,Price,Qty,OrderDate,Note
Widget,10,3,2026-01-15,first
Gadget,20,1,2026-02-20,second
Doohickey,30,2,2026-03-25,third
"""

# `03/04/2026` is 3 April day-first and 4 March month-first. Both readings
# account for every value, and they disagree — which is exactly the case the
# convention says must be reported rather than resolved.
AMBIGUOUS_CSV = """Item,WhenExactly
Widget,01/02/2026
Gadget,03/04/2026
Doohickey,05/06/2026
"""

# `Total` is precomputed in the source: Price * Qty in every row.
DERIVED_CSV = """Item,Price,Qty,Total
Widget,10,3,30
Gadget,20,1,20
Doohickey,30,2,60
"""


@pytest.fixture
def csv_file(tmp_path: Path):
    def _write(content: str, name: str = "source.csv") -> Path:
        path = tmp_path / name
        path.write_text(content, encoding="utf-8")
        return path

    return _write


@needs_libreoffice
def test_a_csv_becomes_a_table_with_a_header_row_and_typed_columns(
    csv_file, tmp_path, run_script
):
    source = csv_file(SALES_CSV)
    workbook = tmp_path / "sales.xlsx"

    result = run_script("ingest.py", source, workbook, "--table", "Sales")
    report = json.loads(result.stdout)

    assert result.returncode == 0
    assert report["rows"] == 3

    book = load_workbook(workbook)
    sheet = book["Data"]

    tables = {t.displayName: t for t in sheet._tables.values()}
    assert "Sales" in tables
    assert tables["Sales"].ref == "A1:E4"
    assert [c.name for c in tables["Sales"].tableColumns] == [
        "Item", "Price", "Qty", "OrderDate", "Note",
    ]

    # A real header row, not a first data row.
    assert [c.value for c in sheet[1]] == ["Item", "Price", "Qty", "OrderDate", "Note"]

    # Typed, not all-text.
    assert sheet["B2"].value == 10 and isinstance(sheet["B2"].value, int)
    assert sheet["C2"].value == 3
    assert isinstance(sheet["D2"].value, datetime)
    assert sheet["D2"].value.date().isoformat() == "2026-01-15"
    assert sheet["E2"].value == "first"

    types = {c["name"]: c["type"] for c in report["columns"]}
    assert types == {
        "Item": "text", "Price": "integer", "Qty": "integer",
        "OrderDate": "date", "Note": "text",
    }


@needs_libreoffice
def test_an_ingested_workbook_passes_the_recalculation_gate(csv_file, tmp_path, run_script):
    source = csv_file(SALES_CSV)
    workbook = tmp_path / "sales.xlsx"
    result = run_script("ingest.py", source, workbook)

    assert result.returncode == 0
    assert json.loads(result.stdout)["gate"]["status"] == "clean"
    # And independently, run against the file on disk.
    assert json.loads(run_script("recalc.py", workbook).stdout)["status"] == "clean"


@needs_libreoffice
def test_the_gate_is_not_optional_on_the_ingestion_path(csv_file, tmp_path, run_script):
    """Decision 8: ingestion is an entry point, not a second engine — there is
    no parallel, laxer path to a deliverable."""
    source = csv_file(SALES_CSV)

    gated = json.loads(run_script("ingest.py", source, tmp_path / "a.xlsx").stdout)
    assert gated["gate"]["status"] == "clean"

    skipped = json.loads(
        run_script("ingest.py", source, tmp_path / "b.xlsx", "--no-gate").stdout
    )
    assert skipped["gate"]["status"] == "skipped"
    assert "not a deliverable" in skipped["gate"]["note"]


@needs_libreoffice
def test_the_gate_alone_is_not_reported_as_verified(csv_file, tmp_path, run_script):
    """§7 again: a clean recalculation with no assertions is not verification,
    and the status must not claim it is."""
    source = csv_file(SALES_CSV)
    report = json.loads(run_script("ingest.py", source, tmp_path / "a.xlsx").stdout)

    assert report["gate"]["status"] == "clean"
    assert report["status"] == "ingested_gate_clean_no_assertions"
    assert "NOT verified" in report["next"]


@needs_libreoffice
def test_assertions_run_in_the_same_command_when_a_sidecar_exists(
    csv_file, tmp_path, run_script
):
    source = csv_file(SALES_CSV)
    workbook = tmp_path / "sales.xlsx"
    (tmp_path / "sales.assertions.json").write_text(
        json.dumps({"Data!B2": 10, "Data!A4": "Doohickey"})
    )

    result = run_script("ingest.py", source, workbook)
    report = json.loads(result.stdout)

    assert result.returncode == 0
    assert report["status"] == "ingested_and_verified"
    assert report["assertions"]["status"] == "verified"
    assert report["assertions"]["passed"] == 2


# ── the type guardrail ───────────────────────────────────────────────────────


def test_an_ambiguous_column_is_preserved_as_text_and_both_readings_named(
    csv_file, tmp_path, run_script
):
    source = csv_file(AMBIGUOUS_CSV)
    workbook = tmp_path / "ambiguous.xlsx"
    result = run_script("ingest.py", source, workbook, "--no-gate")
    report = json.loads(result.stdout)

    ambiguous = {entry["column"]: entry for entry in report["ambiguous_columns"]}
    assert "WhenExactly" in ambiguous

    readings = " ".join(ambiguous["WhenExactly"]["readings"]).lower()
    assert "day-first" in readings
    assert "month-first" in readings
    assert "no reading was chosen" in ambiguous["WhenExactly"]["resolution"]

    # No coercion happened: the source text is what is in the cell.
    sheet = load_workbook(workbook)["Data"]
    assert sheet["B2"].value == "01/02/2026"
    assert isinstance(sheet["B2"].value, str)
    assert not isinstance(sheet["B2"].value, datetime)

    # And it is said out loud, not only left in the JSON.
    assert "AMBIGUOUS" in result.stderr
    assert "WhenExactly" in result.stderr


def test_an_unambiguous_date_column_is_typed_not_left_as_text(csv_file, tmp_path, run_script):
    """The guardrail must not be so conservative that nothing is ever typed."""
    source = csv_file("Item,When\nWidget,2026-01-15\nGadget,2026-02-20\n")
    workbook = tmp_path / "iso.xlsx"
    report = json.loads(run_script("ingest.py", source, workbook, "--no-gate").stdout)

    assert report["ambiguous_columns"] == []
    assert isinstance(load_workbook(workbook)["Data"]["B2"].value, datetime)


def test_two_date_formats_that_always_agree_are_one_reading_not_an_ambiguity(
    csv_file, tmp_path, run_script
):
    """`07/07/2026` parses day-first and month-first — to the same date. That is
    not a disagreement, and flagging it would be noise."""
    source = csv_file("Item,When\nWidget,07/07/2026\nGadget,08/08/2026\n")
    report = json.loads(
        run_script("ingest.py", source, tmp_path / "same.xlsx", "--no-gate").stdout
    )
    assert report["ambiguous_columns"] == []


def test_a_mixed_column_falls_back_to_text_without_claiming_a_reading(
    csv_file, tmp_path, run_script
):
    source = csv_file("Item,Mixed\nWidget,10\nGadget,not a number\n")
    report = json.loads(
        run_script("ingest.py", source, tmp_path / "mixed.xlsx", "--no-gate").stdout
    )
    types = {c["name"]: c["type"] for c in report["columns"]}
    assert types["Mixed"] == "text"
    assert report["ambiguous_columns"] == []


# ── the formula guardrail ────────────────────────────────────────────────────


@needs_libreoffice
def test_a_precomputed_total_is_not_frozen_as_values(csv_file, tmp_path, run_script):
    """The source carries a Total the workbook is supposed to compute. Declared
    as a formula, it must recalculate when its inputs change — which is the
    whole difference between a model and a screenshot of one."""
    source = csv_file(DERIVED_CSV)
    workbook = tmp_path / "derived.xlsx"

    result = run_script(
        "ingest.py", source, workbook,
        "--table", "Sales", "--formula", "Total=[@Price]*[@Qty]",
    )
    assert result.returncode == 0

    formulas = load_workbook(workbook)["Data"]
    values = load_workbook(workbook, data_only=True)["Data"]

    # It is a formula over the table, not the number the CSV carried.
    assert formulas["D2"].value == "=Sales[[#This Row],[Price]]*Sales[[#This Row],[Qty]]"
    assert values["D2"].value == 30

    # Change an input, and the total follows.
    book = load_workbook(workbook)
    book["Data"]["C2"] = 10                     # Qty 3 -> 10
    book.save(workbook)
    assert run_script("recalc.py", workbook).returncode == 0
    assert load_workbook(workbook, data_only=True)["Data"]["D2"].value == 100


def test_a_column_that_looks_computed_is_reported_when_it_is_not_declared(
    csv_file, tmp_path, run_script
):
    source = csv_file(DERIVED_CSV)
    result = run_script("ingest.py", source, tmp_path / "frozen.xlsx", "--no-gate")
    report = json.loads(result.stdout)

    derived = {entry["column"]: entry for entry in report["possibly_derived_columns"]}
    assert "Total" in derived
    assert derived["Total"]["matches"] == "Price * Qty"
    assert "--formula 'Total=[@Price]*[@Qty]'" in derived["Total"]["note"]
    assert "DERIVED?" in result.stderr


def test_declaring_the_column_silences_the_advisory(csv_file, tmp_path, run_script):
    source = csv_file(DERIVED_CSV)
    report = json.loads(
        run_script(
            "ingest.py", source, tmp_path / "declared.xlsx", "--no-gate",
            "--table", "Sales", "--formula", "Total=[@Price]*[@Qty]",
        ).stdout
    )
    assert report["possibly_derived_columns"] == []


def test_the_this_row_shorthand_is_expanded_to_the_portable_form(
    csv_file, tmp_path, run_script
):
    """`[@Price]` is Excel-only and errors in LibreOffice; the long form works
    in both, so shipping the shorthand would make the file's correctness depend
    on which application opens it."""
    source = csv_file(DERIVED_CSV)
    workbook = tmp_path / "portable.xlsx"
    run_script(
        "ingest.py", source, workbook, "--no-gate",
        "--table", "Sales", "--formula", "Total=[@Price]*[@Qty]",
    )
    written = load_workbook(workbook)["Data"]["D2"].value
    assert "[@" not in written
    assert written == "=Sales[[#This Row],[Price]]*Sales[[#This Row],[Qty]]"


def test_a_formula_naming_an_unknown_column_is_refused(csv_file, tmp_path, run_script):
    source = csv_file(DERIVED_CSV)
    result = run_script(
        "ingest.py", source, tmp_path / "bad.xlsx", "--no-gate",
        "--formula", "Total=[@Nope]*[@Qty]",
    )
    assert result.returncode == 2
    assert "Nope" in json.loads(result.stdout)["reason"]


# ── reading the source ───────────────────────────────────────────────────────


def test_a_tab_delimited_file_is_detected(tmp_path, run_script):
    source = tmp_path / "data.tsv"
    source.write_text("Name\tAmount\nAlpha\t5\nBeta\t7\n", encoding="utf-8")
    report = json.loads(
        run_script("ingest.py", source, tmp_path / "tsv.xlsx", "--no-gate").stdout
    )
    assert report["delimiter"] == "\\t"
    assert report["rows"] == 2


def test_a_semicolon_delimited_non_utf8_file_is_detected(tmp_path, run_script):
    source = tmp_path / "latin.csv"
    source.write_bytes("Nombre;Precio\nCaf\xe9;3\nT\xe9;2\n".encode("cp1252"))
    report = json.loads(
        run_script("ingest.py", source, tmp_path / "latin.xlsx", "--no-gate").stdout
    )
    assert report["delimiter"] == ";"
    assert report["encoding"] in ("cp1252", "latin-1")
    assert load_workbook(tmp_path / "latin.xlsx")["Data"]["A2"].value == "Café"


def test_detection_can_be_overridden(tmp_path, run_script):
    source = tmp_path / "pipe.csv"
    source.write_text("a|b\n1|2\n", encoding="utf-8")
    report = json.loads(
        run_script(
            "ingest.py", source, tmp_path / "pipe.xlsx", "--no-gate",
            "--delimiter", "|", "--encoding", "utf-8",
        ).stdout
    )
    assert report["delimiter"] == "|"
    assert report["encoding"] == "utf-8"


def test_duplicate_and_empty_headers_are_made_valid_and_reported(tmp_path, run_script):
    """A table cannot carry two columns of the same name; the fix is stated
    rather than applied silently."""
    source = tmp_path / "dupes.csv"
    source.write_text("Item,Item,\nA,B,C\n", encoding="utf-8")
    report = json.loads(
        run_script("ingest.py", source, tmp_path / "dupes.xlsx", "--no-gate").stdout
    )
    names = [c["name"] for c in report["columns"]]
    assert names == ["Item", "Item_2", "Column3"]
    assert len(report["header_notes"]) == 2


def test_an_empty_source_is_refused(tmp_path, run_script):
    source = tmp_path / "empty.csv"
    source.write_text("", encoding="utf-8")
    result = run_script("ingest.py", source, tmp_path / "empty.xlsx", "--no-gate")
    assert result.returncode == 2
    assert json.loads(result.stdout)["status"] == "could_not_ingest"
