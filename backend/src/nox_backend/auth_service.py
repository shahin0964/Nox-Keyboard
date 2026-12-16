from __future__ import annotations

import secrets
import time
import uuid
from typing import Any

from .config import BackendConfig
from .database import BackendDatabase
from .security import (
    create_access_token,
    hash_opaque_token,
    hash_password,
    validate_email,
    validate_password_strength,
    verify_access_token,
    verify_password,
)


class AuthService:
    """Handles registration, login, logout, token refresh, password reset, and account deletion."""

    def __init__(self, db: BackendDatabase, config: BackendConfig) -> None:
        self._db = db
        self._config = config

    def register(
        self,
        email: str,
        password: str,
        display_name: str,
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        clean_email = email.strip().lower()
        clean_name = display_name.strip()
        if not validate_email(clean_email):
            return 400, {"error": "invalid_email"}
        if not validate_password_strength(password):
            return 400, {"error": "weak_password", "detail": "Minimum 10 characters with letters and digits."}
        if not clean_name:
            return 400, {"error": "invalid_display_name"}

        existing = self._db.fetchone("SELECT id FROM users WHERE email = ?", (clean_email,))
        if existing is not None:
            return 409, {"error": "email_already_registered"}

        now = now_epoch if now_epoch is not None else int(time.time())
        user_id = str(uuid.uuid4())
        pw_hash = hash_password(password)

        self._db.execute(
            """
            INSERT INTO users (id, email, password_hash, display_name, preferred_locale, created_at, updated_at)
            VALUES (?, ?, ?, ?, 'en-US', ?, ?)
            """,
            (user_id, clean_email, pw_hash, clean_name, now, now),
        )
        self._db.execute(
            """
            INSERT INTO entitlements (user_id, tier, status, expires_at, verified_at)
            VALUES (?, 'free_core', 'active', NULL, ?)
            """,
            (user_id, now),
        )

        tokens = self._issue_token_pair(user_id, now)
        return 201, {
            "userId": user_id,
            "email": clean_email,
            "displayName": clean_name,
            **tokens,
        }

    def login(
        self,
        email: str,
        password: str,
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        clean_email = email.strip().lower()
        row = self._db.fetchone(
            "SELECT id, email, password_hash, display_name FROM users WHERE email = ?",
            (clean_email,),
        )
        if row is None or not verify_password(password, row["password_hash"]):
            return 401, {"error": "invalid_credentials"}

        now = now_epoch if now_epoch is not None else int(time.time())
        tokens = self._issue_token_pair(row["id"], now)
        return 200, {
            "userId": row["id"],
            "email": row["email"],
            "displayName": row["display_name"],
            **tokens,
        }

    def refresh(
        self,
        refresh_token: str,
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        if not refresh_token.strip():
            return 400, {"error": "missing_refresh_token"}

        now = now_epoch if now_epoch is not None else int(time.time())
        token_hash = hash_opaque_token(refresh_token)
        row = self._db.fetchone(
            "SELECT user_id, expires_at, revoked FROM refresh_tokens WHERE token_hash = ?",
            (token_hash,),
        )
        if row is None or row["revoked"] == 1 or int(row["expires_at"]) <= now:
            return 401, {"error": "invalid_or_expired_refresh_token"}

        # Rotate refresh token
        self._db.execute("UPDATE refresh_tokens SET revoked = 1 WHERE token_hash = ?", (token_hash,))
        tokens = self._issue_token_pair(row["user_id"], now)
        return 200, tokens

    def logout(self, refresh_token: str) -> tuple[int, dict[str, Any]]:
        if not refresh_token.strip():
            return 400, {"error": "missing_refresh_token"}
        token_hash = hash_opaque_token(refresh_token)
        self._db.execute("UPDATE refresh_tokens SET revoked = 1 WHERE token_hash = ?", (token_hash,))
        return 200, {"status": "logged_out"}

    def request_password_reset(
        self,
        email: str,
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        clean_email = email.strip().lower()
        row = self._db.fetchone("SELECT id FROM users WHERE email = ?", (clean_email,))
        if row is None:
            # Avoid user enumeration
            return 200, {"status": "reset_requested"}

        now = now_epoch if now_epoch is not None else int(time.time())
        raw_reset_token = secrets.token_urlsafe(32)
        self._db.execute(
            """
            INSERT INTO password_reset_tokens (token_hash, user_id, expires_at, used)
            VALUES (?, ?, ?, 0)
            """,
            (hash_opaque_token(raw_reset_token), row["id"], now + self._config.reset_ttl_seconds),
        )
        # In production, raw_reset_token is emailed out-of-band; returned here only for verification hooks
        return 200, {"status": "reset_requested", "resetToken": raw_reset_token}

    def confirm_password_reset(
        self,
        reset_token: str,
        new_password: str,
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        if not validate_password_strength(new_password):
            return 400, {"error": "weak_password"}
        now = now_epoch if now_epoch is not None else int(time.time())
        token_hash = hash_opaque_token(reset_token)
        row = self._db.fetchone(
            "SELECT user_id, expires_at, used FROM password_reset_tokens WHERE token_hash = ?",
            (token_hash,),
        )
        if row is None or row["used"] == 1 or int(row["expires_at"]) <= now:
            return 401, {"error": "invalid_or_expired_reset_token"}

        self._db.execute(
            "UPDATE users SET password_hash = ?, updated_at = ? WHERE id = ?",
            (hash_password(new_password), now, row["user_id"]),
        )
        self._db.execute("UPDATE password_reset_tokens SET used = 1 WHERE token_hash = ?", (token_hash,))
        # Revoke all active refresh tokens on password reset
        self._db.execute("UPDATE refresh_tokens SET revoked = 1 WHERE user_id = ?", (row["user_id"],))
        return 200, {"status": "password_updated"}

    def delete_account(self, user_id: str) -> tuple[int, dict[str, Any]]:
        cur = self._db.execute("DELETE FROM users WHERE id = ?", (user_id,))
        if cur.rowcount == 0:
            return 404, {"error": "user_not_found"}
        return 200, {"status": "account_deleted"}

    def authenticate_bearer(self, auth_header: str | None, now_epoch: int | None = None) -> str | None:
        if not auth_header or not auth_header.startswith("Bearer "):
            return None
        token = auth_header[7:].strip()
        payload = verify_access_token(token, self._config.jwt_secret, now_epoch=now_epoch)
        if not payload:
            return None
        user_id = str(payload.get("sub", ""))
        if not user_id:
            return None
        exists = self._db.fetchone("SELECT id FROM users WHERE id = ?", (user_id,))
        return user_id if exists is not None else None

    def _issue_token_pair(self, user_id: str, now: int) -> dict[str, Any]:
        access_token = create_access_token(
            user_id=user_id,
            secret=self._config.jwt_secret,
            ttl_seconds=self._config.access_ttl_seconds,
            now_epoch=now,
        )
        refresh_token = secrets.token_urlsafe(40)
        self._db.execute(
            """
            INSERT INTO refresh_tokens (token_hash, user_id, expires_at, revoked)
            VALUES (?, ?, ?, 0)
            """,
            (hash_opaque_token(refresh_token), user_id, now + self._config.refresh_ttl_seconds),
        )
        return {
            "accessToken": access_token,
            "refreshToken": refresh_token,
            "expiresInSeconds": self._config.access_ttl_seconds,
        }
