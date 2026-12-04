package com.phantomghost.ai.brain

import android.os.StatFs
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Downloads one explicitly approved model artifact into app-private storage.
 *
 * Run this blocking operation on a worker thread (never the Android main
 * thread). A model is installed only after its exact byte count and SHA-256
 * have been verified. The existing destination is never overwritten.
 */
data class DownloadableModelSpec(
    val id: String,
    val publisher: String,
    val fileName: String,
    val sourceUrl: String,
    val licenseName: String,
    val licenseUrl: String,
    val expectedBytes: Long,
    val expectedSha256: String
)

data class ModelDownloadProgress(
    val downloadedBytes: Long,
    val expectedBytes: Long
) {
    val fraction: Float
        get() = (downloadedBytes.toDouble() / expectedBytes.toDouble())
            .coerceIn(0.0, 1.0).toFloat()
}

sealed interface ModelDownloadResult {
    data class Installed(val file: File) : ModelDownloadResult
    data class Failed(val reason: ModelDownloadFailure, val detail: String) : ModelDownloadResult
}

enum class ModelDownloadFailure {
    INVALID_SPEC,
    INSUFFICIENT_STORAGE,
    ALREADY_EXISTS,
    HTTP_ERROR,
    SIZE_MISMATCH,
    CHECKSUM_MISMATCH,
    CANCELLED,
    IO_ERROR
}

class ModelDownloadManager(
    private val modelDirectory: File,
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 30_000
) {
    /**
     * Call only after showing the user the model publisher, license, source,
     * download size and an explicit confirmation action.
     *
     * The cancellation flag can be set from another thread. Progress callbacks
     * are invoked on the calling worker thread.
     */
    fun download(
        spec: DownloadableModelSpec,
        cancellation: AtomicBoolean = AtomicBoolean(false),
        onProgress: (ModelDownloadProgress) -> Unit = {}
    ): ModelDownloadResult {
        if (!isValid(spec)) {
            return failed(ModelDownloadFailure.INVALID_SPEC, "The model download specification is incomplete or invalid.")
        }

        val directoryReady = runCatching {
            (modelDirectory.isDirectory || modelDirectory.mkdirs()) && modelDirectory.isDirectory
        }.getOrDefault(false)
        if (!directoryReady) {
            return failed(ModelDownloadFailure.IO_ERROR, "The private model directory could not be prepared.")
        }

        val destination = File(modelDirectory, spec.fileName)
        if (destination.exists()) {
            return failed(ModelDownloadFailure.ALREADY_EXISTS, "A file with this model filename already exists. It was not overwritten.")
        }

        val freeBytes = runCatching { StatFs(modelDirectory.absolutePath).availableBytes }.getOrDefault(0L)
        val requiredBytes = spec.expectedBytes + (spec.expectedBytes / 10L)
        if (freeBytes < requiredBytes) {
            return failed(ModelDownloadFailure.INSUFFICIENT_STORAGE, "There is not enough free space for the model and temporary download.")
        }

        val temporary = File(modelDirectory, "${spec.fileName}.part")
        if (temporary.exists() && !temporary.delete()) {
            return failed(ModelDownloadFailure.IO_ERROR, "A previous temporary download could not be cleared.")
        }

        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            var connection = openHttpsConnection(spec.sourceUrl)
            try {
                val status = connection.responseCode
                if (status !in 200..299) {
                    throw DownloadException(ModelDownloadFailure.HTTP_ERROR, "The model host returned HTTP $status.")
                }

                val declaredLength = connection.contentLengthLong
                if (declaredLength > 0L && declaredLength != spec.expectedBytes) {
                    throw DownloadException(ModelDownloadFailure.SIZE_MISMATCH, "The host-reported file size does not match the verified catalogue size.")
                }

                var downloaded = 0L
                connection.inputStream.buffered().use { input ->
                    FileOutputStream(temporary).use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            if (cancellation.get()) {
                                throw DownloadException(ModelDownloadFailure.CANCELLED, "The download was cancelled.")
                            }
                            val count = input.read(buffer)
                            if (count < 0) break
                            downloaded += count
                            if (downloaded > spec.expectedBytes) {
                                throw DownloadException(ModelDownloadFailure.SIZE_MISMATCH, "The downloaded file exceeded the expected size.")
                            }
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                            onProgress(ModelDownloadProgress(downloaded, spec.expectedBytes))
                        }
                        output.fd.sync()
                    }
                }

                if (downloaded != spec.expectedBytes) {
                    throw DownloadException(ModelDownloadFailure.SIZE_MISMATCH, "The downloaded file is incomplete.")
                }

                val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualHash.equals(spec.expectedSha256, ignoreCase = true)) {
                    throw DownloadException(ModelDownloadFailure.CHECKSUM_MISMATCH, "The model failed its SHA-256 integrity check.")
                }

                if (cancellation.get()) {
                    throw DownloadException(ModelDownloadFailure.CANCELLED, "The download was cancelled before installation.")
                }
                if (destination.exists()) {
                    throw DownloadException(ModelDownloadFailure.ALREADY_EXISTS, "A model with this filename appeared during download; it was not overwritten.")
                }
                Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE)
                ModelDownloadResult.Installed(destination)
            } finally {
                connection.disconnect()
            }
        } catch (error: DownloadException) {
            temporary.delete()
            failed(error.failure, error.message ?: "The model download failed.")
        } catch (error: Exception) {
            temporary.delete()
            failed(ModelDownloadFailure.IO_ERROR, error.message ?: "A network or storage error interrupted the download.")
        }
    }

    private fun openHttpsConnection(initialUrl: String): HttpURLConnection {
        var currentUrl = URL(initialUrl)
        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            if (!currentUrl.protocol.equals("https", ignoreCase = true)) {
                throw DownloadException(ModelDownloadFailure.INVALID_SPEC, "Only HTTPS model sources are allowed.")
            }
            val connection = (currentUrl.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                requestMethod = "GET"
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("User-Agent", "PHANTOM-GHOST-ModelManager")
            }
            val status = connection.responseCode
            if (status in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank() || redirectCount == MAX_REDIRECTS) {
                    throw DownloadException(ModelDownloadFailure.HTTP_ERROR, "The model source redirected too many times.")
                }
                currentUrl = URL(currentUrl, location)
            } else {
                return connection
            }
        }
        throw DownloadException(ModelDownloadFailure.HTTP_ERROR, "The model source could not be reached.")
    }

    private fun isValid(spec: DownloadableModelSpec): Boolean {
        val safeFileName = spec.fileName.matches(Regex("[A-Za-z0-9._-]{1,160}")) &&
            (spec.fileName.endsWith(".gguf", ignoreCase = true) ||
                spec.fileName.endsWith(".litertlm", ignoreCase = true))
        val validHash = spec.expectedSha256.matches(Regex("[A-Fa-f0-9]{64}"))
        val validSource = runCatching { URL(spec.sourceUrl).protocol.equals("https", true) }.getOrDefault(false)
        val validLicense = runCatching { URL(spec.licenseUrl).protocol.equals("https", true) }.getOrDefault(false)
        return spec.id.isNotBlank() && spec.publisher.isNotBlank() && safeFileName &&
            validHash && spec.expectedBytes > 0L && validSource &&
            validLicense && spec.licenseName.isNotBlank()
    }

    private fun failed(reason: ModelDownloadFailure, detail: String) =
        ModelDownloadResult.Failed(reason, detail)

    private class DownloadException(
        val failure: ModelDownloadFailure,
        message: String
    ) : IOException(message)

    private companion object {
        const val MAX_REDIRECTS = 5
    }
}
