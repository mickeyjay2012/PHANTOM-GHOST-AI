package com.phantomghost.ai.audio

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import android.Manifest
import android.content.pm.PackageManager
import kotlinx.coroutines.launch

/**
 * Explicit microphone capture control. This milestone captures PCM only;
 * it does not transcribe, store, or upload audio.
 */
@Composable
fun GhostEarsPushToTalk(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val capture = remember(context) { PcmAudioCapture(context) }
    val captureState by capture.state.collectAsState()
    var statusMessage by rememberSaveable { mutableStateOf("Microphone is off.") }

    DisposableEffect(capture) {
        onDispose { capture.close() }
    }

    fun startCapture() {
        scope.launch {
            val error = capture.start()
            statusMessage = error ?: "Microphone capture is active. Speech-to-text is not connected yet."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCapture()
        } else {
            statusMessage = "Microphone permission was denied. Allow it in Android settings to use voice input."
        }
    }

    val recording = captureState is AudioCaptureState.Recording
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (recording) {
                Button(
                    onClick = {
                        scope.launch {
                            capture.stop()
                            statusMessage = "Microphone stopped. No audio was saved."
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B2D46))
                ) { Text("Stop listening") }
            } else {
                Button(
                    onClick = {
                        val permission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        )
                        if (permission == PackageManager.PERMISSION_GRANTED) {
                            startCapture()
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6336A8))
                ) { Text("🎙 Start voice capture") }
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        capture.stop()
                        statusMessage = "Microphone stopped."
                    }
                },
                enabled = recording || captureState is AudioCaptureState.Failed
            ) { Text("Cancel") }
        }

        Text(
            text = when (val state = captureState) {
                AudioCaptureState.Idle -> statusMessage
                AudioCaptureState.Recording -> "LISTENING • 16 kHz mono capture active"
                is AudioCaptureState.Failed -> "Microphone error: ${state.reason}"
            },
            color = if (recording) Color(0xFF00D9E8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            "Capture test only • transcription and spoken replies are not connected yet.",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            fontSize = 10.sp
        )
    }
}
