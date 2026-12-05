package com.phantomghost.ai.audio

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import kotlin.coroutines.coroutineContext

/**
 * Installs the small English streaming Zipformer model into app-private storage.
 *
 * The caller must obtain explicit user confirmation before invoking install().
 * The archive is resumable; extracted model files are checked against pinned
 * SHA-256 digests before an atomic install is made visible to the recognizer.
 */
class GhostEarsModelInstaller(private val modelsDirectory: File) {
    data class Progress(val downloadedBytes: Long, val totalBytes: Long) {
        val fraction: Float get() = (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
    }

    private val modelFolderName = "sherpa-onnx-streaming-zipformer-en-20M-2023-02-17"
    private val archiveName = "$modelFolderName.tar.bz2"
    private val archiveUrl =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/$archiveName"
    private val expectedArchiveBytes = 127_887_156L
    private val targetDirectory = File(modelsDirectory, "ghost-ears/$modelFolderName")

    private data class ExpectedFile(val bytes: Long, val sha256: String)

    private val expectedFiles = mapOf(
        "encoder-epoch-99-avg-1.int8.onnx" to ExpectedFile(
            42_845_182L,
            "3810755ce7c3ab26b42a8bcf39d191308fa27fb0f53358823ba46141d03b7eb3",
        ),
        "decoder-epoch-99-avg-1.int8.onnx" to ExpectedFile(
            539_499L,
            "21e2a2acd961b3ac72f55be2f10f1a285e1b0b0ba010d7c0b6eab141411b163c",
        ),
        "joiner-epoch-99-avg-1.int8.onnx" to ExpectedFile(
            259_572L,
            "e085d73b593cf9b0707f370dbd656d58327d3fe36d80d849202ef81df02cb01e",
        ),
        "tokens.txt" to ExpectedFile(
            5_048L,
            "49e3c2646595fd907228b3c6787069658f67b17377c60aeb8619c4551b2316fb",
        ),
    )

    fun isInstalled(): Boolean = expectedFiles.all { (name, expected) ->
        val file = File(targetDirectory, name)
        file.isFile && file.length() == expected.bytes && sha256(file) == expected.sha256
    }

    suspend fun install(onProgress: (Progress) -> Unit = {}): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                check(!isInstalled()) { "Ghost Ears speech model is already installed." }
                val parent = File(modelsDirectory, "ghost-ears")
                check(parent.mkdirs() || parent.isDirectory) {
                    "Could not create the private speech-model directory."
                }
                val archive = File(parent, archiveName)
                downloadResumable(archive, onProgress)
                val staging = File(parent, "$modelFolderName.installing")
                staging.deleteRecursively()
                check(staging.mkdirs()) { "Could not create a temporary model directory." }

                try {
                    extractAndVerify(archive, staging)
                    val backup = File(parent, "$modelFolderName.previous")
                    backup.deleteRecursively()
                    if (targetDirectory.exists()) {
                        check(targetDirectory.renameTo(backup)) {
                            "Could not replace the previous speech model safely."
                        }
                    }
                    if (!staging.renameTo(targetDirectory)) {
                        if (backup.exists()) backup.renameTo(targetDirectory)
                        error("Could not activate the verified speech model.")
                    }
                    backup.deleteRecursively()
                    archive.delete()
                    check(isInstalled()) { "Installed speech model failed its final integrity check." }
                    Result.success(targetDirectory)
                } catch (error: Throwable) {
                    staging.deleteRecursively()
                    throw error
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                Result.failure(error)
            }
        }

    private suspend fun downloadResumable(destination: File, onProgress: (Progress) -> Unit) {
        if (destination.isFile && destination.length() == expectedArchiveBytes) return
        if (destination.length() > expectedArchiveBytes) destination.delete()
        var existing = destination.length()
        val connection = (URL(archiveUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            if (existing > 0L) setRequestProperty("Range", "bytes=$existing-")
        }
        try {
            val response = connection.responseCode
            check(response == HttpURLConnection.HTTP_OK || response == HttpURLConnection.HTTP_PARTIAL) {
                "Speech model download failed (HTTP $response)."
            }
            val append = response == HttpURLConnection.HTTP_PARTIAL && existing > 0L
            if (response == HttpURLConnection.HTTP_PARTIAL) {
                val contentRange = connection.getHeaderField("Content-Range")
                check(
                    append &&
                        contentRange?.startsWith("bytes $existing-") == true &&
                        contentRange.endsWith("/$expectedArchiveBytes")
                ) {
                    "The server returned an invalid resume range. Retry the download."
                }
            }
            if (!append) {
                existing = 0L
                destination.delete()
            }
            BufferedInputStream(connection.inputStream).use { input ->
                BufferedOutputStream(FileOutputStream(destination, append)).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = existing
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        downloaded += count
                        check(downloaded <= expectedArchiveBytes) {
                            "Downloaded speech model archive is larger than expected."
                        }
                        output.write(buffer, 0, count)
                        onProgress(Progress(downloaded, expectedArchiveBytes))
                    }
                }
            }
            check(destination.length() == expectedArchiveBytes) {
                "Speech model download is incomplete. You can retry to resume it."
            }
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun extractAndVerify(archive: File, staging: File) {
        val extracted = mutableSetOf<String>()
        TarArchiveInputStream(
            BZip2CompressorInputStream(BufferedInputStream(FileInputStream(archive)))
        ).use { tar ->
            while (true) {
                coroutineContext.ensureActive()
                val entry = tar.nextTarEntry ?: break
                val normalized = entry.name.replace('\\', '/')
                val segments = normalized.split('/').filter { it.isNotEmpty() }
                check(segments.none { it == "." || it == ".." } && !normalized.startsWith("/")) {
                    "The speech model archive contains an unsafe path."
                }
                val name = segments.lastOrNull() ?: continue
                val expected = expectedFiles[name] ?: continue
                check(entry.isFile && segments.size == 2 && segments.first() == modelFolderName) {
                    "Unexpected path for speech model file: ${entry.name}"
                }
                check(entry.size == expected.bytes) { "Unexpected size for $name in the archive." }
                check(name !in extracted) { "The speech model archive contains a duplicate file: $name" }
                val outputFile = File(staging, name)
                FileOutputStream(outputFile).use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var written = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = tar.read(buffer)
                        if (count < 0) break
                        written += count
                        check(written <= expected.bytes) { "Archive entry exceeded its expected size." }
                        output.write(buffer, 0, count)
                    }
                    check(written == expected.bytes) { "Archive entry was truncated: $name" }
                }
                check(sha256(outputFile) == expected.sha256) {
                    "Integrity verification failed for $name. The model was not installed."
                }
                extracted += name
            }
        }
        check(extracted == expectedFiles.keys) {
            "The archive is missing required model files: ${expectedFiles.keys - extracted}"
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
