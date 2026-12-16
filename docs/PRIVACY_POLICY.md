# Nox Keyboard — Privacy Policy

**Effective Version:** 0.1.0  
**Developer:** Nox Studios (`com.nox.keyboard`)

## Core Commitments

1. **Ordinary Keystrokes Stay on Your Device:** Nox Keyboard processes typing, language composition, predictions, swipe gestures, and themes locally on your device. Ordinary keystrokes are never logged or transmitted to Nox Studios.
2. **Sensitive Field Protection:** In password, PIN, and incognito (`IME_FLAG_NO_PERSONALIZED_LEARNING`) fields, predictions, learning, swipe typing, voice typing, clipboard capture, and AI features are automatically disabled.
3. **Zero Firebase & Zero Ad Tracking:** Nox Keyboard contains no Firebase SDKs, advertising SDKs, or third-party analytics trackers.
4. **Opt-In Optional Features:**
   - **Clipboard History:** Disabled by default. When enabled, stored locally on-device with configurable retention and automatic exclusion of Android-marked sensitive clips, payment cards, tokens, and OTPs.
   - **Voice Typing:** Microphone permission is requested only when you tap the Voice button. Processing mode (on-device offline vs device speech service) is disclosed visibly in the voice panel.
   - **GIF & Sticker Search:** Disabled by default. When enabled and configured, search queries are sent to Tenor.
   - **AI Writing Assistant:** Disabled by default and requires explicit consent. Only text you explicitly submit is sent to the Nox backend gateway with `X-Nox-No-Retain: true`.
   - **Cloud Account & Sync:** Optional. Raw typing history, clipboard history, and passwords are never uploaded. Account deletion (`DELETE /v1/account`) permanently deletes all server-side user records.
