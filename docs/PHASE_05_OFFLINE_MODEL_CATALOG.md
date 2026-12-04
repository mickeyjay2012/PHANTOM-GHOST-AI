# Phase 05 — First Offline Model Catalog

## Selected candidate
- Model: Qwen3-0.6B, GGUF Q4_K_M
- Filename: `Qwen3-0.6B-Q4_K_M.gguf`
- Exact file size: 484,220,288 bytes (461.8 MiB)
- SHA-256: `373db06783953f0981572d008f183eb2167b93304f5adbf7c4ce6ed6a91ee437`
- Format: GGUF, compatible with llama.cpp
- License: Apache-2.0 (retain the upstream license and attribution notices)
- Download source: Hugging Face model repository `tauqir02/Qwen3-0.6B-GGUF`
- Upstream weights: `Qwen/Qwen3-0.6B`, revision `c1899de289a04d12100db370d81485cdf75e47ca`
- Initial app context target: 2,048 tokens

## Why this candidate
It is a compact 0.6B-parameter model with a Q4_K_M quantization and an explicitly published file size and SHA-256. The conversion repository documents its provenance, the unchanged upstream weights, the chat template, and host-side validation.

## Important limitations
- This is a starter offline model, not a frontier-scale assistant and not a substitute for a capable cloud model.
- The conversion repository's validation notes report limited test coverage and quality caveats, including repetition and unreliable answers in some cases.
- Its published performance numbers are from a desktop host, not the target Android phone.
- No performance, speed, or stability claim is made for the Tecno Spark 50 or Zinox tablet until tested on those devices.
- Keep the initial context conservative at 2,048 tokens; memory use rises with context length.

## Safety and installation rules
- Never bundle the 484 MB model into the APK or commit it to Git.
- Never download automatically. The app must show the model name, approximate download size, source, license, and storage requirement, then wait for explicit user consent.
- Download to app-private storage using a temporary file; support cancellation and clean up incomplete downloads.
- Verify both exact byte length and SHA-256 before marking the model READY.
- Only then atomically move the verified file into its final filename.
- Do not silently switch to an online service if offline inference is unavailable.
- Provide a clear delete-model action and disclose that deleting the model does not delete chat history.

## Provenance
Model card and validation details:
https://huggingface.co/tauqir02/Qwen3-0.6B-GGUF

Original model:
https://huggingface.co/Qwen/Qwen3-0.6B

Android runtime reference:
https://github.com/ggml-org/llama.cpp/tree/master/examples/llama.android

## Current implementation status
- Pinned catalog entry added in `GhostModelCatalog.kt`.
- Existing `LocalModelManager` can inspect a file and verify exact size and SHA-256.
- No download UI or downloader is implemented yet.
- No llama.cpp runtime is linked yet.
- No inference is available yet.
