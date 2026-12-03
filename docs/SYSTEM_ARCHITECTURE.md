# System Architecture

## High-level flow

```text
Android UI
   |
   v
Ghost Core (conversation orchestration)
   |
   +--> Context and Memory service
   |
   +--> Capability / Permission checks
   |
   v
Ghost Router
   |
   +--> Local provider (on-device model)
   |
   +--> Remote provider (server-side AI gateway)
   |
   v
Response + source/mode metadata
   |
   v
Android UI / optional speech output
```

The router must not silently send private local content to a remote provider. Remote processing should be visible and governed by user settings and consent.

## Android application layers

- **Presentation:** Jetpack Compose screens and reusable design components.
- **Domain:** use cases, models, provider interfaces, and routing policy.
- **Data:** Room-backed local persistence, repositories, and network clients.
- **Platform adapters:** Android speech, text-to-speech, intents, and permission-aware integrations.
- **Backend adapters:** authentication, AI gateway, and optional memory synchronization.

## Initial package direction

`com.phantomghost.ai`

- `app` — application entry point and navigation.
- `core/model` — shared domain types.
- `core/designsystem` — theme, colors, typography, and reusable UI.
- `core/data` — repository implementations and local persistence.
- `feature/home` — initial dashboard/chat shell.
- `feature/settings` — user preferences and capability settings.

Keep the first release small. Split a feature into its own Gradle module only when build ownership, dependency boundaries, or testing justify it.

## Provider contracts

Define interfaces before binding the app to a vendor:
- `ChatModelProvider`: receives a structured conversation and returns a response.
- `SpeechToTextProvider`: converts permitted audio input into text.
- `TextToSpeechProvider`: speaks text using a selected voice.
- `VisionProvider`: analyzes user-selected media within supported limits.
- `MemoryRepository`: manages user-scoped memory records.

Each provider should expose capability metadata, availability, execution mode, and errors.

## Offline and online routing

- Offline requests use only downloaded, compatible local resources.
- Online requests use a backend gateway; provider secrets stay on the server.
- If the requested capability is unavailable offline, explain that clearly and ask before switching online.
- Never label a cloud response as offline.
- Cache only data with an explicit retention policy.

## Future backend

A backend may provide account management, secure AI-provider routing, optional encrypted synchronization, quotas, abuse prevention, and observability. The mobile app must never contain privileged service-role keys or vendor API secrets.

## Future desktop

Keep domain contracts independent of Android APIs. A desktop client can later reuse the service contracts while implementing its own presentation and platform adapters.