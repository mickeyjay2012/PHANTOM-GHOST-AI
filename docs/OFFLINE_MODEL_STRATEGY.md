# Ghost Core — Offline Model Strategy

## Initial device target
Primary constrained target: Android phone with 4 GB total RAM and 128 GB storage.

## First model candidate
- Model family: Qwen3
- Size: 0.6B parameters
- Task: instruction-following and general text conversation
- Deployment target: GGUF, 4-bit quantization (Q4)
- Runtime candidate: llama.cpp Android integration
- Initial context: 2,048 tokens
- Execution: local CPU-first baseline; benchmark device acceleration separately

Official model card: https://huggingface.co/Qwen/Qwen3-0.6B
Android runtime reference: https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md

## Why this size
A 4 GB Android device shares memory between the OS, app UI, inference runtime, model weights, context cache and other running apps. Starting with a 0.6B model reduces memory pressure compared with beginning at 1.5B–3B. Model file size is not the same as total runtime memory.

## Required benchmark before release
Measure on each actual device:
- Model load success and peak memory
- First-token latency and tokens per second
- RAM pressure while switching apps
- Heat and battery drain during a 10-minute conversation
- Stability across repeated prompts
- Output quality on a fixed set of everyday tasks
- Recovery after Android reclaims app memory

Do not claim support for a device until these checks pass.

## Upgrade path
Evaluate a 0.8B–1.5B candidate only if measured free RAM and thermal behavior allow it. Keep model selection behind a ModelManager interface so a future model can be swapped without rewriting the chat UI.

## Routing
- Offline: local model handles basic conversation, short summaries, simple planning and supported local tasks.
- Online: a separately configured cloud provider can handle requests that need stronger reasoning or current information.
- Offline mode must never silently pretend to have internet access.
- Clearly label when a request cannot be completed offline.

## Safety and privacy
- Do not store API keys in source control or plain preferences.
- Download models only after user consent and show file size/storage requirements.
- Make model deletion available in settings.
- Never send local conversation or memory to a cloud provider without a clear user-facing choice.
- Device automation must be permission-based and require confirmation for sensitive actions.
