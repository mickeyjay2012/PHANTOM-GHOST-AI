# Phase 04 — Ghost Brain Foundation

## Goal
Introduce a provider-neutral AI layer so the Android interface can later use an on-device model or an explicitly selected online service without coupling the UI to one vendor.

## Implemented in this milestone
- `ChatModelProvider` contract in `com.phantomghost.ai.brain`.
- Shared request and response models.
- Explicit OFFLINE and ONLINE execution modes.
- Availability and capability metadata.
- Typed failure states, including model-not-installed, network-required, consent-required and out-of-memory.

## Initial offline target
- Candidate: Qwen3 0.6B, GGUF, 4-bit quantization.
- Runtime candidate: llama.cpp Android.
- Initial context target: 2,048 tokens.
- CPU-first baseline; device acceleration must be benchmarked separately.

## Integration sequence
1. Add and validate the provider contract.
2. Add a local model manager with explicit user consent before model download.
3. Integrate a compatible llama.cpp Android runtime and load a model from app-private storage.
4. Implement background inference with cancellation and memory-pressure handling.
5. Connect the chat UI to the provider through a repository/use-case layer.
6. Add an online gateway only after user-visible mode selection and consent are implemented.

## Device validation before claiming support
On each target device measure model load success, peak memory, first-token latency, tokens per second, thermal behavior, battery use, repeated-prompt stability and recovery after Android reclaims memory.

## Privacy and security
- Do not bundle privileged API keys in the APK.
- Do not send local conversation content online without clear user choice.
- Do not silently switch from offline to online mode.
- Show the active execution mode and explain unavailable capabilities.
- Model downloads must show storage requirements and allow cancellation and deletion.

## Current limitations
This commit defines contracts only. No model is downloaded, no inference runtime is linked, and no AI responses are generated yet.
