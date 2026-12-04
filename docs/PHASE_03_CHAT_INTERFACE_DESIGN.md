# PHANTOM GHOST — Main Assistant Interface Design

Status: design specification; implementation and device validation remain pending.

## Goal

Define the primary screen users see after onboarding. It should feel like a capable personal assistant, not a generic messaging clone. The supplied PHANTOM GHOST logo remains the brand source of truth; do not substitute generated artwork for it.

## Visual system

- Background: obsidian black (#080A12).
- Primary accent: electric cyan (#00E5FF).
- Secondary accent: restrained neon purple (#9B5CFF).
- Text: white for primary content, muted blue-gray for supporting content.
- Avoid gold/yellow, excessive bloom, glitter, and large glossy effects.
- Use generous spacing, readable text sizes, clear focus states, and accessible contrast.
- The orb is a supporting focal element, not a permanent obstruction to the conversation.

## Screen layout

### 1. Top app bar
- Left: compact approved Phantom Ghost emblem.
- Center/left: user-selected assistant name and a small status label.
- Right: profile/settings action.
- Status must distinguish: Offline model ready, Online connected, Switching, or Not configured. Never show “Online” or “Offline AI ready” unless the corresponding service is actually working.

### 2. Conversation canvas
- Initial state: compact orb, short welcome line, and three suggested starter actions.
- Active conversation: user and assistant message bubbles with distinct alignment and subtle surface contrast.
- Assistant messages support streaming text, copy, retry, and a clear error state when a provider fails.
- Long conversations scroll independently; the composer and navigation must remain accessible.
- Show a small timestamp or grouping only when useful; avoid clutter.

### 3. Composer
- Multiline text field with a clear placeholder.
- Send button enabled only when text is present.
- Attachment action opens a user-selected image/document picker when implemented.
- Microphone action is disabled until speech recognition and permission handling are implemented; show a truthful explanation rather than a fake recording animation.
- Sending must not erase a message if the provider returns an error.

### 4. Mode and capability indicators
- A compact mode selector for Auto / Online / Offline, but unavailable modes must be disabled and explained.
- Show which model/provider is responding.
- Do not silently upload conversation content. Online processing must be explicit and disclosed.

### 5. Bottom navigation
- Chat
- Memory
- Tools
- Activity / System
- Settings

Use icons with text labels or another accessible selected-state treatment. Navigation should remain stable and must not scroll away with the conversation.

## Required interaction states

- First launch after setup.
- Empty conversation.
- User composing text.
- Sending / waiting.
- Streaming response.
- Response complete.
- Network unavailable.
- Offline model missing.
- Provider error with retry.
- Permission denied for microphone or attachments.
- Long conversation and keyboard-open layouts.

## Accessibility and device constraints

- Target a 4 GB RAM Android phone first.
- Keep animation subtle and avoid continuously running heavy effects.
- Support narrow screens and system font scaling.
- Respect Android edge-to-edge insets and keyboard/IME resizing.
- Provide semantic labels for icon-only actions and visible focus indication.
- Keep touch targets comfortably usable.

## Acceptance checklist

- Main content fits a small phone without horizontal scrolling.
- Composer remains visible above the keyboard.
- Conversation list scrolls independently from the top bar and composer.
- Buttons and mode labels reflect real capability state.
- Empty, loading, error, and offline states are visually distinct.
- No camera, microphone, cloud, or model feature is represented as active before integration.
- The supplied logo is used without changing its silhouette, colors, or proportions.
- Build succeeds and screen is checked on the Tecno Spark 50 and Zinox Pro 2 before this phase is marked complete.

## Next implementation sequence

1. Refactor the current single-file screen into reusable Compose components.
2. Implement the persistent top bar, independently scrolling conversation area, and bottom composer.
3. Add bottom navigation for Chat, Memory, Tools, Activity, and Settings.
4. Add deterministic local preview states for empty, sending, and error conditions.
5. Add UI tests and run a Gradle build.
6. Integrate the original logo files after the user supplies the source images.
