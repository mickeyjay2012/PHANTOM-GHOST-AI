# Phase 06 — verified offline model downloads

## Scope

This phase provides a user-confirmed model catalogue download flow, integrity
verification, and an in-app status screen. It does not load a model or connect
an inference runtime.

## Download contract

Before a download can be started, the app must present the user with the
publisher, exact artifact name, source, license, expected size and the fact
that the file will be stored in private app storage. The user must explicitly
confirm the download.

Each catalogue entry must have a verified HTTPS source, exact byte count and
64-character SHA-256 checksum. Never ship placeholder values as a real model
entry. The manager rejects malformed specifications and non-HTTPS sources.

## ModelDownloadManager

The manager:

- runs synchronously and must be called from a background worker, never the UI thread;
- checks available private-storage space before starting;
- uses a temporary .part file and reports byte progress;
- supports cancellation through an AtomicBoolean;
- limits HTTPS redirects and rejects redirects to non-HTTPS URLs;
- enforces the expected maximum and final byte count;
- computes SHA-256 while streaming the file;
- installs only after the size and checksum match, using an atomic move;
- never overwrites an existing model file;
- removes incomplete temporary files after errors or cancellation.

The existing LocalModelManager is also used by the app UI to inspect a
previously installed file on a background dispatcher. The UI distinguishes a
verified file, a missing file, and an invalid file. An invalid file can be
removed only after a separate user confirmation, allowing a clean re-download.
A successful download is not equivalent to a working inference runtime.

## Current catalogue entry

The app currently offers one optional lightweight fallback/testing artifact:
Qwen3-0.6B Q4_K_M GGUF. Its publisher, exact byte count, SHA-256, source and
Apache-2.0 license are recorded in OfflineModelCatalog. It is not the main
Ghost intelligence model, and its availability does not imply that inference
is supported on every device.

## Current limitations

- The download is currently tied to the visible app screen and is not yet a
  persistent WorkManager job. Leaving the screen or process termination can
  interrupt it.
- Downloads do not yet resume from a partial byte range after a network drop.
- Retry policy and a foreground progress notification are not yet integrated.
- The runtime and model compatibility must be pinned together before release.
- A verified model file is stored locally but is not loaded for inference.

## Next steps

1. Add persistent, resumable background downloads with clear notification and
   cancellation behavior, then test interruption and recovery.
2. Add unit tests for invalid metadata, low storage, cancellation, size mismatch,
   checksum mismatch, redirect handling and successful installation.
3. Pin a compatible llama.cpp revision and Android native build configuration
   for the chosen GGUF architecture.
4. Integrate real offline inference only after native loading and generation
   are verified on supported Android ABIs; never simulate AI replies.
