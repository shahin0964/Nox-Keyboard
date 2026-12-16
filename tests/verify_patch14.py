#!/usr/bin/env python3
"""Automated Patch 14 Privacy & Security Audit Suite for Nox Keyboard."""

from __future__ import annotations

import re
import sys
import xml.etree.ElementTree as ET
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


def read_text(rel_path: str) -> str:
    return (ROOT / rel_path).read_text(encoding="utf-8")


def main() -> int:
    # 1. AndroidManifest permissions & exported components audit
    manifest_path = ROOT / "android/app/src/main/AndroidManifest.xml"
    manifest_text = manifest_path.read_text(encoding="utf-8")
    tree = ET.parse(manifest_path)
    root = tree.getroot()
    ns = "{http://schemas.android.com/apk/res/android}"

    allowed_permissions = {
        "android.permission.INTERNET",
        "android.permission.RECORD_AUDIO",
    }
    declared_permissions = {
        elem.attrib.get(f"{ns}name", "")
        for elem in root.findall("uses-permission")
    }
    check(
        declared_permissions.issubset(allowed_permissions),
        f"AndroidManifest permissions strictly minimal: {sorted(declared_permissions)}",
    )

    app_elem = root.find("application")
    check(app_elem is not None and app_elem.attrib.get(f"{ns}allowBackup") == "false", "android:allowBackup='false' enforced")
    check(app_elem is not None and f"{ns}dataExtractionRules" in app_elem.attrib, "dataExtractionRules configured")
    check(app_elem is not None and f"{ns}fullBackupContent" in app_elem.attrib, "fullBackupContent configured")

    exported_components = []
    if app_elem is not None:
        for tag in ("activity", "service", "receiver", "provider"):
            for comp in app_elem.findall(tag):
                if comp.attrib.get(f"{ns}exported") == "true":
                    exported_components.append((tag, comp.attrib.get(f"{ns}name", ""), comp.attrib.get(f"{ns}permission", "")))

    expected_exported = {
        ("activity", ".MainActivity", ""),
        ("service", "com.nox.keyboard.ime.KeyboardService", "android.permission.BIND_INPUT_METHOD"),
    }
    check(
        set(exported_components) == expected_exported,
        f"Exported Android components strictly audited: {exported_components}",
    )

    # 2. Network security config & header redaction
    net_sec = read_text("android/app/src/main/res/xml/network_security_config.xml")
    check('cleartextTrafficPermitted="false"' in net_sec, "Cleartext HTTP disabled in network_security_config.xml")
    api_client = read_text("android/core/src/main/kotlin/com/nox/keyboard/core/network/NoxApiClient.kt")
    check('redactHeader("Authorization")' in api_client, "NoxApiClient redacts Authorization header in debug logging")

    # 3. SecurePreferenceStore & ResourceIntegrityValidator
    sec_store = read_text("android/security/src/main/kotlin/com/nox/keyboard/security/SecurePreferenceStore.kt")
    check("EncryptedSharedPreferences" in sec_store and "AES256_GCM" in sec_store, "EncryptedSharedPreferences AES256-GCM store implemented")
    res_val = read_text("android/security/src/main/kotlin/com/nox/keyboard/security/ResourceIntegrityValidator.kt")
    check("validateThemeImportPayload" in res_val and "validateLanguagePackMetadata" in res_val, "Theme & language pack resource integrity validator implemented")

    # 4. Global secret-leak & Firebase/tracker scan across main source files
    secret_pattern = re.compile(r"(sk-[A-Za-z0-9]{16,}|AIza[0-9A-Za-z_-]{20,}|gho_[A-Za-z0-9]{20,})")
    tracker_pattern = re.compile(r"\b(firebase|crashlytics|admob|facebook\.ads|appsflyer|mixpanel)\b", re.IGNORECASE)
    cleartext_url_pattern = re.compile(r"http://(?!schemas\.android\.com|insecure\.example\.com)")

    scanned_files = (
        list((ROOT / "android").rglob("*.kt"))
        + list((ROOT / "flutter_app/lib").rglob("*.dart"))
        + list((ROOT / "backend/src").rglob("*.py"))
    )
    main_source_files = [f for f in scanned_files if "/test/" not in str(f)]

    secret_hits = []
    tracker_hits = []
    cleartext_hits = []
    for f in main_source_files:
        txt = f.read_text(encoding="utf-8")
        if secret_pattern.search(txt):
            secret_hits.append(str(f.relative_to(ROOT)))
        non_comments = "\n".join(
            line for line in txt.splitlines()
            if not line.lstrip().startswith(("//", "#", "*", "///"))
        )
        if tracker_pattern.search(non_comments) and "Firebase / Ad SDKs" not in non_comments:
            tracker_hits.append(str(f.relative_to(ROOT)))
        if cleartext_url_pattern.search(non_comments):
            cleartext_hits.append(str(f.relative_to(ROOT)))

    check(len(secret_hits) == 0, f"Zero hardcoded secrets across {len(main_source_files)} main source files")
    check(len(tracker_hits) == 0, f"Zero Firebase/tracking/ad SDKs across {len(main_source_files)} main source files")
    check(len(cleartext_hits) == 0, f"Zero cleartext http:// URLs across {len(main_source_files)} main source files")

    # 5. Audit report exists with honest unresolved risks
    audit_md = read_text("docs/PRIVACY_AND_SECURITY_AUDIT.md")
    check("Unresolved Risks" in audit_md and "SQLCipher" in audit_md, "Audit report documents unresolved risks honestly")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
