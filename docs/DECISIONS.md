# Architecture Decision Records

## ADR-001: Android first
**Status:** Accepted

Build the first client for Android using Kotlin and Jetpack Compose. Keep domain interfaces portable so a desktop client remains possible later.

## ADR-002: Hybrid model architecture
**Status:** Accepted

Support local and remote providers behind stable interfaces. The app must identify which execution mode handled a request and must not silently change modes when doing so changes data privacy.

## ADR-003: Backend secret isolation
**Status:** Accepted

Vendor AI credentials and privileged backend secrets remain server-side. The Android package contains no privileged secrets.

## ADR-004: Start with a modular monolith
**Status:** Accepted

Begin with a small number of cohesive modules/packages. Introduce additional Gradle modules only when they provide a real boundary or testing benefit.

## ADR-005: Voice is personalization, not authentication
**Status:** Accepted

Voice recognition may personalize the interaction but cannot independently authorize sensitive actions.