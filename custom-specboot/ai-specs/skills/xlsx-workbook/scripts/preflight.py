#!/usr/bin/env python3
"""Dependency probe for the xlsx-workbook skill.

Nothing in this skill runs before this passes. A missing recalculation engine
means the gate in `docs/spreadsheet-format.md` §2 cannot run, and a workbook
that skipped the gate must never be handed over looking finished — so a miss is
a hard, named, non-zero failure, never a degraded mode.

Usage:
    python3 preflight.py [--json]

Exit codes: 0 everything present, 1 at least one component missing.
"""

from __future__ import annotations

import argparse
import importlib.util
import json
import shutil
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import _interpreter  # noqa: E402  (path set just above)

# name -> (probe kind, probe target, what to do about it on Debian/Ubuntu)
COMPONENTS = [
    (
        "soffice",
        "binary",
        "soffice",
        "LibreOffice Calc, the formula engine behind the recalculation gate "
        "and every structural edit.",
        "sudo apt install libreoffice-calc",
    ),
    (
        "uno",
        "module",
        "uno",
        "The Python UNO bridge that drives LibreOffice headlessly.",
        "sudo apt install python3-uno   "
        "(it lands in the system Python only; a virtualenv sees it just when "
        "created with --system-site-packages: "
        "python3 -m venv --system-site-packages .venv)",
    ),
    (
        "openpyxl",
        "module",
        "openpyxl",
        "The cell-level authoring library (values, formulas, styles, tables, "
        "validations).",
        "sudo apt install python3-openpyxl   "
        "(plain `pip install openpyxl` into the system Python is refused on "
        "Debian/Ubuntu 24.04+ with `error: externally-managed-environment`, "
        "PEP 668; inside a virtualenv `pip install openpyxl` is fine)",
    ),
]


def _probe_binary(name: str) -> tuple[bool, str]:
    path = shutil.which(name)
    if not path:
        return False, ""
    try:
        out = subprocess.run(
            [path, "--version"],
            capture_output=True,
            text=True,
            timeout=60,
        )
        version = (out.stdout or out.stderr).strip().splitlines()
        return True, version[0] if version else path
    except (OSError, subprocess.SubprocessError):
        # On PATH but not runnable is a miss: we need to run it, not find it.
        return False, ""


def _base_interpreter() -> str | None:
    """The interpreter this virtualenv was built from, or None outside a venv."""
    if sys.prefix == sys.base_prefix:
        return None
    import os

    for candidate in ("python3", "python"):
        path = os.path.join(sys.base_prefix, "bin", candidate)
        if os.path.exists(path):
            return path
    return None


def _importable_by(interpreter: str, name: str) -> bool:
    try:
        result = subprocess.run(
            [interpreter, "-c", f"import {name}"],
            capture_output=True,
            timeout=60,
        )
    except (OSError, subprocess.SubprocessError):
        return False
    return result.returncode == 0


def _probe_module(name: str) -> tuple[bool, str]:
    try:
        spec = importlib.util.find_spec(name)
    except (ImportError, ValueError):
        return False, ""
    if spec is None:
        return False, ""
    try:
        module = importlib.import_module(name)
    except Exception:  # a findable-but-unimportable module is still a miss
        return False, ""
    return True, str(getattr(module, "__version__", "") or getattr(module, "__file__", ""))


def check() -> dict:
    found, elsewhere, missing = [], [], []
    base = _base_interpreter()
    for name, kind, target, why, install in COMPONENTS:
        ok, detail = _probe_binary(target) if kind == "binary" else _probe_module(target)
        entry = {"component": name, "detail": detail}
        if ok:
            found.append(entry)
            continue

        # A miss here is usually not a miss on this machine: the package is
        # installed system-wide and this interpreter simply cannot see it. The
        # other scripts relocate themselves in exactly that case, so reporting
        # it as a failure would contradict what is about to happen. Ask the
        # same candidates `_interpreter` will, so the two never disagree.
        reachable = next(
            (
                candidate
                for candidate in _interpreter._candidates()
                if candidate != sys.executable and _importable_by(candidate, target)
            ),
            None,
        ) if kind == "module" else None

        if reachable:
            entry.update(
                {
                    "why_needed": why,
                    "available_to": reachable,
                    "note": (
                        f"not importable here, but available to {reachable}. "
                        "recalc.py, structural.py and ingest.py re-execute "
                        "themselves there automatically, so this does not block "
                        "anything. Only preflight stays where you called it, "
                        "because its job is to describe this interpreter."
                    ),
                }
            )
            elsewhere.append(entry)
            continue

        entry.update({"why_needed": why, "install": install})
        missing.append(entry)

    if missing:
        status = "missing_dependencies"      # unavailable on this machine at all
    elif elsewhere:
        status = "ok_after_relocation"       # usable: the scripts will move themselves
    else:
        status = "ok"                        # usable right here

    return {
        "status": status,
        "python": sys.version.split()[0],
        # Which interpreter this ran under is half the diagnosis when a project
        # has a virtualenv: `specboot verify` invokes the verifiers as
        # `python3 <script>`, so what matters is the `python3` on PATH, not the
        # project's venv — and a venv without --system-site-packages cannot see
        # the UNO bridge no matter what is pip-installed into it.
        "executable": sys.executable,
        "in_virtualenv": base is not None,
        "base_interpreter": base,
        "found": found,
        "elsewhere": elsewhere,
        "missing": missing,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--json", action="store_true", help="machine-readable report")
    args = parser.parse_args()

    report = check()

    if args.json:
        print(json.dumps(report, indent=2))
    else:
        venv_note = (
            f"  [virtualenv; system interpreter is {report['base_interpreter']}]"
            if report["in_virtualenv"]
            else ""
        )
        print(
            f"interpreter  {report['executable']}  "
            f"(Python {report['python']}){venv_note}"
        )
        for entry in report["found"]:
            print(f"OK        {entry['component']}  {entry['detail']}")
        for entry in report["elsewhere"]:
            print(
                f"ELSEWHERE {entry['component']}  -> available to "
                f"{entry['available_to']}"
            )
        for entry in report["missing"]:
            print(f"MISSING  {entry['component']}", file=sys.stderr)
            print(f"           needed for: {entry['why_needed']}", file=sys.stderr)
            print(f"           install:    {entry['install']}", file=sys.stderr)
        if report["status"] == "missing_dependencies":
            names = ", ".join(e["component"] for e in report["missing"])
            print(
                f"\npreflight FAILED — missing: {names}. No workbook can be "
                "reported as verified without these.",
                file=sys.stderr,
            )
        elif report["status"] == "ok_after_relocation":
            names = ", ".join(e["component"] for e in report["elsewhere"])
            targets = sorted({e["available_to"] for e in report["elsewhere"]})
            print(
                f"\npreflight OK — the skill will work on this machine. "
                f"{names} is not importable from this interpreter, so "
                f"recalc.py, structural.py and ingest.py will re-execute "
                f"themselves with {', '.join(targets)} and say so. Nothing to "
                "install and nothing to fix."
            )
        else:
            print("\npreflight OK — all components present.")

    # Three outcomes, kept apart the way the recalculation gate keeps its own:
    # usable here, usable once the scripts relocate, and not usable anywhere.
    # Only the last is a failure — answering "will the skill work on this
    # machine?" with a non-zero exit when it plainly will is what sent someone
    # chasing a problem that did not exist.
    return 1 if report["status"] == "missing_dependencies" else 0


if __name__ == "__main__":
    sys.exit(main())
