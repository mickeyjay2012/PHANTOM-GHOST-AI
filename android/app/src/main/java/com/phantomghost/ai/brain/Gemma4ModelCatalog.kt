package com.phantomghost.ai.brain

/**
 * Verified LiteRT-LM model artifacts.
 *
 * The E2B package metadata below is pinned to the official LiteRT Community
 * Hugging Face artifact. Its byte count and SHA-256 are cross-checked against
 * the upstream object before the downloader is allowed to install it.
 */
object Gemma4ModelCatalog {
    val gemma4E2bIt = DownloadableModelSpec(
        id = "gemma-4-e2b-it-litertlm",
        publisher = "LiteRT Community (Google AI Edge)",
        fileName = "gemma-4-E2B-it.litertlm",
        sourceUrl = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm",
        licenseName = "Apache License 2.0",
        licenseUrl = "https://www.apache.org/licenses/LICENSE-2.0",
        expectedBytes = 2_588_147_712L,
        expectedSha256 = "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c"
    )
}
