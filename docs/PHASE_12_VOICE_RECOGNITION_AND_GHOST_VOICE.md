# PHANTOM GHOST — Voice Recognition and Ghost Voice Plan

Voice is a required major subsystem, not a cosmetic add-on. It is developed separately from the language model so that speech input, speaker verification and spoken output can be tested and replaced independently.

## 1. Ghost Ears — speech recognition (STT)

- Android microphone permission with a clear explanation and a visible microphone state.
- Push-to-talk first; wake-word listening is a later opt-in feature, never silently enabled.
- Offline-first recognizer adapter with a provider-neutral interface.
- Evaluate Vosk and Whisper.cpp/whisper.cpp-compatible runtimes on supported devices and languages.
- Voice activity detection (VAD), noise handling, silence timeout, partial transcripts, final transcript and cancellation.
- User-visible transcript correction before sending when appropriate.
- Measure accuracy across Nigerian English and other supported accents/languages, noisy environments, latency, memory and battery use.
- No microphone recording or background listening without a clear user action and visible status.

## 2. Ghost Voiceprint — optional speaker verification

Speaker verification is distinct from speech-to-text. It answers whether a voice resembles the enrolled speaker; it does not identify the words being spoken.

- Optional enrollment with clear consent and a re-enrollment/delete control.
- Capture several short samples and reject low-quality/noisy samples.
- Generate a local speaker embedding using a vetted model/runtime such as an ECAPA-TDNN-family implementation after license and Android compatibility review.
- Store the speaker template locally with app-private protection; do not upload raw voice samples.
- Similarity threshold must be calibrated on real devices and tested against false accepts and false rejects.
- Provide a fallback PIN/device authentication route; voice match must not be the sole protection for sensitive actions.
- Never claim voice biometrics are perfectly secure.

## 3. Ghost Voice — text-to-speech (TTS)

- Provider-neutral TTS interface with offline voices as the first target.
- Evaluate Android system TTS and a distributable offline neural voice such as Piper/ONNX Runtime after checking model and code licenses.
- Voice selection, preview, speaking rate, pitch where supported, pause/resume, stop and interruption.
- Stream or chunk long responses so speech can begin promptly.
- Keep text response available when speech synthesis is unavailable.
- Include attribution and model-license notices for every downloaded voice.

## 4. Shared audio pipeline

- Audio focus and routing for speaker, earpiece and Bluetooth.
- Sample-rate/channel conversion and bounded audio buffers.
- VAD and microphone lifecycle management.
- Cancellation and interruption across STT, model generation and TTS.
- Clear states: idle, listening, transcribing, thinking, speaking, interrupted and error.
- Battery, thermal and memory monitoring on low-, mid- and high-capability Android devices.

## 5. Implementation order and acceptance tests

1. Add audio interfaces and permission UX without changing the existing chat path.
2. Implement push-to-talk capture and offline STT; test transcript accuracy and cancellation.
3. Add offline TTS and playback controls; test interruptions and audio focus.
4. Add optional local speaker enrollment/verification with secure deletion and non-voice fallback.
5. Integrate the full listen → transcribe → chat → speak loop.
6. Consider wake-word detection only after foreground voice interaction is stable and privacy controls are clear.
7. Benchmark at least one low-resource, one mid-range and one high-end Android device.

A phase is not complete because the code compiles. It must pass automated tests and physical-device tests for accuracy, latency, memory, battery, permissions, interruption and recovery.
