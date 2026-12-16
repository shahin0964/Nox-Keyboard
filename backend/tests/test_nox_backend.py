from __future__ import annotations

import sys
import unittest
from pathlib import Path

BACKEND_SRC = Path(__file__).resolve().parent.parent / "src"
sys.path.insert(0, str(BACKEND_SRC))

from nox_backend.api_gateway import NoxApiGateway
from nox_backend.config import BackendConfig


class NoxBackendIntegrationTest(unittest.TestCase):
    def setUp(self) -> None:
        self.config = BackendConfig(
            jwt_secret="unit-test-only-ephemeral-secret-key-0123456789",
            db_path=":memory:",
            access_ttl_seconds=60,
            refresh_ttl_seconds=3600,
            rate_limit_per_minute=200,
            backup_retention_days=30,
            openai_api_key="test-server-side-env-key",
        )
        self.fake_ai_calls = []

        def stub_sender(url, headers, body):
            self.fake_ai_calls.append((url, headers, body))
            return 200, {"choices": [{"message": {"content": "Polished response."}}]}

        self.gateway = NoxApiGateway(self.config, ai_http_sender=stub_sender)

    def tearDown(self) -> None:
        self.gateway.db.close()

    def test_auth_lifecycle_token_expiration_password_reset_and_account_deletion(self) -> None:
        t0 = 1_700_000_000
        # 1. Register
        code, reg = self.gateway.handle(
            "POST",
            "/v1/auth/register",
            {"email": "user@noxstudios.io", "password": "SecurePass123", "displayName": "Shahin"},
            now_epoch=t0,
        )
        self.assertEqual(201, code)
        access = reg["accessToken"]
        refresh = reg["refreshToken"]

        # 2. Access protected profile while token is valid
        code, prof = self.gateway.handle(
            "GET", "/v1/profile", headers={"Authorization": f"Bearer {access}"}, now_epoch=t0 + 10
        )
        self.assertEqual(200, code)
        self.assertEqual("Shahin", prof["displayName"])

        # 3. Access token expires after TTL
        code, expired = self.gateway.handle(
            "GET", "/v1/profile", headers={"Authorization": f"Bearer {access}"}, now_epoch=t0 + 120
        )
        self.assertEqual(401, code)
        self.assertEqual("unauthorized", expired["error"])

        # 4. Refresh token rotates cleanly
        code, refreshed = self.gateway.handle(
            "POST", "/v1/auth/refresh", {"refreshToken": refresh}, now_epoch=t0 + 120
        )
        self.assertEqual(200, code)
        new_access = refreshed["accessToken"]
        new_refresh = refreshed["refreshToken"]

        # Old refresh token cannot be reused
        code, _ = self.gateway.handle("POST", "/v1/auth/refresh", {"refreshToken": refresh}, now_epoch=t0 + 125)
        self.assertEqual(401, code)

        # 5. Password reset & login with new password
        code, req_reset = self.gateway.handle(
            "POST", "/v1/auth/password-reset/request", {"email": "user@noxstudios.io"}, now_epoch=t0 + 130
        )
        self.assertEqual(200, code)
        code, _ = self.gateway.handle(
            "POST",
            "/v1/auth/password-reset/confirm",
            {"resetToken": req_reset["resetToken"], "newPassword": "UpdatedPass456"},
            now_epoch=t0 + 140,
        )
        self.assertEqual(200, code)

        # Old refresh revoked after password reset
        code, _ = self.gateway.handle("POST", "/v1/auth/refresh", {"refreshToken": new_refresh}, now_epoch=t0 + 145)
        self.assertEqual(401, code)

        # Login succeeds with new password
        code, login = self.gateway.handle(
            "POST", "/v1/auth/login", {"email": "user@noxstudios.io", "password": "UpdatedPass456"}, now_epoch=t0 + 150
        )
        self.assertEqual(200, code)
        auth_hdr = {"Authorization": f"Bearer {login['accessToken']}"}

        # 6. Register device & verify entitlement
        code, dev = self.gateway.handle(
            "POST", "/v1/devices", {"deviceName": "Pixel 9", "platform": "android", "appVersion": "0.1.0"}, headers=auth_hdr, now_epoch=t0 + 155
        )
        self.assertEqual(201, code)
        code, ent = self.gateway.handle("GET", "/v1/entitlements/verify", headers=auth_hdr, now_epoch=t0 + 155)
        self.assertEqual(200, code)
        self.assertEqual("free_core", ent["tier"])

        # 7. Account deletion cascades everything
        code, deleted = self.gateway.handle("DELETE", "/v1/account", headers=auth_hdr, now_epoch=t0 + 160)
        self.assertEqual(200, code)
        self.assertEqual("account_deleted", deleted["status"])

        # Previously valid token is now rejected because user no longer exists
        code, _ = self.gateway.handle("GET", "/v1/profile", headers=auth_hdr, now_epoch=t0 + 161)
        self.assertEqual(401, code)

    def test_backup_restore_sensitive_rejection_and_sync_conflict_resolution(self) -> None:
        t0 = 1_700_000_000
        _, reg = self.gateway.handle(
            "POST",
            "/v1/auth/register",
            {"email": "sync@noxstudios.io", "password": "SecurePass123", "displayName": "SyncUser"},
            now_epoch=t0,
        )
        hdr = {"Authorization": f"Bearer {reg['accessToken']}"}

        # Dictionary backup requires explicit opt-in
        code, _ = self.gateway.handle(
            "PUT", "/v1/backups/dictionary", {"payload": {"words": ["Nox"]}, "explicitOptIn": False}, headers=hdr, now_epoch=t0
        )
        self.assertEqual(403, code)

        # Forbidden sensitive data rejected
        code, _ = self.gateway.handle(
            "PUT", "/v1/backups/settings", {"payload": {"clipboard_history": ["secret"]}}, headers=hdr, now_epoch=t0
        )
        self.assertEqual(400, code)

        # Valid settings & theme backups + restore
        code, _ = self.gateway.handle(
            "PUT", "/v1/backups/theme", {"payload": {"activeThemeId": "nox_amoled"}}, headers=hdr, now_epoch=t0
        )
        self.assertEqual(200, code)
        code, restored = self.gateway.handle("GET", "/v1/backups/theme", headers=hdr, now_epoch=t0 + 10)
        self.assertEqual(200, code)
        self.assertEqual("nox_amoled", restored["payload"]["activeThemeId"])

        # Settings synchronization & conflict resolution
        code, s1 = self.gateway.handle(
            "POST", "/v1/sync/settings", {"revision": 0, "payload": {"numberRow": True, "haptic": True}}, headers=hdr, now_epoch=t0
        )
        self.assertEqual(200, code)
        self.assertEqual(1, s1["revision"])

        # Stale client (revision=0 < server revision=1) triggers merge conflict resolution
        code, s2 = self.gateway.handle(
            "POST",
            "/v1/sync/settings",
            {"revision": 0, "payload": {"swipe": True}, "conflictStrategy": "merge"},
            headers=hdr,
            now_epoch=t0 + 5,
        )
        self.assertEqual(200, code)
        self.assertTrue(s2["conflictResolved"])
        self.assertEqual(2, s2["revision"])
        self.assertTrue(s2["payload"]["numberRow"])
        self.assertTrue(s2["payload"]["swipe"])

    def test_ai_gateway_routing_and_rate_limiting(self) -> None:
        t0 = 1_700_000_000
        _, reg = self.gateway.handle(
            "POST",
            "/v1/auth/register",
            {"email": "ai@noxstudios.io", "password": "SecurePass123", "displayName": "AiUser"},
            now_epoch=t0,
        )
        hdr = {"Authorization": f"Bearer {reg['accessToken']}"}

        code, res = self.gateway.handle(
            "POST",
            "/v1/ai/assist",
            {"action": "GRAMMAR_CORRECTION", "text": "helo wrld", "provider": "openai"},
            headers=hdr,
            now_epoch=t0,
        )
        self.assertEqual(200, code)
        self.assertEqual("Polished response.", res["outputText"])
        self.assertEqual("openai", res["providerUsed"])

        # Rate limiter blocks burst above limit
        tight_gateway = NoxApiGateway(
            BackendConfig(jwt_secret="secret", db_path=":memory:", rate_limit_per_minute=2)
        )
        self.assertEqual(200, tight_gateway.handle("GET", "/v1/health", client_id="ip1")[0])
        self.assertEqual(200, tight_gateway.handle("GET", "/v1/health", client_id="ip1")[0])
        self.assertEqual(429, tight_gateway.handle("GET", "/v1/health", client_id="ip1")[0])
        tight_gateway.db.close()

    def test_billing_verify_cancel_expire_restore_and_refund_revocation(self) -> None:
        t0 = 1_700_000_000
        _, reg = self.gateway.handle(
            "POST",
            "/v1/auth/register",
            {"email": "pro@noxstudios.io", "password": "SecurePass123", "displayName": "ProUser"},
            now_epoch=t0,
        )
        hdr = {"Authorization": f"Bearer {reg['accessToken']}"}

        # Invalid token rejected
        code, _ = self.gateway.handle(
            "POST",
            "/v1/billing/verify-purchase",
            {"productId": "nox_pro_monthly", "purchaseToken": "short"},
            headers=hdr,
            now_epoch=t0,
        )
        self.assertEqual(400, code)

        # Valid purchase token grants backend-verified nox_pro
        code, verified = self.gateway.handle(
            "POST",
            "/v1/billing/verify-purchase",
            {"productId": "nox_pro_monthly", "purchaseToken": "gp_token_valid_0123456789"},
            headers=hdr,
            now_epoch=t0,
        )
        self.assertEqual(200, code)
        self.assertEqual("nox_pro", verified["tier"])
        self.assertTrue(verified["verifiedByBackend"])

        # Restore across devices returns verified nox_pro
        code, restored = self.gateway.handle("GET", "/v1/billing/restore", headers=hdr, now_epoch=t0 + 10)
        self.assertEqual(200, code)
        self.assertEqual("nox_pro", restored["tier"])

        # Cancel keeps grace period until expiration
        code, cancelled = self.gateway.handle("POST", "/v1/billing/cancel", headers=hdr, now_epoch=t0 + 20)
        self.assertEqual(200, code)
        self.assertEqual("cancelled_grace_period", cancelled["status"])
        self.assertEqual("nox_pro", cancelled["tier"])

        # After 31 days (with fresh login token), subscription expires automatically to free_core
        t_future = t0 + (31 * 86_400)
        _, fresh_login = self.gateway.handle(
            "POST",
            "/v1/auth/login",
            {"email": "pro@noxstudios.io", "password": "SecurePass123"},
            now_epoch=t_future,
        )
        fresh_hdr = {"Authorization": f"Bearer {fresh_login['accessToken']}"}
        code, expired = self.gateway.handle(
            "GET", "/v1/entitlements/verify", headers=fresh_hdr, now_epoch=t_future + 5
        )
        self.assertEqual(200, code)
        self.assertEqual("expired", expired["status"])
        self.assertEqual("free_core", expired["tier"])

        # Refund revokes immediately
        self.gateway.handle(
            "POST",
            "/v1/billing/verify-purchase",
            {"productId": "nox_pro_yearly", "purchaseToken": "gp_token_yearly_9876543210"},
            headers=fresh_hdr,
            now_epoch=t_future + 10,
        )
        code, revoked = self.gateway.handle("POST", "/v1/billing/revoke", headers=fresh_hdr, now_epoch=t_future + 20)
        self.assertEqual(200, code)
        self.assertEqual("revoked", revoked["status"])
        self.assertEqual("free_core", revoked["tier"])


if __name__ == "__main__":
    unittest.main()
