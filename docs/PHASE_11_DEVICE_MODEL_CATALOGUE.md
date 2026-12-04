# Phase 11 — Device-specific AI model plan

## Product decision

PHANTOM GHOST uses one shared assistant identity and capability architecture, but each client installs a model/runtime package selected for its actual platform and hardware. A device category is only the first filter; RAM, available storage, accelerator, operating system, runtime support and measured performance determine the final recommendation.

The user sees the recommended model, alternatives, approximate download size, licence, required runtime and compatibility result. The user confirms before any large model download. A successful download is not treated as proof that inference works.

## Gemma 4 evaluation baseline

Gemma 4 is the leading family to evaluate first, not an unconditional final choice for every device.

Official model-family guidance:
- E2B: mobile-oriented; text, image, audio and video input.
- E4B: mobile and laptop-oriented; text, image, audio and video input.
- 12B: laptops, desktops and small servers.
- 26B A4B: desktops and small servers.
- 31B: larger servers/workstations.

Google's LiteRT-LM currently documents E2B and E4B support. Larger Gemma 4 variants require a separately validated runtime path; do not present them as installable through the current Android LiteRT-LM path.

Official mobile LiteRT-LM bundle sizes are approximately 2.58 GB for E2B and 3.65 GB for E4B. Google's published test results include an S26 Ultra reference device, but those figures are not a promise for every Android phone. Model memory, token speed, thermals and battery usage vary substantially by device.

Gemma 4 is published under Apache-2.0. Keep model-card attribution and licence metadata with every distributed model package.

## Initial candidate map (not yet a final lock)

| User device choice | First candidate to benchmark | Alternative / upgrade path |
|---|---|---|
| Phone | Gemma 4 E2B using mobile LiteRT-LM | Gemma 4 E4B on higher-capability phones |
| Tablet | Gemma 4 E4B where hardware allows | E2B for lower-resource tablets; larger models only after separate validation |
| Laptop | Gemma 4 12B for capable machines | E4B for lower-resource laptops |
| Desktop PC | Gemma 4 26B A4B on suitable hardware | 12B for more modest systems; 31B for high-memory workstations |
| Other | Detect OS and hardware first | Do not recommend until a platform/runtime profile exists |

This is a starting test matrix, not a claim that each candidate will outperform every alternative. We should benchmark a small set of credible alternatives against Gemma 4 on the same tasks before locking the catalogue.

## Model installation requirements

Each model catalogue entry must include:
- Exact model ID, publisher and official model card.
- Exact platform package and inference runtime/version.
- Exact source URL, licence and attribution.
- Exact artifact size and verified SHA-256 digest.
- Minimum and recommended RAM, storage and accelerator requirements.
- Supported modalities and context configuration.
- Benchmark record: load success, peak RAM, first-token latency, tokens/second, stability, thermals and battery use.
- Compatibility state: supported, verified, unverified or unsupported.

Never invent a checksum, assume that two quantizations are interchangeable, or silently substitute another model. Keep downloads user-confirmed, resumable where possible, integrity-checked and stored separately from the APK.

## Runtime architecture

- Android mobile Gemma E2B/E4B: evaluate a dedicated LiteRT-LM Kotlin adapter.
- Existing GGUF/llama.cpp provider: retain behind the provider-neutral ChatModelProvider interface; do not claim it can load a .litertlm bundle.
- Laptop/desktop: select a native runtime per OS and hardware (for example llama.cpp or an appropriate platform backend) after tests.
- Online providers: optional separate provider path; never silently upload offline conversations.

The current Android build only has the llama.cpp GGUF inference path. The LiteRT-LM adapter, larger desktop clients, model package downloads and benchmark-backed auto-recommendation are not implemented yet.

## Short delivery plan

1. Finalize the catalogue schema and candidate UI.
2. Add verified Gemma E2B/E4B artifact metadata and a LiteRT-LM Android adapter.
3. Add hardware-aware recommendation and user-confirmed installation.
4. Test model load and inference on a representative phone and tablet.
5. Add desktop runtime/client packaging and benchmark 12B/26B/31B candidates.
6. Harden permissions, recovery, updates, privacy and cross-device sync.

A one-week target can reasonably produce a tested Android milestone and a documented desktop architecture. It should not be represented as a fully tested, production-ready multi-platform assistant unless the desktop clients, model runtimes, speech, vision, memory and action modules also pass their own acceptance tests.
