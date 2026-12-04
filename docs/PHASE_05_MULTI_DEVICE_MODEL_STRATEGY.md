# Phase 05 — Multi-device model strategy

## Decision

PHANTOM GHOST is a multi-device assistant. Android is one client, not the
hardware ceiling for model selection. The model system must support different
local model sizes, runtimes and device capabilities, plus separately configured
online providers.

## Model tiers

- Lightweight: responsive models for constrained hardware and fallback use.
- Standard: general everyday offline assistance.
- Advanced: stronger reasoning and coding on capable desktops, tablets or
  high-memory devices.
- Server class: models hosted on a machine or server with suitable compute.

These are capability tiers, not promises that a particular model runs on every
device. A model's parameter count or quantized file size is not enough to prove
that it will load or run smoothly.

## Device-aware selection

DeviceAwareModelSelector accepts a device capability snapshot and measured
runtime profiles. It checks runtime availability, free storage and available
RAM. It only labels a model RECOMMENDED when measured minimum requirements
are present and benchmarkVerified is true.

No hardware thresholds are guessed in this first implementation. Profiles
remain unverified until real tests record model load success, peak memory,
first-token latency, generation speed, stability, battery and thermal behavior.

## Existing Qwen3 0.6B catalog entry

Keep the existing pinned Qwen3 0.6B Q4_K_M entry as a lightweight candidate.
Do not treat it as the main or only Ghost model. It remains a separately
downloaded model and is not bundled in the APK.

Before adding additional downloadable models, verify each exact artifact:
publisher, model card, license, filename, quantization, byte size, checksum,
runtime support and redistribution terms. Do not invent checksums or URLs.

## Offline and online separation

- Offline providers run locally and must report InferenceMode.OFFLINE.
- Online providers use a trusted service and must report InferenceMode.ONLINE.
- Never silently send local conversations to a remote service.
- Keep API keys and provider secrets out of the APK and public repository.
- Free hosted inference is subject to provider quotas and can change. The
  offline engine should remain usable without a paid API or subscription.

## Next engineering stages

1. Implement this device/profile abstraction.
2. Add a consent-based model download manager with progress, cancellation,
   temporary files, checksum verification and atomic install.
3. Integrate a supported local inference runtime behind ChatModelProvider.
4. Benchmark on representative Android, tablet, Windows, Linux and macOS
   hardware before setting recommendation thresholds.
5. Add interchangeable online provider adapters through a secure backend.
6. Add cross-device settings and optional encrypted memory sync with explicit
   user control.

## Current implementation status

This phase adds model-tier and device-fit data structures only. It does not
download models, detect every hardware feature, integrate an inference runtime,
or claim any model has passed device benchmarks.
