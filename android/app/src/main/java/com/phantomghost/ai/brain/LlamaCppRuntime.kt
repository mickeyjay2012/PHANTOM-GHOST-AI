package com.phantomghost.ai.brain

/**
 * Reports whether the pinned llama.cpp native library is packaged and loadable.
 *
 * This is a runtime bootstrap check only. It does not load a GGUF model or
 * generate text; those capabilities are added and tested in the next stage.
 */
object LlamaCppRuntime {
    private val loadError: String?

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

    fun runtimeInfo(): String =
        if (loadError != null) {
            "Native runtime unavailable: $loadError"
        } else {
            runCatching { nativeRuntimeInfo() }
                .getOrElse { "Native runtime check failed: ${it.message ?: it.javaClass.simpleName}" }
        }

    private external fun nativeRuntimeInfo(): String
}
