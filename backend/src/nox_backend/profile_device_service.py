from __future__ import annotations

import time
import uuid
from typing import Any

from .database import BackendDatabase


class ProfileAndDeviceService:
    """Manages user profiles and registered Android devices."""

    def __init__(self, db: BackendDatabase) -> None:
        self._db = db

    def get_profile(self, user_id: str) -> tuple[int, dict[str, Any]]:
        row = self._db.fetchone(
            "SELECT id, email, display_name, preferred_locale, created_at, updated_at FROM users WHERE id = ?",
            (user_id,),
        )
        if row is None:
            return 404, {"error": "user_not_found"}
        return 200, {
            "userId": row["id"],
            "email": row["email"],
            "displayName": row["display_name"],
            "preferredLocale": row["preferred_locale"],
            "createdAt": row["created_at"],
            "updatedAt": row["updated_at"],
        }

    def update_profile(
        self,
        user_id: str,
        display_name: str | None = None,
        preferred_locale: str | None = None,
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        row = self._db.fetchone("SELECT display_name, preferred_locale FROM users WHERE id = ?", (user_id,))
        if row is None:
            return 404, {"error": "user_not_found"}

        new_name = display_name.strip() if display_name is not None else row["display_name"]
        new_locale = preferred_locale.strip() if preferred_locale is not None else row["preferred_locale"]
        if not new_name:
            return 400, {"error": "invalid_display_name"}

        now = now_epoch if now_epoch is not None else int(time.time())
        self._db.execute(
            "UPDATE users SET display_name = ?, preferred_locale = ?, updated_at = ? WHERE id = ?",
            (new_name, new_locale, now, user_id),
        )
        return self.get_profile(user_id)

    def register_device(
        self,
        user_id: str,
        device_name: str,
        platform: str,
        app_version: str,
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        clean_name = device_name.strip()
        if not clean_name:
            return 400, {"error": "invalid_device_name"}
        now = now_epoch if now_epoch is not None else int(time.time())
        device_id = str(uuid.uuid4())
        self._db.execute(
            """
            INSERT INTO devices (id, user_id, device_name, platform, app_version, last_seen_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """,
            (device_id, user_id, clean_name, platform.strip() or "android", app_version.strip() or "0.1.0", now),
        )
        return 201, {
            "deviceId": device_id,
            "deviceName": clean_name,
            "platform": platform.strip() or "android",
            "appVersion": app_version.strip() or "0.1.0",
            "lastSeenAt": now,
        }

    def list_devices(self, user_id: str) -> tuple[int, dict[str, Any]]:
        rows = self._db.fetchall(
            "SELECT id, device_name, platform, app_version, last_seen_at FROM devices WHERE user_id = ? ORDER BY last_seen_at DESC",
            (user_id,),
        )
        return 200, {
            "devices": [
                {
                    "deviceId": r["id"],
                    "deviceName": r["device_name"],
                    "platform": r["platform"],
                    "appVersion": r["app_version"],
                    "lastSeenAt": r["last_seen_at"],
                }
                for r in rows
            ]
        }
