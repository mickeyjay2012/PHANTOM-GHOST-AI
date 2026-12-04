package com.phantomghost.ai.brain

import android.os.StatFs
import java.io.File
import java.security.MessageDigest

/**
 * Tracks the on-device GGUF model without downloading or loading it.
 *
 * The model must be supplied only after an explicit user action. This class
 * verifies an existing file; it never treats an unverified file as ready.
 */
enum class LocalModelState {
    NOT_INSTALLED,
    READY,
    INVALID_FILE,
    INSUFFICIENT_STORAGE
}

data class LocalModelSpec(
    val id: String,
    val fileName: String,
    val expectedSha256: String,
    val expectedBytes: Long,
    val minimumFreeBytes: Long = expectedBytes + (expectedBytes / 10)
)

data class LocalModelStatus(
    val state: LocalModelState,
    val file: File?,
    val actualBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val detail: String
)

class LocalModelManager(
    private val modelDirectory: File
) {
    /**
     * Checks local storage only. No network request is made.
     */
    fun inspect(spec: LocalModelSpec): LocalModelStatus {
        val freeBytes = runCatching {
            modelDirectory.mkdirs()
            StatFs(modelDirectory.absolutePath).availableBytes
        }.getOrDefault(0L)

        val modelFile = File(modelDirectory, spec.fileName)
        if (!modelFile.exists()) {
            val enoughSpace = freeBytes >= spec.minimumFreeBytes
            return LocalModelStatus(
                state = if (enoughSpace) LocalModelState.NOT_INSTALLED
                        else LocalModelState.INSUFFICIENT_STORAGE,
                file = null,
                freeBytes = freeBytes,
                detail = if (enoughSpace) "Model is not installed."
                         else "Not enough free storage for the model and temporary download space."
            )
        }

        if (!modelFile.isFile || modelFile.length() != spec.expectedBytes) {
            return LocalModelStatus(
                state = LocalModelState.INVALID_FILE,
                file = modelFile,
                actualBytes = modelFile.length(),
                freeBytes = freeBytes,
                detail = "The model file size does not match the expected size."
            )
        }

        val actualHash = runCatching { sha256(modelFile) }.getOrNull()
        if (actualHash == null || !actualHash.equals(spec.expectedSha256, ignoreCase = true)) {
            return LocalModelStatus(
                state = LocalModelState.INVALID_FILE,
                file = modelFile,
                actualBytes = modelFile.length(),
                freeBytes = freeBytes,
                detail = "The model file failed its SHA-256 integrity check."
            )
        }

        return LocalModelStatus(
            state = LocalModelState.READY,
            file = modelFile,
            actualBytes = modelFile.length(),
            freeBytes = freeBytes,
            detail = "Model file is present and its integrity check passed."
        )
    }

    /**
     * Returns a private app storage directory. Callers must still request
     * explicit consent before beginning any model download.
     */
    companion object {
        fun appPrivateDirectory(filesDirectory: File): File =
            File(filesDirectory, "models").apply { mkdirs() }

        private fun sha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().buffered().use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
