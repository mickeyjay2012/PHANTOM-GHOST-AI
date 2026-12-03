# Security and Privacy Architecture

## Security baseline

- Use HTTPS for all network traffic.
- Keep provider API keys and privileged backend secrets off the device.
- Scope all user data by authenticated user identity and enforce authorization server-side.
- Store sensitive local data using Android-supported secure storage patterns.
- Minimize collection and define retention before collecting data.
- Avoid logging prompts, transcripts, credentials, or personal content by default.
- Provide account and data deletion workflows.

## Voice and identity

Voice personalization may improve the experience, but voice similarity is not reliable proof of identity. Never use a voice match alone to authorize sensitive actions, account recovery, purchases, or disclosure of private data. Use Android biometrics, device authentication, or explicit confirmation as appropriate.

Microphone use must be visible and permission-based. Do not record continuously without clear, informed user control.

## Device automation

- Request only the permissions needed for a clearly explained feature.
- Prefer Android intents and documented APIs.
- Accessibility services must be transparent, user-enabled, and limited to their declared purpose.
- Do not bypass lock screens, security prompts, or platform restrictions.
- Confirm consequential actions before execution.
- Provide a clear way to stop or revoke automation.

## Media handling

Process selected images, audio, and video only for the stated purpose. Explain when media leaves the device. Apply size and duration limits and delete temporary files when no longer needed.

## Memory controls

Users should be able to inspect, correct, disable, export, and delete saved memory. Do not silently infer or store sensitive information. Synchronization must be opt-in and protected by server-side authorization.

## Incident readiness

Before public release, document a security contact, dependency update process, backup/restore policy, and incident response procedure.