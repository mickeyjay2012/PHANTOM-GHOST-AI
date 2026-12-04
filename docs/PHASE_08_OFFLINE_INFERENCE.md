# Phase 08 — first offline inference path

## Scope

Phase 08 connects the verified local GGUF file to the pinned llama.cpp Android runtime and routes the Chat screen through a real local provider.

## Implementation

- Native JNI model lifecycle loads a GGUF from app-private storage, uses CPU inference with a device-aware thread count, creates a bounded 2,048-token context, protects model/context access with a native mutex, and unloads context before model.
- Prompt construction reads the default chat template embedded in the GGUF and uses llama.cpp tokenization plus the extended batch/decode APIs. It does not hardcode Qwen-specific prompt delimiters.
- Generation uses top-k, top-p, temperature and distribution sampling. Output is capped at 256 tokens (the Chat UI requests 192). Prompts that exceed the context budget are rejected. Context memory is cleared before each request and bounded conversation history is resubmitted.
- The Kotlin provider re-checks exact file size and SHA-256 before first load, implements ChatModelProvider, reports OFFLINE mode, and does not send conversation content to a server.
- The Models tab exposes an explicit Load verified model action. Chat routes messages through the local provider and shows generated text or an explicit failure status. A loaded model can be unloaded without deleting the file.

## Current test model

The catalogue currently uses Qwen3-0.6B Q4_K_M, approximately 461.8 MiB. It is a small fallback for validating the end-to-end inference path, not the intended main intelligence model or a benchmark of final quality.

## Build verification

- Workflow: Android Build
- Run: 47343535811
- Commit: c5867dbe88dd5925232e1f7f5dbb4333c1dc4d45
- Result: successful
- Artifact: phantom-ghost-debug-apk

A successful CI build proves Kotlin/C++ compilation and APK packaging. It does not prove that a particular device can load the GGUF or generate a response. That requires an on-device test with the model downloaded and verified.

## Known limitations

- Generation is one-shot, not token-streamed.
- The current path is CPU-only.
- Context defaults to 2,048 tokens; output is capped at 256 tokens.
- Conversation history is bounded to the latest 12 messages.
- The Qwen3 fallback is not a benchmark of the future multi-device model strategy.
- The online provider is not connected.
- Runtime load time, tokens/second, peak memory, thermal behavior and physical-device compatibility have not yet been measured.

## On-device acceptance test

1. Install the APK built by run 47343535811.
2. Open Models and download the optional Qwen3 fallback (461.8 MiB).
3. Wait for exact file-size and SHA-256 verification.
4. Tap Load verified model and wait for the load result.
5. Open Chat and send a harmless test prompt: Hello. Introduce yourself.
6. Confirm the assistant reply is generated locally. Then test with internet disabled to confirm the offline path does not depend on network access.
7. If loading or generation fails, record the exact displayed error and device model/RAM so the next change is evidence-based.

Do not mark on-device inference complete until this acceptance test succeeds.