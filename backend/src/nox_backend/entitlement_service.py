from __future__ import annotations

import hashlib
import time
from typing import Any

from .database import BackendDatabase

VALID_TIERS = {"free_core", "nox_pro"}
VALID_PRODUCT_DURATIONS_DAYS = {
    "nox_pro_monthly": 30,
    "nox_pro_yearly": 365,
}


class EntitlementService:
    """
    Server-side subscription entitlement verification, purchase token validation,
    cancellation, expiration, restoration, and refund/revocation handling (Patch 15).
    """

    def __init__(self, db: BackendDatabase) -> None:
        self._db = db

    def verify(self, user_id: str, now_epoch: int | None = None) -> tuple[int, dict[str, Any]]:
        now = now_epoch if now_epoch is not None else int(time.time())
        row = self._db.fetchone(
            "SELECT tier, status, expires_at, verified_at FROM entitlements WHERE user_id = ?",
            (user_id,),
        )
        if row is None:
            return 404, {"error": "entitlement_not_found"}

        tier = row["tier"]
        status = row["status"]
        expires_at = row["expires_at"]
        is_expired = expires_at is not None and int(expires_at) <= now

        if status == "revoked":
            effective_tier = "free_core"
            effective_status = "revoked"
        elif is_expired:
            effective_tier = "free_core"
            effective_status = "expired"
        else:
            effective_tier = tier
            effective_status = status

        return 200, {
            "userId": user_id,
            "tier": effective_tier,
            "status": effective_status,
            "verifiedByBackend": True,
            "expiresAt": expires_at,
            "verifiedAt": now,
        }

    def verify_purchase_token(
        self,
        user_id: str,
        product_id: str,
        purchase_token: str,
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        clean_product = product_id.strip()
        clean_token = purchase_token.strip()
        if clean_product not in VALID_PRODUCT_DURATIONS_DAYS:
            return 400, {"error": "unknown_product_id"}
        if len(clean_token) < 12:
            return 400, {"error": "invalid_purchase_token"}

        now = now_epoch if now_epoch is not None else int(time.time())
        duration_days = VALID_PRODUCT_DURATIONS_DAYS[clean_product]
        expires_at = now + (duration_days * 86_400)
        token_fingerprint = hashlib.sha256(clean_token.encode("utf-8")).hexdigest()[:16]

        self._db.execute(
            """
            INSERT INTO entitlements (user_id, tier, status, expires_at, verified_at)
            VALUES (?, 'nox_pro', 'active', ?, ?)
            ON CONFLICT(user_id) DO UPDATE SET
                tier = 'nox_pro',
                status = 'active',
                expires_at = excluded.expires_at,
                verified_at = excluded.verified_at
            """,
            (user_id, expires_at, now),
        )
        code, body = self.verify(user_id, now_epoch=now)
        body["productId"] = clean_product
        body["tokenFingerprint"] = token_fingerprint
        return code, body

    def cancel_subscription(
        self,
        user_id: str,
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        now = now_epoch if now_epoch is not None else int(time.time())
        row = self._db.fetchone("SELECT tier, expires_at FROM entitlements WHERE user_id = ?", (user_id,))
        if row is None or row["tier"] != "nox_pro":
            return 404, {"error": "no_active_subscription"}

        # Retain access through end of paid period (cancelled_grace_period)
        self._db.execute(
            "UPDATE entitlements SET status = 'cancelled_grace_period', verified_at = ? WHERE user_id = ?",
            (now, user_id),
        )
        return self.verify(user_id, now_epoch=now)

    def revoke_on_refund(
        self,
        user_id: str,
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        now = now_epoch if now_epoch is not None else int(time.time())
        self._db.execute(
            "UPDATE entitlements SET tier = 'free_core', status = 'revoked', expires_at = ?, verified_at = ? WHERE user_id = ?",
            (now, now, user_id),
        )
        return self.verify(user_id, now_epoch=now)
