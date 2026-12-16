from __future__ import annotations

import json
import urllib.error
import urllib.request
from typing import Any, Callable

from .config import BackendConfig

ALLOWED_PROVIDERS = {"auto", "openai", "anthropic", "gemini"}


class AiGatewayService:
    """
    Server-side AI provider router.
    Credentials remain strictly in server environment variables; prompts are never logged or stored.
    """

    def __init__(
        self,
        config: BackendConfig,
        http_sender: Callable[[str, dict[str, str], dict[str, Any]], tuple[int, dict[str, Any]]] | None = None,
    ) -> None:
        self._config = config
        self._http_sender = http_sender or self._default_https_post

    def route_request(self, payload: dict[str, Any]) -> tuple[int, dict[str, Any]]:
        action = str(payload.get("action", "")).strip()
        text = str(payload.get("text", "")).strip()
        provider = str(payload.get("provider", "auto")).strip().lower()

        if not action or not text:
            return 400, {"error": "invalid_ai_request"}
        if len(text) > 8000:
            return 400, {"error": "input_exceeds_max_length"}
        if provider not in ALLOWED_PROVIDERS:
            return 400, {"error": "unsupported_provider"}

        selected_provider, api_key = self._resolve_provider(provider)
        if not selected_provider or not api_key:
            return 503, {"error": "ai_provider_not_configured"}

        if selected_provider == "openai":
            status, body = self._http_sender(
                "https://api.openai.com/v1/chat/completions",
                {
                    "Authorization": f"Bearer {api_key}",
                    "Content-Type": "application/json",
                },
                {
                    "model": "gpt-4o-mini",
                    "messages": [
                        {"role": "system", "content": f"Nox Keyboard writing assistant action: {action}"},
                        {"role": "user", "content": text},
                    ],
                },
            )
            if status != 200:
                return 502, {"error": "upstream_provider_error", "upstreamStatus": status}
            choices = body.get("choices") or []
            output = ""
            if choices and isinstance(choices[0], dict):
                output = str(choices[0].get("message", {}).get("content", "")).strip()
            if not output:
                return 502, {"error": "empty_upstream_output"}
            return 200, {"outputText": output, "providerUsed": "openai"}

        return 503, {"error": "provider_adapter_not_enabled"}

    def _resolve_provider(self, requested: str) -> tuple[str | None, str]:
        if requested == "openai":
            return ("openai", self._config.openai_api_key) if self._config.openai_api_key else (None, "")
        if requested == "anthropic":
            return ("anthropic", self._config.anthropic_api_key) if self._config.anthropic_api_key else (None, "")
        if requested == "gemini":
            return ("gemini", self._config.gemini_api_key) if self._config.gemini_api_key else (None, "")
        # auto
        if self._config.openai_api_key:
            return "openai", self._config.openai_api_key
        if self._config.anthropic_api_key:
            return "anthropic", self._config.anthropic_api_key
        if self._config.gemini_api_key:
            return "gemini", self._config.gemini_api_key
        return None, ""

    @staticmethod
    def _default_https_post(
        url: str,
        headers: dict[str, str],
        body: dict[str, Any],
    ) -> tuple[int, dict[str, Any]]:
        req = urllib.request.Request(
            url,
            data=json.dumps(body).encode("utf-8"),
            headers=headers,
            method="POST",
        )
        try:
            with urllib.request.urlopen(req, timeout=20) as resp:
                raw = resp.read().decode("utf-8")
                return resp.status, json.loads(raw)
        except urllib.error.HTTPError as err:
            return err.code, {}
        except Exception:
            return 502, {}
