# PHANTOM GHOST — Ghost Ears Audio Capture Foundation

## Scope of this milestone

This phase adds the low-level Android microphone capture foundation only. It does not claim that speech recognition is implemented.

- Capture is foreground-only and starts only after the UI has obtained Android microphone permission and the user explicitly presses a listen control.
- Audio is exposed as bounded, short-lived 16 kHz mono PCM16 frames.
- No raw audio is written to disk or uploaded by this component.
- The consumer must stop capture when the user releases push-to-talk, navigates away, or cancels.
- The stream is bounded and drops the oldest frame if a consumer cannot keep up, preventing unbounded memory growth.

## Still to implement

1. Add a clear push-to-talk control and Android runtime permission request UX.
2. Connect a provider-neutral speech-to-text interface.
3. Evaluate offline Vosk and Whisper-compatible runtimes against device performance and language/accent accuracy.
4. Add partial/final transcript handling, cancellation, silence detection and noise tests.
5. Add TTS playback controls as a separate subsystem.
6. Only after speech input and TTS are stable, integrate the listen → transcribe → chat → speak loop.

## Acceptance checks

- Permission denied: no recording starts and the UI explains why.
- Permission granted: capture starts only after explicit user action.
- Release/cancel/navigation: capture stops and releases the microphone.
- No subscriber or slow subscriber: buffered frame memory remains bounded.
- Unsupported device or microphone failure: visible error state; no crash.
- Verify on physical low-, mid- and high-capability Android devices.

This phase is not complete until automated checks and physical-device permission, lifecycle, audio-quality and battery tests pass.
