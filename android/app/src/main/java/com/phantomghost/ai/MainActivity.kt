package com.phantomghost.ai

import android.os.Bundle
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phantomghost.ai.brain.AndroidDeviceCapabilityProvider
import com.phantomghost.ai.brain.DeviceCapabilitySnapshot
import com.phantomghost.ai.brain.LocalModelManager
import com.phantomghost.ai.ui.theme.GhostColors
import com.phantomghost.ai.ui.theme.PhantomGhostTheme

private val Obsidian = GhostColors.Obsidian
private val Panel = GhostColors.Surface
private val NeonPurple = GhostColors.NeonPurple
private val ElectricBlue = GhostColors.ElectricBlue
private val SolarNeon = GhostColors.ElectricCyan
private val MutedText = GhostColors.TextSecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("phantom_ghost_setup", MODE_PRIVATE)
        val modelDirectory = LocalModelManager.appPrivateDirectory(filesDir)
        val deviceSnapshot = AndroidDeviceCapabilityProvider(this).snapshot()
        setContent {
            PhantomGhostApp(
                initialComplete = preferences.getBoolean("onboarding_complete", false),
                initialGhostName = preferences.getString("ghost_name", "Ghost") ?: "Ghost",
                initialOwnerName = preferences.getString("owner_name", "") ?: "",
                modelDirectory = modelDirectory,
                deviceSnapshot = deviceSnapshot,
                onFinishSetup = { ownerName, ghostName ->
                    preferences.edit()
                        .putBoolean("onboarding_complete", true)
                        .putString("owner_name", ownerName)
                        .putString("ghost_name", ghostName)
                        .apply()
                }
            )
        }
    }
}

@Composable
private fun PhantomGhostApp(
    initialComplete: Boolean,
    initialGhostName: String,
    initialOwnerName: String,
    modelDirectory: File,
    deviceSnapshot: DeviceCapabilitySnapshot,
    onFinishSetup: (String, String) -> Unit
) {
    var page by rememberSaveable { mutableStateOf(if (initialComplete) "home" else "welcome") }
    var ghostName by rememberSaveable { mutableStateOf(initialGhostName) }
    var ownerName by rememberSaveable { mutableStateOf(initialOwnerName) }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Obsidian) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF15152D), Obsidian, Color(0xFF090D18))))
                    .then(if (page == "home") Modifier else Modifier.verticalScroll(rememberScrollState()))
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BrandHeader()
                Spacer(Modifier.height(30.dp))

                when (page) {
                    "welcome" -> {
                        GhostOrb()
                        Spacer(Modifier.height(28.dp))
                        PageTitle("Meet your new AI", "A personal assistant designed around your choices, your devices, and your privacy.")
                        Spacer(Modifier.height(30.dp))
                        PrimaryAction("Begin setup") { page = "features" }
                    }
                    "features" -> {
                        PageTitle("One core. Many abilities.", "Ghost is being built in connected modules. You stay in control of what gets enabled.")
                        Spacer(Modifier.height(22.dp))
                        FeatureCard("GHOST BRAIN", "Reasoning, conversation and task planning.")
                        FeatureCard("GHOST MEMORY", "A local memory store you can review and manage.")
                        FeatureCard("GHOST EARS + VOICE", "Speech input and spoken responses.")
                        FeatureCard("GHOST EYES", "Image understanding, with video support planned.")
                        FeatureCard("GHOST HANDS", "Permission-based actions on your Android device.")
                        Spacer(Modifier.height(24.dp))
                        PrimaryAction("Continue") { page = "account" }
                        SecondaryAction("Back") { page = "welcome" }
                    }
                    "account" -> {
                        PageTitle("Your account comes next", "Account creation and six-digit email verification will be connected in the authentication milestone. This screen does not collect or send your credentials yet.")
                        Spacer(Modifier.height(22.dp))
                        FeatureCard("ACCOUNT SECURITY", "When sign-in is added, verification will happen through the configured authentication service.")
                        Spacer(Modifier.height(24.dp))
                        PrimaryAction("Continue to personalization") { page = "personalize" }
                        SecondaryAction("Back") { page = "features" }
                    }
                    "personalize" -> {
                        PageTitle("Make Ghost yours", "Choose what you want the assistant to be called and how it should address you.")
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(
                            value = ghostName,
                            onValueChange = { ghostName = it.take(24) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Assistant name") },
                            placeholder = { Text("Ghost") },
                            singleLine = true
                        )
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it.take(32) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("What should Ghost call you?") },
                            placeholder = { Text("Your preferred name") },
                            singleLine = true
                        )
                        Spacer(Modifier.height(24.dp))
                        PrimaryAction("Continue") {
                            if (ghostName.isBlank()) ghostName = "Ghost"
                            page = "ready"
                        }
                        SecondaryAction("Back") { page = "account" }
                    }
                    "ready" -> {
                        GhostOrb()
                        Spacer(Modifier.height(24.dp))
                        PageTitle("Your setup is ready", "${ghostName.ifBlank { "Ghost" }} has a place on your device. The next milestone will connect real account services and the AI conversation engine.")
                        Spacer(Modifier.height(24.dp))
                        FeatureCard("CURRENTLY AVAILABLE", "The onboarding flow and local setup profile are saved on this device.")
                        FeatureCard("NOT CONNECTED YET", "AI responses, cloud sign-in, voice, camera and device actions are not active in this foundation build.")
                        Spacer(Modifier.height(24.dp))
                        PrimaryAction("Enter PHANTOM GHOST") {
                            onFinishSetup(ownerName.trim(), ghostName.trim().ifBlank { "Ghost" })
                            page = "home"
                        }
                        SecondaryAction("Back") { page = "personalize" }
                    }
                    else -> {
                        ChatHome(
                            ghostName = ghostName,
                            ownerName = ownerName,
                            modelDirectory = modelDirectory,
                            deviceSnapshot = deviceSnapshot,
                            onOpenSetup = { page = "welcome" }
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "PHASE 02  •  ONBOARDING FOUNDATION",
                    color = MutedText,
                    fontSize = 9.sp,
                    letterSpacing = 1.3.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun BrandHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Image(
                painter = painterResource(R.drawable.phantom_ghost_logo),
                contentDescription = "PHANTOM GHOST",
                modifier = Modifier.fillMaxWidth(0.72f).height(54.dp),
                contentScale = ContentScale.Fit
            )
            Text("GHOST CORE  •  FOUNDATION", color = MutedText, fontSize = 9.sp, letterSpacing = 1.2.sp)
        }
        Text("0.2", color = SolarNeon, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GhostOrb() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            modifier = Modifier.size(174.dp),
            shape = CircleShape,
            color = Color.Transparent
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(listOf(NeonPurple.copy(alpha = 0.5f), ElectricBlue.copy(alpha = 0.18f), Obsidian))),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.size(112.dp),
                    shape = CircleShape,
                    color = Color.Transparent
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(listOf(NeonPurple, ElectricBlue, SolarNeon)), CircleShape),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(modifier = Modifier.size(94.dp), shape = CircleShape, color = Obsidian) {
                            Image(
                                painter = painterResource(R.drawable.phantom_ghost_icon),
                                contentDescription = "Ghost emblem",
                                modifier = Modifier.fillMaxSize().padding(7.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageTitle(title: String, subtitle: String) {
    Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, lineHeight = 31.sp)
    Spacer(Modifier.height(10.dp))
    Text(subtitle, color = MutedText, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 21.sp)
}

@Composable
private fun FeatureCard(title: String, description: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        color = Panel.copy(alpha = 0.92f),
        shape = RoundedCornerShape(17.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = SolarNeon, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(6.dp))
            Text(description, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

@Composable
private fun PrimaryAction(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.White)
    ) {
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SecondaryAction(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MutedText)
    ) {
        Text(label)
    }
}


@Composable
private fun ColumnScope.ChatHome(
    ghostName: String,
    ownerName: String,
    modelDirectory: File,
    deviceSnapshot: DeviceCapabilitySnapshot,
    onOpenSetup: () -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }
    var section by rememberSaveable { mutableStateOf("chat") }
    val messages = remember { mutableStateListOf<String>() }

    Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(ghostName.uppercase(), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                Text("PERSONAL AI ASSISTANT", color = MutedText, fontSize = 9.sp, letterSpacing = 1.sp)
            }
            Surface(color = Color(0xFF20283A), shape = RoundedCornerShape(20.dp)) {
                Text("NOT CONNECTED", color = SolarNeon, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
            }
        }

        when (section) {
            "chat" -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                BoxOrbCompact()
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = if (ownerName.isBlank()) "Ready when you are." else "Welcome, $ownerName.",
                                    color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    "Your Ghost interface is ready. The AI engine is the next integration milestone.",
                                    color = MutedText, fontSize = 12.sp, textAlign = TextAlign.Center,
                                    lineHeight = 18.sp, modifier = Modifier.padding(top = 7.dp)
                                )
                                Spacer(Modifier.height(18.dp))
                                FeatureCard("GHOST CORE", "Interface active • Offline model not installed • Online provider not connected")
                                FeatureCard("WHAT YOU CAN DO NOW", "Explore the interface and prepare your profile. Messages entered here stay as a local preview; Ghost will not invent AI replies.")
                            }
                        }
                    } else {
                        items(messages) { message ->
                            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                                Text("YOU", color = SolarNeon, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                Surface(
                                    color = Color(0xFF20283A),
                                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 5.dp, bottomEnd = 16.dp, bottomStart = 16.dp),
                                    modifier = Modifier.fillMaxWidth(0.88f)
                                ) {
                                    Text(message, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(14.dp))
                                }
                            }
                        }
                        item {
                            FeatureCard("GHOST IS NOT CONNECTED", "Your message is shown in this temporary screen preview. No AI response has been generated or sent to an online service.")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(4000) },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Message $ghostName…") },
                        maxLines = 4,
                        shape = RoundedCornerShape(18.dp)
                    )
                    Button(
                        onClick = {
                            if (draft.isNotBlank()) {
                                messages.add(draft.trim())
                                draft = ""
                            }
                        },
                        enabled = draft.isNotBlank(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) { Text("Send") }
                }
            }
            "memory" -> {
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { PageTitle("Ghost Memory", "A private space for information you choose to save.") }
                    item { FeatureCard("MEMORY STORE", "Not connected yet. This build does not create long-term conversation memories.") }
                    item { FeatureCard("YOUR CONTROL", "The planned memory system will let you review, edit and delete saved information.") }
                    item { FeatureCard("LOCAL PROFILE", "Your onboarding name and assistant name are stored on this device.") }
                }
            }
            "tools" -> {
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { PageTitle("Ghost Tools", "Device tools will only become available after their services and permissions are implemented.") }
                    item { FeatureCard("VOICE", "Not connected — microphone access and speech recognition are not active.") }
                    item { FeatureCard("IMAGE UNDERSTANDING", "Not connected — no image analysis service is active.") }
                    item { FeatureCard("DEVICE ACTIONS", "Not connected — no device actions are enabled.") }
                }
            }
            "activity" -> {
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { PageTitle("Activity", "A transparent record of Ghost activity on this device.") }
                    item { FeatureCard("RECENT ACTIVITY", "No assistant actions have been performed in this foundation build.") }
                    item { FeatureCard("CURRENT STATE", "Interface available • AI services not connected • No background actions running.") }
                }
            }
            "settings" -> {
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { PageTitle("Settings", "Control your PHANTOM GHOST experience.") }
                    item { FeatureCard("PROFILE", if (ownerName.isBlank()) "Preferred name not set" else ownerName) }
                    item { FeatureCard("ASSISTANT IDENTITY", ghostName) }
                    item {
                        val modelFiles = modelDirectory.listFiles()?.filter { it.isFile && it.extension.equals("gguf", ignoreCase = true) }.orEmpty()
                        FeatureCard(
                            "OFFLINE MODEL",
                            if (modelFiles.isEmpty()) "No GGUF model file found in private app storage. Status: NOT INSTALLED." else "${modelFiles.size} GGUF file(s) found. Integrity has not yet been verified, so none is marked READY."
                        )
                    }
                    item {
                        FeatureCard(
                            "DEVICE CAPABILITIES",
                            "Device: ${deviceSnapshot.deviceLabel ?: "Unknown"} • RAM: ${deviceSnapshot.totalRamBytes / (1024L * 1024L * 1024L)} GB total / ${deviceSnapshot.availableRamBytes / (1024L * 1024L * 1024L)} GB available • Free storage: ${deviceSnapshot.freeStorageBytes / (1024L * 1024L * 1024L)} GB"
                        )
                    }
                    item { FeatureCard("MODEL STORAGE", "Private app storage is prepared. Model downloads are not enabled yet; no files are downloaded automatically.") }
                    item { FeatureCard("AI MODE", "Offline inference runtime not connected • Online provider not connected") }
                    item { FeatureCard("PRIVACY", "This build stores only your onboarding names and completion flag locally.") }
                    item { PrimaryAction("Edit onboarding profile") { onOpenSetup() } }
                }
            }
        }

        NavigationBar(containerColor = Color(0xFF101725), contentColor = Color.White) {
            listOf(
                "chat" to "Chat",
                "memory" to "Memory",
                "tools" to "Tools",
                "activity" to "Activity",
                "settings" to "Settings"
            ).forEach { (key, label) ->
                NavigationBarItem(
                    selected = section == key,
                    onClick = { section = key },
                    icon = { Text(label.take(1), fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    label = { Text(label, fontSize = 9.sp) },
                    alwaysShowLabel = true
                )
            }
        }
    }
}

@Composable
private fun BoxOrbCompact() {
    Surface(
        modifier = Modifier.size(116.dp),
        shape = CircleShape,
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier.fillMaxSize().background(
                Brush.radialGradient(listOf(NeonPurple.copy(alpha = 0.42f), ElectricBlue.copy(alpha = 0.18f), Obsidian)),
                CircleShape
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(modifier = Modifier.size(76.dp), shape = CircleShape, color = Color.Transparent) {
                Column(
                    modifier = Modifier.fillMaxSize().background(Brush.linearGradient(listOf(NeonPurple, ElectricBlue)), CircleShape),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(modifier = Modifier.size(64.dp), shape = CircleShape, color = Obsidian) {
                        Image(
                            painter = painterResource(R.drawable.phantom_ghost_icon),
                            contentDescription = "Ghost emblem",
                            modifier = Modifier.fillMaxSize().padding(5.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }
        }
    }
}
