#!/usr/bin/env python3
"""Run the skill's entry points under an interpreter that can do the work.

The scripts here need `uno` (the LibreOffice bridge, which exists only in the
system Python) and `openpyxl` (usually installed alongside it). They get invoked
four different ways — by `specboot verify`, by an agent, by a person in a
terminal, by CI — and only one of those can be told which interpreter to use.
Worse, the common case actively picks the wrong one: with a project virtualenv
activated, `python3` is the virtualenv's, and an ordinary virtualenv cannot see
system packages, so `uno` is missing no matter how many times `python3-uno` is
installed.

So each entry point states what it needs and, if the current interpreter cannot
provide it, this module re-executes the script under one that can. If none can,
nothing is re-executed and the failure names every interpreter tried and what
each was missing — a workbook that skipped the gate must never be reported as
verified, so degrading is not an option (`docs/spreadsheet-format.md` §10).

Import-only module; it has no CLI.
"""

from __future__ import annotations

import os
import shutil
import subprocess
import sys
from pathlib import Path

# Set on the re-executed process so a wrong guess cannot loop forever.
REEXEC_MARKER = "XLSX_WORKBOOK_REEXEC"


def _candidates() -> list[str]:
    """Interpreters worth trying, current one first, without duplicates.

    The order is deliberate: never move away from the interpreter the caller
    chose if it already works, then the one this virtualenv was built from, then
    the conventional system path.
    """
    found: list[str] = []
    seen: set[str] = set()

    def add(path: str | None) -> None:
        # Deduplicate by the path as written, NOT by realpath: a virtualenv's
        # bin/python3 is normally a symlink to the very system interpreter we
        # need to fall back to, so resolving symlinks would collapse the two
        # and hide the only candidate that can help. What differs between them
        # is sys.prefix, not the binary.
        if not path:
            return
        absolute = os.path.abspath(path)
        if absolute in seen or not os.path.exists(absolute):
            return
        seen.add(absolute)
        found.append(absolute)

    add(sys.executable)
    if sys.prefix != sys.base_prefix:  # inside a virtualenv
        for name in ("python3", "python"):
            add(str(Path(sys.base_prefix) / "bin" / name))
    add("/usr/bin/python3")
    add(shutil.which("python3"))
    return found


def _missing_for(interpreter: str, modules: tuple[str, ...]) -> list[str]:
    """Which of `modules` the given interpreter cannot import."""
    if os.path.abspath(interpreter) == os.path.abspath(sys.executable):
        missing = []
        for name in modules:
            try:
                __import__(name)
            except Exception:  # noqa: BLE001 — unimportable is unimportable
                missing.append(name)
        return missing

    check = "missing = []\n" + "".join(
        f"try:\n    __import__({name!r})\nexcept Exception:\n    missing.append({name!r})\n"
        for name in modules
    ) + "print(' '.join(missing))\n"
    try:
        result = subprocess.run(
            [interpreter, "-c", check], capture_output=True, text=True, timeout=60
        )
    except (OSError, subprocess.SubprocessError):
        return list(modules)
    if result.returncode != 0:
        return list(modules)
    return result.stdout.split()


def ensure(*modules: str) -> None:
    """Guarantee the caller runs under an interpreter that has `modules`.

    Returns normally when the current interpreter already qualifies. Otherwise
    re-executes the running script under one that does, or exits 2 with a full
    diagnosis when none qualifies.

    Call this from a script's `main()`, not at import time: importing a module
    must not replace the process.
    """
    if not modules:
        return

    tried: list[tuple[str, list[str]]] = []
    missing_here = _missing_for(sys.executable, modules)
    if not missing_here:
        return  # the caller's own interpreter qualifies; never move away from it

    for interpreter in _candidates():
        missing = _missing_for(interpreter, modules)
        tried.append((interpreter, missing))
        if missing:
            continue
        if os.environ.get(REEXEC_MARKER):
            break  # re-executed once already; a second hop would be a loop
        print(
            f"{Path(sys.argv[0]).name}: this interpreter ({sys.executable}) cannot "
            f"import {', '.join(missing_here)}; re-running with {interpreter}",
            file=sys.stderr,
        )
        os.execve(
            interpreter,
            [interpreter, *sys.argv],
            {**os.environ, REEXEC_MARKER: "1"},
        )

    # Nothing qualified. Say exactly what was tried and what each one lacked,
    # rather than repeating an install instruction that may already be done.
    print(
        f"{Path(sys.argv[0]).name}: no available interpreter can import "
        f"{', '.join(modules)}. Tried:",
        file=sys.stderr,
    )
    for interpreter, missing in tried:
        state = "missing " + ", ".join(missing) if missing else "OK"
        here = (
            "  <- current"
            if os.path.abspath(interpreter) == os.path.abspath(sys.executable)
            else ""
        )
        print(f"  {interpreter}: {state}{here}", file=sys.stderr)
    print(
        "Run scripts/preflight.py for the install routes. Nothing was run, and "
        "no workbook has been verified.",
        file=sys.stderr,
    )
    raise SystemExit(2)
