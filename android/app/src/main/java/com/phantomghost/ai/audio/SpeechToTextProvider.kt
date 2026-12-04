package com.phantomghost.ai.audio

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.io.Closeable

/** Provider-neutral events emitted by an offline or online speech recognizer. */
sealed interface SpeechRecognitionEvent {
    data class Partial(val text: String) : SpeechRecognitionEvent
    data class Final(val text: String) : SpeechRecognitionEvent
    data class Error(val message: String, val recoverable: Boolean) : SpeechRecognitionEvent
}

/** Runtime state is separate from microphone capture state. */
sealed interface SpeechRecognitionState {
    data object NotReady : SpeechRecognitionState
    data object Ready : SpeechRecognitionState
    data object Listening : SpeechRecognitionState
    data object Processing : SpeechRecognitionState
    data class Failed(val message: String) : SpeechRecognitionState
}

/**
 * Contract for Ghost Ears speech engines.
 *
 * Implementations must process audio according to their declared privacy mode.
 * The first production implementation is planned to use sherpa-onnx streaming ASR.
 * Model files must be installed separately and must never be silently bundled into
 * the base APK.
 */
interface SpeechToTextProvider : Closeable {
    val state: StateFlow<SpeechRecognitionState>
    val events: Flow<SpeechRecognitionEvent>

    /** Load/validate the selected model and prepare the recognizer. */
    suspend fun prepare(): Result<Unit>

    /** Begin a new utterance/session. */
    suspend fun start(): Result<Unit>

    /** Accept one little-endian mono PCM16 frame at 16 kHz. */
    suspend fun acceptPcm16Le(frame: ByteArray): Result<Unit>

    /** Flush the current utterance and emit its final transcript if available. */
    suspend fun finish(): Result<Unit>

    /** Discard the current utterance without producing a final transcript. */
    suspend fun cancel()
}

/**
 * Convert little-endian signed PCM16 bytes into normalized float samples.
 * The returned values are in [-1.0, 1.0], as expected by sherpa-onnx APIs.
 */
internal fun pcm16LeToFloatSamples(bytes: ByteArray): FloatArray {
    require(bytes.size % 2 == 0) { "PCM16 frame must contain an even number of bytes." }
    return FloatArray(bytes.size / 2) { index ->
        val low = bytes[index * 2].toInt() and 0xFF
        val high = bytes[index * 2 + 1].toInt()
        val sample = (high shl 8) or low
        sample.toShort().toInt() / 32768.0f
    }
}
