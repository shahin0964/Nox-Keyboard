from __future__ import annotations

from typing import Any

from .ai_gateway_service import AiGatewayService
from .auth_service import AuthService
from .backup_sync_service import BackupAndSyncService
from .config import BackendConfig
from .database import BackendDatabase
from .entitlement_service import EntitlementService
from .profile_device_service import ProfileAndDeviceService
from .rate_limiter import SlidingWindowRateLimiter


class NoxApiGateway:
    """
    Unified modular API Gateway for Nox Keyboard backend services (Patch 13).
    Enforces rate limiting, bearer JWT access control, and request validation.
    """

    def __init__(
        self,
        config: BackendConfig,
        db: BackendDatabase | None = None,
        ai_http_sender=None,
    ) -> None:
        self.config = config
        self.db = db or BackendDatabase(config.db_path)
        self.rate_limiter = SlidingWindowRateLimiter(max_requests=config.rate_limit_per_minute, window_seconds=60)
        self.auth = AuthService(self.db, config)
        self.profiles = ProfileAndDeviceService(self.db)
        self.backup_sync = BackupAndSyncService(self.db, config)
        self.ai_gateway = AiGatewayService(config, http_sender=ai_http_sender)
        self.entitlements = EntitlementService(self.db)

    def handle(
        self,
        method: str,
        path: str,
        body: dict[str, Any] | None = None,
        headers: dict[str, str] | None = None,
        client_id: str = "local",
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        hdrs = {k.lower(): v for k, v in (headers or {}).items()}
        payload = body or {}

        if not self.rate_limiter.allow(client_id):
            return 429, {"error": "rate_limit_exceeded"}

        # Public endpoints
        if method == "GET" and path == "/v1/health":
            return 200, {"status": "ok", "version": "1.0.0"}

        if method == "POST" and path == "/v1/auth/register":
            return self.auth.register(
                email=str(payload.get("email", "")),
                password=str(payload.get("password", "")),
                display_name=str(payload.get("displayName", "")),
                now_epoch=now_epoch,
            )

        if method == "POST" and path == "/v1/auth/login":
            return self.auth.login(
                email=str(payload.get("email", "")),
                password=str(payload.get("password", "")),
                now_epoch=now_epoch,
            )

        if method == "POST" and path == "/v1/auth/refresh":
            return self.auth.refresh(
                refresh_token=str(payload.get("refreshToken", "")),
                now_epoch=now_epoch,
            )

        if method == "POST" and path == "/v1/auth/logout":
            return self.auth.logout(refresh_token=str(payload.get("refreshToken", "")))

        if method == "POST" and path == "/v1/auth/password-reset/request":
            return self.auth.request_password_reset(
                email=str(payload.get("email", "")),
                now_epoch=now_epoch,
            )

        if method == "POST" and path == "/v1/auth/password-reset/confirm":
            return self.auth.confirm_password_reset(
                reset_token=str(payload.get("resetToken", "")),
                new_password=str(payload.get("newPassword", "")),
                now_epoch=now_epoch,
            )

        # Authenticated endpoints
        user_id = self.auth.authenticate_bearer(hdrs.get("authorization"), now_epoch=now_epoch)
        if user_id is None:
            return 401, {"error": "unauthorized"}

        if method == "GET" and path == "/v1/profile":
            return self.profiles.get_profile(user_id)

        if method == "PUT" and path == "/v1/profile":
            return self.profiles.update_profile(
                user_id=user_id,
                display_name=payload.get("displayName"),
                preferred_locale=payload.get("preferredLocale"),
                now_epoch=now_epoch,
            )

        if method == "POST" and path == "/v1/devices":
            return self.profiles.register_device(
                user_id=user_id,
                device_name=str(payload.get("deviceName", "")),
                platform=str(payload.get("platform", "android")),
                app_version=str(payload.get("appVersion", "0.1.0")),
                now_epoch=now_epoch,
            )

        if method == "GET" and path == "/v1/devices":
            return self.profiles.list_devices(user_id)

        if method == "PUT" and path.startswith("/v1/backups/"):
            backup_type = path.split("/v1/backups/", 1)[1]
            return self.backup_sync.save_backup(
                user_id=user_id,
                backup_type=backup_type,
                payload=payload.get("payload") if isinstance(payload.get("payload"), dict) else {},
                explicit_opt_in=bool(payload.get("explicitOptIn", False)),
                now_epoch=now_epoch,
            )

        if method == "GET" and path.startswith("/v1/backups/"):
            backup_type = path.split("/v1/backups/", 1)[1]
            return self.backup_sync.restore_backup(user_id, backup_type, now_epoch=now_epoch)

        if method == "POST" and path == "/v1/sync/settings":
            return self.backup_sync.sync_settings(
                user_id=user_id,
                client_revision=int(payload.get("revision", 0)),
                client_payload=payload.get("payload") if isinstance(payload.get("payload"), dict) else {},
                conflict_strategy=str(payload.get("conflictStrategy", "merge")),
                now_epoch=now_epoch,
            )

        if method == "POST" and path == "/v1/ai/assist":
            return self.ai_gateway.route_request(payload)

        if method == "GET" and path == "/v1/entitlements/verify":
            return self.entitlements.verify(user_id, now_epoch=now_epoch)

        if method == "POST" and path == "/v1/billing/verify-purchase":
            return self.entitlements.verify_purchase_token(
                user_id=user_id,
                product_id=str(payload.get("productId", "")),
                purchase_token=str(payload.get("purchaseToken", "")),
                now_epoch=now_epoch,
            )

        if method == "POST" and path == "/v1/billing/cancel":
            return self.entitlements.cancel_subscription(user_id, now_epoch=now_epoch)

        if method == "POST" and path == "/v1/billing/revoke":
            return self.entitlements.revoke_on_refund(user_id, now_epoch=now_epoch)

        if method == "GET" and path == "/v1/billing/restore":
            return self.entitlements.verify(user_id, now_epoch=now_epoch)

        if method == "DELETE" and path == "/v1/account":
            return self.auth.delete_account(user_id)

        return 404, {"error": "not_found"}
