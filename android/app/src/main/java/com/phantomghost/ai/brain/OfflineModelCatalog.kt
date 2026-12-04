package com.phantomghost.ai.brain

/**
 * A small fallback model for validating the download flow.
 *
 * This is not the primary intelligence model and is not marked runtime-ready.
 * Artifact size and SHA-256 are published by the GGUF converter/publisher.
 */
object OfflineModelCatalog {
    val qwen3LightweightFallback = DownloadableModelSpec(
        id = "qwen3-0.6b-q4km-fallback",
        publisher = "Geet Techworks (GGUF conversion of Qwen Team Qwen3-0.6B)",
        fileName = "Qwen3-0.6B-Q4_K_M.gguf",
        sourceUrl = "https://huggingface.co/tauqir02/Qwen3-0.6B-GGUF/resolve/main/Qwen3-0.6B-Q4_K_M.gguf",
        licenseName = "Apache License 2.0",
        licenseUrl = "https://www.apache.org/licenses/LICENSE-2.0",
        expectedBytes = 484_220_288L,
        expectedSha256 = "373db06783953f0981572d008f183eb2167b93304f5adbf7c4ce6ed6a91ee437"
    )
}
