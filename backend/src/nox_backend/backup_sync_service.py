from __future__ import annotations

import json
import time
import uuid
from typing import Any

from .config import BackendConfig
from .database import BackendDatabase

ALLOWED_BACKUP_TYPES = {"settings", "dictionary", "theme"}
FORBIDDEN_KEYS = {"raw_typing_history", "clipboard_history", "passwords", "pin_codes"}


class BackupAndSyncService:
    """
    Optional cloud backup, restoration, retention pruning, and conflict-aware settings sync.
    Strictly blocks uploading raw typing history, clipboard history, or passwords.
    """

    def __init__(self, db: BackendDatabase, config: BackendConfig) -> None:
        self._db = db
        self._config = config

    def save_backup(
        self,
        user_id: str,
        backup_type: str,
        payload: dict[str, Any],
        explicit_opt_in: bool = False,
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        if backup_type not in ALLOWED_BACKUP_TYPES:
            return 400, {"error": "unsupported_backup_type"}
        if backup_type == "dictionary" and not explicit_opt_in:
            return 403, {"error": "dictionary_backup_requires_explicit_opt_in"}
        if self._contains_forbidden_data(payload):
            return 400, {"error": "forbidden_sensitive_data_in_backup"}

        now = now_epoch if now_epoch is not None else int(time.time())
        expires_at = now + (self._config.backup_retention_days * 86_400)
        encoded = json.dumps(payload, separators=(",", ":"))

        existing = self._db.fetchone(
            "SELECT id, version FROM backups WHERE user_id = ? AND backup_type = ?",
            (user_id, backup_type),
        )
        if existing is not None:
            new_version = int(existing["version"]) + 1
            self._db.execute(
                """
                UPDATE backups SET payload_json = ?, version = ?, updated_at = ?, expires_at = ?
                WHERE id = ?
                """,
                (encoded, new_version, now, expires_at, existing["id"]),
            )
            backup_id = existing["id"]
        else:
            backup_id = str(uuid.uuid4())
            new_version = 1
            self._db.execute(
                """
                INSERT INTO backups (id, user_id, backup_type, payload_json, version, updated_at, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                (backup_id, user_id, backup_type, encoded, new_version, now, expires_at),
            )

        return 200, {
            "backupId": backup_id,
            "backupType": backup_type,
            "version": new_version,
            "updatedAt": now,
            "expiresAt": expires_at,
        }

    def restore_backup(
        self,
        user_id: str,
        backup_type: str,
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        if backup_type not in ALLOWED_BACKUP_TYPES:
            return 400, {"error": "unsupported_backup_type"}
        now = now_epoch if now_epoch is not None else int(time.time())
        row = self._db.fetchone(
            "SELECT id, payload_json, version, updated_at, expires_at FROM backups WHERE user_id = ? AND backup_type = ?",
            (user_id, backup_type),
        )
        if row is None or int(row["expires_at"]) <= now:
            return 404, {"error": "backup_not_found"}
        return 200, {
            "backupId": row["id"],
            "backupType": backup_type,
            "version": row["version"],
            "updatedAt": row["updated_at"],
            "payload": json.loads(row["payload_json"]),
        }

    def prune_expired_backups(self, now_epoch: int | None = None) -> int:
        now = now_epoch if now_epoch is not None else int(time.time())
        cur = self._db.execute("DELETE FROM backups WHERE expires_at <= ?", (now,))
        return cur.rowcount

    def sync_settings(
        self,
        user_id: str,
        client_revision: int,
        client_payload: dict[str, Any],
        conflict_strategy: str = "merge",
        now_epoch: int | None = None,
    ) -> tuple[int, dict[str, Any]]:
        if self._contains_forbidden_data(client_payload):
            return 400, {"error": "forbidden_sensitive_data_in_sync"}
        if conflict_strategy not in {"merge", "client_wins", "server_wins"}:
            return 400, {"error": "invalid_conflict_strategy"}

        now = now_epoch if now_epoch is not None else int(time.time())
        row = self._db.fetchone(
            "SELECT payload_json, revision FROM sync_state WHERE user_id = ? AND namespace = 'settings'",
            (user_id,),
        )

        if row is None:
            new_rev = 1
            self._db.execute(
                """
                INSERT INTO sync_state (user_id, namespace, payload_json, revision, updated_at)
                VALUES (?, 'settings', ?, ?, ?)
                """,
                (user_id, json.dumps(client_payload, separators=(",", ":")), new_rev, now),
            )
            return 200, {
                "revision": new_rev,
                "conflictResolved": False,
                "payload": client_payload,
            }

        server_rev = int(row["revision"])
        server_payload = json.loads(row["payload_json"])
        has_conflict = client_revision < server_rev

        if not has_conflict:
            resolved_payload = {**server_payload, **client_payload}
        elif conflict_strategy == "server_wins":
            resolved_payload = server_payload
        elif conflict_strategy == "client_wins":
            resolved_payload = client_payload
        else:
            # Deterministic key-level merge: preserve server keys and apply non-null client updates
            resolved_payload = {**server_payload, **{k: v for k, v in client_payload.items() if v is not None}}

        new_rev = server_rev + 1
        self._db.execute(
            """
            UPDATE sync_state SET payload_json = ?, revision = ?, updated_at = ?
            WHERE user_id = ? AND namespace = 'settings'
            """,
            (json.dumps(resolved_payload, separators=(",", ":")), new_rev, now, user_id),
        )
        return 200, {
            "revision": new_rev,
            "conflictResolved": has_conflict,
            "strategyUsed": conflict_strategy if has_conflict else "fast_forward",
            "payload": resolved_payload,
        }

    def _contains_forbidden_data(self, payload: dict[str, Any]) -> bool:
        for key in payload.keys():
            if str(key).lower() in FORBIDDEN_KEYS:
                return True
        return False
