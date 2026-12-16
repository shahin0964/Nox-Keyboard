#!/usr/bin/env python3
"""Automated Patch 07 Voice Typing Verification Suite for Nox Keyboard."""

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
    models_kt = read_text("android/voice/src/main/kotlin/com/nox/keyboard/voice/VoiceModels.kt")
    punct_kt = read_text("android/voice/src/main/kotlin/com/nox/keyboard/voice/VoicePunctuationProcessor.kt")
    ctrl_kt = read_text("android/voice/src/main/kotlin/com/nox/keyboard/voice/AndroidSpeechVoiceController.kt")
    panel_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/VoiceTypingPanelView.kt")
    perm_kt = read_text("android/app/src/main/kotlin/com/nox/keyboard/VoicePermissionActivity.kt")
    manifest = read_text("android/app/src/main/AndroidManifest.xml")
    service_kt = read_text("android/ime/src/main/kotlin/com/nox/keyboard/ime/KeyboardService.kt")
    main_act = read_text("android/app/src/main/kotlin/com/nox/keyboard/MainActivity.kt")

    # 1. Android SpeechRecognizer & on-device offline recognition
    check("SpeechRecognizer.createOnDeviceSpeechRecognizer" in ctrl_kt, "On-device offline SpeechRecognizer integrated")
    check("SpeechRecognizer.createSpeechRecognizer" in ctrl_kt, "Standard Android SpeechRecognizer integrated")
    check("isOnDeviceRecognitionAvailable" in ctrl_kt and "EXTRA_PREFER_OFFLINE" in ctrl_kt, "Offline availability detection implemented")
    check("EXTRA_PARTIAL_RESULTS" in ctrl_kt and "onPartialResults" in ctrl_kt and "onResults" in ctrl_kt, "Partial & final results supported")
    check("EXTRA_LANGUAGE" in ctrl_kt, "Multilingual locale selection passed to SpeechRecognizer")

    # 2. On-demand microphone permission (never requested in MainActivity on startup!)
    check("android.permission.RECORD_AUDIO" in manifest, "RECORD_AUDIO permission declared in AndroidManifest.xml")
    check("android.speech.RecognitionService" in manifest, "RecognitionService <queries> declared for Android 11+")
    check("VoicePermissionActivity" in manifest and "RECORD_AUDIO" in perm_kt, "On-demand VoicePermissionActivity registered")
    check("RECORD_AUDIO" not in main_act, "MainActivity does NOT request microphone permission on startup")

    # 3. Privacy disclosure, audio focus interruption, controls, punctuation
    check("ON_DEVICE_OFFLINE" in models_kt and "EXTERNAL_SPEECH_SERVICE" in models_kt, "Local vs external processing disclosure defined")
    check("AUDIOFOCUS_LOSS" in ctrl_kt and "handleAudioInterruption" in ctrl_kt, "Microphone interruption via AudioFocus handled")
    check("pauseListening" in ctrl_kt and "stopListening" in ctrl_kt and "cancelListening" in ctrl_kt, "Start, Pause, Stop, and Cancel implemented")
    check("applySpokenPunctuation" in punct_kt, "Spoken punctuation processor implemented")
    check("Offline ready" in panel_kt and "Edit" in panel_kt, "VoiceTypingPanelView shows offline info & manual edit return")
    check("closeVoiceSession()" in service_kt and "onFinalTranscript" in service_kt, "KeyboardService cleans up voice session on hide/finish and returns for manual editing")

    # 4. Zero spoken-text logging across android/voice
    log_pattern = re.compile(r"\b(Log\.[vdiew]|println|print)\s*\(")
    for kt_file in sorted((ROOT / "android/voice/src/main/kotlin").rglob("*.kt")):
        content = kt_file.read_text(encoding="utf-8")
        check(log_pattern.search(content) is None, f"Zero audio/text logging in {kt_file.name}")

    print(f"\nSummary: {checks_passed} checks passed, {len(failures)} failed.")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
