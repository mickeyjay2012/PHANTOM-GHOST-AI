# PHANTOM GHOST AI

**Ghost Core** is the foundation of a hybrid AI assistant designed for Android first, with a future path to desktop.

> Build a capable, trustworthy assistant through measurable engineering—not exaggerated promises.

## Product direction

Phantom Ghost aims to bring together:
- Conversational reasoning and task planning through replaceable AI providers.
- User-controlled memory with clear review, correction, export, and deletion.
- Voice input and spoken responses.
- Image and, where supported, video understanding.
- A genuine offline mode using models and capabilities available on-device.
- An online mode for cloud models and services.
- Transparent, permission-based Android integrations and automation.

The assistant's display name can be personalized by each user. The default assistant name is **Ghost**.

## Visual identity

- Obsidian-black foundations.
- Neon purple and electric blue as primary accents.
- Solar neon as a warm highlight.
- A luminous animated orb, restrained glass surfaces, clear typography, and accessible contrast.

## Platform strategy

1. Android application first.
2. Shared domain contracts and provider interfaces to keep core logic portable.
3. Desktop client only after the Android product and its interfaces are stable.

## Repository map

- `android/` — Android application and modular source.
- `docs/` — product, architecture, security, and delivery documentation.
- `backend/` — reserved for server-side services and API contracts.
- `supabase/` — database migrations and edge functions when introduced.
- `ai-models/` — model cards, setup notes, and licensing records; model binaries are not committed.

## Getting started

Open the `android/` directory in Android Studio, allow Gradle sync, then run the `app` configuration on an emulator or Android device.

See [Development Roadmap](docs/DEVELOPMENT_ROADMAP.md) before adding major features.

## Engineering principles

1. Privacy and user consent are product features.
2. Offline means core functions actually work without a network.
3. Model providers are replaceable; never hard-code the app to one vendor.
4. Sensitive actions require explicit confirmation and platform security.
5. Every feature must be tested on real supported devices.
6. Do not commit API keys, passwords, private user data, or model weights without a clear license and distribution plan.

## Current status

**Phase 01 — Foundation.** The repository is being initialized. Authentication, cloud inference, local inference, memory sync, voice, vision, and automation are planned capabilities, not yet implemented.

## License

No license has been selected yet. Until one is added, all rights are reserved by the repository owner.