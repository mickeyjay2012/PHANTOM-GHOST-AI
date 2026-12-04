# PHANTOM GHOST — Ghost Ears Speech Recognition Foundation

## Engine evaluation decision

The first engine selected for integration evaluation is **sherpa-onnx**. Its Android/Kotlin API supports streaming recognition, and its inference can run locally without an internet connection. It also has separate Android components for VAD, TTS and speaker identification, which may be evaluated as later independent milestones.

Alternatives retained for benchmark comparison:

- **whisper.cpp** — strong multilingual recognition option with an Android example; compare accuracy and latency on real devices.
- **Vosk** — lightweight streaming option for devices with tighter memory and compute budgets.

This is an engineering selection for integration testing, not a claim that any engine has passed PHANTOM GHOST's accuracy tests. Nigerian English, local accents, background noise, names, and any requested local languages must be tested explicitly. Language support must be verified model-by-model; do not assume that a model supports Yoruba or Nigerian Pidgin.

## Initial English model candidate

For the first integration test, the compact sherpa-onnx streaming Zipformer English 20M model is the leading candidate. The upstream project describes it as English-only and trained on LibriSpeech; that does **not** establish accuracy for Nigerian English, local names, or noisy environments. Those need real-speaker testing before we call the model suitable. Its mobile archive is about 107.6 MB, so PHANTOM GHOST must show the size and require explicit user confirmation before downloading it. No model archive is downloaded by this code change.

## Provider contract added

`SpeechToTextProvider.kt` defines a provider-neutral API:

- prepare/validate an installed model;
- start, accept PCM16 little-endian 16 kHz mono frames, finish, and cancel;
- emit partial, final, and recoverable/non-recoverable error events;
- expose recognizer state independently from microphone capture state;
- convert PCM16 frames to normalized float samples for engines such as sherpa-onnx.

No recognizer runtime or model is loaded by this contract. This keeps the base APK small and allows per-device model selection.

## Next implementation steps

1. Pin a sherpa-onnx release and add its Android AAR/native libraries for the supported ABIs.
2. Benchmark and maintain the opt-in, resumable, integrity-verified streaming ASR model installer; do not bundle model weights in the APK.
3. Implement a sherpa-onnx adapter that consumes the existing bounded PCM frame stream.
4. Display partial/final transcripts and allow users to edit text before sending it to the chat brain.
5. Add cancellation, silence/endpoint handling, audio focus and lifecycle cleanup.
6. Benchmark memory, latency, battery and recognition accuracy on low-, mid- and high-capability Android devices.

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
- `GhostEarsModelInstaller.kt` now downloads the official 127,887,156-byte (about 122 MiB) sherpa-onnx release archive only after the user confirms. It resumes partial downloads when the server supports HTTP Range, extracts only the four required files into a staging directory, rejects unsafe archive paths, checks exact file sizes and SHA-256 digests, and activates the model only after verification. The APK does not bundle model weights.
- The installed directory is app-private: `filesDir/models/ghost-ears/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/`. The recognizer now expects the int8 encoder, int8 decoder, int8 joiner, and tokens filenames documented by sherpa-onnx.
- The chat UI offers an explicit confirmation dialog showing the approximate download size and English-only limitation. No download starts automatically.
- Physical-device transcription tests: not yet performed. The installer has not yet been exercised against the live archive on a device; CI build success will prove compilation only.
- TTS and speaker verification: remain separate future milestones.
