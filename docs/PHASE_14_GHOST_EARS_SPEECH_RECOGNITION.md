# PHANTOM GHOST — Ghost Ears Speech Recognition Foundation

## Engine evaluation decision

The first engine selected for integration evaluation is **sherpa-onnx**. Its Android/Kotlin API supports streaming recognition, and its inference can run locally without an internet connection. It also has separate Android components for VAD, TTS and speaker identification, which may be evaluated as later independent milestones.

Alternatives retained for benchmark comparison:

- **whisper.cpp** — strong multilingual recognition option with an Android example; compare accuracy and latency on real devices.
- **Vosk** — lightweight streaming option for devices with tighter memory and compute budgets.

This is an engineering selection for integration testing, not a claim that any engine has passed PHANTOM GHOST's accuracy tests. Nigerian English, local accents, background noise, names, and any requested local languages must be tested explicitly. Language support must be verified model-by-model; do not assume that a model supports Yoruba or Nigerian Pidgin.

## Initial English model candidate

For the first integration test, the compact sherpa-onnx streaming Zipformer English 20M model is the leading candidate. The upstream project describes it as English-only and trained on LibriSpeech; that does **not** establish accuracy for Nigerian English, local names, or noisy environments. Those need real-speaker testing before we call the model suitable. The release archive is 127,887,156 bytes (about 122 MiB), so PHANTOM GHOST shows the size and requires explicit user confirmation before downloading it. The archive is not bundled in the APK.

## Provider contract added

`SpeechToTextProvider.kt` defines a provider-neutral API:

- prepare/validate an installed model;
- start, accept PCM16 little-endian 16 kHz mono frames, finish, and cancel;
- emit partial, final, and recoverable/non-recoverable error events;
- expose recognizer state independently from microphone capture state;
- convert PCM16 frames to normalized float samples for engines such as sherpa-onnx.

No recognizer runtime or model is loaded by this contract. This keeps the base APK small and allows per-device model selection.

## Next implementation steps

1. Exercise the opt-in installer against the live release archive on a physical Android device, including retry/resume and low-storage/network failure handling.
2. Validate actual recognition quality, latency, memory use and battery impact with consenting speakers across devices and real environments.
3. Compare sherpa-onnx with whisper.cpp and Vosk on the same test phrases before choosing the long-term default engine.
4. Improve endpointing, audio focus, lifecycle cleanup and recovery based on device-test results.
5. After Ghost Ears passes real-device acceptance tests, begin the separate Ghost Voice (TTS) milestone.

## Acceptance checks

- No model download or microphone capture without explicit user action.
- Missing/corrupt model produces a clear recovery state.
- Partial and final transcripts are distinguishable.
- Cancel/navigation releases microphone and recognizer resources.
- No raw audio is persisted or uploaded by default.
- Verify accuracy for Nigerian English and supported local languages with consenting test speakers.
- Test offline operation after model installation.
- Test on physical devices; CI compilation alone does not prove recognition quality.

## Current status

- PCM microphone capture foundation: implemented; CI passed.
- Runtime permission and explicit chat-screen capture control: implemented; CI passed in Build #130.
- Provider-neutral speech recognition contract and PCM conversion: added.
- sherpa-onnx 2.0.3 streaming runtime adapter: implemented in `SherpaOnnxSpeechToTextProvider.kt`; it validates four installed model files, creates a CPU streaming recognizer, consumes PCM16 frames, emits partial/final events, and supports finish/cancel/cleanup.
- `GhostEarsSpeechInput.kt` now connects the foreground microphone PCM stream to the recognizer, displays live partial text, provides an editable final transcript, and only places it into the chat draft after the user taps `Use transcript in chat`.
- `GhostEarsModelInstaller.kt` downloads the 127,887,156-byte (about 122 MiB) sherpa-onnx release archive only after the user confirms. It resumes partial downloads with Content-Range validation, extracts only the four required files into a staging directory, rejects unsafe paths and duplicate required files, checks exact file sizes and SHA-256 digests, and activates the model only after verification. The APK does not bundle model weights.
- The installed directory is app-private: `filesDir/models/ghost-ears/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/`. The recognizer now expects the int8 encoder, int8 decoder, int8 joiner, and tokens filenames documented by sherpa-onnx.
- The chat UI offers an explicit confirmation dialog showing the approximate download size and English-only limitation. No download starts automatically.
- CI verification: Build run 47460865624 passed and uploaded the debug APK artifact. A subsequent hardening change adds Content-Range validation for resumed downloads and rejects duplicate required archive entries; that change is awaiting its own CI run.
- Physical-device transcription tests: not yet performed. The installer has not yet been exercised against the live archive on a device; CI build success proves compilation only, not successful installation or recognition accuracy.
- TTS and speaker verification: remain separate future milestones.
