# Phase 09 — interface and native bridge hardening

## Changes

- Reduced the bottom navigation from six destinations to five. The Model Manager remains reachable through Settings, which avoids compressing six labelled destinations into a phone-sized navigation bar.
- Throttled model-download progress UI updates to at most four updates per second (plus the final update). The downloader reads in small chunks; posting a new UI coroutine for every chunk could otherwise flood the main dispatcher during a large download.
- Replaced JNI modified-UTF-8 conversion for user prompts and generated model output with explicit UTF-16/UTF-8 conversion. This preserves emoji and other supplementary Unicode characters when messages cross the Java/Kotlin ↔ C++ boundary.

## Interface audit — still unfinished

The current interface is a functional foundation, not a finished product. The following work remains:

- Replace the placeholder account step with real authentication and email verification. The current screen clearly states that it does not create or verify an account.
- Improve the visual hierarchy and responsive spacing across onboarding, chat, settings and model management on both phones and tablets.
- Add a proper conversation empty state, persistent conversation history, and clearer model readiness/error states.
- Move model downloads to a lifecycle-independent worker with resumable transfers, retry handling and notification-based progress. The current download is still tied to the visible Compose screen.
- Add accessibility review: content descriptions, touch target sizing, contrast and larger text scaling.
- Add dedicated Activity, Memory and Tools functionality only when the corresponding services are implemented; keep unavailable capabilities explicitly labelled.

## Validation

A successful GitHub Actions build is required after these source changes. Physical-device testing is still required for native inference, memory use, responsiveness and layout behaviour. Test targets include a Tecno Spark 50 phone and a ZPZQ2 tablet; do not infer compatibility from CI alone.
