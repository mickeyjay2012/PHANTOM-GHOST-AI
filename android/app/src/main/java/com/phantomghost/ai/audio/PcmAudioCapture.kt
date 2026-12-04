package com.phantomghost.ai.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.BufferOverflow

/**
 * Explicit, foreground-only PCM capture for Ghost Ears.
 *
 * This class does not request permission, perform speech recognition, or save audio.
 * The UI must obtain RECORD_AUDIO permission and call start() only after a clear
 * user action. Consumers receive short-lived 16 kHz mono PCM16 frames.
 */
sealed interface AudioCaptureState {
    data object Idle : AudioCaptureState
    data object Recording : AudioCaptureState
    data class Failed(val reason: String) : AudioCaptureState
}

class PcmAudioCapture(context: Context) : Closeable {
    companion object {
        const val SAMPLE_RATE_HZ = 16_000
        private const val FRAME_SAMPLES = 1_600 // 100 ms at 16 kHz
        private const val BYTES_PER_SAMPLE = 2
    }

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private val _state = MutableStateFlow<AudioCaptureState>(AudioCaptureState.Idle)
    val state = _state.asStateFlow()

    // A bounded, drop-oldest stream prevents slow consumers from growing memory.
    private val _audioFrames = MutableSharedFlow<ByteArray>(
        replay = 0,
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val audioFrames = _audioFrames.asSharedFlow()

    @Volatile private var recorder: AudioRecord? = null
    @Volatile private var captureJob: Job? = null
    @Volatile private var closed = false

    /**
     * Starts capture after the caller has obtained RECORD_AUDIO permission.
     * Returns null on success, otherwise a user-readable error.
     */
    suspend fun start(): String? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (closed) return@withLock "Audio capture has been closed."
            if (captureJob?.isActive == true) return@withLock null
            if (appContext.checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return@withLock "Microphone permission is required before listening can start."
            }

            val minBufferBytes = AudioRecord.getMinBufferSize(
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBufferBytes <= 0) {
                return@withLock "This device could not configure a 16 kHz microphone stream."
            }

            val bufferBytes = maxOf(
                minBufferBytes * 2,
                FRAME_SAMPLES * BYTES_PER_SAMPLE * 2
            )
            var created: AudioRecord? = null
            try {
                val builtRecorder = AudioRecord.Builder()
                    .setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE_HZ)
                            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .build()
                created = builtRecorder

                if (builtRecorder.state != AudioRecord.STATE_INITIALIZED) {
                    builtRecorder.release()
                    return@withLock "The microphone could not be initialized on this device."
                }

                builtRecorder.startRecording()
                if (builtRecorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    builtRecorder.release()
                    return@withLock "The microphone did not enter the recording state."
                }

                recorder = builtRecorder
                _state.value = AudioCaptureState.Recording
                val activeRecorder = builtRecorder
                captureJob = scope.launch {
                    val samples = ShortArray(FRAME_SAMPLES)
                    while (coroutineContext.isActive) {
                        val count = activeRecorder.read(
                            samples,
                            0,
                            samples.size,
                            AudioRecord.READ_BLOCKING
                        )
                        if (count > 0) {
                            val bytes = ByteArray(count * BYTES_PER_SAMPLE)
                            for (index in 0 until count) {
                                val sample = samples[index].toInt()
                                bytes[index * 2] = sample.toByte()
                                bytes[index * 2 + 1] = (sample shr 8).toByte()
                            }
                            _audioFrames.emit(bytes)
                        } else if (count < 0) {
                            _state.value = AudioCaptureState.Failed(
                                "Microphone capture stopped unexpectedly (audio error $count)."
                            )
                            break
                        }
                    }
                }
                null
            } catch (error: SecurityException) {
                created?.release()
                "Microphone permission was denied. Allow it before using voice input."
            } catch (error: Exception) {
                created?.release()
                _state.value = AudioCaptureState.Failed(
                    error.message ?: "The microphone could not be started."
                )
                error.message ?: "The microphone could not be started."
            }
        }
    }

    /** Stops capture and releases the microphone. Safe to call more than once. */
    suspend fun stop() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val activeRecorder = recorder
            recorder = null
            val activeJob = captureJob
            captureJob = null

            // stop() unblocks a blocking AudioRecord.read before we join the job.
            if (activeRecorder?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                runCatching { activeRecorder.stop() }
            }
            activeJob?.cancelAndJoin()
            activeRecorder?.release()

            if (_state.value !is AudioCaptureState.Failed) {
                _state.value = AudioCaptureState.Idle
            }
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        val activeRecorder = recorder
        recorder = null
        if (activeRecorder?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
            runCatching { activeRecorder.stop() }
        }
        activeRecorder?.release()
        captureJob?.cancel()
        captureJob = null
        scope.cancel()
        _state.value = AudioCaptureState.Idle
    }
}
