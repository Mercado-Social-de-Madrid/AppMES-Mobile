#!/usr/bin/env python3
"""The fixture workbook the whole test suite is built on.

Two sheets, and every reference kind `docs/spreadsheet-format.md` §5 requires a
structural edit to preserve:

  Data sheet
    A: Item      B: Price     C: Qty
    an Excel Table `Items` over A1:C4
    a named range `PriceCol` over the same price column

  Report sheet
    B1  structured reference        =SUM(Items[Price])
    B2  fixed-bound cross-sheet     =SUM(Data.$B$2:$B$300)   <- the non-conformant form, on purpose
    B3  named range                 =SUM(PriceCol)
    B4  a business parameter cell (the VAT rate lives in B5, labelled)
    B6  a derived value referencing the parameter cell
    D1  a data validation whose source list is the table's Item column

The fixed-bound formula in B2 is deliberate: the linter must have something to
flag, and the structural tests need to observe a reference that survives only
because a real engine shifted it.
"""

from __future__ import annotations

import sys
from pathlib import Path

from openpyxl import Workbook
from openpyxl.worksheet.datavalidation import DataValidation
from openpyxl.worksheet.table import Table, TableStyleInfo
from openpyxl.workbook.defined_name import DefinedName
from openpyxl.utils import quote_sheetname, absolute_coordinate

ROWS = [
    ("Widget", 10, 3),
    ("Gadget", 20, 1),
    ("Doohickey", 30, 2),
]

# What the fixture is worth, so tests and the assertions file agree on one source.
EXPECTED = {
    "total_price": sum(r[1] for r in ROWS),          # 60
    "vat_rate": 0.21,
    "row_count": len(ROWS),
}
EXPECTED["total_with_vat"] = round(
    EXPECTED["total_price"] * (1 + EXPECTED["vat_rate"]), 10
)


def build(path: str | Path) -> Path:
    """Write the fixture workbook to `path` and return it."""
    path = Path(path)
    wb = Workbook()

    data = wb.active
    data.title = "Data"
    data.append(["Item", "Price", "Qty"])
    for row in ROWS:
        data.append(list(row))

    last_row = len(ROWS) + 1
    table = Table(displayName="Items", ref=f"A1:C{last_row}")
    table.tableStyleInfo = TableStyleInfo(
        name="TableStyleMedium2", showRowStripes=True
    )
    data.add_table(table)

    # A named range over the price column only — the accepted equivalent to a
    # structured reference (`spreadsheet-format.md` §4).
    price_ref = (
        f"{quote_sheetname(data.title)}!"
        f"{absolute_coordinate(f'B2:B{last_row}')}"
    )
    wb.defined_names.add(DefinedName("PriceCol", attr_text=price_ref))

    report = wb.create_sheet("Report")
    report["A1"] = "Total (structured)"
    report["B1"] = "=SUM(Items[Price])"
    report["A2"] = "Total (fixed bounds)"
    report["B2"] = "=SUM(Data!$B$2:$B$300)"      # non-conformant on purpose
    report["A3"] = "Total (named range)"
    report["B3"] = "=SUM(PriceCol)"
    report["A4"] = "Row count"
    report["B4"] = "=COUNTA(Items[Item])"
    report["A5"] = "VAT rate"                     # labelled business parameter
    report["B5"] = EXPECTED["vat_rate"]
    report["A6"] = "Total incl. VAT"
    report["B6"] = "=B1*(1+$B$5)"                 # derived from the parameter cell

    # A dropdown sourced from the table's Item column. openpyxl writes the range
    # form; the point of the structural test is that a real engine shifts it.
    validation = DataValidation(
        type="list",
        formula1=f"={quote_sheetname(data.title)}!$A$2:$A${last_row}",
        allow_blank=True,
        showDropDown=False,
    )
    report.add_data_validation(validation)
    validation.add(report["D1"])
    report["D1"] = ROWS[0][0]

    wb.save(path)
    return path


if __name__ == "__main__":
    out = build(sys.argv[1] if len(sys.argv) > 1 else "fixture.xlsx")
    print(out)
