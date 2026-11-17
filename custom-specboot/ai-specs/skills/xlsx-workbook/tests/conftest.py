"""Shared fixtures for the xlsx-workbook tests.

Every test works on a copy in a temporary directory: the suite must never leave
a workbook, a snapshot or an assertions sidecar behind in the repository.
"""

from __future__ import annotations

import shutil
import subprocess
import sys
from pathlib import Path

import pytest

SKILL_DIR = Path(__file__).resolve().parent.parent
SCRIPTS = SKILL_DIR / "scripts"

sys.path.insert(0, str(SCRIPTS))
sys.path.insert(0, str(SKILL_DIR / "tests"))


def _soffice_available() -> bool:
    return shutil.which("soffice") is not None


def _uno_available() -> bool:
    try:
        import uno  # noqa: F401
    except ImportError:
        return False
    return True


# The integration tests need a real LibreOffice. Skipping is honest when it is
# absent; passing would not be.
needs_libreoffice = pytest.mark.skipif(
    not (_soffice_available() and _uno_available()),
    reason="needs LibreOffice and python3-uno (run scripts/preflight.py)",
)


@pytest.fixture
def workbook(tmp_path: Path) -> Path:
    """A fresh fixture workbook in a temporary directory."""
    from fixture import build

    return build(tmp_path / "book.xlsx")


@pytest.fixture
def run_script(tmp_path: Path):
    """Run one of the skill's scripts as a subprocess and return the result.

    Subprocess rather than an import, deliberately: the exit code is part of
    each script's contract — the whole point of the gate is that a caller can
    tell "clean" from "never ran" — and only a real process exercises it.
    """

    def _run(script: str, *args: str) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, str(SCRIPTS / script), *[str(a) for a in args]],
            capture_output=True,
            text=True,
        )

    return _run
