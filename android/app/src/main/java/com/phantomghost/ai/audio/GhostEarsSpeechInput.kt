package com.phantomghost.ai.audio

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Offline Ghost Ears UI. The microphone is opened only after an explicit tap
 * and Android permission. Audio frames are passed in-memory to sherpa-onnx.
 * Final text remains editable and is only handed to chat when the user taps
 * "Use transcript".
 */
@Composable
fun GhostEarsSpeechInput(
    modelDirectory: File,
    onUseTranscript: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val asrDirectory = remember(modelDirectory) {
        File(modelDirectory, "ghost-ears/streaming-zipformer-en-20M-2023-02-17-mobile")
    }
    val modelFiles = remember(asrDirectory) {
        SherpaOnnxStreamingModelFiles(
            encoder = File(asrDirectory, "encoder-epoch-99-avg-1.int8.onnx"),
            decoder = File(asrDirectory, "decoder-epoch-99-avg-1.onnx"),
            joiner = File(asrDirectory, "joiner-epoch-99-avg-1.int8.onnx"),
            tokens = File(asrDirectory, "tokens.txt"),
            modelType = "zipformer",
            numThreads = 2,
        )
    }
    val provider = remember(modelFiles) { SherpaOnnxSpeechToTextProvider(modelFiles) }
    val capture = remember(context) { PcmAudioCapture(context) }
    val captureState by capture.state.collectAsState()
    val recognitionState by provider.state.collectAsState()
    var transcript by rememberSaveable { mutableStateOf("") }
    var partialTranscript by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("Offline speech model not installed.") }

    DisposableEffect(provider, capture) {
        onDispose {
            capture.close()
            provider.close()
        }
    }

    // Both collectors are active before the user can start capture. This is
    // important because PcmAudioCapture uses a replay=0 SharedFlow.
    LaunchedEffect(provider, capture) {
        val eventJob = launch {
            provider.events.collect { event ->
                when (event) {
                    is SpeechRecognitionEvent.Partial -> partialTranscript = event.text
                    is SpeechRecognitionEvent.Final -> {
                        if (event.text.isNotBlank()) {
                            transcript = listOf(transcript.trim(), event.text.trim())
                                .filter { it.isNotBlank() }
                                .joinToString(" ")
                        }
                        partialTranscript = ""
                    }
                    is SpeechRecognitionEvent.Error -> status = event.message
                }
            }
        }
        val audioJob = launch {
            capture.audioFrames.collect { frame ->
                if (provider.state.value is SpeechRecognitionState.Listening) {
                    val result = provider.acceptPcm16Le(frame)
                    result.exceptionOrNull()?.let { status = it.message ?: "Audio processing failed." }
                }
            }
        }
        eventJob.join()
        audioJob.cancel()
    }

    suspend fun beginListening() {
        status = "Checking offline speech model…"
        val prepareResult = withContext(Dispatchers.IO) { provider.prepare() }
        val prepareError = prepareResult.exceptionOrNull()
        if (prepareError != null) {
            status = prepareError.message ?: "Speech model could not be loaded."
            return
        }

        val startResult = provider.start()
        val startError = startResult.exceptionOrNull()
        if (startError != null) {
            status = startError.message ?: "Speech recognition could not start."
            return
        }

        val captureError = capture.start()
        if (captureError != null) {
            provider.cancel()
            status = captureError
        } else {
            status = "Listening offline • speak naturally."
        }
    }

    suspend fun stopListening() {
        capture.stop()
        val result = provider.finish()
        status = result.exceptionOrNull()?.message ?: "Transcription complete. Review and edit before using it."
    }

    suspend fun cancelListening() {
        capture.stop()
        provider.cancel()
        partialTranscript = ""
        status = "Listening cancelled. No audio was saved."
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch { beginListening() }
        } else {
            status = "Microphone permission was denied. Allow it in Android settings to use voice input."
        }
    }

    val recording = captureState is AudioCaptureState.Recording
    val modelReady = recognitionState !is SpeechRecognitionState.NotReady &&
        recognitionState !is SpeechRecognitionState.Failed
    val currentTranscript = transcript.trim()

    Column(modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text("GHOST EARS • OFFLINE TRANSCRIPTION", color = Color(0xFF00D9E8), fontSize = 10.sp)
        Text(
            "Speech is processed on this device. Nothing is sent to a server by this feature.",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            fontSize = 10.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            if (recording) {
                Button(
                    onClick = { scope.launch { stopListening() } },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B2D46))
                ) { Text("Stop & transcribe") }
            } else {
                Button(
                    onClick = {
                        val permission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        )
                        if (permission == PackageManager.PERMISSION_GRANTED) {
                            scope.launch { beginListening() }
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6336A8))
                ) { Text("🎙 Start transcribing") }
            }
            OutlinedButton(
                onClick = { scope.launch { cancelListening() } },
                enabled = recording || recognitionState is SpeechRecognitionState.Listening,
            ) { Text("Cancel") }
        }

        Text(
            text = when (val state = captureState) {
                AudioCaptureState.Idle -> status
                AudioCaptureState.Recording -> "LISTENING • 16 kHz mono"
                is AudioCaptureState.Failed -> "Microphone error: ${state.reason}"
            },
            color = if (recording) Color(0xFF00D9E8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 7.dp)
        )

        if (partialTranscript.isNotBlank()) {
            Text(
                "LIVE TRANSCRIPT",
                color = Color(0xFF00D9E8),
                fontSize = 9.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(partialTranscript, color = Color.White, fontSize = 13.sp)
        }

        OutlinedTextField(
            value = transcript,
            onValueChange = { transcript = it.take(4000) },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            label = { Text("Review and edit transcript") },
            placeholder = { Text("Your recognized speech will appear here…") },
            minLines = 2,
            maxLines = 5,
            enabled = !recording,
        )

        Button(
            onClick = { onUseTranscript(transcript.trim()) },
            enabled = currentTranscript.isNotBlank() && !recording,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) { Text("Use transcript in chat") }
    }
}
