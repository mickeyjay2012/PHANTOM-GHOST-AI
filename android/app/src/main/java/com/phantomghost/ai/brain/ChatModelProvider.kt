package com.phantomghost.ai.brain

/**
 * Provider-neutral contract for Ghost Brain.
 *
 * Implementations must report their real availability and execution mode.
 * A provider must never claim to be offline when it sends data to a server.
 */
enum class InferenceMode {
    OFFLINE,
    ONLINE
}

enum class ProviderAvailability {
    AVAILABLE,
    NOT_INSTALLED,
    NOT_CONFIGURED,
    BUSY,
    UNAVAILABLE
}

data class ModelCapabilities(
    val supportsStreaming: Boolean = false,
    val supportsConversationHistory: Boolean = true,
    val supportsToolCalls: Boolean = false,
    val maximumContextTokens: Int? = null
)

data class ChatTurn(
    val role: String,
    val content: String
)

data class ChatRequest(
    val conversationId: String,
    val turns: List<ChatTurn>,
    val mode: InferenceMode,
    val maxOutputTokens: Int = 512
)

data class ChatResponse(
    val text: String,
    val mode: InferenceMode,
    val providerId: String,
    val modelId: String
)

sealed interface ChatProviderResult {
    data class Success(val response: ChatResponse) : ChatProviderResult
    data class Failure(val reason: ChatProviderError, val detail: String? = null) : ChatProviderResult
}

enum class ChatProviderError {
    NOT_AVAILABLE,
    MODEL_NOT_INSTALLED,
    NETWORK_REQUIRED,
    CONSENT_REQUIRED,
    INVALID_REQUEST,
    OUT_OF_MEMORY,
    MODEL_LOAD_FAILED,
    INFERENCE_FAILED,
    CANCELLED,
    UNKNOWN
}

/**
 * Common interface for local and remote inference providers.
 *
 * Remote implementations must keep provider secrets on a trusted backend,
 * never in the Android application or source control.
 */
interface ChatModelProvider {
    val id: String
    val mode: InferenceMode
    val availability: ProviderAvailability
    val capabilities: ModelCapabilities

    suspend fun generate(request: ChatRequest): ChatProviderResult
}
