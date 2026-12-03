package com.phantomghost.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Obsidian = Color(0xFF080A12)
private val Panel = Color(0xFF141A2B)
private val NeonPurple = Color(0xFF9B5CFF)
private val ElectricBlue = Color(0xFF39BFFF)
private val SolarNeon = Color(0xFFFFD84D)
private val MutedText = Color(0xFFA8B0C5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("phantom_ghost_setup", MODE_PRIVATE)
        setContent {
            PhantomGhostApp(
                initialComplete = preferences.getBoolean("onboarding_complete", false),
                initialGhostName = preferences.getString("ghost_name", "Ghost") ?: "Ghost",
                initialOwnerName = preferences.getString("owner_name", "") ?: "",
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
                    .verticalScroll(rememberScrollState())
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
            Text("PHANTOM GHOST", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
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
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text("G", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Light)
                            }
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
private fun ChatHome(
    ghostName: String,
    ownerName: String,
    onOpenSetup: () -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }
    val messages = remember { mutableStateListOf<String>() }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(ghostName.uppercase(), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Text("PERSONAL AI INTERFACE", color = MutedText, fontSize = 9.sp, letterSpacing = 1.2.sp)
                }
                Text("● OFFLINE", color = ElectricBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(18.dp))
            BoxOrbCompact()
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (ownerName.isBlank()) "Ready when you are." else "Welcome back, $ownerName.",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Your assistant interface is ready. Ghost's AI engine is the next integration.",
                color = MutedText,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
            Spacer(Modifier.height(20.dp))

            if (messages.isEmpty()) {
                FeatureCard("START A CONVERSATION", "Type a message below. The chat layout is ready; AI replies will become available when Ghost Core is connected.")
                FeatureCard("GHOST CORE STATUS", "Interface online • Local model not installed • Cloud provider not connected")
            } else {
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                ) {
                    messages.forEach { message ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            color = Panel,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(message, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(14.dp))
                        }
                    }
                }
            }
        }

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Message $ghostName…") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp)
                )
                Button(
                    onClick = {
                        if (draft.isNotBlank()) {
                            messages.add("YOU  •  ${draft.trim()}")
                            messages.add("GHOST CORE  •  The AI engine is not connected yet. Your message is shown in this interface only; no AI response has been generated.")
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                ) {
                    Text("Send")
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("＋  ATTACH", color = MutedText, fontSize = 10.sp)
                Text("◉  VOICE", color = MutedText, fontSize = 10.sp)
                TextButtonLabel("MEMORY")
                TextButtonLabel("SETTINGS", onOpenSetup)
            }
            Spacer(Modifier.height(8.dp))
            Text("LOCAL PROFILE SAVED ON THIS DEVICE", color = MutedText, fontSize = 8.sp, letterSpacing = 1.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun BoxOrbCompact() {
    Surface(
        modifier = Modifier.size(116.dp).alignCenter(),
        shape = CircleShape,
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier.fillMaxSize().background(
                Brush.radialGradient(listOf(NeonPurple.copy(alpha = 0.52f), ElectricBlue.copy(alpha = 0.22f), Obsidian)),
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
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text("G", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light)
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.alignCenter(): Modifier = this

@Composable
private fun TextButtonLabel(label: String, onClick: () -> Unit = {}) {
    Text(label, color = SolarNeon, fontSize = 10.sp, modifier = Modifier.padding(4.dp))
}
