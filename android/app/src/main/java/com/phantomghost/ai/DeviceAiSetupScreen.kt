package com.phantomghost.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.phantomghost.ai.brain.DeviceCapabilitySnapshot
import com.phantomghost.ai.ui.theme.GhostColors

private enum class GhostDeviceChoice(val title: String, val subtitle: String, val symbol: String) {
    PHONE("Phone", "Android phones and other supported mobile phones", "▯"),
    TABLET("Tablet", "Large-screen mobile devices", "▤"),
    LAPTOP("Laptop", "Windows, macOS and Linux laptops", "▱"),
    DESKTOP("Desktop PC", "Windows, macOS and Linux desktops", "▣"),
    OTHER("Other device", "Other supported platforms and future clients", "◇")
}

/**
 * Dedicated device and AI setup hub. Platform choices are intentionally
 * separate from runtime/model availability: selecting a platform does not
 * claim that its installer or AI modules are already installed.
 */
@Composable
internal fun DeviceAiSetupScreen(
    snapshot: DeviceCapabilitySnapshot,
    installedModelLabel: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("phantom_ghost_setup", android.content.Context.MODE_PRIVATE) }
    var selected by rememberSaveable {
        mutableStateOf(
            preferences.getString("selected_device_profile", GhostDeviceChoice.PHONE.name)
                ?.takeIf { value -> GhostDeviceChoice.entries.any { it.name == value } }
                ?: GhostDeviceChoice.PHONE.name
        )
    }
    val choice = GhostDeviceChoice.valueOf(selected)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "DEVICE & AI SETUP",
            color = GhostColors.ElectricCyan,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp
        )
        Text(
            "Choose your device",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            "PHANTOM GHOST uses a shared core with platform-specific interfaces, AI runtimes and modules. Choose the platform you want to configure.",
            color = GhostColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        GhostDeviceChoice.entries.forEach { option ->
            val active = option == choice
            Surface(
                modifier = Modifier.fillMaxWidth().clickable {
                    selected = option.name
                    preferences.edit().putString("selected_device_profile", option.name).apply()
                },
                shape = RoundedCornerShape(16.dp),
                color = if (active) Color(0xFF252044) else GhostColors.Surface,
                border = androidx.compose.foundation.BorderStroke(
                    width = if (active) 1.5.dp else 0.5.dp,
                    color = if (active) GhostColors.ElectricCyan else Color(0xFF34384A)
                )
            ) {
                Row(
                    modifier = Modifier.padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(option.symbol, color = GhostColors.ElectricCyan, fontSize = 27.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(option.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(option.subtitle, color = GhostColors.TextSecondary, fontSize = 11.sp, lineHeight = 16.sp)
                    }
                    Text(if (active) "SELECTED" else "SELECT", color = if (active) GhostColors.ElectricCyan else GhostColors.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        SetupInfoCard(
            "DETECTED DEVICE",
            "${snapshot.deviceLabel ?: "Android device"} • ${snapshot.totalRamBytes / (1024L * 1024L * 1024L)} GB RAM • ${snapshot.freeStorageBytes / (1024L * 1024L * 1024L)} GB free storage"
        )
        SetupInfoCard(
            "CURRENT PLATFORM STATUS",
            if (choice == GhostDeviceChoice.PHONE || choice == GhostDeviceChoice.TABLET) {
                "Android client selected. Available Android modules and verified model options are managed on this device."
            } else {
                "The ${choice.title} profile is selected. Its native installer and platform modules will be provided by the PHANTOM GHOST desktop release; this Android app cannot install desktop software."
            }
        )
        SetupInfoCard(
            "AI MODEL",
            installedModelLabel
        )
        SetupInfoCard(
            "MODULES",
            "Ghost Brain • Ghost Memory • Ghost Ears • Ghost Voice • Ghost Eyes • Ghost Hands. Each module will show its platform compatibility and installation status before activation."
        )
        Text(
            "A selection never forces an incompatible model onto a device. Model recommendations require verified runtime and hardware benchmarks.",
            color = GhostColors.TextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Start
        )
        Surface(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onBack),
            shape = RoundedCornerShape(14.dp),
            color = GhostColors.NeonPurple
        ) {
            Text("Back to Settings", modifier = Modifier.padding(15.dp), color = Color.White, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SetupInfoCard(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = GhostColors.Surface,
        shape = RoundedCornerShape(15.dp)
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Text(title, color = GhostColors.ElectricCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(5.dp))
            Text(body, color = Color.White, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}
