#!/usr/bin/env python3
"""Automated Patch 15 Analytics and Premium Entitlement Verification Suite."""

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


def read_text(rel_path: str) -> str:
    return (ROOT / rel_path).read_text(encoding="utf-8")


def main() -> int:
    analytics_kt = read_text("android/core/src/main/kotlin/com/nox/keyboard/core/analytics/LocalTypingAnalytics.kt")
    ent_kt = read_text("android/core/src/main/kotlin/com/nox/keyboard/core/billing/EntitlementModels.kt")
    billing_kt = read_text("android/core/src/main/kotlin/com/nox/keyboard/core/billing/GooglePlayBillingAdapter.kt")
    toml = read_text("android/gradle/libs.versions.toml")
    ent_py = read_text("backend/src/nox_backend/entitlement_service.py")
    gw_py = read_text("backend/src/nox_backend/api_gateway.py")

    # 1. Local typing analytics & privacy
    for sym in ("estimatedWpm", "estimatedAccuracy", "weeklySummary", "wordsByLocale", "wpmTrendDelta", "resetAll", "CALCULATION_DISCLOSURE"):
        check(sym in analytics_kt, f"LocalTypingAnalytics implements {sym}")
    check("if (!analyticsEnabled || isSensitiveField) return" in analytics_kt, "LocalTypingAnalytics excludes sensitive fields & respects disable toggle")

    # 2. Entitlements & Google Play Billing
    check("play-billing-ktx" in toml and "com.android.billingclient:billing-ktx" in toml, "Google Play Billing KTX configured in Version Catalog")
    check("if (!verifiedByBackend" in ent_kt, "Entitlement fails closed when not verified by backend")
    check("ESSENTIAL_TYPING(false)" in ent_kt and "OFFLINE_LANGUAGES(false)" in ent_kt, "Essential typing & offline languages remain strictly free")
    check("GooglePlayBillingAdapter" in billing_kt and "queryPurchasesAsync" in billing_kt, "GooglePlayBillingAdapter supports purchase updates & restore")

    # 3. Backend purchase verification, cancel, expire, restore, refund revocation
    for endpoint in ("/v1/billing/verify-purchase", "/v1/billing/cancel", "/v1/billing/revoke", "/v1/billing/restore"):
        check(endpoint in gw_py, f"Backend API Gateway exposes {endpoint}")
    check("verify_purchase_token" in ent_py and "revoke_on_refund" in ent_py, "Backend EntitlementService implements verification & revocation")

    # 4. Run executable backend billing & auth integration tests
    proc = subprocess.run(
        [sys.executable, "-m", "unittest", "discover", "-s", str(ROOT / "backend/tests"), "-v"],
        capture_output=True,
        text=True,
    )
    check(proc.returncode == 0, "Backend integration tests (including billing lifecycle) passed")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
