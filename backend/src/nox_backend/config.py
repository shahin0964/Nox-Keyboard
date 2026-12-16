from __future__ import annotations

import os
import secrets
from dataclasses import dataclass


@dataclass(frozen=True)
class BackendConfig:
    """Environment-driven backend configuration. No credentials are hardcoded."""

    jwt_secret: str
    db_path: str = "nox_backend.db"
    access_ttl_seconds: int = 900          # 15 minutes
    refresh_ttl_seconds: int = 2_592_000   # 30 days
    reset_ttl_seconds: int = 900           # 15 minutes
    rate_limit_per_minute: int = 60
    backup_retention_days: int = 90
    require_https_headers: bool = True
    openai_api_key: str = ""
    anthropic_api_key: str = ""
    gemini_api_key: str = ""

    @classmethod
    def from_env(cls) -> "BackendConfig":
        secret = os.environ.get("NOX_JWT_SECRET", "").strip()
        if not secret:
            # Ephemeral per-process fallback for local development only
            secret = secrets.token_hex(32)
        return cls(
            jwt_secret=secret,
            db_path=os.environ.get("NOX_DB_PATH", "nox_backend.db"),
            access_ttl_seconds=int(os.environ.get("NOX_ACCESS_TTL_SECONDS", "900")),
            refresh_ttl_seconds=int(os.environ.get("NOX_REFRESH_TTL_SECONDS", "2592000")),
            reset_ttl_seconds=int(os.environ.get("NOX_RESET_TTL_SECONDS", "900")),
            rate_limit_per_minute=int(os.environ.get("NOX_RATE_LIMIT_PER_MINUTE", "60")),
            backup_retention_days=int(os.environ.get("NOX_BACKUP_RETENTION_DAYS", "90")),
            require_https_headers=os.environ.get("NOX_REQUIRE_HTTPS", "true").lower() == "true",
            openai_api_key=os.environ.get("OPENAI_API_KEY", "").strip(),
            anthropic_api_key=os.environ.get("ANTHROPIC_API_KEY", "").strip(),
            gemini_api_key=os.environ.get("GEMINI_API_KEY", "").strip(),
        )
