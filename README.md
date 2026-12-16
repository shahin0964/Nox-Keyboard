# Nox Keyboard

**Organization:** Nox Studios  
**Application Name:** Nox Keyboard  
**Package Name:** `com.nox.keyboard`  
**Platform:** Android (Native Kotlin IME + Flutter Companion Application)  
**Architecture:** Modular Hybrid Architecture

---

## Overview

Nox Keyboard is a production-grade Android system keyboard built with a strict separation of concerns:

- **Native Android Layer (`android/`):** Kotlin-based `InputMethodService` and native Android View rendering for low-latency, memory-safe typing, backed by Room, DataStore, WorkManager, and a secure REST API layer.
- **Flutter Companion Layer (`flutter_app/`):** Flutter & Dart companion application for keyboard setup, settings, themes, and management, communicating with the native layer over typed Platform Channels.
- **Backend API Contract (`backend/`):** Versioned OpenAPI specification for future opt-in cloud features (zero Firebase dependencies).

## Repository Layout

```text
Nox-Keyboard/
├── android/            # Multi-module Gradle project (app, core, ime, engine, languages, themes, ai, clipboard, voice, security)
├── flutter_app/        # Flutter companion application & design system tokens
├── backend/            # Secure REST API contract (OpenAPI v1)
├── tests/              # Cross-layer foundation verification suite
└── docs/               # Architecture, modules, channels, design system, and build guides
```

## Documentation

- [Architecture Overview](docs/ARCHITECTURE.md)
- [Module Catalog](docs/MODULES.md)
- [Platform Channel Protocol](docs/PLATFORM_CHANNELS.md)
- [Design System Tokens](docs/DESIGN_SYSTEM.md)
- [Build & Environment Configuration](docs/BUILD_AND_ENVIRONMENTS.md)

## Patch Status

- **Patch 01 — Project Foundation:** Complete (modular architecture, build configs, design tokens, platform channel contracts, test infrastructure, documentation).
