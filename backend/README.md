# Nox Keyboard — Backend REST API Architecture

This directory defines the secure, versioned REST API contract for future opt-in cloud capabilities (such as downloadable language pack catalogs and release metadata).

## Architectural Principles

- **Zero Firebase:** No Firebase SDKs or proprietary BaaS lock-in.
- **HTTPS / Modern TLS Only:** Cleartext HTTP is blocked at both Android `network_security_config.xml` and `NoxApiClientFactory`.
- **Offline-First Keyboard:** Core typing, themes, clipboard, and dictionaries run 100% locally on-device.
- **Strict Privacy:** Sensitive/incognito fields never trigger network requests.

## Specifications

- [OpenAPI v1 Contract](openapi/nox-api-v1.yaml)
