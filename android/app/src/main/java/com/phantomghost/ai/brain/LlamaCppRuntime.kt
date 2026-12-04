package com.phantomghost.ai.brain

/**
 * JNI access to the pinned llama.cpp runtime.
 *
 * Model loading and inference are synchronous native operations. Call them
 * from Dispatchers.IO, never from the Android main thread.
 */
object LlamaCppRuntime {
    private val loadError: String?
    @Volatile private var loadedPath: String? = null

    init {
        loadError = runCatching {
            System.loadLibrary("phantom_llama_jni")
            null
        }.exceptionOrNull()?.let { error ->
            error.message ?: error.javaClass.simpleName
        }
    }

    val isLibraryAvailable: Boolean
        get() = loadError == null

    val isModelLoaded: Boolean
        get() = loadedPath != null

    fun runtimeInfo(): String =
        if (loadError != null) {
            "Native runtime unavailable: $loadError"
        } else {
            runCatching { nativeRuntimeInfo() }
                .getOrElse { "Native runtime check failed: ${it.message ?: it.javaClass.simpleName}" }
        }

    /**
     * Returns "OK" on success, otherwise a safe diagnostic message.
     * The caller must verify the GGUF file before calling this method.
     */
    @Synchronized
    fun loadModel(
        absolutePath: String,
        threads: Int = Runtime.getRuntime().availableProcessors().coerceIn(2, 8),
        contextTokens: Int = 2048
    ): String {
        if (!isLibraryAvailable) return "Native runtime unavailable: ${loadError ?: "unknown load error"}"
        val result = runCatching {
            nativeLoadModel(absolutePath, threads, contextTokens)
        }.getOrElse { "Native model load failed: ${it.message ?: it.javaClass.simpleName}" }
        loadedPath = if (result == "OK") absolutePath else null
        return result
    }

    @Synchronized
    fun generate(turns: List<ChatTurn>, maxOutputTokens: Int): String {
        if (!isModelLoaded) return "ERROR: Offline model is not loaded."
        val safeTurns = turns.takeLast(12)
        if (safeTurns.isEmpty()) return "ERROR: No chat messages were supplied."
        return nativeGenerate(
            safeTurns.map { it.role }.toTypedArray(),
            safeTurns.map { it.content.takeLast(6000) }.toTypedArray(),
            maxOutputTokens.coerceIn(1, 256)
        )
    }

    @Synchronized
    fun unloadModel() {
        if (!isLibraryAvailable || loadedPath == null) return
        runCatching { nativeUnloadModel() }
        loadedPath = null
    }

    private external fun nativeRuntimeInfo(): String
    private external fun nativeLoadModel(path: String, threads: Int, contextTokens: Int): String
    private external fun nativeGenerate(roles: Array<String>, contents: Array<String>, maxOutputTokens: Int): String
    private external fun nativeUnloadModel()
}
