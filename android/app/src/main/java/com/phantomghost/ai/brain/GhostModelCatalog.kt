package com.phantomghost.ai.brain

/**
 * Pinned first offline-model candidate.
 *
 * The GGUF is hosted by tauqir02 as a conversion of the unchanged
 * Qwen/Qwen3-0.6B weights. The model is downloaded only after explicit
 * user consent; it is never bundled into the APK.
 */
data class ModelCatalogEntry(
    val spec: LocalModelSpec,
    val displayName: String,
    val parameterCount: String,
    val quantization: String,
    val downloadUrl: String,
    val license: String,
    val attribution: String,
    val contextTargetTokens: Int
)

object GhostModelCatalog {
    val qwen3_0_6b_q4_k_m = ModelCatalogEntry(
        spec = LocalModelSpec(
            id = "qwen3-0.6b-q4_k_m",
            fileName = "Qwen3-0.6B-Q4_K_M.gguf",
            expectedSha256 = "373db06783953f0981572d008f183eb2167b93304f5adbf7c4ce6ed6a91ee437",
            expectedBytes = 484_220_288L
        ),
        displayName = "Qwen3 0.6B",
        parameterCount = "0.6B parameters",
        quantization = "Q4_K_M",
        downloadUrl = "https://huggingface.co/tauqir02/Qwen3-0.6B-GGUF/resolve/main/Qwen3-0.6B-Q4_K_M.gguf",
        license = "Apache-2.0",
        attribution = "Qwen Team / Alibaba Cloud; GGUF conversion and quantization by Geet Techworks (tauqir02).",
        contextTargetTokens = 2048
    )
}
