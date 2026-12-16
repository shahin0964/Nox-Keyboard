#!/usr/bin/env python3
"""Automated Patch 13 Backend and Cloud Services Verification Suite."""

from __future__ import annotations

import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

failures: list[str] = []
checks_passed = 0


def check(condition: bool, message: str) -> None:
    global checks_passed
    if condition:
        checks_passed += 1
        print(f"[PASS] {message}")
    else:
        failures.append(message)
        print(f"[FAIL] {message}")


def main() -> int:
    required_files = [
        "backend/src/nox_backend/config.py",
        "backend/src/nox_backend/database.py",
        "backend/src/nox_backend/security.py",
        "backend/src/nox_backend/rate_limiter.py",
        "backend/src/nox_backend/auth_service.py",
        "backend/src/nox_backend/profile_device_service.py",
        "backend/src/nox_backend/backup_sync_service.py",
        "backend/src/nox_backend/ai_gateway_service.py",
        "backend/src/nox_backend/entitlement_service.py",
        "backend/src/nox_backend/api_gateway.py",
        "backend/tests/test_nox_backend.py",
    ]
    for rel in required_files:
        p = ROOT / rel
        check(p.is_file(), f"Backend module exists: {rel}")
        if p.is_file():
            text = p.read_text(encoding="utf-8")
            check("firebase" not in text.lower(), f"Zero Firebase in {rel}")

    # Run real executable Python backend integration tests!
    proc = subprocess.run(
        [sys.executable, "-m", "unittest", "discover", "-s", str(ROOT / "backend/tests"), "-v"],
        capture_output=True,
        text=True,
    )
    check(proc.returncode == 0, "Backend integration tests (unittest) passed")
    if proc.returncode != 0:
        print(proc.stdout)
        print(proc.stderr)

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
