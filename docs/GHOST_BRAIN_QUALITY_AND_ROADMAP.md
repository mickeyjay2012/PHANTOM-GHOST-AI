# Ghost Brain quality target and implementation roadmap

## Quality decision

The Qwen3-0.6B Q4_K_M GGUF currently in the app is a lightweight integration/test fallback only. It is not the intended production brain and must not be presented as capable of the complete PHANTOM GHOST vision.

PHANTOM GHOST must be a modular assistant. A language model provides reasoning and conversation; separate services provide speech recognition, speech synthesis, image understanding, memory retrieval, and permission-gated device actions. A model's parameter count or a successful APK build does not prove those services work.

## Candidate model direction

Evaluate the Gemma 4 family as a serious open-weight candidate, not an automatic selection:

- E2B: mobile-focused multimodal candidate for constrained phones and tablets.
- E4B: stronger mobile/laptop candidate where memory and sustained performance allow.
- 12B: higher-capability laptop/desktop candidate.
- 26B A4B and 31B: desktop/server-class options, not assumed to fit mobile devices.

Gemma 4 documentation describes text and image inputs across the family, audio input on E2B/E4B/12B, and larger context windows on the larger variants. The family documentation lists Apache 2.0 for Gemma 4. These capabilities still require runtime, quantization, licensing, and on-device acceptance checks before adoption.

Official references:
- https://gemma.ai/models/
- https://gemma.ai/models/gemma-4/model-card/
- https://blog.google/innovation-and-ai/technology/developers-tools/gemma-4/

Do not replace the current fallback or download a multi-gigabyte model until the exact artifact, quantization, checksum, runtime compatibility, memory requirements, and license have been reviewed.

## Hardware tiers

Model choice must be based on measured device capabilities, not one owner's phone:

- Mobile-light: smallest validated model and short context; prioritize responsiveness and battery.
- Mobile-capable/tablet: larger validated quantization and optional multimodal features when supported.
- Laptop/desktop: stronger dense or mixture-of-experts model when memory and compute permit.
- Self-hosted server: largest model and optional dedicated speech/vision services.

Probe available memory and storage, then validate actual load time, peak memory, token speed, thermals, and stability. Total installed RAM alone is not a sufficient fit test.

## Required subsystems

1. Ghost Brain: provider-neutral reasoning/chat, model registry, hardware-aware selection, context management, streaming and cancellation.
2. Ghost Ears: offline speech-to-text, microphone permission flow, language/noise handling, wake-word strategy and privacy controls.
3. Ghost Voice: text-to-speech, voice selection, interruption and playback controls.
4. Ghost Eyes: image input, camera permission, image preprocessing and multimodal inference.
5. Ghost Memory: opt-in local storage, search/retrieval, review/edit/delete controls and clear retention behaviour.
6. Ghost Hands: explicit, narrow Android intents and accessibility/notification permissions only where needed; confirmations for consequential actions and no silent sensitive actions.
7. Ghost Online: optional remote provider, explicit consent and clear network state. Never embed provider secrets in the APK.

## Free/offline requirement

Downloaded open-weight models can be run locally without per-request API charges, but they still require device storage, compute, battery and memory. Remote inference needs someone to pay for server compute; free tiers, when offered, have quotas and can change. Do not promise unlimited, permanently free cloud inference.

## Next implementation sequence

### Phase 10 — hardware and model qualification
- Keep Qwen3-0.6B labelled as a test fallback.
- Add a model-candidate registry with verified source, license, exact size, checksum, quantization, context and minimum hardware guidance.
- Evaluate candidate model variants on representative mobile, tablet, laptop and server hardware.
- Benchmark load time, memory, generation speed, output quality, thermal behaviour and crash rate.
- Select the first production offline text model only after evidence is collected.

### Phase 11 — production offline chat
- Add streaming output and cancel generation.
- Persist conversations locally with user controls.
- Add context summarization and robust OOM recovery.
- Keep offline mode truly offline and report provider/model status accurately.

### Phase 12 — voice
- Integrate offline speech recognition and speech synthesis as separate services.
- Add microphone permission, push-to-talk, interruption and spoken-response controls.
- Test accent, noise, latency, battery and accessibility on real devices.

### Phase 13 — vision and memory
- Add image understanding with an explicitly supported multimodal runtime.
- Add opt-in searchable memory with review/edit/delete controls.

### Phase 14 — safe device actions and online mode
- Add permission-gated, user-confirmed Android actions.
- Add optional online providers through a secure backend or user-controlled endpoint.
- Make capability and privacy state visible at all times.

## Acceptance rule

A phase is complete only when its CI checks pass and its feature is exercised on representative physical hardware. A compiled APK proves packaging, not model quality, voice accuracy, or device compatibility.