package com.phantomghost.ai.audio

import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineStream
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Explicit paths for one installed sherpa-onnx streaming transducer model.
 * Model files are kept outside the APK and must be installed/verified by the
 * model manager before this provider is prepared.
 */
data class SherpaOnnxStreamingModelFiles(
    val encoder: File,
    val decoder: File,
    val joiner: File,
    val tokens: File,
    val modelType: String = "zipformer2",
    val numThreads: Int = 2,
)

/**
 * First concrete Ghost Ears streaming ASR adapter.
 *
 * This class never downloads models, opens the microphone, saves audio, or
 * sends audio/transcripts to a server. The caller owns capture and explicitly
 * forwards 16 kHz mono PCM16 frames after user consent.
 */
class SherpaOnnxSpeechToTextProvider(
    private val modelFiles: SherpaOnnxStreamingModelFiles,
) : SpeechToTextProvider {

    private val mutex = Mutex()
    private val _state = MutableStateFlow<SpeechRecognitionState>(SpeechRecognitionState.NotReady)
    override val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<SpeechRecognitionEvent>(extraBufferCapacity = 32)
    override val events = _events.asSharedFlow()

    private var recognizer: OnlineRecognizer? = null
    private var stream: OnlineStream? = null
    private var lastPartial = ""
    @Volatile private var closed = false

    override suspend fun prepare(): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                check(!closed) { "Speech recognizer has been closed." }
                if (recognizer != null) {
                    _state.value = SpeechRecognitionState.Ready
                    return@runCatching
                }

                val requiredFiles = listOf(
                    modelFiles.encoder,
                    modelFiles.decoder,
                    modelFiles.joiner,
                    modelFiles.tokens,
                )
                val missing = requiredFiles.filterNot { it.isFile && it.length() > 0L }
                require(missing.isEmpty()) {
                    "Speech model is incomplete. Missing or empty files: " +
                        missing.joinToString { it.name }
                }
                require(modelFiles.numThreads in 1..8) {
                    "Speech model thread count must be between 1 and 8."
                }

                val modelConfig = OnlineModelConfig(
                    transducer = OnlineTransducerModelConfig(
                        encoder = modelFiles.encoder.absolutePath,
                        decoder = modelFiles.decoder.absolutePath,
                        joiner = modelFiles.joiner.absolutePath,
                    ),
                    tokens = modelFiles.tokens.absolutePath,
                    numThreads = modelFiles.numThreads,
                    provider = "cpu",
                    modelType = modelFiles.modelType,
                )
                val config = OnlineRecognizerConfig(
                    featConfig = FeatureConfig(sampleRate = SAMPLE_RATE_HZ, featureDim = 80),
                    modelConfig = modelConfig,
                    enableEndpoint = true,
                )
                recognizer = OnlineRecognizer(config = config)
                _state.value = SpeechRecognitionState.Ready
            }.onFailure {
                _state.value = SpeechRecognitionState.Failed(
                    it.message ?: "Could not prepare the offline speech recognizer."
                )
            }
        }
    }

    override suspend fun start(): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                check(!closed) { "Speech recognizer has been closed." }
                val activeRecognizer = checkNotNull(recognizer) {
                    "Install and prepare a speech model before listening."
                }
                stream?.release()
                stream = activeRecognizer.createStream()
                lastPartial = ""
                _state.value = SpeechRecognitionState.Listening
            }.onFailure {
                _state.value = SpeechRecognitionState.Failed(
                    it.message ?: "Could not start speech recognition."
                )
            }
        }
    }

    override suspend fun acceptPcm16Le(frame: ByteArray): Result<Unit> =
        withContext(Dispatchers.Default) {
            mutex.withLock {
                runCatching {
                    check(!closed) { "Speech recognizer has been closed." }
                    val activeRecognizer = checkNotNull(recognizer) {
                        "Speech recognizer is not prepared."
                    }
                    val activeStream = checkNotNull(stream) {
                        "Start a recognition session before sending audio."
                    }
                    if (frame.isEmpty()) return@runCatching
                    val samples = pcm16LeToFloatSamples(frame)
                    activeStream.acceptWaveform(samples, sampleRate = SAMPLE_RATE_HZ)

                    while (activeRecognizer.isReady(activeStream)) {
                        activeRecognizer.decode(activeStream)
                    }

                    val resultText = activeRecognizer.getResult(activeStream).text.trim()
                    val endpointReached = activeRecognizer.isEndpoint(activeStream)
                    if (endpointReached) {
                        if (resultText.isNotBlank()) {
                            _events.emit(SpeechRecognitionEvent.Final(resultText))
                        }
                        activeRecognizer.reset(activeStream)
                        lastPartial = ""
                    } else if (resultText.isNotBlank() && resultText != lastPartial) {
                        lastPartial = resultText
                        _events.emit(SpeechRecognitionEvent.Partial(resultText))
                    }
                }.onFailure {
                    _state.value = SpeechRecognitionState.Failed(
                        it.message ?: "Speech recognition encountered an error."
                    )
                    _events.emit(
                        SpeechRecognitionEvent.Error(
                            it.message ?: "Speech recognition encountered an error.",
                            recoverable = true,
                        )
                    )
                }
            }
        }

    override suspend fun finish(): Result<Unit> = withContext(Dispatchers.Default) {
        mutex.withLock {
            runCatching {
                val activeRecognizer = checkNotNull(recognizer) {
                    "Speech recognizer is not prepared."
                }
                val activeStream = stream ?: return@runCatching
                _state.value = SpeechRecognitionState.Processing
                activeStream.inputFinished()
                while (activeRecognizer.isReady(activeStream)) {
                    activeRecognizer.decode(activeStream)
                }
                val finalText = activeRecognizer.getResult(activeStream).text.trim()
                if (finalText.isNotBlank()) {
                    _events.emit(SpeechRecognitionEvent.Final(finalText))
                }
                activeStream.release()
                stream = null
                lastPartial = ""
                _state.value = SpeechRecognitionState.Ready
            }.onFailure {
                stream?.release()
                stream = null
                _state.value = SpeechRecognitionState.Failed(
                    it.message ?: "Could not finish speech recognition."
                )
            }
        }
    }

    override suspend fun cancel() = withContext(Dispatchers.IO) {
        mutex.withLock {
            stream?.release()
            stream = null
            lastPartial = ""
            if (!closed && recognizer != null) {
                _state.value = SpeechRecognitionState.Ready
            }
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        stream?.let { runCatching { it.release() } }
        stream = null
        recognizer?.let { runCatching { it.release() } }
        recognizer = null
        _state.value = SpeechRecognitionState.NotReady
    }

    private companion object {
        const val SAMPLE_RATE_HZ = 16_000
    }
}
