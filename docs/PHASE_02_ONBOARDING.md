# Phase 02 — Onboarding Foundation

## Status
Implemented in `feature/phase-02-onboarding`. This is a UI and local-profile foundation, not a completed authentication or AI integration.

## Screen flow
1. Welcome
2. Feature overview
3. Account setup placeholder
4. Assistant and owner-name personalization
5. Setup confirmation
6. Local home screen

## Local persistence
The Android app stores the onboarding-complete flag, assistant name, and preferred owner name in app-private SharedPreferences. These values remain on the device and are not sent to a server.

## Explicitly not implemented
- Account creation, password handling, email delivery, or six-digit verification
- Cloud profile synchronization
- AI provider connection or model inference
- Voice recording, speech recognition, text-to-speech, or speaker recognition
- Camera/image/video processing
- Accessibility-based device automation
- Offline model download or inference

The account screen is intentionally a placeholder so users are not asked to enter credentials before a secure authentication flow exists.

## Device target
Initial target: Android device with 4 GB RAM and 128 GB storage. The app foundation should remain lightweight. Offline model selection and runtime limits must be validated against the exact phone chipset and Android version before integrating a model.

## Next milestone
Add a real authentication layer with secure email verification, then connect profile synchronization. Do not store passwords in SharedPreferences or commit API keys/secrets to Git.
