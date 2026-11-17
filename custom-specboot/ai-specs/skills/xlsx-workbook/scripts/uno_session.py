#!/usr/bin/env python3
"""A headless LibreOffice session, driven over the UNO bridge.

Everything in this skill that needs a real formula engine — the recalculation
gate and every structural edit — goes through here. The session owns a
LibreOffice process with an **isolated user profile** (so it never collides with
a desktop LibreOffice the operator may have open) and tears it down on both
success and failure.

Used as a context manager:

    with UnoSession() as session:
        doc = session.load("book.xlsx")
        doc.calculateAll()
        session.save(doc)

Import-only module; it has no CLI of its own.
"""

from __future__ import annotations

import os
import shutil
import socket
import subprocess
import sys
import tempfile
import time
from pathlib import Path

# The filter LibreOffice uses to write .xlsx. Saving through anything else
# silently changes the delivered format.
XLSX_FILTER = "Calc MS Excel 2007 XML"

STARTUP_TIMEOUT_S = 90.0
SHUTDOWN_TIMEOUT_S = 20.0


class UnoUnavailable(RuntimeError):
    """The session could not be established.

    Raised — never swallowed — so a caller reports "could not recalculate"
    rather than presenting an unverified workbook as clean.
    """


def _free_port() -> int:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as sock:
        sock.bind(("127.0.0.1", 0))
        return int(sock.getsockname()[1])


def path_to_url(path: str | os.PathLike[str]) -> str:
    """Absolute filesystem path -> the file:// URL UNO expects."""
    return Path(path).resolve().as_uri()


class UnoSession:
    """Start (or attach to) a headless soffice and expose load/save/close."""

    def __init__(self, soffice: str | None = None, port: int | None = None):
        self._soffice = soffice or shutil.which("soffice") or "soffice"
        self._port = port
        self._process: subprocess.Popen | None = None
        self._profile_dir: str | None = None
        self._desktop = None
        self._context = None
        self._open_docs: list = []

    # ── lifecycle ────────────────────────────────────────────────────────────

    def __enter__(self) -> "UnoSession":
        self.start()
        return self

    def __exit__(self, exc_type, exc, tb) -> bool:
        self.close()
        return False

    def start(self) -> "UnoSession":
        try:
            import uno  # noqa: F401  (probed here so the error names the cause)
        except ImportError as exc:
            raise UnoUnavailable(
                "the Python UNO bridge is not importable "
                "(install python3-uno; a virtualenv needs --system-site-packages)"
            ) from exc

        if not shutil.which(self._soffice):
            raise UnoUnavailable(
                f"'{self._soffice}' is not on PATH (install libreoffice-calc)"
            )

        self._port = self._port or _free_port()
        self._profile_dir = tempfile.mkdtemp(prefix="xlsx-workbook-profile-")
        profile_url = Path(self._profile_dir).as_uri()

        self._process = subprocess.Popen(
            [
                self._soffice,
                "--headless",
                "--invisible",
                "--nologo",
                "--nodefault",
                "--norestore",
                "--nolockcheck",
                f"-env:UserInstallation={profile_url}",
                f"--accept=socket,host=127.0.0.1,port={self._port};urp;",
            ],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )

        try:
            self._desktop, self._context = self._connect()
        except Exception:
            self.close()
            raise
        return self

    def _connect(self):
        import uno
        from com.sun.star.connection import NoConnectException

        local_context = uno.getComponentContext()
        resolver = local_context.ServiceManager.createInstanceWithContext(
            "com.sun.star.bridge.UnoUrlResolver", local_context
        )
        url = (
            f"uno:socket,host=127.0.0.1,port={self._port};urp;"
            "StarOffice.ComponentContext"
        )

        deadline = time.monotonic() + STARTUP_TIMEOUT_S
        last_error: Exception | None = None
        while time.monotonic() < deadline:
            if self._process is not None and self._process.poll() is not None:
                raise UnoUnavailable(
                    "soffice exited during startup with code "
                    f"{self._process.returncode} — the session never came up"
                )
            try:
                context = resolver.resolve(url)
            except NoConnectException as exc:  # not listening yet
                last_error = exc
                time.sleep(0.25)
                continue
            desktop = context.ServiceManager.createInstanceWithContext(
                "com.sun.star.frame.Desktop", context
            )
            return desktop, context

        raise UnoUnavailable(
            f"soffice did not accept a UNO connection on port {self._port} within "
            f"{STARTUP_TIMEOUT_S:.0f}s ({last_error})"
        )

    def close(self) -> None:
        """Tear the session down. Safe to call twice; never raises."""
        for doc in list(self._open_docs):
            try:
                doc.close(True)
            except Exception:
                pass
        self._open_docs.clear()

        if self._desktop is not None:
            try:
                self._desktop.terminate()
            except Exception:
                pass
            self._desktop = None
        self._context = None

        if self._process is not None:
            try:
                self._process.wait(timeout=SHUTDOWN_TIMEOUT_S)
            except subprocess.TimeoutExpired:
                self._process.kill()
                try:
                    self._process.wait(timeout=SHUTDOWN_TIMEOUT_S)
                except subprocess.TimeoutExpired:
                    print(
                        "uno_session: soffice did not exit after kill",
                        file=sys.stderr,
                    )
            self._process = None

        if self._profile_dir:
            shutil.rmtree(self._profile_dir, ignore_errors=True)
            self._profile_dir = None

    # ── documents ────────────────────────────────────────────────────────────

    def load(self, path: str | os.PathLike[str], read_only: bool = False):
        """Open a workbook hidden and return the UNO document."""
        if self._desktop is None:
            raise UnoUnavailable("session is not started")
        target = Path(path).resolve()
        if not target.is_file():
            raise FileNotFoundError(target)

        props = [
            self._prop("Hidden", True),
            self._prop("UpdateDocMode", 0),  # never chase external links on load
            self._prop("MacroExecutionMode", 0),  # NEVER: a client file may carry macros
        ]
        if read_only:
            props.append(self._prop("ReadOnly", True))

        doc = self._desktop.loadComponentFromURL(
            target.as_uri(), "_blank", 0, tuple(props)
        )
        if doc is None:
            raise UnoUnavailable(f"LibreOffice returned no document for {target}")
        self._open_docs.append(doc)
        return doc

    def save(self, doc, path: str | os.PathLike[str] | None = None) -> None:
        """Save in place, or to `path`, always through the .xlsx filter."""
        props = (self._prop("FilterName", XLSX_FILTER),)
        if path is None:
            doc.store()
        else:
            doc.storeToURL(Path(path).resolve().as_uri(), props)

    def close_doc(self, doc) -> None:
        try:
            doc.close(True)
        finally:
            if doc in self._open_docs:
                self._open_docs.remove(doc)

    @staticmethod
    def _prop(name: str, value):
        from com.sun.star.beans import PropertyValue

        prop = PropertyValue()
        prop.Name = name
        prop.Value = value
        return prop


def sheet_names(doc) -> list[str]:
    """Sheet names of a Calc document, in tab order."""
    sheets = doc.getSheets()
    return list(sheets.getElementNames())
