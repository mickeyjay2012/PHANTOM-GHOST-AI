# Development Roadmap

The roadmap is ordered by dependency. A phase is complete only when its acceptance checks pass.

## Phase 01 — Foundation
- Establish repository conventions and architecture.
- Create a launchable Android Compose application.
- Add the initial visual design tokens and home shell.
- Document privacy, security, and delivery principles.

**Acceptance:** Gradle sync and app build succeed; app launches; no secrets are committed.

## Phase 02 — Product shell
- Onboarding and settings navigation.
- Assistant naming and user preferences.
- Responsive layouts and accessibility checks.

## Phase 03 — Conversation foundation
- Provider-neutral conversation models.
- Mock provider for deterministic UI development.
- Loading, cancellation, error, and retry states.

## Phase 04 — Secure accounts and backend
- Choose authentication and account recovery flow.
- Add server-side AI gateway.
- Enforce per-user authorization and quotas.
- Keep provider secrets server-side.

## Phase 05 — Memory
- User-approved memory creation.
- Inspect, edit, disable, export, and delete controls.
- Retention and synchronization policy.

## Phase 06 — Online intelligence
- Integrate one provider through the gateway.
- Add provider timeouts, cost controls, and fallback handling.
- Evaluate answer quality with a fixed test set.

## Phase 07 — Voice
- Push-to-talk speech recognition first.
- Spoken response and playback controls.
- Clear microphone state and permission handling.
- Wake-word support only after battery and privacy evaluation.

## Phase 08 — Offline intelligence
- Device capability detection and model download management.
- Local inference adapter and offline status.
- Network-disabled acceptance tests.
- Graceful handling for devices that cannot run a chosen model.

## Phase 09 — Vision
- User-selected image understanding.
- Video support only for tested formats and bounded processing.
- Clear upload/local-processing indicators.

## Phase 10 — Device integrations
- Begin with safe Android intents and explicit user actions.
- Add supported accessibility integrations only for transparent, user-authorized workflows.
- Require confirmation for consequential actions.
- Never bypass lock screens, platform safeguards, or user consent.

## Phase 11 — Hardening and release
- Privacy review, security testing, crash reporting policy.
- Battery, storage, latency, and accessibility testing.
- Closed testing, feedback, and staged rollout.

## Working method

For every feature:
1. Define the user value and limitations.
2. Write the interface and acceptance criteria.
3. Implement the smallest working version.
4. Add unit and integration tests.
5. Test on a real device when platform behavior is involved.
6. Update documentation and release notes.

Do not start every advanced subsystem at once. A reliable core is more valuable than a large collection of nonfunctional placeholders.