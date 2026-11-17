"""The interpreter bootstrap — scripts/_interpreter.py.

These scripts are invoked four ways (the `specboot verify` verb, an agent, a
person in a terminal, CI) and only one of them can be told which interpreter to
use. Worse, the common case picks the wrong one: with a project virtualenv
activated, `python3` is the virtualenv's, and an ordinary virtualenv cannot see
the system's `uno`. So the scripts relocate themselves.
"""

from __future__ import annotations

import json
import os
import subprocess
import sys
import venv
from pathlib import Path

import pytest
from conftest import SCRIPTS

sys.path.insert(0, str(SCRIPTS))
import _interpreter  # noqa: E402


SYSTEM = "/usr/bin/python3"


def _system_has(module: str) -> bool:
    return subprocess.run([SYSTEM, "-c", f"import {module}"], capture_output=True).returncode == 0


def _openpyxl_path() -> str:
    import openpyxl

    return str(Path(openpyxl.__file__).parent.parent)


@pytest.fixture
def blind_venv(tmp_path: Path) -> Path:
    """A virtualenv that cannot see system packages — the situation in the wild."""
    env_dir = tmp_path / "blind"
    # symlinks=True on purpose: that is how a venv is normally built, and its
    # bin/python3 pointing at the system interpreter is precisely the condition
    # the candidate-deduplication regression below depends on.
    venv.create(env_dir, with_pip=False, system_site_packages=False, symlinks=True)
    return env_dir / "bin" / "python3"


# ── choosing not to move ─────────────────────────────────────────────────────


def test_an_interpreter_that_already_qualifies_is_left_alone():
    """Never relocate away from the caller's own choice when it works."""
    before = sys.executable
    _interpreter.ensure("json", "sys")   # always importable
    assert sys.executable == before      # did not exec anything


def test_requiring_nothing_is_a_no_op():
    _interpreter.ensure()


def test_a_script_needing_only_what_the_venv_has_does_not_relocate(blind_venv, tmp_path):
    """lint_refs.py needs openpyxl and not uno, so a venv carrying openpyxl is a
    perfectly good place to run it. Relocating anyway would be gratuitous."""
    # openpyxl reachable, uno not — the shape of a project venv that installed
    # its own dependencies. PYTHONPATH rather than pip so the test needs no
    # network and no writable venv.
    environment = dict(os.environ, PYTHONPATH=_openpyxl_path())
    if subprocess.run(
        [str(blind_venv), "-c", "import openpyxl"], capture_output=True, env=environment
    ).returncode:
        pytest.skip("could not make openpyxl reachable from the throwaway venv")
    assert subprocess.run(
        [str(blind_venv), "-c", "import uno"], capture_output=True, env=environment
    ).returncode != 0, "premise: this venv must not see uno"

    from fixture import build

    book = build(tmp_path / "b.xlsx")
    result = subprocess.run(
        [str(blind_venv), str(SCRIPTS / "lint_refs.py"), str(book)],
        capture_output=True,
        text=True,
        env=environment,
    )
    assert result.returncode == 0
    assert "re-running with" not in result.stderr


# ── the symlink trap (regression) ────────────────────────────────────────────


def test_the_system_interpreter_is_not_mistaken_for_the_venvs_own(blind_venv):
    """A venv's bin/python3 is normally a *symlink* to the system interpreter.

    Deduplicating candidates by realpath collapses the two and hides the only
    interpreter that can help, so the fallback silently never happens. This is
    the bug that shipped in the first draft.
    """
    if not blind_venv.is_symlink():
        pytest.skip("this platform copies the interpreter instead of symlinking it")
    assert os.path.realpath(blind_venv) == os.path.realpath(SYSTEM), (
        "premise: the venv interpreter and the system one resolve to the same file, "
        "which is what made deduplicating by realpath hide the fallback"
    )

    listing = subprocess.run(
        [
            str(blind_venv),
            "-c",
            f"import sys; sys.path.insert(0, {str(SCRIPTS)!r}); "
            "import _interpreter, json; print(json.dumps(_interpreter._candidates()))",
        ],
        capture_output=True,
        text=True,
    )
    candidates = json.loads(listing.stdout)

    assert str(blind_venv) in candidates          # the current one
    assert SYSTEM in candidates                   # and the system one, kept apart
    assert len(candidates) >= 2


# ── relocating ───────────────────────────────────────────────────────────────


def test_a_blind_venv_relocates_to_an_interpreter_that_can_do_the_work(
    blind_venv, tmp_path, run_script
):
    if not _system_has("uno"):
        pytest.skip("the system interpreter has no uno to relocate to")

    from fixture import build

    book = build(tmp_path / "book.xlsx")

    # Make the system interpreter able to satisfy both requirements, which is
    # the state of a correctly provisioned machine.
    environment = dict(os.environ, PYTHONPATH=_openpyxl_path())
    result = subprocess.run(
        [str(blind_venv), str(SCRIPTS / "recalc.py"), str(book), "--no-save"],
        capture_output=True,
        text=True,
        env=environment,
    )

    assert "re-running with" in result.stderr
    assert SYSTEM in result.stderr
    assert result.returncode == 0
    assert json.loads(result.stdout)["status"] == "clean"


def test_relocation_does_not_loop(blind_venv, tmp_path):
    """The marker must stop a second hop even if the target also falls short."""
    from fixture import build

    book = build(tmp_path / "book.xlsx")
    result = subprocess.run(
        [str(blind_venv), str(SCRIPTS / "recalc.py"), str(book)],
        capture_output=True,
        text=True,
        env=dict(os.environ, **{_interpreter.REEXEC_MARKER: "1"}),
    )
    assert result.stderr.count("re-running with") == 0
    assert result.returncode == 2


# ── giving up ────────────────────────────────────────────────────────────────


def test_when_nothing_qualifies_it_names_every_interpreter_and_runs_nothing(
    blind_venv, tmp_path
):
    """Degrading is not an option (spreadsheet-format.md §10): the run stops,
    and the report is specific enough to act on rather than a repeated
    install instruction."""
    if _system_has("openpyxl") and _system_has("uno"):
        pytest.skip("this machine's system interpreter satisfies everything")

    from fixture import build

    book = build(tmp_path / "book.xlsx")
    result = subprocess.run(
        [str(blind_venv), str(SCRIPTS / "recalc.py"), str(book)],
        capture_output=True,
        text=True,
    )

    assert result.returncode == 2
    assert "no available interpreter can import" in result.stderr
    assert str(blind_venv) in result.stderr        # names the current one
    assert SYSTEM in result.stderr                 # and the one it fell back to
    assert "<- current" in result.stderr
    assert "no workbook has been verified" in result.stderr
    assert result.stdout == ""                     # nothing ran
