"""Dependency detection — spreadsheet-format.md §10."""

from __future__ import annotations

import json
import os
import subprocess
import sys
from pathlib import Path

import pytest
from conftest import SCRIPTS


def _run(environment=None, *args):
    return subprocess.run(
        [sys.executable, str(SCRIPTS / "preflight.py"), *args],
        capture_output=True,
        text=True,
        env=environment,
    )


def test_a_complete_environment_passes():
    result = _run(None, "--json")
    report = json.loads(result.stdout)
    if report["missing"]:
        pytest.skip(f"environment is incomplete: {[m['component'] for m in report['missing']]}")
    assert result.returncode == 0
    assert report["status"] == "ok"


def test_a_missing_binary_stops_the_run_with_the_component_named(tmp_path):
    """With soffice unreachable, preflight must name it, say how to install it,
    and exit non-zero — not degrade into a run that produces an unverified
    workbook."""
    empty_bin = tmp_path / "empty-bin"
    empty_bin.mkdir()
    environment = dict(os.environ, PATH=str(empty_bin))

    result = _run(environment, "--json")
    report = json.loads(result.stdout)

    # A binary is not something relocating to another interpreter can supply,
    # so this stays a hard failure however the venv is set up.
    assert result.returncode == 1
    assert report["status"] == "missing_dependencies"
    missing = {entry["component"]: entry for entry in report["missing"]}
    assert "soffice" in missing
    assert "libreoffice-calc" in missing["soffice"]["install"]
    assert missing["soffice"]["why_needed"]


def test_a_missing_module_is_reported_with_its_install_route(tmp_path):
    """openpyxl is made unimportable by pointing the interpreter at an empty
    site, which is the closest honest simulation of an adopter that never
    installed it."""
    environment = dict(
        os.environ,
        PYTHONPATH="",
        PYTHONNOUSERSITE="1",
        PYTHONHOME="",
    )
    blocker = tmp_path / "openpyxl.py"
    blocker.write_text("raise ImportError('simulated: openpyxl is not installed')")
    environment["PYTHONPATH"] = str(tmp_path)

    result = _run(environment, "--json")
    report = json.loads(result.stdout)

    missing = {entry["component"]: entry for entry in report["missing"]}
    assert "openpyxl" in missing, report
    assert "pip install openpyxl" in missing["openpyxl"]["install"]
    assert result.returncode == 1


def test_no_workbook_is_reported_as_verified_when_a_dependency_is_missing(
    tmp_path, workbook, run_script
):
    """The point of the probe: the pipeline stops rather than producing
    something that merely looks finished."""
    empty_bin = tmp_path / "empty-bin"
    empty_bin.mkdir()
    environment = dict(os.environ, PATH=str(empty_bin))

    assert _run(environment, "--json").returncode == 1

    gate = subprocess.run(
        [sys.executable, str(SCRIPTS / "recalc.py"), str(workbook)],
        capture_output=True,
        text=True,
        env=environment,
    )
    report = json.loads(gate.stdout)
    assert gate.returncode != 0
    assert report["status"] == "could_not_recalculate"
    assert "clean" != report["status"]


def test_the_human_readable_form_names_every_missing_component(tmp_path):
    empty_bin = tmp_path / "empty-bin"
    empty_bin.mkdir()
    result = _run(dict(os.environ, PATH=str(empty_bin)))
    assert result.returncode == 1
    assert "MISSING  soffice" in result.stderr
    assert "install:" in result.stderr
    assert "preflight FAILED" in result.stderr


def test_a_virtualenv_that_cannot_see_a_system_package_is_told_so(tmp_path):
    """The message people actually hit.

    A project virtualenv without --system-site-packages cannot import `uno`
    however many times its owner runs `sudo apt install python3-uno`. Repeating
    that instruction at someone who just followed it is the worst kind of error
    message, so preflight looks at the other interpreters before saying it.
    """
    import venv

    if not _uno_available_to_system():
        pytest.skip("the system interpreter has no uno to be blind to")

    env_dir = tmp_path / "blind-venv"
    venv.create(env_dir, with_pip=False, system_site_packages=False)
    interpreter = env_dir / "bin" / "python3"

    result = subprocess.run(
        [str(interpreter), str(SCRIPTS / "preflight.py"), "--json"],
        capture_output=True,
        text=True,
    )
    report = json.loads(result.stdout)

    assert report["in_virtualenv"] is True
    assert report["base_interpreter"] == "/usr/bin/python3"

    # `uno` is reported as reachable elsewhere rather than missing: it IS on
    # this machine, and the other scripts relocate themselves to reach it.
    assert "uno" not in {entry["component"] for entry in report["missing"]}, report
    reachable = {entry["component"]: entry for entry in report["elsewhere"]}
    assert "uno" in reachable, report

    hint = reachable["uno"]
    assert hint["available_to"] == "/usr/bin/python3"
    assert "sudo apt install python3-uno" not in hint["note"]   # do not repeat it
    assert "does not block" in hint["note"]


def test_outside_a_virtualenv_the_plain_install_hint_is_kept(tmp_path):
    """The venv wording must not leak into the ordinary missing-package case.

    Invoked with the system interpreter on purpose: the suite itself usually
    runs from a virtualenv, so `sys.executable` would make this test assert the
    opposite of what it is checking.
    """
    if not Path("/usr/bin/python3").exists():
        pytest.skip("no system interpreter at the conventional path")

    blocker = tmp_path / "openpyxl.py"
    blocker.write_text("raise ImportError('simulated')")
    result = subprocess.run(
        ["/usr/bin/python3", str(SCRIPTS / "preflight.py"), "--json"],
        capture_output=True,
        text=True,
        env=dict(os.environ, PYTHONPATH=str(tmp_path), PYTHONNOUSERSITE="1"),
    )
    report = json.loads(result.stdout)

    assert report["in_virtualenv"] is False
    assert report["base_interpreter"] is None
    missing = {entry["component"]: entry for entry in report["missing"]}
    assert "sudo apt install python3-openpyxl" in missing["openpyxl"]["install"]
    assert "already_installed_for" not in missing["openpyxl"]


def _uno_available_to_system() -> bool:
    return subprocess.run(
        ["/usr/bin/python3", "-c", "import uno"], capture_output=True
    ).returncode == 0


# ── the three outcomes ───────────────────────────────────────────────────────


def test_a_component_reachable_from_another_interpreter_is_not_a_failure(tmp_path):
    """The report that sent someone chasing a problem that did not exist.

    With a project virtualenv activated, `uno` is not importable — but it is
    installed system-wide, and recalc/structural/ingest relocate themselves to
    reach it. Calling that FAILED contradicts what is about to happen.
    """
    import venv

    if subprocess.run(
        ["/usr/bin/python3", "-c", "import uno"], capture_output=True
    ).returncode:
        pytest.skip("the system interpreter has no uno to reach")

    env_dir = tmp_path / "blind"
    venv.create(env_dir, with_pip=False, system_site_packages=False, symlinks=True)

    import openpyxl

    environment = dict(
        os.environ, PYTHONPATH=str(Path(openpyxl.__file__).parent.parent)
    )
    result = subprocess.run(
        [str(env_dir / "bin" / "python3"), str(SCRIPTS / "preflight.py"), "--json"],
        capture_output=True,
        text=True,
        env=environment,
    )
    report = json.loads(result.stdout)

    assert report["status"] == "ok_after_relocation"
    assert result.returncode == 0                    # usable, so not a failure
    assert report["missing"] == []

    reachable = {entry["component"]: entry for entry in report["elsewhere"]}
    assert "uno" in reachable
    assert reachable["uno"]["available_to"] == "/usr/bin/python3"
    assert "does not block" in reachable["uno"]["note"]


def test_the_human_output_says_the_skill_will_work(tmp_path):
    import venv

    if subprocess.run(
        ["/usr/bin/python3", "-c", "import uno"], capture_output=True
    ).returncode:
        pytest.skip("the system interpreter has no uno to reach")

    env_dir = tmp_path / "blind"
    venv.create(env_dir, with_pip=False, system_site_packages=False, symlinks=True)

    import openpyxl

    result = subprocess.run(
        [str(env_dir / "bin" / "python3"), str(SCRIPTS / "preflight.py")],
        capture_output=True,
        text=True,
        env=dict(os.environ, PYTHONPATH=str(Path(openpyxl.__file__).parent.parent)),
    )

    assert result.returncode == 0
    assert "ELSEWHERE uno" in result.stdout
    assert "the skill will work on this machine" in result.stdout
    assert "Nothing to install and nothing to fix" in result.stdout
    assert "FAILED" not in result.stdout and "FAILED" not in result.stderr


def test_a_component_available_nowhere_is_still_a_failure(tmp_path):
    """Relocation must not become a way to wave through a real absence."""
    import venv

    if not subprocess.run(
        ["/usr/bin/python3", "-c", "import openpyxl"], capture_output=True
    ).returncode == 0:
        env_dir = tmp_path / "bare"
        venv.create(env_dir, with_pip=False, system_site_packages=False, symlinks=True)
        result = subprocess.run(
            [str(env_dir / "bin" / "python3"), str(SCRIPTS / "preflight.py"), "--json"],
            capture_output=True,
            text=True,
        )
        report = json.loads(result.stdout)
        assert report["status"] == "missing_dependencies"
        assert result.returncode == 1
        assert "openpyxl" in {e["component"] for e in report["missing"]}
    else:
        pytest.skip("openpyxl is available system-wide, so it is reachable everywhere")
