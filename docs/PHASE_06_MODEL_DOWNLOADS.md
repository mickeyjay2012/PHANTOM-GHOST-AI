# Phase 06 — verified offline model downloads

## Scope

This phase adds the download and integrity-verification foundation. It does
not add a model catalogue entry, start downloads automatically, load a model,
or connect an inference runtime.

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

The existing LocalModelManager remains responsible for inspecting installed
files. A successful download is not equivalent to a working inference runtime.

## Current limitations

- No model catalogue is enabled yet.
- No model artifact has been selected or downloaded by this code.
- The UI consent, background-work scheduling, pause/resume and retry policy
  remain to be integrated.
- The runtime and model compatibility must be pinned together before release.
- Downloads require network access; offline inference will remain a separate
  capability once a compatible runtime and model are installed.

## Next steps

1. Add unit tests for invalid metadata, low storage, cancellation, size mismatch,
   checksum mismatch, redirect handling and successful installation.
2. Verify candidate model artifact metadata from its publisher and pin a
   specific runtime version that supports its GGUF architecture.
3. Add a consent screen and background download UI.
4. Integrate the native runtime only after the download path and compatibility
   checks pass.
