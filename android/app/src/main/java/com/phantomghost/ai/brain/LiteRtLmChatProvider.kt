package com.phantomghost.ai.brain

import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline chat provider for verified .litertlm model files.
 *
 * This provider is deliberately separate from LocalLlamaChatProvider:
 * GGUF files remain owned by llama.cpp, while LiteRT-LM owns .litertlm files.
 * The caller must supply a file that has already passed the model catalogue's
 * size and SHA-256 checks. Engine initialization and inference run on IO.
 */
class LiteRtLmChatProvider(
    private val modelDirectory: File,
    private val modelSpec: LocalModelSpec,
    private val modelId: String,
    private val systemInstruction: String = "You are PHANTOM GHOST, a helpful personal AI assistant.",
) : ChatModelProvider, AutoCloseable {
    override val id: String = "litert-lm.android"
    override val mode: InferenceMode = InferenceMode.OFFLINE
    override val capabilities = ModelCapabilities(
        supportsStreaming = true,
        supportsConversationHistory = true,
        supportsToolCalls = false,
        maximumContextTokens = null
    )

    private val modelFile = File(modelDirectory, modelSpec.fileName)
    private val modelManager = LocalModelManager(modelDirectory)
    private val engineMutex = Mutex()
    @Volatile private var engine: Engine? = null
    @Volatile private var closed = false

    override val availability: ProviderAvailability
        get() = when {
            closed -> ProviderAvailability.UNAVAILABLE
            !modelFile.isFile -> ProviderAvailability.NOT_INSTALLED
            else -> ProviderAvailability.AVAILABLE
        }

    /**
     * Verifies the catalogue-pinned artifact and initializes the engine.
     * Call from a background coroutine; initialization can take several seconds.
     */
    suspend fun prepare(): String? = withContext(Dispatchers.IO) {
        engineMutex.withLock {
            if (closed) return@withLock "The Gemma runtime has been closed."
            if (!modelFile.isFile) return@withLock "Gemma 4 E2B is not installed yet."
            val integrity = modelManager.inspect(modelSpec)
            if (integrity.state != LocalModelState.READY) return@withLock integrity.detail
            try {
                if (engine == null) {
                    Engine(EngineConfig(modelPath = modelFile.absolutePath)).also { created ->
                        created.initialize()
                        engine = created
                    }
                }
                null
            } catch (error: OutOfMemoryError) {
                "The device does not have enough available memory to load Gemma 4 E2B."
            } catch (error: Exception) {
                error.message ?: "Gemma 4 E2B could not be initialized."
            }
        }
    }

    override suspend fun generate(request: ChatRequest): ChatProviderResult =
        withContext(Dispatchers.IO) {
            engineMutex.withLock {
                if (closed) {
                    return@withLock ChatProviderResult.Failure(
                        ChatProviderError.NOT_AVAILABLE,
                        "The LiteRT-LM provider has been closed."
                    )
                }
                if (!modelFile.isFile) {
                    return@withLock ChatProviderResult.Failure(
                        ChatProviderError.MODEL_NOT_INSTALLED,
                        "The selected LiteRT-LM model file is not installed."
                    )
                }
                if (request.mode != InferenceMode.OFFLINE) {
                    return@withLock ChatProviderResult.Failure(
                        ChatProviderError.INVALID_REQUEST,
                        "The local LiteRT-LM provider only accepts OFFLINE requests."
                    )
                }

                val turns = request.turns.filter {
                    it.role in setOf("system", "user", "assistant") && it.content.isNotBlank()
                }
                val lastUserIndex = turns.indexOfLast { it.role == "user" }
                if (lastUserIndex < 0) {
                    return@withLock ChatProviderResult.Failure(
                        ChatProviderError.INVALID_REQUEST,
                        "Add a user message before asking Ghost to respond."
                    )
                }

                try {
                    val activeEngine = engine ?: run {
                        if (modelSpec.fileName != modelFile.name) {
                            return@withLock ChatProviderResult.Failure(
                                ChatProviderError.MODEL_LOAD_FAILED,
                                "The model file name does not match its verified catalogue entry."
                            )
                        }
                        val integrity = modelManager.inspect(modelSpec)
                        if (integrity.state != LocalModelState.READY) {
                            return@withLock ChatProviderResult.Failure(
                                ChatProviderError.MODEL_LOAD_FAILED,
                                integrity.detail
                            )
                        }
                        Engine(EngineConfig(modelPath = modelFile.absolutePath)).also { created ->
                            // Do not retain a partially initialized engine.
                            created.initialize()
                            engine = created
                        }
                    }

                    val earlierTurns = turns.take(lastUserIndex).mapNotNull { turn ->
                        when (turn.role) {
                            "user" -> Message.user(turn.content)
                            "assistant" -> Message.model(turn.content)
                            else -> null
                        }
                    }
                    val systemText = (listOf(systemInstruction) +
                        turns.filter { it.role == "system" }.map { it.content })
                        .filter { it.isNotBlank() }
                        .joinToString("\n\n")

                    val response = StringBuilder()
                    activeEngine.createConversation(
                        ConversationConfig(
                            systemInstruction = Contents.of(systemText),
                            initialMessages = earlierTurns
                        )
                    ).use { conversation ->
                        conversation.sendMessageAsync(turns[lastUserIndex].content).collect { message ->
                            val chunk = message.toString()
                            if (chunk.isNotEmpty()) response.append(chunk)
                        }
                    }

                    if (response.isBlank()) {
                        ChatProviderResult.Failure(
                            ChatProviderError.INFERENCE_FAILED,
                            "LiteRT-LM returned an empty response."
                        )
                    } else {
                        ChatProviderResult.Success(
                            ChatResponse(
                                text = response.toString(),
                                mode = InferenceMode.OFFLINE,
                                providerId = id,
                                modelId = modelId
                            )
                        )
                    }
                } catch (error: OutOfMemoryError) {
                    ChatProviderResult.Failure(
                        ChatProviderError.OUT_OF_MEMORY,
                        "The device did not have enough available memory to run this model."
                    )
                } catch (error: Exception) {
                    ChatProviderResult.Failure(
                        ChatProviderError.INFERENCE_FAILED,
                        error.message ?: "LiteRT-LM initialization or inference failed."
                    )
                }
            }
        }

    /**
     * Close the native engine exactly once. The caller should invoke this
     * when switching models or shutting down the owning application component.
     */
    override fun close() {
        if (closed) return
        synchronized(this) {
            if (closed) return
            closed = true
            engine?.let { active ->
                runCatching { active.close() }
            }
            engine = null
        }
    }
}
