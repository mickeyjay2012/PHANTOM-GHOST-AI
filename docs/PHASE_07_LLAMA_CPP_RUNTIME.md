# Phase 07 — native llama.cpp runtime bootstrap

## Goal

Package a real, reproducibly pinned llama.cpp native library in the Android
application. This is the first native-runtime milestone, not yet a claim that
Ghost can load a model or generate responses.

## Pinned dependency

- Upstream: https://github.com/ggml-org/llama.cpp
- Revision: `8b42ea7ed04fde8e42620ff2267d817b5a758469`
- Integration: CMake FetchContent from the pinned Git commit.
- JNI library: `phantom_llama_jni`
- Kotlin status wrapper: `LlamaCppRuntime`

The pinned upstream revision is used instead of a moving branch so CI builds
are reproducible and the model/runtime compatibility can be audited.

## Android build configuration

- minSdk remains 26.
- compileSdk / targetSdk remain 36.
- JDK 17.
- Android NDK 27.2.12479018.
- CMake 3.22.1.
- Requested ABIs: arm64-v8a, armeabi-v7a and x86_64.
- CPU-only build for this initial integration; no GPU backend is enabled.
- llama.cpp tests, examples, tools and server are disabled in the app build.

## What this milestone proves

A successful APK build proves that the native library compiles and is packaged
for the configured Android ABIs. At runtime, `LlamaCppRuntime.runtimeInfo()`
checks that Android can load the JNI library and returns llama.cpp build/system
information.

## What it does not prove

- No GGUF model is loaded yet.
- No tokenization, prompt formatting or text generation is wired yet.
- No performance or memory claim is made for any device.
- The Qwen3-0.6B download remains a lightweight fallback/testing artifact.
- No AI response should be displayed until real native inference succeeds.

## Next implementation steps

1. Add a safe model/session lifecycle around llama_model and llama_context.
2. Use the model's embedded chat template and tokenizer, not a guessed prompt
   format.
3. Implement bounded context and output token limits, cancellation, and
   background execution.
4. Connect the local provider to ChatModelProvider and the existing chat UI.
5. Verify actual inference with a known prompt on Android devices/emulators
   across supported ABIs. Record load time, generation speed, peak memory and
   failure behavior before calling the milestone complete.

## Build dependency note

CMake FetchContent retrieves the pinned upstream source during the native build.
The first CI build therefore requires network access to GitHub and may take
longer than Kotlin-only builds. Subsequent CI builds can use the Gradle/CMake
dependency caches.
