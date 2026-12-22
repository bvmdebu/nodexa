package com.bvmdebu.nodexa.app.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import com.bvmdebu.nodexa.app.ui.components.GlassButton
import com.bvmdebu.nodexa.app.ui.components.GlassCard
import com.bvmdebu.nodexa.app.ui.components.GlassIconButton
import com.bvmdebu.nodexa.app.ui.components.GradientButton
import com.bvmdebu.nodexa.app.ui.components.IconTile
import com.bvmdebu.nodexa.app.ui.components.NodexaSwitch
import com.bvmdebu.nodexa.app.ui.components.NodexaTextField
import com.bvmdebu.nodexa.core.model.AppLanguages
import com.bvmdebu.nodexa.core.tox.ToxClient
import kotlinx.coroutines.launch

private enum class OnboardingStep { LANGUAGE, WELCOME, PROFILE, PIN, BIOMETRIC }

/**
 * First-run setup: Nodexa enforces a PIN-protected, AES-256-GCM encrypted
 * local database, so a PIN must be chosen before the app is usable.
 * Biometric unlock is offered as an optional extra.
 */
@Composable
fun OnboardingScreen(
    client: ToxClient,
    onComplete: (name: String, about: String, pin: String, biometric: Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(OnboardingStep.LANGUAGE) }
    var language by remember { mutableStateOf(AppLanguages.normalize(client.settings.value.language)) }
    var name by remember { mutableStateOf("") }
    var about by remember { mutableStateOf("Hi, Chat me On Nodexa") }
    var pin by remember { mutableStateOf("") }
    var pinFirst by remember { mutableStateOf<String?>(null) }
    var pinDraft by remember { mutableStateOf<String?>(null) }
    var prompt by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }
    var biometric by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var importPassword by remember { mutableStateOf("") }
    var importArchive by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var importing by remember { mutableStateOf(false) }

    fun goBack() {
        error = false
        prompt = null
        pin = ""
        pinFirst = null
        step = when (step) {
            OnboardingStep.LANGUAGE -> OnboardingStep.LANGUAGE
            OnboardingStep.WELCOME -> OnboardingStep.LANGUAGE
            OnboardingStep.PROFILE -> OnboardingStep.WELCOME
            OnboardingStep.PIN -> OnboardingStep.PROFILE
            OnboardingStep.BIOMETRIC -> OnboardingStep.PIN
        }
    }

    fun finish(enableBiometric: Boolean) {
        val chosenPin = pinDraft ?: return
        if (submitted || name.isBlank()) return
        submitted = true
        onComplete(name.trim(), about.trim().ifBlank { "Hi, Chat me On Nodexa" }, chosenPin, enableBiometric)
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Step indicator
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (step != OnboardingStep.WELCOME) {
                GlassIconButton(
                    icon = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = { goBack() },
                    size = 38.dp,
                    iconSize = 18.dp,
                )
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OnboardingStep.entries.forEach { entry ->
                    val active = entry.ordinal <= step.ordinal
                    Box(
                        Modifier
                            .width(if (entry == step) 22.dp else 8.dp)
                            .height(8.dp)
                            .background(
                                if (active) NodexaPalette.Teal else NodexaPalette.TintStrong,
                                RoundedCornerShape(50),
                            ),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            when (step) {
                OnboardingStep.LANGUAGE -> LanguageStep(
                    selected = language,
                    onSelect = { language = it },
                    onContinue = {
                        scope.launch {
                            client.saveSettings(client.settings.value.copy(language = AppLanguages.normalize(language)))
                        }
                        step = OnboardingStep.WELCOME
                    },
                )
                OnboardingStep.WELCOME -> WelcomeStep(onStart = { step = OnboardingStep.PROFILE }, onRestore = { showImport = true })
                OnboardingStep.PROFILE -> ProfileStep(
                    name = name,
                    onNameChange = { name = it },
                    about = about,
                    onAboutChange = { about = it },
                    onContinue = { step = OnboardingStep.PIN },
                )
                OnboardingStep.PIN -> PinStep(
                    title = if (pinFirst == null) "Set your 4-digit PIN" else "Confirm your PIN",
                    prompt = prompt,
                    pinLength = pin.length,
                    error = error,
                    onDigit = { digit ->
                        error = false
                        if (pin.length < 4) pin += digit
                        if (pin.length == 4) {
                            val entered = pin
                            if (pinFirst == null) {
                                pinFirst = entered
                                pin = ""
                                prompt = "Re-enter the PIN to confirm"
                            } else if (pinFirst == entered) {
                                pinDraft = entered
                                prompt = null
                                step = OnboardingStep.BIOMETRIC
                            } else {
                                error = true
                                pinFirst = null
                                pin = ""
                                prompt = "PINs do not match"
                            }
                        }
                    },
                    onDelete = {
                        if (pin.isNotEmpty()) pin = pin.dropLast(1)
                        error = false
                    },
                )
                OnboardingStep.BIOMETRIC -> BiometricStep(
                    enabled = biometric,
                    onToggle = { biometric = it },
                    submitted = submitted,
                    onFinish = { finish(biometric) },
                    onSkip = { finish(false) },
                )
            }
        }
    }

    if (showImport) {
        Dialog(onDismissRequest = { if (!importing) showImport = false }) {
            GlassCard(Modifier.width(350.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Restore from backup", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Paste an encrypted Nodexa backup archive and its password. The restored profile, chats and settings replace this device's setup; you will still set a PIN next.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextSoft,
                    )
                    GlassPasswordField(
                        value = importPassword,
                        onValueChange = {
                            importPassword = it
                            importError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "Backup password",
                    )
                    GlassButton(
                        text = "Open .ndxbkp file",
                        icon = Icons.Rounded.Restore,
                        modifier = Modifier.fillMaxWidth(),
                        height = 40.dp,
                        onClick = {
                            com.bvmdebu.nodexa.app.platform.pickTextFile { picked ->
                                if (picked != null) {
                                    importArchive = picked
                                    importError = null
                                } else {
                                    importError = "No .ndxbkp file selected"
                                }
                            }
                        },
                    )
                    NodexaTextField(
                        value = importArchive,
                        onValueChange = {
                            importArchive = it
                            importError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "NDXBKP1:...",
                        singleLine = false,
                        minLines = 3,
                        textStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    )
                    importError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassButton(
                            text = "Cancel",
                            height = 40.dp,
                            modifier = Modifier.weight(1f),
                            container = Color.Transparent,
                            onClick = { if (!importing) showImport = false },
                        )
                        GradientButton(
                            text = if (importing) "Restoring..." else "Restore",
                            icon = Icons.Rounded.Restore,
                            height = 40.dp,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (importPassword.length < 8) {
                                    importError = "Enter the backup password (8+ characters)"
                                } else if (importArchive.isBlank()) {
                                    importError = "Paste the backup archive"
                                } else if (!importing) {
                                    importing = true
                                    scope.launch {
                                        client.restoreBackup(importPassword, importArchive).fold(
                                            onSuccess = {
                                                name = client.myName.value
                                                about = client.myAbout.value
                                                showImport = false
                                                step = OnboardingStep.PIN
                                            },
                                            onFailure = { importError = it.message ?: "Could not restore backup" },
                                        )
                                        importing = false
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(onStart: () -> Unit, onRestore: () -> Unit) {
    Box(
        Modifier
            .size(96.dp)
            .background(
                Brush.linearGradient(listOf(NodexaPalette.Teal, NodexaPalette.Violet)),
                CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Lock,
            contentDescription = null,
            tint = NodexaPalette.TealDeep,
            modifier = Modifier.size(42.dp),
        )
    }
    Spacer(Modifier.height(22.dp))
    Text(
        "Welcome to Nodexa",
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        "Private messaging, peer-to-peer.\nNo servers, no accounts.",
        style = MaterialTheme.typography.bodyMedium,
        color = NodexaPalette.TextSoft,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(24.dp))
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            WelcomePoint(
                Icons.Rounded.Public,
                "Serverless by design",
                "Tox DHT nodes are the only external touchpoint — there is no Nodexa cloud.",
            )
            WelcomePoint(
                Icons.Rounded.Key,
                "Your identity is yours",
                "A Tox ID key pair generated and stored only on this device.",
            )
            WelcomePoint(
                Icons.Rounded.Lock,
                "Encrypted on this device",
                "The local database is locked by a PIN and encrypted with AES-256-GCM.",
            )
        }
    }
    Spacer(Modifier.height(24.dp))
    GradientButton(
        text = "Get started",
        icon = Icons.Rounded.Lock,
        modifier = Modifier.fillMaxWidth(),
        onClick = onStart,
    )
    Spacer(Modifier.height(10.dp))
    GlassButton(
        text = "Restore from backup",
        icon = Icons.Rounded.Restore,
        modifier = Modifier.fillMaxWidth(),
        container = Color.Transparent,
        onClick = onRestore,
    )
}

@Composable
private fun LanguageStep(selected: String, onSelect: (String) -> Unit, onContinue: () -> Unit) {
    Text("Choose your language", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    Spacer(Modifier.height(6.dp))
    Text(
        "You can change this later in Settings — Language.",
        style = MaterialTheme.typography.bodyMedium,
        color = NodexaPalette.TextSoft,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(20.dp))
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(vertical = 6.dp)) {
            AppLanguages.options.forEachIndexed { index, option ->
                if (index > 0) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(NodexaPalette.Hairline))
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(option) }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = if (option == selected) NodexaPalette.Teal else NodexaPalette.TextSoft, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(option, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    if (option == selected) {
                        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = NodexaPalette.Teal, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(20.dp))
    GradientButton(text = "Continue", modifier = Modifier.fillMaxWidth(), onClick = onContinue)
}
@Composable
private fun WelcomePoint(icon: ImageVector, title: String, body: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, NodexaPalette.TextSoft, size = 40.dp, corner = 13.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(2.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.TextSoft)
        }
    }
}

@Composable
private fun ProfileStep(
    name: String,
    onNameChange: (String) -> Unit,
    about: String,
    onAboutChange: (String) -> Unit,
    onContinue: () -> Unit,
) {
    Text("Create your profile", style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(6.dp))
    Text(
        "This is the name friends see on the Tox network. You can change it later in Profile.",
        style = MaterialTheme.typography.bodyMedium,
        color = NodexaPalette.TextSoft,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
    Spacer(Modifier.height(22.dp))
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp)) {
            NodexaTextField(
                value = name,
                onValueChange = { if (it.length <= 64) onNameChange(it) },
                modifier = Modifier.fillMaxWidth(),
                label = "Display name",
                placeholder = "Your name",
            )
            Spacer(Modifier.height(10.dp))
            NodexaTextField(
                value = about,
                onValueChange = { if (it.length <= 120) onAboutChange(it) },
                modifier = Modifier.fillMaxWidth(),
                label = "Status message",
                placeholder = "Available on Nodexa",
            )
        }
    }
    Spacer(Modifier.height(22.dp))
    GradientButton(
        text = "Continue",
        enabled = name.isNotBlank(),
        modifier = Modifier.fillMaxWidth(),
        onClick = onContinue,
    )
}

@Composable
private fun PinStep(
    title: String,
    prompt: String?,
    pinLength: Int,
    error: Boolean,
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
) {
    Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    Spacer(Modifier.height(6.dp))
    Text(
        "Your PIN unlocks Nodexa and encrypts the local database with AES-256-GCM. " +
            "Only a salted verifier is stored — never the PIN itself.",
        style = MaterialTheme.typography.bodyMedium,
        color = NodexaPalette.TextSoft,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
    Spacer(Modifier.height(10.dp))
    Row(
        Modifier.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = NodexaPalette.Amber,
            modifier = Modifier.size(14.dp),
        )
        Text(
            "No recovery — if you forget this PIN, the encrypted data cannot be restored.",
            style = MaterialTheme.typography.labelSmall,
            color = NodexaPalette.TextSoft,
        )
    }
    Spacer(Modifier.height(16.dp))
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { index ->
                    val filled = index < pinLength
                    val dotSize by animateDpAsState(
                        targetValue = if (filled) 16.dp else 11.dp,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
                        label = "onboardingPinDot",
                    )
                    Box(
                        Modifier.size(18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(dotSize)
                                .background(
                                    if (filled) NodexaPalette.Teal else NodexaPalette.TintStrong,
                                    CircleShape,
                                ),
                        )
                    }
                }
            }
            Box(
                Modifier.height(34.dp).padding(top = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (error) {
                    Text(
                        "PINs do not match",
                        style = MaterialTheme.typography.labelSmall,
                        color = NodexaPalette.Red,
                    )
                } else if (prompt != null) {
                    Text(
                        prompt,
                        style = MaterialTheme.typography.labelSmall,
                        color = NodexaPalette.TextSoft,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "del")
            for (row in 0 until 4) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(vertical = 4.dp),
                ) {
                    for (col in 0 until 3) {
                        val key = keys[row * 3 + col]
                        Box(
                            Modifier
                                .size(width = 58.dp, height = 46.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    if (key.isEmpty()) Color.Transparent else NodexaPalette.Tint,
                                    RoundedCornerShape(13.dp),
                                )
                                .then(
                                    if (key.isNotEmpty()) Modifier.border(
                                        1.dp, NodexaPalette.TintStroke, RoundedCornerShape(13.dp),
                                    ) else Modifier,
                                )
                                .clickable(enabled = key.isNotEmpty()) {
                                    if (key == "del") onDelete() else onDigit(key)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (key == "del") {
                                Icon(
                                    Icons.Rounded.Backspace,
                                    contentDescription = "Delete",
                                    tint = NodexaPalette.TextSoft,
                                    modifier = Modifier.size(19.dp),
                                )
                            } else if (key.isNotEmpty()) {
                                Text(key, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BiometricStep(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    submitted: Boolean,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
) {
    Box(
        Modifier
            .size(84.dp)
            .background(
                Brush.linearGradient(
                    listOf(
                        NodexaPalette.Teal.copy(alpha = 0.24f),
                        NodexaPalette.Violet.copy(alpha = 0.24f),
                    ),
                ),
                CircleShape,
            )
            .border(1.5.dp, NodexaPalette.Teal.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Fingerprint,
            contentDescription = null,
            tint = NodexaPalette.Teal,
            modifier = Modifier.size(38.dp),
        )
    }
    Spacer(Modifier.height(18.dp))
    Text("Biometric unlock", style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(6.dp))
    Text(
        "Optionally unlock Nodexa with your fingerprint or face. Your PIN always remains as the fallback.",
        style = MaterialTheme.typography.bodyMedium,
        color = NodexaPalette.TextSoft,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
    Spacer(Modifier.height(20.dp))
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(Icons.Rounded.Fingerprint, NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("Enable biometric unlock", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Optional · can be changed later in Settings",
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                )
            }
            Spacer(Modifier.width(8.dp))
            NodexaSwitch(checked = enabled, onCheckedChange = onToggle)
        }
    }
    Spacer(Modifier.height(22.dp))
    GradientButton(
        text = if (submitted) "Securing your database..." else "Finish setup",
        enabled = !submitted,
        modifier = Modifier.fillMaxWidth(),
        onClick = onFinish,
    )
    Spacer(Modifier.height(8.dp))
    GlassButton(
        text = "Skip for now",
        modifier = Modifier.fillMaxWidth(),
        onClick = { if (!submitted) onSkip() },
    )
}