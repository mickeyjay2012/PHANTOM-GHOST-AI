package com.phantomghost.ai

import android.os.Bundle
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import com.phantomghost.ai.brain.AndroidDeviceCapabilityProvider
import com.phantomghost.ai.brain.DeviceCapabilitySnapshot
import com.phantomghost.ai.brain.LocalModelManager
import com.phantomghost.ai.brain.LocalModelSpec
import com.phantomghost.ai.brain.LocalModelState
import com.phantomghost.ai.brain.ChatRequest
import com.phantomghost.ai.brain.ChatTurn
import com.phantomghost.ai.brain.ChatProviderResult
import com.phantomghost.ai.brain.InferenceMode
import com.phantomghost.ai.brain.Gemma4ModelCatalog
import com.phantomghost.ai.brain.LiteRtLmChatProvider
import com.phantomghost.ai.brain.LocalLlamaChatProvider
import com.phantomghost.ai.brain.LlamaCppRuntime
import com.phantomghost.ai.brain.ModelDownloadManager
import com.phantomghost.ai.brain.ModelDownloadResult
import com.phantomghost.ai.brain.OfflineModelCatalog
import com.phantomghost.ai.audio.GhostEarsSpeechInput
import com.phantomghost.ai.ui.theme.GhostColors
import com.phantomghost.ai.ui.theme.PhantomGhostTheme

private val Obsidian = GhostColors.Obsidian
private val Panel = GhostColors.Surface
private val NeonPurple = GhostColors.NeonPurple
private val ElectricBlue = GhostColors.ElectricBlue
private val SolarNeon = GhostColors.ElectricCyan
private val MutedText = GhostColors.TextSecondary

private data class ChatMessageUi(val text: String, val isUser: Boolean, val isStatus: Boolean = false)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("phantom_ghost_setup", MODE_PRIVATE)
        val modelDirectory = LocalModelManager.appPrivateDirectory(filesDir)
        val deviceSnapshot = AndroidDeviceCapabilityProvider(this).snapshot()
        setContent {
            PhantomGhostApp(
                preferences = preferences,
                initialComplete = preferences.getBoolean("onboarding_complete", false) && preferences.getInt("onboarding_version", 0) >= 3,
                initialGhostName = preferences.getString("ghost_name", "Ghost") ?: "Ghost",
                initialOwnerName = preferences.getString("owner_name", "") ?: "",
                initialModelId = preferences.getString("active_model_id", "qwen3-0.6b-q4km-fallback") ?: "qwen3-0.6b-q4km-fallback",
                modelDirectory = modelDirectory,
                deviceSnapshot = deviceSnapshot,
                onSelectModel = { modelId -> preferences.edit().putString("active_model_id", modelId).apply() },
                onFinishSetup = { ownerName, ghostName, selectedModules, email, username ->
                    preferences.edit()
                        .putBoolean("onboarding_complete", true)
                        .putInt("onboarding_version", 3)
                        .putString("owner_name", ownerName)
                        .putString("ghost_name", ghostName)
                        .putString("selected_modules", selectedModules)
                        .putString("profile_display_name", ownerName)
                        .putString("profile_username", username)
                        .putString("profile_email", email)
                        .apply()
                }
            )
        }
    }
}

@Composable
private fun PhantomGhostApp(
    preferences: android.content.SharedPreferences,
    initialComplete: Boolean,
    initialGhostName: String,
    initialOwnerName: String,
    initialModelId: String,
    modelDirectory: File,
    deviceSnapshot: DeviceCapabilitySnapshot,
    onSelectModel: (String) -> Unit,
    onFinishSetup: (String, String, String, String, String) -> Unit
) {
    var page by rememberSaveable { mutableStateOf(if (initialComplete) "home" else "intro") }
    var ghostName by rememberSaveable { mutableStateOf(initialGhostName) }
    var ownerName by rememberSaveable { mutableStateOf(initialOwnerName) }
    var accountEmail by rememberSaveable { mutableStateOf("") }
    var accountDisplayName by rememberSaveable { mutableStateOf("") }
    var accountUsername by rememberSaveable { mutableStateOf("") }
    var verificationCode by rememberSaveable { mutableStateOf("") }
    var selectedModuleIds by rememberSaveable { mutableStateOf("brain,ears") }

    BackHandler(enabled = page != "home" && page != "intro") {
        page = when (page) {
            "welcome" -> "intro"
            "features" -> "welcome"
            "account" -> "features"
            "verification" -> "account"
            "personalize" -> "verification"
            "activation" -> "personalize"
            "voiceIntro" -> "personalize"
            "voiceSetup" -> "voiceIntro"
            "address" -> "voiceSetup"
            "modules" -> "address"
            else -> "welcome"
        }
    }

    LaunchedEffect(page) {
        if (page == "intro") {
            kotlinx.coroutines.delay(3800)
            if (page == "intro") page = "welcome"
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Obsidian) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                // Shared window classes keep every setup interface aligned across
                // phones, tablets, foldables, Chromebooks and desktop-sized windows.
                val horizontalPadding = when {
                    maxWidth < 600.dp -> 16.dp
                    maxWidth < 840.dp -> 24.dp
                    maxWidth < 1200.dp -> 32.dp
                    else -> 40.dp
                }
                val verticalPadding = when {
                    maxHeight < 500.dp -> 8.dp
                    maxHeight < 700.dp -> 14.dp
                    else -> 24.dp
                }
                val isCompactVerticalLayout = maxHeight < 600.dp
                val isVeryCompactVerticalLayout = maxHeight < 500.dp
                val responsiveContentMaxWidth = maxWidth
                val setupContentMaxWidth = when {
                    maxWidth >= 1200.dp -> 960.dp
                    maxWidth >= 840.dp -> 840.dp
                    maxWidth >= 600.dp -> 680.dp
                    else -> 560.dp
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Obsidian)
                        .then(
                            if (page == "intro") Modifier.background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFF171A1F), Color(0xFF08090B)),
                                    radius = 920f
                                )
                            ) else Modifier
                        )
                        .then(if (page == "home") Modifier else Modifier.verticalScroll(rememberScrollState()))
                        .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (page == "intro" || page == "activation") Arrangement.Center else Arrangement.Top
            ) {
                if (page !in setOf("intro", "welcome", "activation")) {
                    BrandHeader()
                    Spacer(Modifier.height(if (isCompactVerticalLayout) 12.dp else 22.dp))
                }

                Crossfade(
                    targetState = page,
                    modifier = Modifier.widthIn(max = if (page == "home") 1440.dp else setupContentMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally).then(if (page == "home") Modifier.weight(1f) else Modifier),
                    animationSpec = tween(280)
                ) { visiblePage ->
                    when (visiblePage) {
                    "intro" -> {
                        IntroCinematicScreen(onSkip = { page = "welcome" })
                    }
                    "welcome" -> {
                        WelcomeHeroScreen(onBegin = { page = "features" })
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
                        AccountCreationScreen(
                            displayName = accountDisplayName,
                            onDisplayNameChange = { accountDisplayName = it.take(48) },
                            username = accountUsername,
                            onUsernameChange = { accountUsername = it.take(24) },
                            email = accountEmail,
                            onEmailChange = { accountEmail = it.take(120) },
                            onContinue = {
                                ownerName = accountDisplayName.trim()
                                page = "verification"
                            },
                            onBack = { page = "features" }
                        )
                    }
                    "verification" -> {
                        EmailVerificationScreen(
                            email = accountEmail,
                            code = verificationCode,
                            onCodeChange = { verificationCode = it.filter { character -> character.isDigit() }.take(6) },
                            onContinuePreview = { page = "personalize" },
                            onBack = { page = "account" }
                        )
                    }
                    "personalize" -> {
                        NameYourGhostScreen(
                            ghostName = ghostName,
                            onNameChange = { ghostName = it.take(24) },
                            onContinue = {
                                if (ghostName.isBlank()) ghostName = "Ghost"
                                page = "activation"
                            },
                            onBack = { page = "verification" }
                        )
                    }
                    "activation" -> {
                        GhostActivationScreen(
                            ghostName = ghostName.ifBlank { "Ghost" },
                            onContinue = { page = "voiceIntro" },
                            onBack = { page = "personalize" }
                        )
                    }
                    "voiceIntro" -> {
                        Spacer(Modifier.height(28.dp))
                        GhostOrb()
                        Spacer(Modifier.height(22.dp))
                        PageTitle("Bring your Ghost to life", "Next, prepare the voice system so ${ghostName.ifBlank { "Ghost" }} can hear your commands. You stay in control of microphone access.")
                        Spacer(Modifier.height(20.dp))
                        FeatureCard("GHOST EARS", "Offline speech recognition can be installed on this device. Microphone access is requested only when you choose to test it.")
                        FeatureCard("GHOST VOICE", "Spoken replies are a separate module and are not active in this build yet.")
                        Spacer(Modifier.height(24.dp))
                        PrimaryAction("Activate voice setup") { page = "voiceSetup" }
                        SecondaryAction("Back") { page = "personalize" }
                    }
                    "voiceSetup" -> {
                        VoiceEnrollmentScreen(
                            ghostName = ghostName.ifBlank { "Ghost" },
                            onContinue = { page = "address" },
                            onBack = { page = "voiceIntro" }
                        )
                    }
                    "address" -> {
                        PersonalGreetingScreen(
                            ownerName = ownerName,
                            ghostName = ghostName.ifBlank { "Ghost" },
                            onNameChange = { ownerName = it.take(32) },
                            onContinue = { page = "modules" },
                            onBack = { page = "voiceSetup" }
                        )
                    }
                    "modules" -> {
                        ModuleSetupScreen(
                            selectedModuleIds = selectedModuleIds,
                            onSelectionChange = { selectedModuleIds = it },
                            onContinue = {
                                onFinishSetup(
                                    ownerName.trim(),
                                    ghostName.trim().ifBlank { "Ghost" },
                                    selectedModuleIds,
                                    accountEmail.trim(),
                                    accountUsername.trim()
                                )
                                page = "home"
                            },
                            onBack = { page = "address" }
                        )
                    }
                    else -> {
                        ChatHome(
                            ghostName = ghostName,
                            ownerName = ownerName,
                            preferences = preferences,
                            modelDirectory = modelDirectory,
                            deviceSnapshot = deviceSnapshot,
                            initialSelectedModelId = initialModelId,
                            onSelectModel = onSelectModel,
                            onOpenSetup = { page = "intro" },
                            onProfileNameChanged = { updatedName -> ownerName = updatedName },
                            onGhostNameChanged = { updatedName -> ghostName = updatedName }
                        )
                    }
                    }
                }
                if (page != "intro") {
                    Spacer(Modifier.height(if (isVeryCompactVerticalLayout) 8.dp else 24.dp))
                    Text(
                        text = "PHANTOM GHOST  •  PERSONAL SETUP",
                        color = MutedText,
                        fontSize = 9.sp,
                        letterSpacing = 1.3.sp,
                        textAlign = TextAlign.Center
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun IntroCinematicScreen(onSkip: () -> Unit) {
    val motion = rememberInfiniteTransition(label = "intro-mark-motion")
    val markScale by motion.animateFloat(
        initialValue = 0.99f,
        targetValue = 1.01f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 2800)),
        label = "intro-mark-scale"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Use the supplied PHANTOM GHOST emblem asset directly.
        // Do not tint, redraw, crop, or alter its shape or proportions.
        Image(
            painter = painterResource(R.drawable.phantom_ghost_icon),
            contentDescription = "PHANTOM GHOST original emblem",
            modifier = Modifier.size(224.dp).scale(markScale),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(26.dp))
        Text(
            text = "PHANTOM GHOST",
            color = Color(0xFFE7E9ED),
            fontSize = 20.sp,
            letterSpacing = 3.2.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(34.dp))
        Text(
            text = "INITIALIZING",
            color = Color(0xFF92979F),
            fontSize = 9.sp,
            letterSpacing = 2.4.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Preparing your experience",
            color = Color(0xFF666C75),
            fontSize = 12.sp,
            letterSpacing = 0.2.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        TextButton(onClick = onSkip) {
            Text("SKIP", color = Color(0xFF858B94), fontSize = 10.sp, letterSpacing = 1.8.sp)
        }
    }
}



@Composable
private fun GhostActivationScreen(
    ghostName: String,
    onContinue: () -> Unit,
    onBack: () -> Unit
) {
    val motion = rememberInfiniteTransition(label = "ghost-activation-motion")
    val haloScale by motion.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 2400)),
        label = "ghost-activation-halo"
    )
    val emblemScale by motion.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 2400)),
        label = "ghost-activation-emblem"
    )

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "PERSONAL SETUP  /  04",
            color = Color(0xFF858C95),
            fontSize = 10.sp,
            letterSpacing = 2.0.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(42.dp))
        Box(
            modifier = Modifier.size(260.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(224.dp)
                    .scale(haloScale)
                    .background(Color(0x1600C8D8), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(184.dp)
                    .background(Color(0xFF10151A), CircleShape)
            )
            Image(
                painter = painterResource(R.drawable.phantom_ghost_icon),
                contentDescription = "Original PHANTOM GHOST emblem",
                modifier = Modifier.size(156.dp).scale(emblemScale),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(Modifier.height(26.dp))
        Text(
            "GHOST ACTIVATION",
            color = Color(0xFF9AA2AB),
            fontSize = 10.sp,
            letterSpacing = 2.4.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Meet $ghostName",
            color = Color(0xFFF0F1F3),
            fontSize = 29.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Your assistant identity is ready. Next, you can set up how $ghostName hears you.",
            color = Color(0xFF9299A2),
            fontSize = 14.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(34.dp))
        PrimaryAction("Continue") { onContinue() }
        SecondaryAction("Back") { onBack() }
    }
}


@Composable
private fun ModuleSetupScreen(
    selectedModuleIds: String,
    onSelectionChange: (String) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit
) {
    val modules = listOf(
        Triple("brain", "GHOST BRAIN", "Local intelligence for conversation, reasoning and planning."),
        Triple("ears", "GHOST EARS", "Offline speech input so you can speak to your assistant."),
        Triple("voice", "GHOST VOICE", "Spoken replies. Voice output can be configured when its package is ready."),
        Triple("memory", "GHOST MEMORY", "A local space to review and manage information you choose to save."),
        Triple("eyes", "GHOST EYES", "Image understanding for supported images and visual tasks."),
        Triple("hands", "GHOST HANDS", "Permission-based actions with supported Android features.")
    )
    val selected = selectedModuleIds.split(",").filter { it.isNotBlank() }.toSet()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            "MODULE SETUP  /  06",
            color = Color(0xFF858C95),
            fontSize = 10.sp,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(18.dp))
        Text(
            "Choose your capabilities",
            color = Color(0xFFE7E9ED),
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Choose what you want to set up first. You can change these choices later in Settings.",
            color = Color(0xFF9AA1AA),
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
        Spacer(Modifier.height(20.dp))
        modules.forEach { (id, title, description) ->
            val isSelected = id in selected
            Surface(
                color = Color(0xFF111419),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        val updated = if (isSelected) selected - id else selected + id
                        onSelectionChange(updated.joinToString(","))
                    }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            title,
                            color = Color(0xFFE3E6EA),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.1.sp
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            description,
                            color = Color(0xFF9299A2),
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                        if (id == "brain") {
                            Spacer(Modifier.height(5.dp))
                            Text(
                                "RECOMMENDED",
                                color = Color(0xFF9CB9BF),
                                fontSize = 9.sp,
                                letterSpacing = 1.2.sp
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = isSelected,
                        onCheckedChange = { checked ->
                            val updated = if (checked) selected + id else selected - id
                            onSelectionChange(updated.joinToString(","))
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Surface(
            color = Color(0xFF101419),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "No large downloads start on this screen. Before any model or speech package is downloaded, you will see its size and be asked to confirm.",
                color = Color(0xFF9AA1AA),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(15.dp)
            )
        }
        Spacer(Modifier.height(22.dp))
        PrimaryAction("Continue") { onContinue() }
        SecondaryAction("Back") { onBack() }
    }
}

@Composable
private fun PersonalGreetingScreen(
    ownerName: String,
    ghostName: String,
    onNameChange: (String) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit
) {
    val graphite = Color(0xFF111419)
    val border = Color(0xFF252B31)
    val softCyan = Color(0xFF8EADB4)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "PERSONAL PREFERENCE  /  05",
            color = MutedText,
            fontSize = 10.sp,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(22.dp))
        Image(
            painter = painterResource(R.drawable.phantom_ghost_icon),
            contentDescription = "Original PHANTOM GHOST emblem",
            modifier = Modifier.size(76.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(22.dp))
        Text(
            text = "What should $ghostName call you?",
            color = Color(0xFFF1F3F4),
            fontSize = 25.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(9.dp))
        Text(
            text = "Choose the name or nickname you feel comfortable hearing in conversation. You can change it anytime.",
            color = MutedText,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = graphite,
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, border)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "YOUR PREFERRED NAME",
                    color = softCyan,
                    fontSize = 10.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. Alex") },
                    singleLine = true,
                    shape = RoundedCornerShape(11.dp)
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "${ownerName.length}/32 characters",
                    color = MutedText,
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        PrimaryAction("Continue") { onContinue() }
        SecondaryAction("Back") { onBack() }
    }
}

@Composable
private fun VoiceEnrollmentScreen(
    ghostName: String,
    onContinue: () -> Unit,
    onBack: () -> Unit
) {
    val motion = rememberInfiniteTransition(label = "voice-enrollment-mark")
    val markScale by motion.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 2600)),
        label = "voice-enrollment-breathe"
    )
    val graphite = Color(0xFF111419)
    val border = Color(0xFF252B31)
    val softCyan = Color(0xFF8EADB4)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "VOICE SETUP PREVIEW  /  04",
            color = MutedText,
            fontSize = 10.sp,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(22.dp))
        Image(
            painter = painterResource(R.drawable.phantom_ghost_icon),
            contentDescription = "Original PHANTOM GHOST emblem",
            modifier = Modifier.size(116.dp).scale(markScale),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(22.dp))
        Text(
            text = "Prepare voice recognition for $ghostName",
            color = Color(0xFFF1F3F4),
            fontSize = 25.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(9.dp))
        Text(
            text = "Voice enrollment is planned for a later build. Recording and speaker-profile creation are not connected on this screen.",
            color = MutedText,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = graphite,
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, border)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "ENROLLMENT FLOW PREVIEW",
                    color = softCyan,
                    fontSize = 10.sp,
                    letterSpacing = 1.7.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(16.dp))
                VoiceEnrollmentStep("01", "First sample", "A short recording will be available when voice enrollment is connected.")
                Spacer(Modifier.height(15.dp))
                VoiceEnrollmentStep("02", "Second sample", "A second sample will help calibrate recognition when recording is implemented.")
                Spacer(Modifier.height(15.dp))
                VoiceEnrollmentStep("03", "Review profile", "You will be able to review the result before a voice profile is saved.")
            }
        }
        Spacer(Modifier.height(17.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(7.dp).background(softCyan, CircleShape)
            )
            Text(
                text = "No microphone is accessed and no voice profile is created on this screen.",
                color = MutedText,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
        Spacer(Modifier.height(24.dp))
        PrimaryAction("Continue") { onContinue() }
        SecondaryAction("Back") { onBack() }
    }
}

@Composable
private fun VoiceEnrollmentStep(number: String, title: String, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(Color(0xFF1B2228), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(number, color = Color(0xFFB9C6CA), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color(0xFFE9ECEE), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            Text(description, color = MutedText, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun NameYourGhostScreen(
    ghostName: String,
    onNameChange: (String) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "PERSONAL SETUP  /  03",
            color = Color(0xFF858C95),
            fontSize = 10.sp,
            letterSpacing = 2.0.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(28.dp))
        Image(
            painter = painterResource(R.drawable.phantom_ghost_logo),
            contentDescription = "Original PHANTOM GHOST logo",
            modifier = Modifier.size(132.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(24.dp))
        Text(
            "Name your Ghost",
            color = Color(0xFFF0F1F3),
            fontSize = 28.sp,
            lineHeight = 35.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Give your assistant a name. You can change it later in settings.",
            color = Color(0xFF9299A2),
            fontSize = 14.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(30.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF111419),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    "ASSISTANT NAME",
                    color = Color(0xFF9AA1AA),
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = ghostName,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. Ghost") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "${ghostName.length}/24 characters",
                    color = Color(0xFF737B85),
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
        Spacer(Modifier.height(26.dp))
        PrimaryAction("Continue") { onContinue() }
        SecondaryAction("Back") { onBack() }
    }
}

@Composable
private fun EmailVerificationScreen(
    email: String,
    code: String,
    onCodeChange: (String) -> Unit,
    onContinuePreview: () -> Unit,
    onBack: () -> Unit
) {
    var verificationNotice by rememberSaveable(email) { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            "ACCOUNT SETUP  /  02",
            color = Color(0xFF8D949D),
            fontSize = 10.sp,
            letterSpacing = 2.0.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(18.dp))
        Text(
            "Verify your email",
            color = Color(0xFFF0F1F3),
            fontSize = 27.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Email delivery will send a six-digit code here once account verification is connected.",
            color = Color(0xFF9299A2),
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
        Spacer(Modifier.height(22.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF111316),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF292D33))
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("EMAIL ADDRESS", color = Color(0xFF8D949D), fontSize = 10.sp, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    email.ifBlank { "Email address" },
                    color = Color(0xFFE3E6EA),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "VERIFICATION CODE",
            color = Color(0xFFB7BEC7),
            fontSize = 10.sp,
            letterSpacing = 1.6.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(6) { index ->
                val digit = code.getOrNull(index)?.toString() ?: ""
                Surface(
                    modifier = Modifier.weight(1f).height(52.dp),
                    color = Color(0xFF111316),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF30353C))
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            digit.ifBlank { " " },
                            color = Color(0xFFF0F1F3),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = code,
            onValueChange = onCodeChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Six-digit code") },
            placeholder = { Text("Enter verification code") },
            singleLine = true
        )
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = {
            verificationNotice = "Resend is unavailable because email delivery is not connected yet."
        }) {
            Text("Resend code", color = Color(0xFFB7BEC7), fontSize = 12.sp)
        }
        if (verificationNotice.isNotBlank()) {
            Text(verificationNotice, color = Color(0xFFB7BEC7), fontSize = 11.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.height(22.dp))
        PrimaryAction("Continue") {
            verificationNotice = if (code.length == 6) {
                "Preview only: the six digits have not been verified by an email service."
            } else {
                "Enter all six digits to continue the setup preview."
            }
            if (code.length == 6) onContinuePreview()
        }
        SecondaryAction("Back") { onBack() }
    }
}

@Composable
private fun AccountCreationScreen(
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit
) {
    var validationMessage by rememberSaveable { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            "ACCOUNT SETUP  /  01",
            color = Color(0xFF8D949D),
            fontSize = 10.sp,
            letterSpacing = 2.0.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(18.dp))
        Text(
            "Create your account",
            color = Color(0xFFF0F1F3),
            fontSize = 27.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "A few details to set up your PHANTOM GHOST identity.",
            color = Color(0xFF9299A2),
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
        Spacer(Modifier.height(26.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF111316),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF292D33))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("PERSONAL DETAILS", color = Color(0xFFB7BEC7), fontSize = 10.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = displayName,
                    onValueChange = onDisplayNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Full name") },
                    placeholder = { Text("How should we identify you?") },
                    singleLine = true
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = onUsernameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Username") },
                    placeholder = { Text("Choose a username") },
                    singleLine = true
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email address") },
                    placeholder = { Text("you@example.com") },
                    singleLine = true
                )
            }
        }
        if (validationMessage.isNotBlank()) {
            Text(validationMessage, color = Color(0xFFFF9A9A), fontSize = 11.sp, lineHeight = 16.sp)
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "Your details stay on this setup screen for now. Account creation and email delivery are not connected in this preview build.",
            color = Color(0xFF737B85),
            fontSize = 11.sp,
            lineHeight = 16.sp
        )
        Spacer(Modifier.height(24.dp))
        PrimaryAction("Continue") {
            val normalizedEmail = email.trim()
            validationMessage = when {
                displayName.trim().length < 2 -> "Enter your name using at least two characters."
                !username.matches(Regex("[A-Za-z0-9_]{3,24}")) -> "Username must be 3–24 characters using letters, numbers or underscores."
                !android.util.Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches() -> "Enter a valid email address."
                else -> ""
            }
            if (validationMessage.isBlank()) onContinue()
        }
        SecondaryAction("Back") { onBack() }
    }
}

@Composable
private fun WelcomeHeroScreen(onBegin: () -> Unit) {
    val motion = rememberInfiniteTransition(label = "welcome-emblem-motion")
    val emblemScale by motion.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 3200)),
        label = "welcome-emblem-scale"
    )

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 30.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "WELCOME",
            color = Color(0xFF858B94),
            fontSize = 10.sp,
            letterSpacing = 3.0.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(30.dp))
        Image(
            painter = painterResource(R.drawable.phantom_ghost_icon),
            contentDescription = "PHANTOM GHOST original emblem",
            modifier = Modifier.size(196.dp).scale(emblemScale),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(26.dp))
        Text(
            text = "PHANTOM GHOST",
            color = Color(0xFFE7E9ED),
            fontSize = 19.sp,
            letterSpacing = 3.0.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        PageTitle(
            "Meet your new AI",
            "A personal intelligence designed to think with you, remember what matters, and help across your devices—with your permission."
        )
        Spacer(Modifier.height(34.dp))
        PrimaryAction("Begin setup", onBegin)
        Spacer(Modifier.height(18.dp))
        Text(
            text = "YOUR ASSISTANT. YOUR CONTROL.",
            color = Color(0xFF777E87),
            fontSize = 9.sp,
            letterSpacing = 1.8.sp,
            textAlign = TextAlign.Center
        )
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
    val pulse = rememberInfiniteTransition(label = "ghost-logo-pulse")
    val scale by pulse.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 2400)),
        label = "ghost-logo-scale"
    )
    Image(
        painter = painterResource(R.drawable.phantom_ghost_logo),
        contentDescription = "Original PHANTOM GHOST logo",
        modifier = Modifier.size(164.dp).scale(scale),
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun PageTitle(title: String, subtitle: String) {
    Text(title, color = Color(0xFFF2F2F2), fontSize = 24.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, lineHeight = 31.sp)
    Spacer(Modifier.height(10.dp))
    Text(subtitle, color = MutedText, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 21.sp)
}

@Composable
private fun FeatureCard(title: String, description: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize().padding(vertical = 5.dp),
        color = Panel,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = Color(0xFFB8C1C4), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.0.sp)
            Spacer(Modifier.height(6.dp))
            Text(description, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

@Composable
private fun SettingsRow(title: String, description: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = Panel,
        shape = RoundedCornerShape(11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color(0xFFE8E8E8), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(3.dp))
                Text(description, color = MutedText, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Text("›", color = Color(0xFF9BAEB4), fontSize = 22.sp)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(color = Panel, shape = RoundedCornerShape(11.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color(0xFFE8E8E8), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(description, color = MutedText, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun PrimaryAction(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE6E6E6), contentColor = Color(0xFF111111))
    ) {
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SecondaryAction(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC4C4C4))
    ) {
        Text(label)
    }
}


@Composable
private fun ColumnScope.ChatHome(
    ghostName: String,
    ownerName: String,
    preferences: android.content.SharedPreferences,
    modelDirectory: File,
    deviceSnapshot: DeviceCapabilitySnapshot,
    initialSelectedModelId: String,
    onSelectModel: (String) -> Unit,
    onOpenSetup: () -> Unit,
    onProfileNameChanged: (String) -> Unit,
    onGhostNameChanged: (String) -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }
    var section by rememberSaveable { mutableStateOf("chat") }
    var previousSection by rememberSaveable { mutableStateOf("chat") }
    var settingsPage by rememberSaveable { mutableStateOf("overview") }
    var profileName by rememberSaveable { mutableStateOf(preferences.getString("profile_display_name", ownerName) ?: ownerName) }
    var profileUsername by rememberSaveable { mutableStateOf(preferences.getString("profile_username", "") ?: "") }
    var profileEmail by rememberSaveable { mutableStateOf(preferences.getString("profile_email", "") ?: "") }
    var editedGhostName by rememberSaveable(ghostName) { mutableStateOf(ghostName) }
    var appearanceTheme by rememberSaveable { mutableStateOf(preferences.getString("appearance_theme", "Dark") ?: "Dark") }
    var appearanceAccent by rememberSaveable { mutableStateOf(preferences.getString("appearance_accent", "Cyan") ?: "Cyan") }
    var advancedVoiceActions by rememberSaveable { mutableStateOf(preferences.getBoolean("advanced_voice_actions", false)) }
    var advancedSuggestions by rememberSaveable { mutableStateOf(preferences.getBoolean("advanced_suggestions", true)) }
    var advancedMemory by rememberSaveable { mutableStateOf(preferences.getBoolean("advanced_memory", false)) }
    var advancedPlanning by rememberSaveable { mutableStateOf(preferences.getBoolean("advanced_planning", true)) }
    var advancedConfirmations by rememberSaveable { mutableStateOf(preferences.getBoolean("advanced_confirmations", true)) }
    var advancedDetailedReplies by rememberSaveable { mutableStateOf(preferences.getBoolean("advanced_detailed_replies", false)) }
    var integrationNotifications by rememberSaveable { mutableStateOf(preferences.getBoolean("integration_notifications", true)) }
    var integrationMicrophone by rememberSaveable { mutableStateOf(preferences.getBoolean("integration_microphone", false)) }
    var integrationCamera by rememberSaveable { mutableStateOf(preferences.getBoolean("integration_camera", false)) }
    var integrationMedia by rememberSaveable { mutableStateOf(preferences.getBoolean("integration_media", false)) }
    var integrationDeviceActions by rememberSaveable { mutableStateOf(preferences.getBoolean("integration_device_actions", false)) }
    var privacyPersonalization by rememberSaveable { mutableStateOf(preferences.getBoolean("privacy_personalization", true)) }
    var privacyLocalMemory by rememberSaveable { mutableStateOf(preferences.getBoolean("privacy_local_memory", false)) }
    var privacyUsageAnalytics by rememberSaveable { mutableStateOf(preferences.getBoolean("privacy_usage_analytics", false)) }
    var privacyDiagnostics by rememberSaveable { mutableStateOf(preferences.getBoolean("privacy_diagnostics", false)) }
    var privacyClipboard by rememberSaveable { mutableStateOf(preferences.getBoolean("privacy_clipboard", false)) }
    var showPrivacyResetDialog by rememberSaveable { mutableStateOf(false) }
    var privacyNotice by rememberSaveable { mutableStateOf("") }
    var settingsNotice by rememberSaveable { mutableStateOf("") }
    var showModelConsent by rememberSaveable { mutableStateOf(false) }
    var downloadInProgress by rememberSaveable { mutableStateOf(false) }
    var downloadProgress by rememberSaveable { mutableStateOf(0f) }
    var downloadStatus by rememberSaveable { mutableStateOf("No model download started.") }
    var modelInstalled by rememberSaveable { mutableStateOf(false) }
    var modelInvalid by rememberSaveable { mutableStateOf(false) }
    var modelIntegrityStatus by rememberSaveable { mutableStateOf("Checking installed model…") }
    var modelLoaded by rememberSaveable { mutableStateOf(LlamaCppRuntime.isModelLoaded) }
    var modelLoadInProgress by rememberSaveable { mutableStateOf(false) }
    var modelLoadStatus by rememberSaveable { mutableStateOf("The native runtime is ready for a verified model.") }
    var selectedModelId by rememberSaveable(initialSelectedModelId) { mutableStateOf(initialSelectedModelId) }
    var gemmaInstalled by rememberSaveable { mutableStateOf(false) }
    var gemmaInvalid by rememberSaveable { mutableStateOf(false) }
    var gemmaLoaded by rememberSaveable { mutableStateOf(false) }
    var gemmaLoadInProgress by rememberSaveable { mutableStateOf(false) }
    var gemmaLoadStatus by rememberSaveable { mutableStateOf("Gemma 4 E2B is not installed.") }
    var pendingModelId by rememberSaveable { mutableStateOf("qwen3-0.6b-q4km-fallback") }
    var isGenerating by rememberSaveable { mutableStateOf(false) }
    var showInvalidModelRemoval by rememberSaveable { mutableStateOf(false) }
    val modelSpec = remember {
        OfflineModelCatalog.qwen3LightweightFallback.let { spec ->
            LocalModelSpec(
                id = spec.id,
                fileName = spec.fileName,
                expectedSha256 = spec.expectedSha256,
                expectedBytes = spec.expectedBytes
            )
        }
    }
    val gemmaDownloadSpec = Gemma4ModelCatalog.gemma4E2bIt
    val gemmaModelSpec = remember(gemmaDownloadSpec) {
        LocalModelSpec(
            id = gemmaDownloadSpec.id,
            fileName = gemmaDownloadSpec.fileName,
            expectedSha256 = gemmaDownloadSpec.expectedSha256,
            expectedBytes = gemmaDownloadSpec.expectedBytes
        )
    }
    LaunchedEffect(modelDirectory) {
        val manager = LocalModelManager(modelDirectory)
        val qwenStatus = withContext(Dispatchers.IO) { manager.inspect(modelSpec) }
        val gemmaStatus = withContext(Dispatchers.IO) { manager.inspect(gemmaModelSpec) }
        modelInstalled = qwenStatus.state == LocalModelState.READY
        modelInvalid = qwenStatus.state == LocalModelState.INVALID_FILE
        modelIntegrityStatus = qwenStatus.detail
        gemmaInstalled = gemmaStatus.state == LocalModelState.READY
        gemmaInvalid = gemmaStatus.state == LocalModelState.INVALID_FILE
        gemmaLoadStatus = gemmaStatus.detail
    }
    val localProvider = remember(modelDirectory, modelSpec) {
        LocalLlamaChatProvider(LocalModelManager(modelDirectory), modelSpec)
    }
    val gemmaProvider = remember(modelDirectory, gemmaModelSpec) {
        LiteRtLmChatProvider(modelDirectory, gemmaModelSpec, gemmaDownloadSpec.id)
    }
    val downloadCancellation = remember { AtomicBoolean(false) }
    val downloadScope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<ChatMessageUi>() }
    val chatTurns = remember { mutableStateListOf<ChatTurn>() }

    BackHandler(enabled = section != "chat" || (section == "settings" && settingsPage != "overview")) {
        when {
            section == "settings" && settingsPage != "overview" -> settingsPage = "overview"
            section == "models" -> section = previousSection
            section == "device" -> {
                section = "settings"
                settingsPage = "integrations"
            }
            else -> section = "chat"
        }
    }

    fun saveBooleanPreference(key: String, value: Boolean) {
        preferences.edit().putBoolean(key, value).apply()
    }

    fun beginModelLoad() {
        if (modelLoadInProgress || modelLoaded) return
        modelLoadInProgress = true
        modelLoadStatus = "Verifying the model and loading it into memory…"
        downloadScope.launch {
            val error = localProvider.prepare()
            modelLoadInProgress = false
            modelLoaded = error == null
            modelLoadStatus = error ?: "Offline model loaded. You can now chat without an internet connection."
        }
    }

    fun beginModelDownload(spec: com.phantomghost.ai.brain.DownloadableModelSpec) {
        downloadCancellation.set(false)
        downloadInProgress = true
        downloadProgress = 0f
        downloadStatus = "Connecting to ${spec.id} model host…"
        downloadScope.launch {
            var lastProgressUpdateNanos = 0L
            val result = withContext(Dispatchers.IO) {
                ModelDownloadManager(modelDirectory).download(spec, downloadCancellation) { progress ->
                    val nowNanos = System.nanoTime()
                    val isComplete = progress.downloadedBytes >= progress.expectedBytes
                    if (isComplete || nowNanos - lastProgressUpdateNanos >= 250_000_000L) {
                        lastProgressUpdateNanos = nowNanos
                        downloadScope.launch {
                            downloadProgress = progress.fraction
                            downloadStatus = "Downloaded ${progress.downloadedBytes / (1024L * 1024L)} / ${progress.expectedBytes / (1024L * 1024L)} MB"
                        }
                    }
                }
            }
            downloadInProgress = false
            when (result) {
                is ModelDownloadResult.Installed -> {
                    downloadProgress = 1f
                    downloadStatus = "Download complete. File size and SHA-256 verified."
                    if (spec.id == gemmaDownloadSpec.id) {
                        gemmaInstalled = true
                        gemmaInvalid = false
                        gemmaLoadStatus = "Gemma 4 E2B is installed and integrity-verified. Load it before using it."
                    } else {
                        modelInstalled = true
                        modelInvalid = false
                        modelIntegrityStatus = "Model file is present and its integrity check passed."
                    }
                }
                is ModelDownloadResult.Failed -> {
                    downloadStatus = when (result.reason) {
                        com.phantomghost.ai.brain.ModelDownloadFailure.CANCELLED -> "Download cancelled."
                        else -> "Download failed: ${result.detail}"
                    }
                }
            }
        }
    }

    fun selectModel(modelId: String) {
        selectedModelId = modelId
        onSelectModel(modelId)
    }

    fun beginGemmaLoad() {
        if (gemmaLoadInProgress || gemmaLoaded) return
        gemmaLoadInProgress = true
        gemmaLoadStatus = "Verifying Gemma 4 E2B and initializing LiteRT-LM…"
        downloadScope.launch {
            val error = gemmaProvider.prepare()
            gemmaLoadInProgress = false
            gemmaLoaded = error == null
            gemmaLoadStatus = error ?: "Gemma 4 E2B is loaded and ready for offline chat."
            if (error == null) selectModel(gemmaDownloadSpec.id)
        }
    }

    // Expanded Android windows use a side rail; compact windows retain bottom navigation.
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        // In short landscape windows, a side rail preserves useful vertical space.
        val isCompactLandscape = maxHeight < 500.dp
        val isCompactWidth = maxWidth < 420.dp
        val responsiveWorkspaceMaxWidth = when {
            maxWidth >= 1600.dp -> 1440.dp
            maxWidth >= 1200.dp -> 1280.dp
            maxWidth >= 840.dp -> 1120.dp
            else -> maxWidth
        }
        val responsiveSectionMaxWidth = when {
            maxWidth >= 1600.dp -> 1120.dp
            maxWidth >= 1200.dp -> 1000.dp
            maxWidth >= 840.dp -> 900.dp
            maxWidth >= 600.dp -> 760.dp
            else -> maxWidth
        }
        val useNavigationRail = maxWidth >= 840.dp || (maxWidth >= 600.dp && isCompactLandscape)
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (useNavigationRail) 18.dp else 0.dp)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = Color(0xFF0D0F11),
                        contentColor = Color(0xFFE6E8EA)
                    ) {
                        listOf(
                            "chat" to "Chat",
                            "memory" to "Memory",
                            "tools" to "Tools",
                            "activity" to "Activity",
                            "settings" to "Settings"
                        ).forEach { (key, label) ->
                            NavigationRailItem(
                                selected = section == key,
                                onClick = { section = key; if (key == "settings") settingsPage = "overview" },
                                icon = { Text(label.take(1), fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                label = { Text(label, fontSize = 9.sp) },
                                alwaysShowLabel = true
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                        Column(modifier = Modifier.widthIn(max = responsiveWorkspaceMaxWidth).fillMaxSize().align(Alignment.TopCenter)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = if (isCompactLandscape) 10.dp else 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 7.dp else 11.dp)) {
                    Image(
                        painter = painterResource(R.drawable.phantom_ghost_icon),
                        contentDescription = "PHANTOM GHOST",
                        modifier = Modifier.size(if (isCompactWidth) 30.dp else 34.dp),
                        contentScale = ContentScale.Fit
                    )
                    Column {
                        Text(
                            ghostName.ifBlank { "Ghost" },
                            color = Color(0xFFF1F2F3),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("PERSONAL ASSISTANT", color = Color(0xFF858D96), fontSize = 9.sp, letterSpacing = 1.25.sp, maxLines = 1)
                    }
                }
                Surface(color = Color(0xFF15191D), shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF292F35))) {
                    Row(modifier = Modifier.padding(horizontal = if (isCompactWidth) 8.dp else 11.dp, vertical = if (isCompactWidth) 7.dp else 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(6.dp).background(if (modelLoaded) Color(0xFF9CB9BF) else Color(0xFF737A82), CircleShape))
                        Text(if (modelLoaded) "READY" else "STANDBY", color = Color(0xFFB8C0C7), fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
                    }
                }
            }
    
            when (section) {
                "chat" -> {
                    Surface(
                        color = Color(0xFF111519),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF262D33)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).clickable { previousSection = section; section = "models" }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ACTIVE MODEL", color = Color(0xFF858D96), fontSize = 9.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (selectedModelId == gemmaDownloadSpec.id) "Gemma 4 E2B" else "Qwen3 0.6B · lightweight fallback",
                                    color = Color(0xFFDDE1E4), fontSize = 12.sp, fontWeight = FontWeight.Medium
                                )
                            }
                            Text("MANAGE  →", color = Color(0xFF9CB9BF), fontSize = 9.sp, letterSpacing = 0.8.sp)
                        }
                    }
                    GhostEarsSpeechInput(
                        modelDirectory = modelDirectory,
                        onUseTranscript = { recognizedText -> draft = recognizedText }
                    )
    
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
                                        if (modelLoaded) "Your offline model is loaded. Send a message to begin." else "To activate local replies, open Settings → Manage offline models, then download and load the lightweight test model.",
                                        color = MutedText, fontSize = 12.sp, textAlign = TextAlign.Center,
                                        lineHeight = 18.sp, modifier = Modifier.padding(top = 7.dp)
                                    )
                                    Spacer(Modifier.height(18.dp))
                                    FeatureCard("GHOST CORE", if (modelLoaded) "Native llama.cpp runtime active • Verified GGUF loaded • Offline mode" else "Native runtime packaged • Offline model not loaded • Online provider not connected")
                                    FeatureCard("OFFLINE PRIVACY", "Local inference runs on this device. Prompts are not uploaded to a server by the offline provider.")
                                }
                            }
                        } else {
                            items(messages) { message ->
                                AnimatedVisibility(
                                    visible = true,
                                    enter = fadeIn(tween(220)) +
                                        slideInVertically(tween(220)) { height -> height / 12 }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
                                    ) {
                                        Text(
                                            if (message.isUser) "YOU" else if (message.isStatus) "GHOST STATUS" else ghostName.uppercase(),
                                            color = if (message.isUser) Color(0xFFB8C7CB) else Color(0xFF8D969E),
                                            fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                                        )
                                        Surface(
                                            color = if (message.isUser) Color(0xFF20283A) else Panel,
                                            shape = RoundedCornerShape(
                                                topStart = if (message.isUser) 16.dp else 5.dp,
                                                topEnd = if (message.isUser) 5.dp else 16.dp,
                                                bottomEnd = 16.dp, bottomStart = 16.dp
                                            ),
                                            modifier = Modifier.fillMaxWidth(0.9f)
                                                .widthIn(max = responsiveSectionMaxWidth)
                                                .animateContentSize()
                                        ) {
                                            Text(message.text, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(14.dp))
                                        }
                                    }
                                }
                            }
                            if (isGenerating) {
                                item {
                                    AnimatedVisibility(
                                        visible = isGenerating,
                                        enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { height -> height / 5 },
                                        exit = fadeOut(tween(140))
                                    ) {
                                        FeatureCard("GHOST IS THINKING", "Running local inference on this device…")
                                    }
                                }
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
                            enabled = !isGenerating,
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Message $ghostName…", color = Color(0xFF858D96)) },
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Button(
                            onClick = {
                                val userText = draft.trim()
                                if (userText.isNotBlank() && !isGenerating) {
                                    draft = ""
                                    messages.add(ChatMessageUi(userText, isUser = true))
                                    chatTurns.add(ChatTurn("user", userText))
                                    while (chatTurns.size > 12) chatTurns.removeAt(0)
                                    isGenerating = true
                                    downloadScope.launch {
                                        val activeProvider = if (selectedModelId == gemmaDownloadSpec.id) gemmaProvider else localProvider
                                        when (val result = activeProvider.generate(
                                            ChatRequest(
                                                conversationId = "main",
                                                turns = chatTurns.toList(),
                                                mode = InferenceMode.OFFLINE,
                                                maxOutputTokens = 192
                                            )
                                        )) {
                                            is ChatProviderResult.Success -> {
                                                if (selectedModelId == gemmaDownloadSpec.id) {
                                                    gemmaLoaded = true
                                                    gemmaLoadStatus = "Gemma 4 E2B is loaded and ready for offline chat."
                                                } else {
                                                    modelLoaded = true
                                                    modelLoadStatus = "Offline fallback model loaded. You can now chat without an internet connection."
                                                }
                                                messages.add(ChatMessageUi(result.response.text, isUser = false))
                                                chatTurns.add(ChatTurn("assistant", result.response.text))
                                                while (chatTurns.size > 12) chatTurns.removeAt(0)
                                            }
                                            is ChatProviderResult.Failure -> {
                                                if (result.reason == com.phantomghost.ai.brain.ChatProviderError.MODEL_LOAD_FAILED) {
                                                    if (selectedModelId == gemmaDownloadSpec.id) {
                                                        gemmaLoaded = false
                                                        gemmaLoadStatus = result.detail ?: "Gemma 4 E2B could not be loaded."
                                                    } else {
                                                        modelLoaded = false
                                                        modelLoadStatus = result.detail ?: "The offline model could not be loaded."
                                                    }
                                                }
                                                messages.add(ChatMessageUi(
                                                    result.detail ?: when (result.reason) {
                                                        com.phantomghost.ai.brain.ChatProviderError.MODEL_LOAD_FAILED,
                                                        com.phantomghost.ai.brain.ChatProviderError.MODEL_NOT_INSTALLED -> "Load a verified offline model from the Models tab before chatting."
                                                        com.phantomghost.ai.brain.ChatProviderError.OUT_OF_MEMORY -> "The device could not allocate enough memory for this model. Close other apps and try again."
                                                        else -> "Offline inference failed (${result.reason})."
                                                    },
                                                    isUser = false,
                                                    isStatus = true
                                                ))
                                            }
                                        }
                                        isGenerating = false
                                    }
                                }
                            },
                            enabled = draft.isNotBlank() && !isGenerating,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE6E6E6), contentColor = Color(0xFF111111))
                        ) { Text("Send") }
                    }
                }
                "memory" -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f).widthIn(max = responsiveSectionMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            PageTitle("Memory Vault", "A quiet space for the details you choose to keep.")
                        }
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = Color(0xFF111419),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, Color(0xFF252B31))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("⌁", color = Color(0xFF9CB9BF), fontSize = 30.sp)
                                    Text("Nothing saved yet", color = Color(0xFFE7E9EB), fontSize = 17.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        "When you choose to save something, it will appear here for you to review and manage.",
                                        color = Color(0xFF929AA2), fontSize = 12.sp, lineHeight = 18.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        item { Text("MEMORY CATEGORIES", color = Color(0xFF9CB9BF), fontSize = 10.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold) }
                        item { FeatureCard("PERSONAL DETAILS", "Names and preferences you choose to keep.") }
                        item { FeatureCard("IMPORTANT NOTES", "Useful details you explicitly ask Ghost to remember.") }
                        item { FeatureCard("CONVERSATION CONTEXT", "Selected context that helps continue your conversations.") }
                        item {
                            FeatureCard("YOUR PRIVACY", "You stay in control. Saved information should be reviewable and removable at any time.")
                        }
                    }
                }
                "tools" -> {
                    LazyColumn(modifier = Modifier.weight(1f).widthIn(max = responsiveSectionMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { PageTitle("Ghost Tools", "Available device capabilities and their current connection status.") }
                        item { FeatureCard("GHOST EARS • VOICE INPUT", "Offline speech transcription is connected in Chat. Install its speech model and grant microphone permission only when you choose to start listening.") }
                        item { PrimaryAction("Open voice input in Chat") { section = "chat" } }
                        item { FeatureCard("IMAGE UNDERSTANDING", "Not connected — no image analysis service is active.") }
                        item { FeatureCard("DEVICE ACTIONS", "Not connected — no device actions are enabled.") }
                    }
                }
                "activity" -> {
                    LazyColumn(modifier = Modifier.weight(1f).widthIn(max = responsiveSectionMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { PageTitle("Activity", "A transparent record of Ghost activity on this device.") }
                        item { FeatureCard("RECENT ACTIVITY", "No assistant actions have been performed in this foundation build.") }
                        item { FeatureCard("CURRENT STATE", if (modelLoaded) "Offline chat model loaded • No device actions have been performed." else "Offline chat is not loaded • No device actions have been performed.") }
                    }
                }
                "settings" -> {
                    LazyColumn(modifier = Modifier.weight(1f).widthIn(max = responsiveSectionMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            if (settingsPage == "overview") {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                                    Text("SETTINGS", color = Color(0xFF9CB9BF), fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.8.sp)
                                    Text("Your space. Your control.", color = Color(0xFFF0F2F3), fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Personalise Ghost and manage how it works on this device.", color = Color(0xFF858D96), fontSize = 12.sp, lineHeight = 18.sp)
                                }
                            } else {
                                SecondaryAction("←  All settings") { settingsPage = "overview" }
                                PageTitle(
                                    when (settingsPage) {
                                        "profile" -> "Profile"
                                        "identity" -> "Ghost identity"
                                        "voice" -> "Voice recognition"
                                        "memory" -> "Memory vault"
                                        "advanced" -> "Advanced assistant"
                                        "appearance" -> "Appearance"
                                        "privacy" -> "Privacy & security"
                                        else -> "Settings"
                                    },
                                    "Manage your preferences and assistant experience."
                                )
                            }
                        }
                        if (settingsPage == "overview") {
                            item {
                                Surface(
                                    color = Color(0xFF111519),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF293138)),
                                    modifier = Modifier.fillMaxWidth().clickable { settingsPage = "profile" }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(13.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(44.dp).background(Color(0xFF252D32), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(profileName.firstOrNull()?.uppercase() ?: "P", color = Color(0xFFE4EAEC), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(profileName.ifBlank { "Complete your profile" }, color = Color(0xFFE8ECEE), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                            Text(profileEmail.ifBlank { "Personal information and account" }, color = Color(0xFF858D96), fontSize = 11.sp)
                                        }
                                        Text("EDIT  →", color = Color(0xFF9CB9BF), fontSize = 9.sp, letterSpacing = 0.8.sp)
                                    }
                                }
                            }
                            item { Text("ASSISTANT", color = Color(0xFF858D96), fontSize = 9.sp, letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) }
                            item { SettingsRow("Ghost identity", "Name and interaction preferences") { settingsPage = "identity" } }
                            item { SettingsRow("Voice recognition", "Refresh your voice profile") { settingsPage = "voice" } }
                            item { SettingsRow("Memory vault", "Review and manage saved information") { settingsPage = "memory" } }
                            item { SettingsRow("Advanced assistant", "Control optional assistant capabilities") { settingsPage = "advanced" } }
                            item { Text("DEVICE & EXPERIENCE", color = Color(0xFF858D96), fontSize = 9.sp, letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)) }
                            item { SettingsRow("Appearance", "Theme and accent preferences") { settingsPage = "appearance" } }
                            item { SettingsRow("AI & models", "Choose and manage the active model") { previousSection = section; section = "models" } }
                            item { SettingsRow("Device integration", "Connected features and permissions") { settingsPage = "integrations" } }
                            item { Text("PRIVACY", color = Color(0xFF858D96), fontSize = 9.sp, letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)) }
                            item { SettingsRow("Privacy & security", "Permissions, local data and account protection") { settingsPage = "privacy" } }
                            item {
                                Surface(color = Color(0xFF101417), shape = RoundedCornerShape(12.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF252D33)), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text("THIS DEVICE", color = Color(0xFF858D96), fontSize = 9.sp, letterSpacing = 1.2.sp)
                                        Text("${deviceSnapshot.deviceLabel ?: "Unknown device"}  ·  ${deviceSnapshot.totalRamBytes / (1024L * 1024L * 1024L)} GB RAM  ·  ${deviceSnapshot.freeStorageBytes / (1024L * 1024L * 1024L)} GB free", color = Color(0xFFBEC5C9), fontSize = 11.sp)
                                    }
                                }
                            }
                        } else when (settingsPage) {
                            "profile" -> {
                                item {
                                    Surface(
                                        color = Color(0xFF111519),
                                        shape = RoundedCornerShape(14.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF293138)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(18.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.size(58.dp).background(Color(0xFF252D32), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    profileName.trim().firstOrNull()?.uppercase() ?: "G",
                                                    color = Color(0xFFE7ECEE),
                                                    fontSize = 22.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                                Text(profileName.ifBlank { "Your profile" }, color = Color(0xFFF0F2F3), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                                Text(if (profileEmail.isBlank()) "Add your email address" else profileEmail, color = Color(0xFF858D96), fontSize = 11.sp)
                                                Text("PERSONAL INFORMATION", color = Color(0xFF9CB9BF), fontSize = 9.sp, letterSpacing = 1.3.sp)
                                            }
                                        }
                                    }
                                }
                                item {
                                    Text("ACCOUNT DETAILS", color = Color(0xFF858D96), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp)
                                }
                                item {
                                    OutlinedTextField(
                                        value = profileName,
                                        onValueChange = { profileName = it.take(48) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Display name") },
                                        supportingText = { Text("The name shown across your account.") },
                                        singleLine = true
                                    )
                                }
                                item {
                                    OutlinedTextField(
                                        value = profileUsername,
                                        onValueChange = { profileUsername = it.take(24) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Username") },
                                        supportingText = { Text("Your unique profile name.") },
                                        singleLine = true
                                    )
                                }
                                item {
                                    OutlinedTextField(
                                        value = profileEmail,
                                        onValueChange = { profileEmail = it.take(120) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Email address") },
                                        supportingText = { Text("Used for account communication.") },
                                        singleLine = true
                                    )
                                }
                                item {
                                    PrimaryAction("Save changes") {
                                        val trimmedName = profileName.trim()
                                        val trimmedUsername = profileUsername.trim()
                                        val trimmedEmail = profileEmail.trim()
                                        val usernameValid = trimmedUsername.isBlank() || trimmedUsername.matches(Regex("[A-Za-z0-9_]{3,24}"))
                                        val emailValid = trimmedEmail.isBlank() || android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()
                                        when {
                                            trimmedName.length < 2 -> settingsNotice = "Enter a display name with at least 2 characters."
                                            !usernameValid -> settingsNotice = "Username must be 3–24 characters using letters, numbers or underscores."
                                            !emailValid -> settingsNotice = "Enter a valid email address or leave the field blank."
                                            else -> {
                                                preferences.edit()
                                                    .putString("profile_display_name", trimmedName)
                                                    .putString("profile_username", trimmedUsername)
                                                    .putString("profile_email", trimmedEmail)
                                                    .putString("owner_name", trimmedName)
                                                    .apply()
                                                profileName = trimmedName
                                                profileUsername = trimmedUsername
                                                profileEmail = trimmedEmail
                                                onProfileNameChanged(trimmedName)
                                                settingsNotice = "Profile details saved on this device."
                                            }
                                        }
                                    }
                                }
                            }
                            "identity" -> {
                                item {
                                    OutlinedTextField(
                                        value = editedGhostName,
                                        onValueChange = { editedGhostName = it.take(24) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Ghost name") },
                                        supportingText = { Text("Choose the name shown in the assistant header and chat.") },
                                        singleLine = true
                                    )
                                }
                                item {
                                    PrimaryAction("Save Ghost name") {
                                        val cleanedName = editedGhostName.trim()
                                        if (cleanedName.length < 2) {
                                            settingsNotice = "Ghost name must contain at least 2 characters."
                                        } else {
                                            preferences.edit().putString("ghost_name", cleanedName).apply()
                                            editedGhostName = cleanedName
                                            onGhostNameChanged(cleanedName)
                                            settingsNotice = "Ghost name saved on this device."
                                        }
                                    }
                                }
                                item { FeatureCard("PERSONALITY", "Personality and response-style controls are not connected yet.") }
                                item { FeatureCard("HOW GHOST ADDRESSES YOU", if (profileName.isBlank()) "No preferred name saved" else profileName) }
                            }
                            "voice" -> {
                                item {
                                    Surface(
                                        color = Color(0xFF111519),
                                        shape = RoundedCornerShape(16.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF293138)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(R.drawable.phantom_ghost_icon),
                                                contentDescription = "PHANTOM GHOST emblem",
                                                modifier = Modifier.size(58.dp),
                                                contentScale = ContentScale.Fit
                                            )
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("VOICE SETUP PREVIEW", color = Color(0xFF9CB9BF), fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold)
                                                Text("Voice calibration is not connected", color = Color(0xFFF0F2F3), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                                Text("Actual recording and speaker-profile saving will be added with the voice service.", color = Color(0xFF858D96), fontSize = 11.sp, lineHeight = 16.sp)
                                            }
                                        }
                                    }
                                }
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("RECALIBRATION", color = Color(0xFF858D96), fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Planned three-step enrollment", color = Color(0xFFE8ECEE), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                        Text("This is a preview of the future flow. No samples are recorded or stored in this build.", color = Color(0xFF858D96), fontSize = 12.sp, lineHeight = 18.sp)
                                    }
                                }
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                        listOf(
                                            Triple("01", "Speak naturally", "A short sample using your everyday voice."),
                                            Triple("02", "Repeat a phrase", "A second sample to capture natural variation."),
                                            Triple("03", "Review your profile", "Check the calibration result before saving.")
                                        ).forEach { step ->
                                            Surface(
                                                color = Color(0xFF101417),
                                                shape = RoundedCornerShape(12.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF252D33)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(13.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier.size(34.dp).background(Color(0xFF20282D), CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(step.first, color = Color(0xFFB8C9CD), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Text(step.second, color = Color(0xFFE4E9EB), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                        Text(step.third, color = Color(0xFF858D96), fontSize = 11.sp, lineHeight = 15.sp)
                                                    }
                                                    Text("PREVIEW", color = Color(0xFF9CB9BF), fontSize = 8.sp, letterSpacing = 0.8.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    Surface(
                                        color = Color(0xFF111519),
                                        shape = RoundedCornerShape(12.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF293138)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("VOICE PRIVACY", color = Color(0xFF9CB9BF), fontSize = 9.sp, letterSpacing = 1.3.sp, fontWeight = FontWeight.SemiBold)
                                            Text("No voice samples are collected here. Microphone access will be requested only when recording is implemented and you choose to start it.", color = Color(0xFF9AA2A9), fontSize = 11.sp, lineHeight = 16.sp)
                                        }
                                    }
                                }
                                item {
                                    PrimaryAction("View voice availability") { section = "tools" }
                                }
                                item {
                                    SecondaryAction("Back to settings") { settingsPage = "overview" }
                                }
                            }
                            "memory" -> {
                                item {
                                    PageTitle("Memory Vault", "Choose what stays useful. Keep control of what is remembered.")
                                }
                                item {
                                    FeatureCard("REVIEW SAVED DETAILS", "See the personal details, notes and selected context you have chosen to keep.")
                                }
                                item {
                                    FeatureCard("EDIT OR REMOVE", "Memory entries are designed to be individually reviewed, updated or removed whenever you choose.")
                                }
                                item {
                                    FeatureCard("PRIVATE BY DESIGN", "Your memory space is intended for information you choose to save—not every detail of every conversation.")
                                }
                                item {
                                    PrimaryAction("Open Memory Vault") { section = "memory"; settingsPage = "overview" }
                                }
                                item {
                                    SecondaryAction("Back to settings") { settingsPage = "overview" }
                                }
                            }
                            "advanced" -> {
                                item {
                                    PageTitle(
                                        "Advanced assistant",
                                        "Shape how Ghost plans, responds and asks before taking action."
                                    )
                                }
                                item {
                                    Text(
                                        "INTELLIGENCE & RESPONSE",
                                        color = Color(0xFF9CB9BF),
                                        fontSize = 9.sp,
                                        letterSpacing = 1.4.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                item { SettingsToggleRow("Multi-step planning", "Break a request into clear steps before responding", advancedPlanning) { advancedPlanning = it; saveBooleanPreference("advanced_planning", it) } }
                                item { SettingsToggleRow("Smart suggestions", "Offer relevant next steps when they are useful", advancedSuggestions) { advancedSuggestions = it; saveBooleanPreference("advanced_suggestions", it) } }
                                item { SettingsToggleRow("Detailed responses", "Prefer fuller explanations instead of concise replies", advancedDetailedReplies) { advancedDetailedReplies = it; saveBooleanPreference("advanced_detailed_replies", it) } }
                                item {
                                    Text(
                                        "MEMORY & ACTIONS",
                                        color = Color(0xFF9CB9BF),
                                        fontSize = 9.sp,
                                        letterSpacing = 1.4.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                                item { SettingsToggleRow("Memory suggestions", "Suggest useful details for you to review and save", advancedMemory) { advancedMemory = it; saveBooleanPreference("advanced_memory", it) } }
                                item { SettingsToggleRow("Voice actions", "Allow supported voice-triggered actions when that capability is implemented", advancedVoiceActions) { advancedVoiceActions = it; saveBooleanPreference("advanced_voice_actions", it); settingsNotice = "Voice-action preference saved locally. No device action was performed." } }
                                item { SettingsToggleRow("Ask before actions", "Require your confirmation before any supported action", advancedConfirmations) { advancedConfirmations = it; saveBooleanPreference("advanced_confirmations", it) } }
                                item {
                                    Surface(
                                        color = Color(0xFF111519),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFF293138)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text("YOUR CONTROL", color = Color(0xFF9CB9BF), fontSize = 9.sp, letterSpacing = 1.3.sp, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "Ghost should never perform a device action silently. Each capability remains subject to Android permissions and your confirmation settings.",
                                                color = Color(0xFF9AA2A9),
                                                fontSize = 11.sp,
                                                lineHeight = 16.sp
                                            )
                                        }
                                    }
                                }
                                item { SecondaryAction("Back to settings") { settingsPage = "overview" } }
                            }
                            "appearance" -> {
                                item {
                                    PageTitle("Appearance & themes", "Choose the visual style that feels right. You can change it whenever you like.")
                                }
                                item {
                                    Text("INTERFACE THEME", color = Color(0xFF929AA1), fontSize = 9.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold)
                                }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                                        listOf("Dark", "Light", "System").forEach { choice ->
                                            val selected = appearanceTheme == choice
                                            val swatch = when (choice) {
                                                "Dark" -> Color(0xFF111418)
                                                "Light" -> Color(0xFFF1F2F2)
                                                else -> Color(0xFF777F85)
                                            }
                                            Surface(
                                                color = Color(0xFF111519),
                                                shape = RoundedCornerShape(13.dp),
                                                border = androidx.compose.foundation.BorderStroke(
                                                    if (selected) 1.5.dp else 1.dp,
                                                    if (selected) Color(0xFF9CB9BF) else Color(0xFF293138)
                                                ),
                                                modifier = Modifier.weight(1f).clickable { appearanceTheme = choice; preferences.edit().putString("appearance_theme", choice).apply(); settingsNotice = "Appearance preference saved locally. The sample is a preview; app-wide theme switching is not connected yet." }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 13.dp, horizontal = 8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier.size(43.dp).background(swatch, RoundedCornerShape(9.dp)).border(1.dp, Color(0xFF424A50), RoundedCornerShape(9.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (choice == "System") {
                                                            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                                                Box(Modifier.size(18.dp, 30.dp).background(Color(0xFF171B1F), RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)))
                                                                Box(Modifier.size(18.dp, 30.dp).background(Color(0xFFE5E7E8), RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)))
                                                            }
                                                        }
                                                    }
                                                    Text(choice, color = if (selected) Color(0xFFE8ECEE) else Color(0xFF9AA2A9), fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                                                    if (selected) Text("SELECTED", color = Color(0xFF9CB9BF), fontSize = 8.sp, letterSpacing = 0.7.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    Text("ACCENT COLOUR", color = Color(0xFF929AA1), fontSize = 9.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                                }
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            "Neutral" to Color(0xFFB8BEC2),
                                            "Cyan" to Color(0xFF8EADB4),
                                            "Purple" to Color(0xFF827A98)
                                        ).forEach { (choice, tint) ->
                                            val selected = appearanceAccent == choice
                                            Surface(
                                                color = Color(0xFF111519),
                                                shape = RoundedCornerShape(11.dp),
                                                border = androidx.compose.foundation.BorderStroke(
                                                    if (selected) 1.5.dp else 1.dp,
                                                    if (selected) Color(0xFF9CB9BF) else Color(0xFF293138)
                                                ),
                                                modifier = Modifier.fillMaxWidth().clickable { appearanceAccent = choice; preferences.edit().putString("appearance_accent", choice).apply(); settingsNotice = "Accent preference saved locally. The sample is a preview; app-wide recolouring is not connected yet." }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Box(Modifier.size(13.dp).background(tint, CircleShape))
                                                    Text(choice, color = Color(0xFFE2E6E8), fontSize = 12.sp, modifier = Modifier.weight(1f))
                                                    if (selected) Text("SELECTED", color = Color(0xFF9CB9BF), fontSize = 8.sp, letterSpacing = 0.7.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    val previewBackground = if (appearanceTheme == "Light") Color(0xFFF0F1F1) else Color(0xFF0E1114)
                                    val previewPanel = if (appearanceTheme == "Light") Color(0xFFFFFFFF) else Color(0xFF171C20)
                                    val previewText = if (appearanceTheme == "Light") Color(0xFF20262A) else Color(0xFFE4E8EA)
                                    val previewMuted = if (appearanceTheme == "Light") Color(0xFF69737A) else Color(0xFF929BA2)
                                    val accent = when (appearanceAccent) {
                                        "Neutral" -> Color(0xFFB8BEC2)
                                        "Purple" -> Color(0xFF827A98)
                                        else -> Color(0xFF8EADB4)
                                    }
                                    Surface(
                                        color = previewBackground,
                                        shape = RoundedCornerShape(14.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF30383E)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                                            Text("LIVE APPEARANCE SAMPLE", color = previewMuted, fontSize = 8.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold)
                                            Surface(color = previewPanel, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                                Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                                    Text("Good evening.", color = previewText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                                    Text("Your assistant is ready.", color = previewMuted, fontSize = 10.sp)
                                                    Box(Modifier.fillMaxWidth().height(3.dp).background(accent, RoundedCornerShape(4.dp)))
                                                }
                                            }
                                            Text("Theme: $appearanceTheme    •    Accent: $appearanceAccent", color = previewMuted, fontSize = 9.sp)
                                        }
                                    }
                                }
                                item {
                                    Text(
                                        "Your selections are saved as appearance preferences. The sample above shows how the chosen palette will look.",
                                        color = Color(0xFF858D96),
                                        fontSize = 10.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                                item { SecondaryAction("Back to settings") { settingsPage = "overview" } }
                            }
                            "integrations" -> {
                                item { PageTitle("Device integrations", "Choose which device features Ghost may request access to when you use them.") }
                                item {
                                    Surface(
                                        color = Color(0xFF111519),
                                        shape = RoundedCornerShape(13.dp),
                                        border = BorderStroke(1.dp, Color(0xFF293138)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text("PERMISSION CONTROL", color = Color(0xFF9CB9BF), fontSize = 9.sp, letterSpacing = 1.3.sp, fontWeight = FontWeight.SemiBold)
                                            Text("These choices are preferences only. Android will show its own permission prompt when a feature needs access. You can change permissions at any time in system settings.", color = Color(0xFF9AA2A9), fontSize = 11.sp, lineHeight = 16.sp)
                                        }
                                    }
                                }
                                item {
                                    PrimaryAction("Open device & AI compatibility") {
                                        section = "device"
                                    }
                                }
                                item { Text("DEVICE FEATURES", color = Color(0xFF929AA1), fontSize = 9.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 7.dp)) }
                                item { SettingsToggleRow("Notifications", "Allow Ghost to use notifications where supported", integrationNotifications) { integrationNotifications = it; saveBooleanPreference("integration_notifications", it); settingsNotice = "Notification preference saved locally. No Android permission was granted." } }
                                item { SettingsToggleRow("Microphone", "Use voice input when you choose voice mode", integrationMicrophone) { integrationMicrophone = it; saveBooleanPreference("integration_microphone", it); settingsNotice = "Microphone preference saved locally. No recording started and no Android permission was granted." } }
                                item { SettingsToggleRow("Camera", "Allow image capture features when available", integrationCamera) { integrationCamera = it; saveBooleanPreference("integration_camera", it); settingsNotice = "Camera preference saved locally. No camera was opened and no Android permission was granted." } }
                                item { SettingsToggleRow("Photos and files", "Choose media or files to share with Ghost", integrationMedia) { integrationMedia = it; saveBooleanPreference("integration_media", it); settingsNotice = "Media preference saved locally. No files were accessed and no Android permission was granted." } }
                                item { SettingsToggleRow("Supported device actions", "Keep optional actions disabled until you explicitly enable them", integrationDeviceActions) { integrationDeviceActions = it; saveBooleanPreference("integration_device_actions", it); settingsNotice = "Device-action preference saved locally. No device action was performed." } }
                                item {
                                    Surface(
                                        color = Color(0xFF101417),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFF252D33)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text("YOUR DEVICE", color = Color(0xFF9CB9BF), fontSize = 9.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold)
                                            Text(deviceSnapshot.deviceLabel ?: "Device information unavailable", color = Color(0xFFE2E6E8), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                            Text("No permission is granted by changing these switches. You remain in control through Android's system permission screens.", color = Color(0xFF858D96), fontSize = 10.sp, lineHeight = 15.sp)
                                        }
                                    }
                                }
                                item { SecondaryAction("Back to settings") { settingsPage = "overview" } }
                            }
                            "privacy" -> {
                                item {
                                    PageTitle(
                                        "Privacy & security",
                                        "Understand what Ghost can access, choose optional data preferences and stay in control."
                                    )
                                }
                                item {
                                    Surface(
                                        color = Color(0xFF111519),
                                        shape = RoundedCornerShape(13.dp),
                                        border = BorderStroke(1.dp, Color(0xFF293138)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("PRIVACY BY DESIGN", color = Color(0xFF9CB9BF), fontSize = 9.sp, letterSpacing = 1.3.sp, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "Ghost is designed to keep AI processing on your device when you use an installed local model. These controls are frontend preferences in this build; they do not change Android permissions or transmit data.",
                                                color = Color(0xFF9AA2A9), fontSize = 11.sp, lineHeight = 16.sp
                                            )
                                        }
                                    }
                                }
                                item { Text("PERMISSION TRANSPARENCY", color = Color(0xFF929AA1), fontSize = 9.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 7.dp)) }
                                item { FeatureCard("ANDROID PERMISSIONS", "Microphone, camera, notifications and media access are controlled by Android. Ghost should request each permission only when you start the feature that needs it.") }
                                item { FeatureCard("NO BACKGROUND ACCESS", "This screen does not grant permissions or start background recording, camera access or device monitoring.") }
                                item { Text("DATA PREFERENCES", color = Color(0xFF929AA1), fontSize = 9.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 7.dp)) }
                                item { SettingsToggleRow("Personalized responses", "Use your preferences to tailor Ghost's replies (preview control)", privacyPersonalization) { privacyPersonalization = it; saveBooleanPreference("privacy_personalization", it); privacyNotice = "Preference saved locally. Personalization is not yet connected to response generation." } }
                                item { SettingsToggleRow("Local memory", "Allow optional memory features when they are implemented", privacyLocalMemory) { privacyLocalMemory = it; saveBooleanPreference("privacy_local_memory", it); privacyNotice = "Preference saved locally. No memory data was created, read or deleted." } }
                                item { SettingsToggleRow("Usage analytics", "Optional product usage reporting (off by default)", privacyUsageAnalytics) { privacyUsageAnalytics = it; saveBooleanPreference("privacy_usage_analytics", it); privacyNotice = "Analytics preference saved locally. No analytics service is connected and no data was sent." } }
                                item { SettingsToggleRow("Diagnostic sharing", "Optional diagnostic reports to help investigate issues (off by default)", privacyDiagnostics) { privacyDiagnostics = it; saveBooleanPreference("privacy_diagnostics", it); privacyNotice = "Diagnostic preference saved locally. No report was sent." } }
                                item { SettingsToggleRow("Clipboard suggestions", "Allow Ghost to use clipboard content only when you explicitly request it", privacyClipboard) { privacyClipboard = it; saveBooleanPreference("privacy_clipboard", it); privacyNotice = "Clipboard preference saved locally. Clipboard contents were not read." } }
                                item { Text("DATA & ACCOUNT", color = Color(0xFF929AA1), fontSize = 9.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 7.dp)) }
                                item { FeatureCard("LOCAL STORAGE", "Installed AI models and app preferences are stored separately from this preview. Model files are not affected by the controls above.") }
                                item { FeatureCard("ACCOUNT PROTECTION", "Account sign-in, email verification, export and deletion workflows are not connected in this frontend-only phase. No account action is performed here.") }
                                item {
                                    OutlinedButton(
                                        onClick = { showPrivacyResetDialog = true },
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        shape = RoundedCornerShape(11.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC4C4C4))
                                    ) {
                                        Text("Reset privacy preview choices")
                                    }
                                }
                                if (privacyNotice.isNotBlank()) item { FeatureCard("PREVIEW STATUS", privacyNotice) }
                                if (showPrivacyResetDialog) {
                                    item {
                                        AlertDialog(
                                            onDismissRequest = { showPrivacyResetDialog = false },
                                            title = { Text("Reset preview choices?", color = Color(0xFFE8ECEE)) },
                                            text = { Text("This resets only the switches on this screen. It does not delete chats, model files, account information or Android permissions.", color = Color(0xFF9AA2A9)) },
                                            confirmButton = {
                                                TextButton(onClick = {
                                                    privacyPersonalization = true
                                                    privacyLocalMemory = false
                                                    privacyUsageAnalytics = false
                                                    privacyDiagnostics = false
                                                    privacyClipboard = false
                                                    preferences.edit()
                                                        .putBoolean("privacy_personalization", true)
                                                        .putBoolean("privacy_local_memory", false)
                                                        .putBoolean("privacy_usage_analytics", false)
                                                        .putBoolean("privacy_diagnostics", false)
                                                        .putBoolean("privacy_clipboard", false)
                                                        .apply()
                                                    privacyNotice = "Privacy preferences reset on this device. No chats, model files, account information or Android permissions were changed."
                                                    showPrivacyResetDialog = false
                                                }) { Text("Reset", color = Color(0xFF9CB9BF)) }
                                            },
                                            dismissButton = {
                                                TextButton(onClick = { showPrivacyResetDialog = false }) { Text("Cancel", color = Color(0xFF9AA2A9)) }
                                            },
                                            containerColor = Color(0xFF151A1E)
                                        )
                                    }
                                }
                                item { SecondaryAction("Back to settings") { settingsPage = "overview" } }
                            }
                        }
                        if (settingsNotice.isNotBlank()) item { FeatureCard("PREVIEW NOTICE", settingsNotice) }
                    }
                }
                "device" -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f).widthIn(max = responsiveSectionMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            DeviceAiSetupScreen(
                                snapshot = deviceSnapshot,
                                installedModelLabel = when {
                                    modelLoaded -> "Qwen3 0.6B lightweight fallback is loaded. This is not the final main intelligence model."
                                    modelInstalled -> "Qwen3 0.6B lightweight fallback is installed and verified, but not loaded."
                                    else -> "No verified offline model is installed. The current catalogue entry is a lightweight fallback for runtime testing."
                                },
                                onBack = {
                                    section = "settings"
                                    settingsPage = "integrations"
                                }
                            )
                        }
                    }
                }
                "models" -> {
                    val spec = OfflineModelCatalog.qwen3LightweightFallback
                    LazyColumn(modifier = Modifier.weight(1f).widthIn(max = responsiveSectionMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("MODEL LIBRARY", color = Color(0xFF9AA4AA), fontSize = 9.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.SemiBold)
                                PageTitle("Choose your AI model", "Compare local models, review their requirements and decide which one Ghost should use.")
                            }
                        }
                        item {
                            Surface(
                                color = Color(0xFF111519),
                                shape = RoundedCornerShape(11.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF293138)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("◎", color = Color(0xFF9CB9BF), fontSize = 17.sp)
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("ON-DEVICE MODELS", color = Color(0xFFE1E6E8), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
                                        Text("Runs locally after installation. Downloads require your confirmation.", color = Color(0xFF8F999F), fontSize = 9.sp, lineHeight = 13.sp)
                                    }
                                }
                            }
                        }
                        item {
                            Surface(
                                color = Color(0xFF111519),
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF303A40)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("PRIMARY MODEL", color = Color(0xFF9AA4AA), fontSize = 9.sp, letterSpacing = 1.3.sp, fontWeight = FontWeight.SemiBold)
                                        if (selectedModelId == gemmaDownloadSpec.id) Text("ACTIVE", color = Color(0xFF9CB9BF), fontSize = 9.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text("Gemma 4 E2B", color = Color(0xFFE7EAEC), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Mobile-focused model • LiteRT-LM runtime", color = Color(0xFF9AA3AA), fontSize = 11.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        listOf("2.59 GB", "Offline", "On-device").forEach { label ->
                                            Surface(color = Color(0xFF1B2227), shape = RoundedCornerShape(6.dp)) {
                                                Text(label, color = Color(0xFFB9C2C7), fontSize = 9.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                            }
                                        }
                                    }
                                    Text("Designed for mobile use. Actual speed and quality depend on your device and still need testing.", color = Color(0xFF858F96), fontSize = 10.sp, lineHeight = 15.sp)
                                }
                            }
                        }
                        item {
                            Surface(color = Color(0xFF101417), shape = RoundedCornerShape(10.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF252D33)), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("MODEL DETAILS", color = Color(0xFF929BA2), fontSize = 9.sp, letterSpacing = 1.1.sp)
                                    Text("Publisher  •  ${gemmaDownloadSpec.publisher}", color = Color(0xFFD3D9DC), fontSize = 10.sp)
                                    Text("License  •  ${gemmaDownloadSpec.licenseName}", color = Color(0xFF9AA3AA), fontSize = 10.sp)
                                }
                            }
                        }
                        item {
                            FeatureCard("INSTALLATION STATUS", when {
                                downloadInProgress && pendingModelId == gemmaDownloadSpec.id -> "Downloading Gemma 4 E2B…"
                                gemmaLoadInProgress -> "Loading Gemma 4 E2B into LiteRT-LM…"
                                gemmaLoaded -> "Loaded and ready for offline chat."
                                gemmaInstalled -> "Installed and SHA-256 verified. Load it to activate."
                                gemmaInvalid -> "Gemma package failed integrity verification. Do not use it."
                                else -> gemmaLoadStatus
                            })
                        }
                        if (!gemmaInstalled && !gemmaInvalid && !downloadInProgress) {
                            item { PrimaryAction("Download Gemma 4 E2B • 2.59 GB") {
                                pendingModelId = gemmaDownloadSpec.id
                                showModelConsent = true
                            } }
                        } else if (gemmaInvalid) {
                            item { FeatureCard("INSTALL RECOVERY", "The existing Gemma file is invalid. It must be removed before a fresh download can be installed.") }
                        } else if (gemmaInstalled && !gemmaLoaded && !gemmaLoadInProgress) {
                            item { PrimaryAction("Load Gemma 4 E2B") { beginGemmaLoad() } }
                        } else if (gemmaLoadInProgress) {
                            item { FeatureCard("MODEL LOADING", gemmaLoadStatus) }
                        } else if (gemmaLoaded) {
                            item { PrimaryAction("Set Gemma 4 as active chat brain") {
                                selectModel(gemmaDownloadSpec.id)
                                section = "chat"
                            } }
                        }

                        item {
                            Surface(color = Color(0xFF111519), shape = RoundedCornerShape(13.dp), border = androidx.compose.foundation.BorderStroke(1.dp, if (selectedModelId == modelSpec.id) Color(0xFF9CB9BF) else Color(0xFF293138)), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("LIGHTWEIGHT OPTION", color = Color(0xFF929BA2), fontSize = 9.sp, letterSpacing = 1.1.sp)
                                        if (selectedModelId == modelSpec.id) Text("ACTIVE", color = Color(0xFF9CB9BF), fontSize = 9.sp, letterSpacing = 0.8.sp)
                                    }
                                    Text("Qwen3 0.6B", color = Color(0xFFE2E6E8), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Q4_K_M • 461.8 MiB • Apache 2.0", color = Color(0xFF9AA3AA), fontSize = 10.sp)
                                    Text("A compact fallback for local runtime testing. It is not the final main intelligence model.", color = Color(0xFF858F96), fontSize = 10.sp, lineHeight = 15.sp)
                                }
                            }
                        }
                        item {
                            Text("Verified source: ${spec.publisher} • Hugging Face catalogue entry. The installed file is checked against its published SHA-256 checksum.", color = Color(0xFF858F96), fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(horizontal = 2.dp))
                        }
                        item {
                            FeatureCard(
                                "INSTALL STATUS",
                                when {
                                    downloadInProgress -> "Downloading…"
                                    modelLoaded -> "Loaded into llama.cpp. The model is ready for offline chat."
                                    modelInstalled -> "Verified: file size and SHA-256 match the catalogue. It is ready to load into llama.cpp."
                                    modelInvalid -> "Integrity check failed. Do not use this file; remove it before downloading again."
                                    else -> modelIntegrityStatus
                                }
                            )
                        }
                        if (downloadInProgress) {
                            item {
                                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                    LinearProgressIndicator(progress = { downloadProgress }, modifier = Modifier.fillMaxWidth())
                                    Text(downloadStatus, color = MutedText, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                                    SecondaryAction("Cancel download") { downloadCancellation.set(true) }
                                }
                            }
                        } else {
                            item { FeatureCard("DOWNLOAD STATUS", downloadStatus) }
                            if (modelInvalid) {
                                item { PrimaryAction("Remove invalid model file") { showInvalidModelRemoval = true } }
                            } else if (!modelInstalled) {
                                item { PrimaryAction("Download model • 461.8 MiB") {
                                    pendingModelId = modelSpec.id
                                    showModelConsent = true
                                } }
                            } else if (modelLoadInProgress) {
                                item { FeatureCard("MODEL LOADING", modelLoadStatus) }
                            } else if (modelLoaded) {
                                item { FeatureCard("RUNTIME STATUS", modelLoadStatus) }
                                item { SecondaryAction("Unload model from memory") {
                                    downloadScope.launch {
                                        withContext(Dispatchers.IO) { LlamaCppRuntime.unloadModel() }
                                        modelLoaded = false
                                        modelLoadStatus = "Model unloaded. The verified file remains stored on this device."
                                    }
                                } }
                            } else {
                                item { FeatureCard("RUNTIME STATUS", modelLoadStatus) }
                                item { PrimaryAction("Load verified model") { beginModelLoad() } }
                            }
                        }
                        item { FeatureCard("IMPORTANT", "The lightweight Qwen3 0.6B model is a fallback for validating local inference, not the final main intelligence model. Model loading and generation happen on this device; this offline provider does not upload conversation text.") }
                        item { SecondaryAction("Back to Settings") { section = "settings" } }
                    }
                }
            }
    
    
                }
            }
            if (!useNavigationRail) {
            NavigationBar(containerColor = Color(0xFF0D0F11), contentColor = Color(0xFFE6E8EA)) {
                listOf(
                    "chat" to "Chat",
                    "memory" to "Memory",
                    "tools" to "Tools",
                    "activity" to "Activity",
                    "settings" to "Settings"
                ).forEach { (key, label) ->
                    NavigationBarItem(
                        selected = section == key,
                        onClick = { section = key; if (key == "settings") settingsPage = "overview" },
                        icon = { Text(label.take(1), fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        label = { Text(label, fontSize = 9.sp) },
                        alwaysShowLabel = true
                    )
                }
            }
            }
        }
    }
    }
 
    if (showInvalidModelRemoval) {
        AlertDialog(
            onDismissRequest = { showInvalidModelRemoval = false },
            title = { Text("Remove invalid model file?") },
            text = { Text("The existing file failed its size or SHA-256 check. Remove only this invalid model file from PHANTOM GHOST's private storage so it can be downloaded again?") },
            confirmButton = {
                TextButton(onClick = {
                    showInvalidModelRemoval = false
                    downloadScope.launch {
                        val removed = withContext(Dispatchers.IO) {
                            File(modelDirectory, modelSpec.fileName).let { file ->
                                !file.exists() || (file.isFile && file.delete())
                            }
                        }
                        if (removed) {
                            modelInstalled = false
                            modelInvalid = false
                            modelIntegrityStatus = "Invalid file removed. You can download a fresh copy."
                            downloadStatus = "Ready to download again."
                        } else {
                            modelIntegrityStatus = "Could not remove the invalid model file."
                        }
                    }
                }) { Text("Remove file") }
            },
            dismissButton = {
                TextButton(onClick = { showInvalidModelRemoval = false }) { Text("Keep file") }
            }
        )
    }

    if (showModelConsent) {
        val spec = if (pendingModelId == gemmaDownloadSpec.id) gemmaDownloadSpec else OfflineModelCatalog.qwen3LightweightFallback
        val isGemmaDownload = spec.id == gemmaDownloadSpec.id
        val displayName = if (isGemmaDownload) "Gemma 4 E2B" else "Qwen3-0.6B Q4_K_M"
        val displaySize = if (isGemmaDownload) "approximately 2.59 GB" else "461.8 MiB"
        AlertDialog(
            onDismissRequest = { showModelConsent = false },
            title = { Text("Confirm model download") },
            text = {
                Text(
                    "Download $displayName ($displaySize) from its listed HTTPS model host? " +
                    "Publisher: ${spec.publisher}. Licence: ${spec.licenseName}. " +
                    "The file will be stored in this app's private storage. The app verifies its exact size and SHA-256 before installation. " +
                    if (isGemmaDownload) "After installation, load Gemma and select it as the active chat brain." else "This is a lightweight fallback for testing."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showModelConsent = false
                    beginModelDownload(spec)
                }) { Text("Download") }
            },
            dismissButton = {
                TextButton(onClick = { showModelConsent = false }) { Text("Cancel") }
            }
        )
    }

}

@Composable
private fun BoxOrbCompact() {
    Image(
        painter = painterResource(R.drawable.phantom_ghost_logo),
        contentDescription = "Original PHANTOM GHOST logo",
        modifier = Modifier.size(112.dp),
        contentScale = ContentScale.Fit
    )
}
