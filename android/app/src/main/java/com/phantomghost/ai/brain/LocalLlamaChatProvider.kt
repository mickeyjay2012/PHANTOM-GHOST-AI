package com.phantomghost.ai.brain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Offline provider backed by the verified private GGUF file and llama.cpp.
 * It never sends prompts or conversation history over the network.
 */
class LocalLlamaChatProvider(
    private val modelManager: LocalModelManager,
    private val modelSpec: LocalModelSpec,
    private val threadCount: Int = Runtime.getRuntime().availableProcessors().coerceIn(2, 8),
    private val contextTokens: Int = 2048
) : ChatModelProvider {
    override val id: String = "llama.cpp.local"
    override val mode: InferenceMode = InferenceMode.OFFLINE
    override val capabilities = ModelCapabilities(
        supportsStreaming = false,
        supportsConversationHistory = true,
        supportsToolCalls = false,
        maximumContextTokens = contextTokens
    )

    override val availability: ProviderAvailability
        get() = when {
            !LlamaCppRuntime.isLibraryAvailable -> ProviderAvailability.UNAVAILABLE
            LlamaCppRuntime.isModelLoaded -> ProviderAvailability.AVAILABLE
            else -> ProviderAvailability.NOT_INSTALLED
        }

    /**
     * Verifies the exact model file before handing its path to native code.
     * Returns null on success, otherwise a user-safe diagnostic.
     */
    suspend fun prepare(): String? = withContext(Dispatchers.IO) {
        if (!LlamaCppRuntime.isLibraryAvailable) {
            return@withContext "The native llama.cpp library is unavailable."
        }
        val status = modelManager.inspect(modelSpec)
        if (status.state != LocalModelState.READY) {
            return@withContext status.detail
        }
        val modelFile = status.file
            ?: return@withContext "The verified model file could not be located."
        val result = LlamaCppRuntime.loadModel(
            absolutePath = modelFile.absolutePath,
            threads = threadCount,
            contextTokens = contextTokens
        )
        if (result == "OK") null else result
    }

    override suspend fun generate(request: ChatRequest): ChatProviderResult =
        withContext(Dispatchers.IO) {
            if (request.mode != InferenceMode.OFFLINE) {
                return@withContext ChatProviderResult.Failure(
                    ChatProviderError.INVALID_REQUEST,
                    "The local provider only accepts OFFLINE requests."
                )
            }
            val turns = request.turns
                .filter { it.role in setOf("system", "user", "assistant") && it.content.isNotBlank() }
                .takeLast(12)
            if (turns.isEmpty() || turns.none { it.role == "user" }) {
                return@withContext ChatProviderResult.Failure(
                    ChatProviderError.INVALID_REQUEST,
                    "Add a message before asking Ghost to respond."
                )
            }

            if (!LlamaCppRuntime.isModelLoaded) {
                val loadError = prepare()
                if (loadError != null) {
                    return@withContext ChatProviderResult.Failure(
                        ChatProviderError.MODEL_LOAD_FAILED,
                        loadError
                    )
                }
            }

            val generated = runCatching {
                LlamaCppRuntime.generate(turns, request.maxOutputTokens)
            }.getOrElse {
                return@withContext ChatProviderResult.Failure(
                    ChatProviderError.INFERENCE_FAILED,
                    it.message ?: "Native inference failed."
                )
            }

            if (generated.startsWith("ERROR:")) {
                val detail = generated.removePrefix("ERROR:").trim()
                val error = when {
                    detail.contains("memory", ignoreCase = true) ||
                        detail.contains("allocate", ignoreCase = true) ->
                        ChatProviderError.OUT_OF_MEMORY
                    detail.contains("too long", ignoreCase = true) ->
                        ChatProviderError.INVALID_REQUEST
                    else -> ChatProviderError.INFERENCE_FAILED
                }
                return@withContext ChatProviderResult.Failure(error, detail)
            }

            ChatProviderResult.Success(
                ChatResponse(
                    text = generated,
                    mode = InferenceMode.OFFLINE,
                    providerId = id,
                    modelId = modelSpec.id
                )
            )
        }
}
