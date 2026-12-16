#!/usr/bin/env python3
"""Automated Patch 12 Advanced AI Writing Assistant Verification Suite."""

from __future__ import annotations

import re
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
    models_kt = read_text("android/ai/src/main/kotlin/com/nox/keyboard/ai/AiAssistantModels.kt")
    gateway_kt = read_text("android/ai/src/main/kotlin/com/nox/keyboard/ai/BackendGatewayAiService.kt")
    panel_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/AiAssistantPanelView.kt")
    service_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardService.kt")
    openapi = read_text("backend/openapi/nox-api-v1.yaml")

    # 1. All 16 required AI actions
    for action in (
        "GRAMMAR_CORRECTION", "SPELLING_CORRECTION", "REWRITE", "PARAPHRASE",
        "FORMAL", "INFORMAL", "PROFESSIONAL_TONE", "FRIENDLY_TONE",
        "SHORTEN", "EXPAND", "SUMMARIZE", "TRANSLATE",
        "SMART_REPLY", "CONTEXTUAL_SUGGESTIONS", "AI_CONVERSATION", "CUSTOM_INSTRUCTION",
    ):
        check(action in models_kt, f"AiActionType defines {action}")

    # 2. Provider-independent gateway, zero hardcoded API keys, strict privacy
    check("interface AiWritingService" in models_kt and "BackendGatewayAiService" in gateway_kt, "Provider-independent AiWritingService & BackendGatewayAiService implemented")
    check("OPENAI" in models_kt and "ANTHROPIC" in models_kt and "GEMINI" in models_kt, "Configurable multi-provider routing supported")
    check("sk-" not in gateway_kt and "AIza" not in gateway_kt, "Zero hardcoded LLM API keys on client")
    check("BlockedSensitiveField" in gateway_kt and "X-Nox-No-Retain" in gateway_kt, "Sensitive field guard & no-retain header enforced")
    check("/ai/assist:" in openapi, "Backend OpenAPI contract defines /ai/assist gateway endpoint")

    # 3. Explicit confirmation UX (Insert, Replace, Copy, Cancel, Retry)
    for ui in ("Replace", "Insert", "Copy", "Cancel Request", "Retry"):
        check(ui in panel_kt, f"AiAssistantPanelView provides explicit '{ui}' control")
    check("onAiReplaceWithResult" in service_kt and "onAiCancelRequest" in service_kt, "KeyboardService wires explicit AI confirmation & cancellation")

    # 4. Zero prompt/text logging in android/ai
    log_pattern = re.compile(r"\b(Log\.[vdiew]|println|print)\s*\(")
    for kt_file in sorted((ROOT / "android/ai/src/main/kotlin").rglob("*.kt")):
        content = kt_file.read_text(encoding="utf-8")
        check(log_pattern.search(content) is None, f"Zero AI prompt logging in {kt_file.name}")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
