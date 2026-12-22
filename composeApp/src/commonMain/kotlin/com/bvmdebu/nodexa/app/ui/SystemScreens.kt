package com.bvmdebu.nodexa.app.ui

import com.bvmdebu.nodexa.core.store.PinDialogMode
import com.bvmdebu.nodexa.core.store.PinOutcome
import com.bvmdebu.nodexa.core.store.SecureStorage
import com.bvmdebu.nodexa.core.store.runPinStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bvmdebu.nodexa.app.Screen
import com.bvmdebu.nodexa.app.platform.showTestNotification
import com.bvmdebu.nodexa.app.platform.protectBiometricToken
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import androidx.compose.ui.window.Dialog
import com.bvmdebu.nodexa.app.ui.components.Avatar
import com.bvmdebu.nodexa.app.ui.components.AvatarPresets
import com.bvmdebu.nodexa.app.ui.components.EmptyState
import com.bvmdebu.nodexa.app.ui.components.GlassButton
import com.bvmdebu.nodexa.app.ui.components.GlassCard
import com.bvmdebu.nodexa.app.ui.components.GlassChip
import com.bvmdebu.nodexa.app.ui.components.GlassIconButton
import com.bvmdebu.nodexa.app.ui.components.GradientButton
import com.bvmdebu.nodexa.app.ui.components.Hairline
import com.bvmdebu.nodexa.app.ui.components.IconTile
import com.bvmdebu.nodexa.app.ui.components.NodexaSwitch
import com.bvmdebu.nodexa.app.ui.components.NodexaTextField
import com.bvmdebu.nodexa.app.ui.components.NodexaTopBar
import com.bvmdebu.nodexa.app.ui.components.QrPattern
import com.bvmdebu.nodexa.app.ui.components.StatusPill
import com.bvmdebu.nodexa.app.ui.components.formatBytes
import com.bvmdebu.nodexa.core.model.AccentColorOptions
import com.bvmdebu.nodexa.core.model.AppLanguages
import com.bvmdebu.nodexa.core.model.AutoAcceptPolicy
import com.bvmdebu.nodexa.core.model.BatteryTimeouts
import com.bvmdebu.nodexa.core.model.DEFAULT_QUICK_CALL_REPLIES
import com.bvmdebu.nodexa.core.model.DatabaseStats
import com.bvmdebu.nodexa.core.model.FontSizes
import com.bvmdebu.nodexa.core.model.MAX_QUICK_REPLIES
import com.bvmdebu.nodexa.core.model.NodexaSettings
import com.bvmdebu.nodexa.core.model.Presence
import com.bvmdebu.nodexa.core.model.ProxyTypes
import com.bvmdebu.nodexa.core.model.ReconnectTimeouts
import com.bvmdebu.nodexa.core.model.ToneLibrary
import com.bvmdebu.nodexa.core.model.ToxProfile
import com.bvmdebu.nodexa.core.model.decodeQuickReplies
import com.bvmdebu.nodexa.core.model.displayName
import com.bvmdebu.nodexa.core.model.effectiveUdpEnabled
import com.bvmdebu.nodexa.core.model.encodeQuickReplies
import com.bvmdebu.nodexa.core.model.proxyActive
import com.bvmdebu.nodexa.core.model.proxyConfigOf
import com.bvmdebu.nodexa.core.model.validateProxyConfig
import com.bvmdebu.nodexa.core.model.validateBackupPassword
import com.bvmdebu.nodexa.core.tox.ToxClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(client: ToxClient, onBack: () -> Unit) {
    val myName by client.myName.collectAsState()
    val myAbout by client.myAbout.collectAsState()
    val toxId by client.toxId.collectAsState()
    val connection by client.connectionStatus.collectAsState()
    val contacts by client.contacts.collectAsState()
    val messages by client.messages.collectAsState()
    val posts by client.hubPosts.collectAsState()
    val settings by client.settings.collectAsState()
    val profiles by client.profiles.collectAsState()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var nameInput by remember(myName) { mutableStateOf(myName) }
    var aboutInput by remember(myAbout) { mutableStateOf(myAbout) }
    var saved by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showAvatarPicker by remember { mutableStateOf(false) }
    var confirmNospam by remember { mutableStateOf(false) }
    var newProfileOpen by remember { mutableStateOf(false) }
    var exportOpen by remember { mutableStateOf(false) }
    var importOpen by remember { mutableStateOf(false) }
    var qrNotice by remember { mutableStateOf<String?>(null) }
    var nospamNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(qrNotice) {
        if (qrNotice != null) {
            delay(2600)
            qrNotice = null
        }
    }
    LaunchedEffect(nospamNotice) {
        if (nospamNotice != null) {
            delay(2600)
            nospamNotice = null
        }
    }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1700)
            copied = false
        }
    }
    LaunchedEffect(saved) {
        if (saved) {
            delay(1900)
            saved = false
        }
    }

    val friendCount = contacts.count { !it.isGroup }
    val groupCount = contacts.count { it.isGroup }
    val messageCount = messages.values.sumOf { it.size }
    val postCount = posts.count { it.author == myName }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = "Profile",
                subtitle = "Your Tox identity",
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(108.dp)
                            .border(
                                2.dp,
                                Brush.linearGradient(listOf(NodexaPalette.Teal, NodexaPalette.Violet, NodexaPalette.Pink)),
                                CircleShape,
                            )
                            .padding(6.dp),
                    ) {
                        Avatar(myName, connection, sizeDp = 95.dp, avatarKey = settings.myAvatarKey.ifEmpty { null })
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(myName, style = MaterialTheme.typography.headlineSmall)
                    if (myAbout.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            myAbout,
                            style = MaterialTheme.typography.bodyMedium,
                            color = NodexaPalette.TextSoft,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val presence = Presence.normalize(settings.myPresence)
                    val presenceTint = when (presence) {
                        Presence.BUSY -> NodexaPalette.Red
                        Presence.AWAY -> NodexaPalette.Amber
                        else -> NodexaPalette.Teal
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusPill(connection)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(Modifier.size(8.dp).background(presenceTint, CircleShape))
                            Text(presence, style = MaterialTheme.typography.labelMedium, color = presenceTint)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    GlassButton(
                        text = if (settings.myAvatarKey.isBlank()) "Choose avatar" else "Change avatar",
                        icon = Icons.Rounded.CameraAlt,
                        height = 36.dp,
                        onClick = { showAvatarPicker = true },
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileStat("$friendCount", "Friends", NodexaPalette.Teal, Modifier.weight(1f))
                ProfileStat("$groupCount", "Groups", NodexaPalette.Violet, Modifier.weight(1f))
                ProfileStat("$messageCount", "Messages", NodexaPalette.Sky, Modifier.weight(1f))
                ProfileStat("$postCount", "Posts", NodexaPalette.Pink, Modifier.weight(1f))
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column {
                    SettingChoices(
                        icon = Icons.Rounded.Person,
                        tint = NodexaPalette.Teal,
                        title = "Presence",
                        subtitle = "Shown to friends — auto-switches to Away after 5 min idle",
                        options = Presence.options,
                        selected = Presence.normalize(settings.myPresence),
                        onSelect = { value -> scope.launch { client.setPresence(value) } },
                    )
                    Hairline()
                    SettingToggle(
                        icon = Icons.Rounded.Timer,
                        tint = NodexaPalette.Sky,
                        title = "Auto-away",
                        subtitle = "Drop to Away after five minutes without activity",
                        checked = settings.autoAway,
                        onCheckedChange = { enabled ->
                            scope.launch { client.saveSettings(settings.copy(autoAway = enabled)) }
                        },
                    )
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Rounded.Key, NodexaPalette.TextSoft, size = 38.dp, corner = 12.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Tox ID", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Share it to connect — no username or phone number",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        GlassIconButton(
                            icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Tox ID",
                            onClick = {
                                toxId?.value?.let { value ->
                                    runCatching { clipboard.setText(AnnotatedString(value)) }
                                    copied = true
                                }
                            },
                            size = 36.dp,
                            iconSize = 17.dp,
                            tint = if (copied) NodexaPalette.Green else NodexaPalette.Text,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        toxId?.value?.chunked(38)?.joinToString("\n") ?: "Generating Tox identity...",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            lineHeight = MaterialTheme.typography.bodySmall.lineHeight * 1.25f,
                        ),
                        color = NodexaPalette.TextSoft,
                    )
                    nospamNotice?.let { message ->
                        Spacer(Modifier.height(8.dp))
                        Text(message, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Teal)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "Same key, new address — friends stay connected.",
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.TextDim,
                            modifier = Modifier.weight(1f),
                        )
                        GlassButton(
                            text = "Generate new QR",
                            icon = Icons.Rounded.Refresh,
                            height = 34.dp,
                            onClick = { confirmNospam = true },
                        )
                    }
                    run {
                        Spacer(Modifier.height(14.dp))
                        Box(
                            Modifier
                                .align(Alignment.CenterHorizontally)
                                .clip(RoundedCornerShape(18.dp))
                                .background(NodexaPalette.TintSoft)
                                .border(1.dp, NodexaPalette.TintStroke, RoundedCornerShape(18.dp))
                                .padding(16.dp),
                        ) {
                            QrPattern(toxId?.value.orEmpty(), Modifier.size(184.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.align(Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = NodexaPalette.Teal,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                "Let a friend scan this to add you",
                                style = MaterialTheme.typography.labelSmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                        qrNotice?.let { message ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                message,
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.Teal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            GlassButton(
                                text = "Save PNG",
                                icon = Icons.Rounded.Download,
                                height = 36.dp,
                                onClick = {
                                    qrNotice = "Saving the QR PNG to Downloads arrives with the platform layer"
                                },
                            )
                            Spacer(Modifier.width(10.dp))
                            GlassButton(
                                text = "Share link",
                                icon = Icons.Rounded.ContentCopy,
                                height = 36.dp,
                                onClick = {
                                    toxId?.value?.let { value ->
                                        runCatching { clipboard.setText(AnnotatedString("tox:$value")) }
                                    }
                                    qrNotice = "tox: link copied to clipboard"
                                },
                            )
                        }
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Rounded.Edit, NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Edit profile", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Visible to friends on the Tox network",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                    }
                    NodexaTextField(
                        value = nameInput,
                        onValueChange = {
                            nameInput = it
                            saved = false
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Display name",
                        leadingIcon = Icons.Rounded.Person,
                    )
                    NodexaTextField(
                        value = aboutInput,
                        onValueChange = {
                            aboutInput = it
                            saved = false
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Status message",
                        placeholder = "What's on your mind?",
                        leadingIcon = Icons.Rounded.Notes,
                    )
                    error?.let { message ->
                        Text(message, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red)
                    }
                    GradientButton(
                        text = if (saved) "Profile saved" else "Save profile",
                        icon = if (saved) Icons.Rounded.Check else Icons.Rounded.Save,
                        enabled = nameInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                client.setName(nameInput)
                                client.setAbout(aboutInput)
                                saved = true
                            }
                        },
                    )
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Rounded.AccountCircle, NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Profiles", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Separate Tox identities on this device · ${profiles.size}/5",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                    }
                    profiles.forEach { profile ->
                        val active = profile.id == settings.activeProfileId
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Avatar(
                                name = profile.name,
                                status = null,
                                sizeDp = 38.dp,
                                avatarKey = profile.avatarKey.ifEmpty { null },
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    profile.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    if (active) "Active · ${profile.toxId.take(12)}…" else "${profile.toxId.take(16)}…",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = if (active) NodexaPalette.Teal else NodexaPalette.TextDim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (active) {
                                Text(
                                    "Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NodexaPalette.Teal,
                                )
                            } else {
                                GlassButton(
                                    text = "Switch",
                                    height = 32.dp,
                                    onClick = { scope.launch { client.switchProfile(profile.id) } },
                                )
                                GlassIconButton(
                                    Icons.Rounded.DeleteOutline,
                                    "Delete profile",
                                    { scope.launch { client.deleteProfile(profile.id) } },
                                    size = 30.dp,
                                    iconSize = 15.dp,
                                    tint = NodexaPalette.Red,
                                    container = NodexaPalette.Red.copy(alpha = 0.10f),
                                    border = Color.Transparent,
                                )
                            }
                        }
                    }
                    Hairline()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassButton(
                            text = "New profile",
                            icon = Icons.Rounded.Add,
                            height = 38.dp,
                            modifier = Modifier.weight(1f),
                            onClick = { newProfileOpen = true },
                        )
                        GlassButton(
                            text = "Import .tox",
                            icon = Icons.Rounded.Upload,
                            height = 38.dp,
                            modifier = Modifier.weight(1f),
                            onClick = { importOpen = true },
                        )
                    }
                    GlassButton(
                        text = "Export .tox save",
                        icon = Icons.Rounded.Download,
                        height = 38.dp,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { exportOpen = true },
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = NodexaPalette.TextDim,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "Your identity is generated and stored only on this device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NodexaPalette.TextDim,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    if (showAvatarPicker) {
        Dialog(onDismissRequest = { showAvatarPicker = false }) {
            GlassCard(Modifier.width(340.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Choose avatar", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Pick a gradient, choose a photo from your device, or keep the identicon generated from your name.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextSoft,
                    )
                    Spacer(Modifier.height(14.dp))
                    AvatarPresets.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { (key, label) ->
                                val selected = settings.myAvatarKey == key
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        Modifier
                                            .clip(CircleShape)
                                            .border(
                                                if (selected) 2.dp else 1.dp,
                                                if (selected) NodexaPalette.Teal else Color.Transparent,
                                                CircleShape,
                                            )
                                            .padding(3.dp)
                                            .clickable {
                                                scope.launch { client.setMyAvatar(key) }
                                                showAvatarPicker = false
                                            },
                                    ) {
                                        Avatar(myName, null, sizeDp = 46.dp, avatarKey = key)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) NodexaPalette.Teal else NodexaPalette.TextSoft,
                                    )
                                }
                            }
                            repeat(4 - row.size) { Spacer(Modifier.width(56.dp)) }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    GlassButton(
                        text = "Set profile photo",
                        icon = Icons.Rounded.CameraAlt,
                        height = 38.dp,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            showAvatarPicker = false
                            com.bvmdebu.nodexa.app.platform.pickMedia("image") { picked ->
                                if (picked != null) {
                                    scope.launch {
                                        withContext(Dispatchers.Default) {
                                            val bytes = if (settings.stripExif) {
                                                com.bvmdebu.nodexa.app.platform.stripImageMetadata(picked.bytes, picked.mimeType)
                                            } else {
                                                picked.bytes
                                            }
                                            com.bvmdebu.nodexa.app.platform.saveLocalMedia("avatar:${picked.name}", bytes)
                                        }
                                        client.setMyAvatar("photo:${picked.name}")
                                    }
                                }
                            }
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    GlassButton(
                        text = "Take a photo",
                        icon = Icons.Rounded.PhotoCamera,
                        height = 38.dp,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            showAvatarPicker = false
                            com.bvmdebu.nodexa.app.platform.requestMediaPermissions()
                            com.bvmdebu.nodexa.app.platform.captureCameraPhoto { picked ->
                                if (picked != null) {
                                    scope.launch {
                                        withContext(Dispatchers.Default) {
                                            val bytes = if (settings.stripExif) {
                                                com.bvmdebu.nodexa.app.platform.stripImageMetadata(picked.bytes, picked.mimeType)
                                            } else {
                                                picked.bytes
                                            }
                                            com.bvmdebu.nodexa.app.platform.saveLocalMedia("avatar:${picked.name}", bytes)
                                        }
                                        client.setMyAvatar("photo:${picked.name}")
                                    }
                                }
                            }
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    GlassButton(
                        text = "Remove avatar",
                        icon = Icons.Rounded.Close,
                        height = 38.dp,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch { client.setMyAvatar(null) }
                            showAvatarPicker = false
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    GlassButton(
                        text = "Close",
                        height = 38.dp,
                        modifier = Modifier.fillMaxWidth(),
                        container = Color.Transparent,
                        onClick = { showAvatarPicker = false },
                    )
                }
            }
        }
    }

    if (confirmNospam) {
        AlertDialog(
            onDismissRequest = { confirmNospam = false },
            containerColor = NodexaPalette.Surface,
            title = { Text("Generate a new Tox ID?") },
            text = {
                Text(
                    "Your public key stays the same, so existing friends remain connected. New friends will need your updated Tox ID or QR code.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NodexaPalette.TextSoft,
                )
            },
            confirmButton = {
                GradientButton(
                    text = "Regenerate",
                    icon = Icons.Rounded.Refresh,
                    height = 42.dp,
                    onClick = {
                        confirmNospam = false
                        scope.launch {
                            client.regenerateNospam().onSuccess { nospamNotice = "New Tox ID generated — QR updated" }
                        }
                    },
                )
            },
            dismissButton = {
                GlassButton(
                    text = "Cancel",
                    icon = Icons.Rounded.Close,
                    height = 42.dp,
                    onClick = { confirmNospam = false },
                )
            },
        )
    }

    if (newProfileOpen) {
        NewProfileDialog(client) { newProfileOpen = false }
    }
    if (exportOpen) {
        ExportToxDialog(client) { exportOpen = false }
    }
    if (importOpen) {
        ImportToxDialog(client) { importOpen = false }
    }
}

@Composable
private fun NewProfileDialog(client: ToxClient, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(330.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text("New profile", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(3.dp))
                Text(
                    "Creates a fresh Tox identity with its own address, avatar and presence.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                )
                Spacer(Modifier.height(12.dp))
                NodexaTextField(
                    value = name,
                    onValueChange = { name = it.take(40); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = "Profile name",
                    leadingIcon = Icons.Rounded.Person,
                )
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red, modifier = Modifier.padding(top = 6.dp))
                }
                Spacer(Modifier.height(12.dp))
                GradientButton(
                    text = "Create profile",
                    icon = Icons.Rounded.Add,
                    enabled = name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            client.createProfile(name).fold(
                                onSuccess = { onDismiss() },
                                onFailure = { error = it.message ?: "Could not create profile" },
                            )
                        }
                    },
                )
                Spacer(Modifier.height(6.dp))
                GlassButton(
                    text = "Cancel",
                    modifier = Modifier.fillMaxWidth(),
                    container = Color.Transparent,
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun ExportToxDialog(client: ToxClient, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var password by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var copied by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(340.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text("Export .tox save", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(3.dp))
                Text(
                    "Encrypts your identity and friend list with this password so it can be restored on another device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                )
                Spacer(Modifier.height(12.dp))
                if (result == null) {
                    GlassPasswordField(
                        value = password,
                        onValueChange = { password = it; error = null },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "At least 6 characters",
                    )
                    error?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red, modifier = Modifier.padding(top = 6.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    GradientButton(
                        text = "Create .tox save",
                        icon = Icons.Rounded.Download,
                        enabled = password.length >= 6,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                client.exportToxSave(password).fold(
                                    onSuccess = { result = it },
                                    onFailure = { error = it.message ?: "Could not create save" },
                                )
                            }
                        },
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 160.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NodexaPalette.Tint)
                            .border(1.dp, NodexaPalette.TintStroke, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                    ) {
                        Text(
                            result.orEmpty().take(900),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = NodexaPalette.TextSoft,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "File export arrives with the platform layer — copy this save for now.",
                        style = MaterialTheme.typography.labelSmall,
                        color = NodexaPalette.TextDim,
                    )
                    Spacer(Modifier.height(10.dp))
                    GradientButton(
                        text = if (copied) "Copied" else "Copy save",
                        icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            result?.let { runCatching { clipboard.setText(AnnotatedString("$it")) } }
                            copied = true
                        },
                    )
                }
                Spacer(Modifier.height(6.dp))
                GlassButton(
                    text = "Close",
                    modifier = Modifier.fillMaxWidth(),
                    container = Color.Transparent,
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun ImportToxDialog(client: ToxClient, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var data by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(340.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text("Import .tox save", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(3.dp))
                Text(
                    "Restores the identity and friend list from a save, replacing the current profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                )
                Spacer(Modifier.height(12.dp))
                GlassPasswordField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Password used when exporting",
                )
                Spacer(Modifier.height(8.dp))
                NodexaTextField(
                    value = data,
                    onValueChange = { data = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "NODEXA-TOX-SAVE-1:…",
                    singleLine = false,
                    minLines = 3,
                )
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red, modifier = Modifier.padding(top = 6.dp))
                }
                Spacer(Modifier.height(12.dp))
                GradientButton(
                    text = "Import and replace",
                    icon = Icons.Rounded.Upload,
                    enabled = password.length >= 6 && data.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            client.importToxSave(data, password).fold(
                                onSuccess = { onDismiss() },
                                onFailure = { error = it.message ?: "Could not import save" },
                            )
                        }
                    },
                )
                Spacer(Modifier.height(6.dp))
                GlassButton(
                    text = "Cancel",
                    modifier = Modifier.fillMaxWidth(),
                    container = Color.Transparent,
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun ProfileStat(value: String, label: String, tint: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier, shape = RoundedCornerShape(18.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 11.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                color = tint,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = NodexaPalette.TextDim,
                letterSpacing = 0.7.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SettingsScreen(
    client: ToxClient,
    onBack: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onLockNow: () -> Unit,
) {
    val settings by client.settings.collectAsState()
    val myName by client.myName.collectAsState()
    val myAbout by client.myAbout.collectAsState()
    val connection by client.connectionStatus.collectAsState()
    val hubDataBytes by client.hubDataBytes.collectAsState()
    val scope = rememberCoroutineScope()
    val security = client.security
    // PIN dialogue state: mode tracks what the keypad is collecting.
    var pinDialog by remember { mutableStateOf<PinDialogMode?>(null) }
    var quickRepliesOpen by remember { mutableStateOf(false) }
    var recoveryCode by remember { mutableStateOf<String?>(null) }
    var confirmRecoveryRegen by remember { mutableStateOf(false) }
    var proxyOpen by remember { mutableStateOf(false) }
    var healthOpen by remember { mutableStateOf(false) }
    var maintenanceOpen by remember { mutableStateOf(false) }
    var pinEntry by remember { mutableStateOf("") }
    var pinFirst by remember { mutableStateOf<String?>(null) }
    var pinOld by remember { mutableStateOf<String?>(null) }
    var pinError by remember { mutableStateOf<String?>(null) }

    fun update(transform: (NodexaSettings) -> NodexaSettings) {
        scope.launch { client.saveSettings(transform(client.settings.value)) }
    }

    val connectionMode = when {
        settings.forceUdpOnly -> "UDP only"
        settings.forceTcpOnly -> "TCP only"
        else -> "Hybrid"
    }

    // PIN dialogue state machine shared by app lock, change PIN and database
    // encryption flows. The PIN is only ever held in transient state.
    fun resetPin() {
        pinEntry = ""
        pinFirst = null
        pinOld = null
        pinError = null
    }

    // PBKDF2 is deliberately slow, so every PIN step runs off the main thread
    // and only the (tiny) state updates come back to the UI dispatcher.
    fun submitPin() {
        val dialog = pinDialog ?: return
        val value = pinEntry
        val first = pinFirst
        if (value.length < 4) return
        scope.launch {
            val outcome = withContext(Dispatchers.Default) {
                runPinStep(dialog, value, first, pinOld, security)
            }
            when (outcome) {
                is PinOutcome.NeedConfirm -> {
                    pinFirst = outcome.nextFirst
                    outcome.old?.let { pinOld = it }
                    pinEntry = ""
                    pinError = outcome.prompt
                }
                is PinOutcome.Done -> {
                    pinDialog = null
                    resetPin()
                    if (outcome.enableLock) update { it.copy(lockEnabled = true) }
                    if (outcome.disableLock) update { it.copy(lockEnabled = false) }
                }
                is PinOutcome.Failed -> {
                    pinFirst = null
                    pinEntry = ""
                    pinError = outcome.message
                }
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = localizeLabel(settings.language, "Settings"),
                subtitle = "Stored locally on this device",
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable { onNavigate(Screen.Profile) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(myName, connection, sizeDp = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(myName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            myAbout.ifBlank { "On Nodexa" },
                            style = MaterialTheme.typography.bodySmall,
                            color = NodexaPalette.TextSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    StatusPill(connection)
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = NodexaPalette.TextDim,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            SettingsGroup("General", Icons.Rounded.Edit, NodexaPalette.Teal) {
                SettingChoices(
                    icon = Icons.Rounded.Contrast,
                    tint = NodexaPalette.Teal,
                    title = "Theme",
                    subtitle = "Follow system appearance or choose light or dark",
                    options = listOf("System", "Light", "Dark"),
                    selected = when (settings.themeMode) {
                        "light" -> "Light"
                        "dark" -> "Dark"
                        else -> "System"
                    },
                    onSelect = { value -> update { it.copy(themeMode = value.lowercase()) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingChoices(
                    icon = Icons.Rounded.Palette,
                    tint = NodexaPalette.Pink,
                    title = "Theme backdrop",
                    subtitle = "App-wide aurora tint and chat gradient",
                    options = listOf("Aurora", "Midnight", "Ocean", "Forest"),
                    selected = settings.chatBackground,
                    onSelect = { value -> update { it.copy(chatBackground = value) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Keyboard,
                    tint = NodexaPalette.Sky,
                    title = "Send with Enter",
                    subtitle = "Press Enter to send, Shift+Enter for a new line",
                    checked = settings.enterToSend,
                    onCheckedChange = { enabled -> update { it.copy(enterToSend = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.ChatBubble,
                    tint = NodexaPalette.Violet,
                    title = "Compact chat list",
                    subtitle = "Fit more conversations on screen",
                    checked = settings.compactChatList,
                    onCheckedChange = { enabled -> update { it.copy(compactChatList = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Notes,
                    tint = NodexaPalette.Amber,
                    title = "Compact messages",
                    subtitle = "Tighter spacing between bubbles",
                    checked = settings.compactMessages,
                    onCheckedChange = { enabled -> update { it.copy(compactMessages = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingChoices(
                    icon = Icons.Rounded.FormatSize,
                    tint = NodexaPalette.Sky,
                    title = "Font size",
                    subtitle = "Scale text across the whole app",
                    options = FontSizes.options,
                    selected = FontSizes.normalize(settings.fontSize),
                    onSelect = { value -> update { it.copy(fontSize = value) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingChoices(
                    icon = Icons.Rounded.Palette,
                    tint = NodexaPalette.Pink,
                    title = "Accent colour",
                    subtitle = "Primary highlight colour for buttons and selections",
                    options = AccentColorOptions.options,
                    selected = AccentColorOptions.normalize(settings.accentColor),
                    onSelect = { value -> update { it.copy(accentColor = value) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingNav(
                    icon = Icons.Rounded.Language,
                    tint = NodexaPalette.Teal,
                    title = "Language",
                    subtitle = AppLanguages.normalize(settings.language),
                    onClick = { onNavigate(Screen.Language) },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Logout,
                    tint = NodexaPalette.Amber,
                    title = "Confirm before quitting",
                    subtitle = "Ask before leaving the app from the home screen",
                    checked = settings.confirmQuit,
                    onCheckedChange = { enabled -> update { it.copy(confirmQuit = enabled) } },
                )
            }

            SettingsGroup("Notifications", Icons.Rounded.Notifications, NodexaPalette.Sky) {
                SettingToggle(
                    icon = if (settings.notificationsEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                    tint = NodexaPalette.Teal,
                    title = "Notifications",
                    subtitle = "Message and call alerts",
                    checked = settings.notificationsEnabled,
                    onCheckedChange = { enabled -> update { it.copy(notificationsEnabled = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Visibility,
                    tint = NodexaPalette.Violet,
                    title = "Show message content",
                    subtitle = "Preview text in notifications",
                    checked = settings.showNotificationContent,
                    onCheckedChange = { enabled -> update { it.copy(showNotificationContent = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingNav(
                    icon = Icons.Rounded.VolumeUp,
                    tint = NodexaPalette.Teal,
                    title = "Notification sound",
                    subtitle = ToneLibrary.normalize(settings.notificationSound, false),
                    onClick = { onNavigate(Screen.NotificationSound) },
                )
            }

            SettingsGroup("Calls", Icons.Rounded.Call, NodexaPalette.Sky) {
                SettingToggle(
                    icon = Icons.Rounded.Call,
                    tint = NodexaPalette.Green,
                    title = "Confirm before calling",
                    subtitle = "Ask before starting voice or video calls",
                    checked = settings.confirmCall,
                    onCheckedChange = { enabled -> update { it.copy(confirmCall = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingChoices(
                    icon = Icons.Rounded.GraphicEq,
                    tint = NodexaPalette.Sky,
                    title = "Audio quality",
                    subtitle = "Opus bitrate target for calls (8 / 20 / 64 kbps)",
                    options = listOf("Low", "Normal", "High"),
                    selected = settings.callAudioQuality,
                    onSelect = { value -> update { it.copy(callAudioQuality = value) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingChoices(
                    icon = Icons.Rounded.Videocam,
                    tint = NodexaPalette.Violet,
                    title = "Video quality",
                    subtitle = "Encoder preset for video calls",
                    options = listOf("Low", "Medium", "High"),
                    selected = settings.callVideoQuality,
                    onSelect = { value -> update { it.copy(callVideoQuality = value) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.VideocamOff,
                    tint = NodexaPalette.TextSoft,
                    title = "Start video with camera off",
                    subtitle = "Join outgoing video calls with your camera muted",
                    checked = settings.videoStartCameraOff,
                    onCheckedChange = { enabled -> update { it.copy(videoStartCameraOff = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.History,
                    tint = NodexaPalette.TextSoft,
                    title = "Call events in chats",
                    subtitle = "Show call history rows inline in conversations",
                    checked = settings.callEventsInChat,
                    onCheckedChange = { enabled -> update { it.copy(callEventsInChat = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { quickRepliesOpen = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconTile(Icons.Rounded.ChatBubble, NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Quick replies", style = MaterialTheme.typography.titleSmall)
                        val count = decodeQuickReplies(settings.quickCallReplies).size
                        Text(
                            "$count predefined replies for declining incoming calls",
                            style = MaterialTheme.typography.bodySmall,
                            color = NodexaPalette.TextSoft,
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = NodexaPalette.TextDim,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingNav(
                    icon = Icons.Rounded.Call,
                    tint = NodexaPalette.Sky,
                    title = "Call ringtone",
                    subtitle = ToneLibrary.normalize(settings.callRingtone, true),
                    onClick = { onNavigate(Screen.CallRingtone) },
                )
            }

            SettingsGroup("Groups", Icons.Rounded.Groups, NodexaPalette.Violet) {
                SettingToggle(
                    icon = Icons.Rounded.Notes,
                    tint = NodexaPalette.Violet,
                    title = "Group system messages",
                    subtitle = "Show join, leave and role-change notes in group chats",
                    checked = settings.groupSystemMessages,
                    onCheckedChange = { enabled -> update { it.copy(groupSystemMessages = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Groups,
                    tint = NodexaPalette.Violet,
                    title = "Keep member list offline",
                    subtitle = "Cache group peer lists so members stay visible while offline",
                    checked = settings.persistGroupPeerlist,
                    onCheckedChange = { enabled -> update { it.copy(persistGroupPeerlist = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Groups,
                    tint = NodexaPalette.Violet,
                    title = "Auto-join group invites",
                    subtitle = "Join private groups as soon as you are invited",
                    checked = settings.autoJoinGroupInvites,
                    onCheckedChange = { enabled -> update { it.copy(autoJoinGroupInvites = enabled) } },
                )
            }

            SettingsGroup("Privacy & security", Icons.Rounded.Security, NodexaPalette.Violet) {
                SettingChoices(
                    icon = Icons.Rounded.CloudDownload,
                    tint = NodexaPalette.Sky,
                    title = "Auto-accept media",
                    subtitle = "Fetch incoming attachments automatically: never, photos only, or everything",
                    options = AutoAcceptPolicy.options,
                    selected = AutoAcceptPolicy.normalize(settings.autoAcceptPolicy),
                    onSelect = { value -> update { it.copy(autoAcceptPolicy = value) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingInfo(
                    icon = Icons.Rounded.DataUsage,
                    tint = NodexaPalette.Violet,
                    title = "Social Hub data used",
                    subtitle = "${formatBytes(hubDataBytes)} exchanged directly with friends",
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Explore,
                    tint = NodexaPalette.Pink,
                    title = "Disable Social Hub",
                    subtitle = "Hide posts, comments and statuses on this device",
                    checked = settings.disableSocialHub,
                    onCheckedChange = { enabled -> update { it.copy(disableSocialHub = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.CloudUpload,
                    tint = NodexaPalette.Sky,
                    title = "Back up my Social Hub content",
                    subtitle = "Off: nothing from Social Hub is backed up. On: only your own posts, reposts and statuses are included.",
                    checked = settings.backupSocialHubSelf,
                    onCheckedChange = { enabled -> update { it.copy(backupSocialHubSelf = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.PersonAdd,
                    tint = NodexaPalette.Teal,
                    title = "Auto-accept friend requests",
                    subtitle = "Add friends without asking for confirmation",
                    checked = settings.autoAcceptRequests,
                    onCheckedChange = { enabled -> update { it.copy(autoAcceptRequests = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingInfo(
                    icon = Icons.Rounded.Lock,
                    tint = NodexaPalette.Teal,
                    title = "PIN lock & database encryption",
                    subtitle = "Always on · your 4-digit PIN unlocks the AES-256-GCM encrypted local database",
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Fingerprint,
                    tint = NodexaPalette.Teal,
                    title = "Biometric unlock",
                    subtitle = "Optional quick unlock alongside your PIN",
                    checked = settings.biometricEnabled,
                    onCheckedChange = { enabled ->
                        if (!enabled) {
                            security.disableBiometricUnlock()
                            update { it.copy(biometricEnabled = false) }
                        } else {
                            com.bvmdebu.nodexa.app.platform.authenticateBiometric { approved ->
                                val ok = approved && security.enableBiometricUnlock(
                                    ::protectBiometricToken,
                                )
                                update { it.copy(biometricEnabled = ok) }
                            }
                        }
                    },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingNav(
                    icon = Icons.Rounded.LockOpen,
                    tint = NodexaPalette.Teal,
                    title = "Lock now",
                    subtitle = "Require your PIN to continue",
                    onClick = onLockNow,
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingNav(
                    icon = Icons.Rounded.Key,
                    tint = NodexaPalette.TextSoft,
                    title = "Change PIN",
                    subtitle = "Rotates the database key under the new PIN",
                    onClick = {
                        pinError = null
                        pinFirst = null
                        pinEntry = ""
                        pinDialog = PinDialogMode.CHANGE_OLD
                    },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Shield,
                    tint = NodexaPalette.Amber,
                    title = "Window security",
                    subtitle = "Block screenshots and screen recording on Android",
                    checked = settings.windowSecurity,
                    onCheckedChange = { enabled -> update { it.copy(windowSecurity = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.KeyboardHide,
                    tint = NodexaPalette.Sky,
                    title = "Incognito keyboard",
                    subtitle = "Ask the keyboard not to learn what you type",
                    checked = settings.incognitoKeyboard,
                    onCheckedChange = { enabled -> update { it.copy(incognitoKeyboard = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingNav(
                    icon = Icons.Rounded.Key,
                    tint = NodexaPalette.Teal,
                    title = "Recovery passphrase",
                    subtitle = if (client.security.hasRecoveryPassphrase()) "Generate a new 12-digit passphrase (saves to nodexa passphrase.txt)" else "Create a 12-digit passphrase to reset your PIN",
                    onClick = {
                        if (client.security.hasRecoveryPassphrase()) {
                            confirmRecoveryRegen = true
                        } else {
                            recoveryCode = client.security.generateRecoveryPassphrase()
                        }
                    },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Image,
                    tint = NodexaPalette.Teal,
                    title = "Strip EXIF metadata",
                    subtitle = "Remove location and camera details from outgoing photos",
                    checked = settings.stripExif,
                    onCheckedChange = { enabled -> update { it.copy(stripExif = enabled) } },
                )
            }

            SettingsGroup("Battery", Icons.Rounded.BatterySaver, NodexaPalette.Green) {
                SettingToggle(
                    icon = Icons.Rounded.BatterySaver,
                    tint = NodexaPalette.Green,
                    title = "Battery saver",
                    subtitle = "Reduce background Tox traffic while idle",
                    checked = settings.batterySaver,
                    onCheckedChange = { enabled -> update { it.copy(batterySaver = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.BatteryFull,
                    tint = NodexaPalette.Amber,
                    title = "Keep alive in background",
                    subtitle = "Stay reachable while minimised",
                    checked = settings.backgroundKeepAlive,
                    onCheckedChange = { enabled -> update { it.copy(backgroundKeepAlive = enabled) } },
                )
                if (settings.batterySaver) {
                    Hairline(Modifier.padding(horizontal = 14.dp))
                    SettingChoices(
                        icon = Icons.Rounded.Timer,
                        tint = NodexaPalette.Green,
                        title = "Battery-saving timeout",
                        subtitle = "Idle limit before background activity pauses",
                        options = BatteryTimeouts.options,
                        selected = BatteryTimeouts.normalize(settings.batteryTimeout),
                        onSelect = { value -> update { it.copy(batteryTimeout = value) } },
                    )
                }
            }

            SettingsGroup("Network", Icons.Rounded.Public, NodexaPalette.Sky) {
                SettingChoices(
                    icon = Icons.Rounded.Lan,
                    tint = NodexaPalette.Sky,
                    title = "Connection mode",
                    subtitle = "How Tox reaches other peers",
                    options = listOf("Hybrid", "UDP only", "TCP only"),
                    selected = connectionMode,
                    onSelect = { value ->
                        update {
                            it.copy(
                                hybridMode = value == "Hybrid",
                                forceUdpOnly = value == "UDP only",
                                forceTcpOnly = value == "TCP only",
                            )
                        }
                    },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Wifi,
                    tint = NodexaPalette.Teal,
                    title = "UDP",
                    subtitle = if (proxyActive(settings)) {
                        "Off automatically while a proxy is active"
                    } else {
                        "Use direct peer-to-peer datagrams when available"
                    },
                    checked = effectiveUdpEnabled(settings),
                    onCheckedChange = { enabled -> update { it.copy(udpEnabled = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Lan,
                    tint = NodexaPalette.Sky,
                    title = "Local discovery",
                    subtitle = "Find friends on the same local network",
                    checked = settings.localDiscovery,
                    onCheckedChange = { enabled -> update { it.copy(localDiscovery = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingNav(
                    icon = Icons.Rounded.Security,
                    tint = NodexaPalette.TextSoft,
                    title = "Proxy",
                    subtitle = proxyConfigOf(settings)?.let { "${it.type} · ${it.host}:${it.port} · UDP off" } ?: "Off — traffic goes directly",
                    onClick = { proxyOpen = true },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingChoices(
                    icon = Icons.Rounded.Refresh,
                    tint = NodexaPalette.Teal,
                    title = "Re-bootstrap timeout",
                    subtitle = "How long to wait offline before rotating bootstrap nodes",
                    options = ReconnectTimeouts.options,
                    selected = ReconnectTimeouts.normalize(settings.reconnectTimeout),
                    onSelect = { value -> update { it.copy(reconnectTimeout = value) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingToggle(
                    icon = Icons.Rounded.Wifi,
                    tint = NodexaPalette.Violet,
                    title = "Wi-Fi only",
                    subtitle = "Only connect to Tox relays on unmetered networks",
                    checked = settings.wifiOnly,
                    onCheckedChange = { enabled -> update { it.copy(wifiOnly = enabled) } },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingNav(
                    icon = Icons.Rounded.GraphicEq,
                    tint = NodexaPalette.TextSoft,
                    title = "Connection health",
                    subtitle = "UDP/TCP per friend and TCP relay status",
                    onClick = { healthOpen = true },
                )
                Hairline(Modifier.padding(horizontal = 14.dp))
                SettingNav(
                    icon = Icons.Rounded.Public,
                    tint = NodexaPalette.TextSoft,
                    title = "Bootstrap nodes",
                    subtitle = "Community nodes, your own nodes and automatic fallback",
                    onClick = { onNavigate(Screen.BootstrapNodes) },
                )
            }

            SettingsGroup("Maintenance", Icons.Rounded.Restore, NodexaPalette.Amber) {
                SettingNav(
                    icon = Icons.Rounded.Restore,
                    tint = NodexaPalette.TextSoft,
                    title = "Storage & maintenance",
                    subtitle = "Cache, database stats and test notification / ringtone",
                    onClick = { maintenanceOpen = true },
                )
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = NodexaPalette.TextDim,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "No cloud services · no accounts · no telemetry",
                    style = MaterialTheme.typography.labelSmall,
                    color = NodexaPalette.TextDim,
                )
            }
        }

        recoveryCode?.let { code ->
            RecoveryPassphraseDialog(code) { recoveryCode = null }
        }
        if (confirmRecoveryRegen) {
            AlertDialog(
                onDismissRequest = { confirmRecoveryRegen = false },
                containerColor = NodexaPalette.Surface,
                title = { Text("Generate a new recovery passphrase?") },
                text = {
                    Text(
                        "The previous 12-digit passphrase will stop working immediately. Save the new one after generating.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NodexaPalette.TextSoft,
                    )
                },
                confirmButton = {
                    GradientButton(
                        text = "Generate",
                        icon = Icons.Rounded.Refresh,
                        height = 42.dp,
                        onClick = {
                            confirmRecoveryRegen = false
                            recoveryCode = client.security.generateRecoveryPassphrase()
                        },
                    )
                },
                dismissButton = {
                    GlassButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { confirmRecoveryRegen = false },
                    )
                },
            )
        }

        if (quickRepliesOpen) {
            QuickRepliesDialog(
                initial = settings.quickCallReplies,
                onDismiss = { quickRepliesOpen = false },
                onSave = { encoded ->
                    quickRepliesOpen = false
                    scope.launch { client.saveSettings(settings.copy(quickCallReplies = encoded)) }
                },
            )
        }

        if (proxyOpen) {
            ProxyDialog(
                initial = settings,
                onDismiss = { proxyOpen = false },
                onSave = { type, host, port ->
                    proxyOpen = false
                    scope.launch {
                        client.saveSettings(client.settings.value.copy(proxyType = type, proxyHost = host, proxyPort = port))
                    }
                },
            )
        }
        if (healthOpen) {
            ConnectionHealthDialog(client) { healthOpen = false }
        }
        if (maintenanceOpen) {
            MaintenanceDialog(client) { maintenanceOpen = false }
        }

        pinDialog?.let { dialog ->
            PinDialog(
                title = when (dialog) {
                    PinDialogMode.CHANGE_OLD -> "Current PIN"
                    PinDialogMode.CHANGE_NEW -> if (pinFirst == null) "New PIN" else "Confirm new PIN"
                },
                subtitle = when (dialog) {
                    PinDialogMode.CHANGE_OLD -> "Verify it is you before rotating the key."
                    PinDialogMode.CHANGE_NEW -> "Four digits, chosen twice."
                },
                entry = pinEntry,
                error = pinError,
                onDigit = {
                    if (pinEntry.length < 4) pinEntry += it
                    if (pinEntry.length == 4) submitPin()
                },
                onDelete = {
                    if (pinEntry.isNotEmpty()) pinEntry = pinEntry.dropLast(1)
                    pinError = null
                },
                onDismiss = { pinDialog = null; resetPin() },
            )
        }
    }
}


@Composable
private fun QuickRepliesDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var replies by remember { mutableStateOf(decodeQuickReplies(initial)) }
    var newReply by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(340.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Quick replies", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Offered when you decline an incoming call with a message. Up to $MAX_QUICK_REPLIES replies.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                )
                replies.forEachIndexed { index, reply ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(NodexaPalette.Tint, RoundedCornerShape(12.dp))
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            reply,
                            style = MaterialTheme.typography.bodySmall,
                            color = NodexaPalette.Text,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        GlassIconButton(
                            Icons.Rounded.DeleteOutline,
                            "Remove reply",
                            { replies = replies.filterIndexed { i, _ -> i != index } },
                            size = 28.dp,
                            iconSize = 14.dp,
                            tint = NodexaPalette.Red,
                            container = Color.Transparent,
                            border = Color.Transparent,
                        )
                    }
                }
                if (replies.size < MAX_QUICK_REPLIES) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NodexaTextField(
                            value = newReply,
                            onValueChange = { newReply = it.take(120) },
                            modifier = Modifier.weight(1f),
                            placeholder = "Add a reply",
                        )
                        GlassIconButton(
                            Icons.Rounded.Add,
                            "Add reply",
                            {
                                val clean = newReply.trim()
                                if (clean.isNotEmpty()) {
                                    replies = (replies + clean).take(MAX_QUICK_REPLIES)
                                    newReply = ""
                                }
                            },
                            size = 38.dp,
                            iconSize = 18.dp,
                            tint = NodexaPalette.Teal,
                            container = NodexaPalette.Teal.copy(alpha = 0.12f),
                            border = NodexaPalette.Teal.copy(alpha = 0.30f),
                        )
                    }
                } else {
                    Text(
                        "Maximum of $MAX_QUICK_REPLIES replies reached.",
                        style = MaterialTheme.typography.labelSmall,
                        color = NodexaPalette.TextDim,
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = "Reset defaults",
                        height = 38.dp,
                        modifier = Modifier.weight(1f),
                        onClick = { replies = decodeQuickReplies(DEFAULT_QUICK_CALL_REPLIES) },
                    )
                    GlassButton(
                        text = "Cancel",
                        height = 38.dp,
                        modifier = Modifier.weight(1f),
                        container = Color.Transparent,
                        onClick = onDismiss,
                    )
                }
                GradientButton(
                    text = "Save replies",
                    icon = Icons.Rounded.Save,
                    enabled = replies.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSave(encodeQuickReplies(replies)) },
                )
            }
        }
    }
}

@Composable
private fun ProxyDialog(initial: NodexaSettings, onDismiss: () -> Unit, onSave: (String, String, Int) -> Unit) {
    var type by remember { mutableStateOf(ProxyTypes.normalize(initial.proxyType)) }
    var host by remember { mutableStateOf(initial.proxyHost) }
    var port by remember { mutableStateOf(if (initial.proxyPort > 0) initial.proxyPort.toString() else "") }
    var error by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(340.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Proxy", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Route Tox traffic through a SOCKS5 or HTTP proxy. UDP is turned off automatically while a proxy is active.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ProxyTypes.options.forEach { option ->
                        GlassChip(
                            text = option,
                            selected = type == option,
                            tint = NodexaPalette.Teal,
                            onClick = {
                                type = option
                                error = null
                            },
                        )
                    }
                }
                if (type != ProxyTypes.NONE) {
                    NodexaTextField(
                        value = host,
                        onValueChange = { host = it; error = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Host",
                        placeholder = "127.0.0.1 or proxy.example",
                    )
                    NodexaTextField(
                        value = port,
                        onValueChange = {
                            port = it.filter { ch -> ch.isDigit() }.take(5)
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Port",
                        placeholder = "9050 / 8080",
                    )
                }
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = "Cancel",
                        height = 40.dp,
                        modifier = Modifier.weight(1f),
                        container = Color.Transparent,
                        onClick = onDismiss,
                    )
                    GradientButton(
                        text = "Save proxy",
                        icon = Icons.Rounded.Check,
                        height = 40.dp,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            validateProxyConfig(type, host, port).fold(
                                onSuccess = { config -> onSave(type, config?.host ?: "", config?.port ?: 0) },
                                onFailure = { error = it.message ?: "Invalid proxy settings" },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TransportChip(label: String, active: Boolean) {
    val tint = if (active) NodexaPalette.Green else NodexaPalette.TextDim
    Text(
        label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = tint,
        modifier = Modifier
            .background(tint.copy(alpha = 0.12f), RoundedCornerShape(50))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun ConnectionHealthDialog(client: ToxClient, onDismiss: () -> Unit) {
    val contacts by client.contacts.collectAsState()
    val health by client.peerHealth.collectAsState()
    val relays by client.relays.collectAsState()
    val connection by client.connectionStatus.collectAsState()
    val scope = rememberCoroutineScope()
    var reconnecting by remember { mutableStateOf(false) }
    val friends = contacts.filter { !it.isGroup }
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(360.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(
                Modifier.heightIn(max = 700.dp).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Connection health", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    GlassIconButton(Icons.Rounded.Close, "Close", onDismiss, size = 30.dp, iconSize = 15.dp)
                }
                Text(
                    "Status ${connection.name.lowercase()} · ${health.size} peers monitored",
                    style = MaterialTheme.typography.labelSmall,
                    color = NodexaPalette.TextDim,
                )
                friends.forEach { friend ->
                    val h = health[friend.id]
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(NodexaPalette.Tint, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Avatar(friend.displayName, null, sizeDp = 28.dp, avatarKey = friend.avatarKey)
                        Text(
                            friend.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TransportChip("UDP", h?.udp == true)
                        TransportChip("TCP", h?.tcp == true)
                        Text(
                            if (h != null && h.latencyMs > 0) "${h.latencyMs} ms" else "offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.TextDim,
                        )
                    }
                }
                Hairline()
                Text("TCP relays", style = MaterialTheme.typography.titleSmall)
                relays.filter { it.connected }.forEach { relay ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .background(if (relay.connected) NodexaPalette.Green else NodexaPalette.TextDim, CircleShape),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${relay.host}:${relay.port}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (relay.connected) "${relay.latencyMs} ms" else "not connected",
                                style = MaterialTheme.typography.labelSmall,
                                color = NodexaPalette.TextDim,
                            )
                        }
                    }
                }
                Text(
                    "Reconnect and refresh bootstrap nodes from the sidebar menu.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NodexaPalette.TextDim,
                )
                GlassButton(
                    text = "Close",
                    modifier = Modifier.fillMaxWidth(),
                    container = Color.Transparent,
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun MaintenanceDialog(client: ToxClient, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var stats by remember { mutableStateOf<DatabaseStats?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var crashReport by remember { mutableStateOf(com.bvmdebu.nodexa.app.platform.readCrashReport()) }
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(Unit) { stats = client.databaseStats() }
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(340.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Storage & maintenance", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    GlassIconButton(Icons.Rounded.Close, "Close", onDismiss, size = 30.dp, iconSize = 15.dp)
                }
                stats?.let { s ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(NodexaPalette.Tint, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text("Local database", style = MaterialTheme.typography.labelMedium, color = NodexaPalette.TextSoft)
                        Text(
                            "${s.totalRows} rows · ${formatBytes(s.cacheBytes)} cached hub data",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            "Contacts ${s.contacts} · Messages ${s.messages} · Posts ${s.posts} · Stories ${s.stories} · Calls ${s.callRecords}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.TextDim,
                        )
                    }
                }
                crashReport?.let { report ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(NodexaPalette.Red.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Last crash report", style = MaterialTheme.typography.labelMedium, color = NodexaPalette.Red)
                        Text(
                            report.take(500),
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.TextSoft,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassButton(
                                text = "Copy report",
                                height = 34.dp,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    clipboard.setText(AnnotatedString(report))
                                    message = "Crash report copied"
                                },
                            )
                            GlassButton(
                                text = "Dismiss",
                                height = 34.dp,
                                modifier = Modifier.weight(1f),
                                container = Color.Transparent,
                                onClick = {
                                    com.bvmdebu.nodexa.app.platform.clearCrashReport()
                                    crashReport = null
                                },
                            )
                        }
                    }
                }
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Teal) }
                GradientButton(
                    text = "Clear cache",
                    icon = Icons.Rounded.DeleteSweep,
                    modifier = Modifier.fillMaxWidth(),
                    height = 40.dp,
                    onClick = {
                        scope.launch {
                            client.clearAppCache()
                            stats = client.databaseStats()
                            message = "Cache cleared"
                        }
                    },
                )
                GlassButton(
                    text = "Vacuum database",
                    icon = Icons.Rounded.Restore,
                    modifier = Modifier.fillMaxWidth(),
                    height = 40.dp,
                    onClick = {
                        scope.launch {
                            client.vacuumDatabase().onSuccess {
                                stats = it
                                message = "Database compacted · ${it.totalRows} rows"
                            }
                        }
                    },
                )
                GlassButton(
                    text = "Test notification",
                    icon = Icons.Rounded.Notifications,
                    modifier = Modifier.fillMaxWidth(),
                    height = 40.dp,
                    onClick = {
                        showTestNotification("Nodexa test notification", "Notifications are working on this device")
                        message = "Test notification sent"
                    },
                )
                GlassButton(
                    text = "Test ringtone",
                    icon = Icons.Rounded.VolumeUp,
                    modifier = Modifier.fillMaxWidth(),
                    height = 40.dp,
                    onClick = {
                        val current = client.settings.value
                        com.bvmdebu.nodexa.app.platform.playTone(
                            ToneLibrary.normalize(current.callRingtone, true),
                            ringtone = true,
                            loop = false,
                        )
                        message = "Playing ringtone preview"
                    },
                )
                GlassButton(text = "Close", modifier = Modifier.fillMaxWidth(), container = Color.Transparent, onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    icon: ImageVector,
    tint: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.padding(start = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = NodexaPalette.TextDim, modifier = Modifier.size(13.dp))
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = NodexaPalette.TextDim,
                letterSpacing = 0.7.sp,
            )
        }
        GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingToggle(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.TextSoft)
        }
        Spacer(Modifier.width(8.dp))
        NodexaSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingNav(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.TextSoft)
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = NodexaPalette.TextDim,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SettingInfo(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.TextSoft)
        }
    }
}

@Composable
private fun SettingChoices(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.TextSoft)
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            options.forEach { option ->
                GlassChip(
                    text = option,
                    selected = option == selected,
                    tint = NodexaPalette.Teal,
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}

@Composable
fun RecoveryPassphraseDialog(code: String, onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    var saved by remember { mutableStateOf(false) }
    val pretty = code.chunked(4).joinToString(" ")
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(340.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Your recovery passphrase", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Save this 12-digit passphrase somewhere safe. It is the only way to reset your PIN if you forget it and is not stored anywhere else.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NodexaPalette.Tint)
                        .border(1.dp, NodexaPalette.TintStroke, RoundedCornerShape(14.dp))
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        pretty,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                        color = NodexaPalette.Teal,
                    )
                }
                GradientButton(
                    text = "Download nodexa passphrase.txt",
                    icon = Icons.Rounded.Download,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val body = "Nodexa recovery passphrase\n\n$pretty\n\nKeep this file private. It can reset your Nodexa PIN.\n"
                        com.bvmdebu.nodexa.app.platform.saveTextFile("nodexa passphrase.txt", body) { saved = it }
                    },
                )
                if (saved) {
                    Text("Saved nodexa passphrase.txt", style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Teal)
                }
                GlassButton(
                    text = "Copy passphrase",
                    icon = Icons.Rounded.ContentCopy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { clipboard.setText(AnnotatedString(pretty)) },
                )
                GlassButton(
                    text = "Done",
                    modifier = Modifier.fillMaxWidth(),
                    container = Color.Transparent,
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
fun ToneSettingsScreen(client: ToxClient, ringtone: Boolean, onBack: () -> Unit) {
    val settings by client.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val options = ToneLibrary.options(ringtone)
    val current = ToneLibrary.normalize(if (ringtone) settings.callRingtone else settings.notificationSound, ringtone)
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = if (ringtone) "Call ringtone" else "Notification sound",
                subtitle = if (ringtone) "30-second NCS ringtones · bundled offline" else "Built-in tones · synthesized offline",
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    options.forEachIndexed { index, tone ->
                        if (index > 0) Hairline(Modifier.padding(horizontal = 14.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch {
                                        val s = client.settings.value
                                        client.saveSettings(
                                            if (ringtone) s.copy(callRingtone = tone.name)
                                            else s.copy(notificationSound = tone.name),
                                        )
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconTile(
                                Icons.Rounded.VolumeUp,
                                if (tone.name == current) NodexaPalette.Teal else NodexaPalette.TextSoft,
                                size = 36.dp,
                                corner = 12.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(tone.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (ringtone) "NCS · ${tone.credit.orEmpty()} · 30s" else "Notification tone",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NodexaPalette.TextSoft,
                                )
                            }
                            GlassIconButton(
                                Icons.Rounded.PlayArrow,
                                "Preview ${tone.name}",
                                { com.bvmdebu.nodexa.app.platform.playTone(tone.name, ringtone, false) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                tint = NodexaPalette.Teal,
                                container = NodexaPalette.Teal.copy(alpha = 0.10f),
                                border = NodexaPalette.Teal.copy(alpha = 0.25f),
                            )
                            Spacer(Modifier.width(6.dp))
                            if (tone.name == current) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = NodexaPalette.Teal, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            GlassButton(
                text = "Stop preview",
                icon = Icons.Rounded.Close,
                modifier = Modifier.fillMaxWidth(),
                height = 38.dp,
                container = Color.Transparent,
                onClick = { com.bvmdebu.nodexa.app.platform.stopTone() },
            )
            Text(
                if (ringtone) "30-second edits of popular NoCopyrightSounds tracks, bundled for offline playback and looped while a call rings. Music credit: NoCopyrightSounds (ncs.io) and the credited artists."
                else "Short offline-synthesized notification cues. They play once for each incoming message.",
                style = MaterialTheme.typography.labelSmall,
                color = NodexaPalette.TextDim,
            )
        }
    }
}

@Composable
fun LanguageScreen(client: ToxClient, onBack: () -> Unit) {
    val settings by client.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val current = AppLanguages.normalize(settings.language)
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = localizeLabel(current, "Language"),
                subtitle = "Choose the interface language",
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    AppLanguages.options.forEachIndexed { index, option ->
                        if (index > 0) Hairline(Modifier.padding(horizontal = 14.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch {
                                        client.saveSettings(client.settings.value.copy(language = option))
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconTile(Icons.Rounded.Language, if (option == current) NodexaPalette.Teal else NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(option, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    when (option) {
                                        "System" -> "Follow the system language"
                                        "English" -> "English"
                                        else -> "Interface strings are being translated — core navigation is already localized"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NodexaPalette.TextSoft,
                                )
                            }
                            if (option == current) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = NodexaPalette.Teal, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Text(
                "More languages and a complete translated string catalogue are on the way.",
                style = MaterialTheme.typography.labelSmall,
                color = NodexaPalette.TextDim,
            )
        }
    }
}

@Composable
fun BackupScreen(client: ToxClient, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var password by remember { mutableStateOf("") }
    var archive by remember { mutableStateOf<String?>(null) }
    var restoreText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }

    fun validate(): Boolean = validateBackupPassword(password).fold(
        onSuccess = {
            error = null
            true
        },
        onFailure = {
            error = it.message ?: "Invalid backup password"
            false
        },
    )

    LaunchedEffect(status) {
        if (status != null) {
            delay(3500)
            status = null
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = "Backup & restore",
                subtitle = "Password-encrypted local archive",
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Icons.Rounded.Shield, NodexaPalette.TextSoft, size = 56.dp, corner = 18.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Your data stays yours", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Nodexa has no cloud. Backups are encrypted into a portable archive on this device and restored only from that archive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NodexaPalette.TextSoft,
                        )
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Rounded.Key, NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Backup password", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "At least 8 characters and never only digits, so it can't match your PIN.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                    }
                    GlassPasswordField(
                        value = password,
                        onValueChange = {
                            password = it
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "Strong passphrase",
                    )
                    error?.let { message ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(NodexaPalette.Red.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = NodexaPalette.Red, modifier = Modifier.size(16.dp))
                            Text(message, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red)
                        }
                    }
                    status?.let { message ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(NodexaPalette.Teal.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NodexaPalette.Teal, modifier = Modifier.size(16.dp))
                            Text(message, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Teal)
                        }
                    }
                    GradientButton(
                        text = if (busy) "Working..." else "Create encrypted backup",
                        icon = Icons.Rounded.CloudUpload,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (validate()) {
                                busy = true
                                copied = false
                                scope.launch {
                                    client.exportBackup(password).fold(
                                        onSuccess = {
                                            archive = it
                                            error = null
                                            status = "Encrypted backup archive created"
                                        },
                                        onFailure = { error = it.message ?: "Could not create backup" },
                                    )
                                    busy = false
                                }
                            }
                        },
                    )
                    archive?.let { data ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = 170.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NodexaPalette.Tint)
                                .border(1.dp, NodexaPalette.TintStroke, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                        ) {
                            Text(
                                data.take(1200),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = NodexaPalette.TextSoft,
                                maxLines = 10,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        GradientButton(
                            text = "Save .ndxbkp file",
                            icon = Icons.Rounded.Download,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val suggested = com.bvmdebu.nodexa.core.model.backupFileName(
                                    kotlinx.datetime.Clock.System.now().toEpochMilliseconds(),
                                )
                                com.bvmdebu.nodexa.app.platform.saveTextFile(suggested, data) { saved ->
                                    if (saved) {
                                        error = null
                                        status = "Saved $suggested"
                                    } else {
                                        error = "Could not save the .ndxbkp file"
                                    }
                                }
                            },
                        )
                        Spacer(Modifier.height(6.dp))
                        GlassButton(
                            text = if (copied) "Copied archive" else "Copy archive instead",
                            icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                clipboard.setText(AnnotatedString(data))
                                copied = true
                                status = "Backup archive copied to clipboard"
                            },
                        )
                        Text(
                            "Store the .ndxbkp file somewhere safe. Restoring needs the same password. Only your own Social Hub posts and statuses are included when that option is enabled in Settings.",
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.TextDim,
                        )
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Rounded.CloudDownload, NodexaPalette.TextSoft, size = 42.dp, corner = 14.dp)
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Restore from backup", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Replaces this device's current profile data with the archive.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                    }
                    GlassButton(
                        text = "Open .ndxbkp file",
                        icon = Icons.Rounded.Upload,
                        modifier = Modifier.fillMaxWidth(),
                        height = 38.dp,
                        onClick = {
                            com.bvmdebu.nodexa.app.platform.pickTextFile { picked ->
                                if (picked != null) {
                                    restoreText = picked
                                    error = null
                                    status = "Loaded backup file"
                                } else {
                                    error = "No .ndxbkp file selected"
                                }
                            }
                        },
                    )
                    NodexaTextField(
                        value = restoreText,
                        onValueChange = {
                            restoreText = it
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "NDXBKP1:...",
                        singleLine = false,
                        minLines = 3,
                        textStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    )
                    GlassButton(
                        text = if (busy) "Restoring..." else "Restore backup",
                        icon = Icons.Rounded.Restore,
                        modifier = Modifier.fillMaxWidth(),
                        contentColor = NodexaPalette.Sky,
                        container = NodexaPalette.Sky.copy(alpha = 0.08f),
                        borderColor = NodexaPalette.Sky.copy(alpha = 0.24f),
                        onClick = {
                            if (restoreText.isBlank()) {
                                error = "Paste a backup archive first"
                            } else if (validate()) {
                                confirmRestore = true
                            }
                        },
                    )
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Rounded.Lock, NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Included in every backup", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "A single portable, password-encrypted archive",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    backupIncluded().forEachIndexed { index, item ->
                        if (index > 0) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(NodexaPalette.Hairline))
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(item.second, contentDescription = null, tint = item.third, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(9.dp))
                            Text(item.first, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Text)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            containerColor = NodexaPalette.Surface,
            title = { Text("Restore this backup?") },
            text = {
                Text(
                    "This replaces your current profile, chats, contacts, groups and settings on this device. This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NodexaPalette.TextSoft,
                )
            },
            confirmButton = {
                GradientButton(
                    text = "Restore",
                    icon = Icons.Rounded.Restore,
                    height = 42.dp,
                    gradient = listOf(NodexaPalette.Sky, NodexaPalette.Blue),
                    onClick = {
                        confirmRestore = false
                        busy = true
                        scope.launch {
                            client.restoreBackup(password, restoreText).fold(
                                onSuccess = {
                                    status = "Backup restored successfully"
                                    error = null
                                    restoreText = ""
                                },
                                onFailure = { error = it.message ?: "Could not restore backup" },
                            )
                            busy = false
                        }
                    },
                )
            },
            dismissButton = {
                GlassButton(
                    text = "Cancel",
                    icon = Icons.Rounded.Close,
                    height = 42.dp,
                    onClick = { confirmRestore = false },
                )
            },
        )
    }
}

@Composable
private fun backupIncluded(): List<Triple<String, ImageVector, Color>> = listOf(
    Triple("Chats & messages", Icons.Rounded.ChatBubble, NodexaPalette.TextSoft),
    Triple("Contacts & friend requests", Icons.Rounded.Person, NodexaPalette.TextSoft),
    Triple("Private groups & members", Icons.Rounded.Groups, NodexaPalette.TextSoft),
    Triple("Profile, Tox ID & settings", Icons.Rounded.Save, NodexaPalette.TextSoft),
    Triple("Call & conference history", Icons.Rounded.Call, NodexaPalette.TextSoft),
    Triple("Your Social Hub posts & statuses (Settings toggle)", Icons.Rounded.Explore, NodexaPalette.TextSoft),
)

@Composable
internal fun GlassPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Password",
) {
    var visible by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .clip(shape)
            .background(NodexaPalette.TintSoft)
            .border(1.dp, NodexaPalette.TintStroke, shape)
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Rounded.Lock,
            contentDescription = null,
            tint = NodexaPalette.TextSoft,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f).padding(vertical = 14.dp),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = NodexaPalette.Text),
            cursorBrush = SolidColor(NodexaPalette.Teal),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = NodexaPalette.TextDim,
                        )
                    }
                    inner()
                }
            },
        )
        GlassIconButton(
            icon = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = if (visible) "Hide password" else "Show password",
            onClick = { visible = !visible },
            size = 34.dp,
            iconSize = 17.dp,
            tint = NodexaPalette.TextSoft,
            container = Color.Transparent,
            border = Color.Transparent,
        )
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { NodexaTopBar(title = "About", subtitle = "Version 0.2.0", onBack = onBack) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(76.dp)
                            .background(
                                Brush.linearGradient(listOf(NodexaPalette.Teal, NodexaPalette.Sky, NodexaPalette.Violet)),
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.ChatBubble,
                            contentDescription = null,
                            tint = NodexaPalette.TealDeep,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Nodexa", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Private messaging, peer-to-peer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NodexaPalette.TextSoft,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        AboutPill("Serverless", Icons.Rounded.Public, NodexaPalette.Teal)
                        AboutPill("End-to-end", Icons.Rounded.Lock, NodexaPalette.Violet)
                        AboutPill("Open protocol", Icons.Rounded.Code, NodexaPalette.Sky)
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(14.dp)) {
                    AboutRow(
                        icon = Icons.Rounded.Public,
                        tint = NodexaPalette.Teal,
                        title = "No central servers",
                        body = "The only external touchpoint is the Tox DHT bootstrap nodes that help peers discover each other.",
                    )
                    Hairline(Modifier.padding(vertical = 10.dp))
                    AboutRow(
                        icon = Icons.Rounded.Lock,
                        tint = NodexaPalette.Violet,
                        title = "Encrypted by default",
                        body = "Messages, calls, files, posts, comments and stories are encrypted end-to-end between friends.",
                    )
                    Hairline(Modifier.padding(vertical = 10.dp))
                    AboutRow(
                        icon = Icons.Rounded.Person,
                        tint = NodexaPalette.Amber,
                        title = "No account, no phone number",
                        body = "Your identity is a Tox ID key pair generated and stored on this device.",
                    )
                    Hairline(Modifier.padding(vertical = 10.dp))
                    AboutRow(
                        icon = Icons.Rounded.Devices,
                        tint = NodexaPalette.Sky,
                        title = "One app, every platform",
                        body = "Built with Kotlin Multiplatform and Compose for Android and Desktop.",
                    )
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Rounded.Code, NodexaPalette.TextSoft, size = 38.dp, corner = 12.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Credits & license", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Standing on the shoulders of open source",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    CreditLine("c-toxcore", "Tox protocol engine · GPL-2.0")
                    CreditLine("Kotlin & Compose Multiplatform", "Cross-platform UI · Apache-2.0")
                    CreditLine("Inter typeface", "UI font · SIL Open Font License 1.1")
                    CreditLine("NCS ringtones", "On & On, Heroes Tonight, Invincible, My Heart, Sky High · 30s edits · NoCopyrightSounds")
                    Spacer(Modifier.height(8.dp))
                    Hairline()
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Nodexa is distributed under GPL-2.0 and builds on the work of the Tox and c-toxcore communities. Desktop and Android run the native c-toxcore engine; the internal WebAssembly preview uses a stub client for UI verification only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextSoft,
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = NodexaPalette.TextDim,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "No cloud · no tracking · no lock-in",
                    style = MaterialTheme.typography.labelSmall,
                    color = NodexaPalette.TextDim,
                )
            }
        }
    }
}

@Composable
private fun AboutPill(label: String, icon: ImageVector, tint: Color) {
    Row(
        Modifier
            .background(tint.copy(alpha = 0.12f), RoundedCornerShape(50))
            .border(1.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    body: String,
) {
    Row(verticalAlignment = Alignment.Top) {
        IconTile(icon, tint, size = 38.dp, corner = 12.dp)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(2.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.TextSoft)
        }
    }
}

@Composable
private fun CreditLine(name: String, detail: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(5.dp).background(NodexaPalette.Teal, CircleShape))
        Spacer(Modifier.width(9.dp))
        Column {
            Text(name, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.labelSmall, color = NodexaPalette.TextDim)
        }
    }
}

@Composable
fun LockScreen(
    onUnlock: (String) -> Unit,
    failureTick: Int = 0,
    biometricEnabled: Boolean = false,
    onBiometric: () -> Unit = {},
    onResetWithRecovery: suspend (String, String) -> Boolean = { _, _ -> false },
) {
    val lockScope = rememberCoroutineScope()
    var recoveryPass by remember { mutableStateOf("") }
    var recoveryNewPin by remember { mutableStateOf("") }
    var recoveryError by remember { mutableStateOf<String?>(null) }
    var recovering by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var showForgot by remember { mutableStateOf(false) }

    // A failed unlock comes back asynchronously (the PBKDF2 check runs off the
    // main thread), so the caller bumps failureTick to re-arm the error state.
    LaunchedEffect(failureTick) {
        if (failureTick > 0) {
            error = true
            pin = ""
        }
    }

    fun submit(candidate: String) {
        onUnlock(candidate)
        pin = ""
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(76.dp)
                .background(
                    Brush.linearGradient(listOf(NodexaPalette.Teal, NodexaPalette.Violet)),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (error) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                contentDescription = null,
                tint = NodexaPalette.TealDeep,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text("Nodexa is locked", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            "Enter your 4-digit PIN",
            style = MaterialTheme.typography.bodyMedium,
            color = NodexaPalette.TextSoft,
        )
        Spacer(Modifier.height(22.dp))
        GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(4) { index ->
                        val filled = index < pin.length
                        val dotSize by animateDpAsState(
                            targetValue = if (filled) 16.dp else 11.dp,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
                            label = "pinDot",
                        )
                        Box(
                            Modifier
                                .size(18.dp),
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
                if (error) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = NodexaPalette.Red,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            "Incorrect PIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.Red,
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                val keys = listOf(
                    "1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "del",
                )
                for (row in 0 until 4) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.padding(vertical = 5.dp),
                    ) {
                        for (col in 0 until 3) {
                            val key = keys[row * 3 + col]
                            Box(
                                Modifier
                                    .size(width = 58.dp, height = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (key.isEmpty()) Color.Transparent else NodexaPalette.Tint,
                                        RoundedCornerShape(14.dp),
                                    )
                                    .then(
                                        if (key.isNotEmpty()) Modifier.border(
                                            1.dp,
                                            NodexaPalette.TintStroke,
                                            RoundedCornerShape(14.dp),
                                        ) else Modifier,
                                    )
                                    .clickable(enabled = key.isNotEmpty()) {
                                        error = false
                                        when (key) {
                                            "del" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                            else -> {
                                                if (pin.length < 4) pin += key
                                                if (pin.length == 4) submit(pin)
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (key == "del") {
                                    Icon(
                                        Icons.Rounded.Backspace,
                                        contentDescription = "Delete",
                                        tint = NodexaPalette.TextSoft,
                                        modifier = Modifier.size(20.dp),
                                    )
                                } else if (key.isNotEmpty()) {
                                    Text(
                                        key,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = NodexaPalette.Text,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (biometricEnabled) {
            Spacer(Modifier.height(16.dp))
            GlassButton(
                text = "Unlock with biometrics",
                icon = Icons.Rounded.Fingerprint,
                modifier = Modifier.fillMaxWidth(),
                contentColor = NodexaPalette.Teal,
                onClick = onBiometric,
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                Icons.Rounded.Security,
                contentDescription = null,
                tint = NodexaPalette.TextDim,
                modifier = Modifier.size(12.dp),
            )
            Text(
                if (biometricEnabled) {
                    "Uses the system biometric prompt where available · PIN always works as fallback"
                } else {
                    "PIN unlocks this device only. The local database is encrypted with AES-256-GCM."
                },
                style = MaterialTheme.typography.labelSmall,
                color = NodexaPalette.TextDim,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Forgot PIN?",
            style = MaterialTheme.typography.labelSmall,
            color = NodexaPalette.TextSoft,
            modifier = Modifier.clickable { showForgot = true },
        )
    }

    if (showForgot) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showForgot = false }) {
            GlassCard(
                Modifier.width(320.dp).padding(8.dp),
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(
                    Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Reset PIN", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Enter your 12-digit recovery passphrase (saved from onboarding or Settings) to set a new 4-digit PIN and unlock the encrypted database.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextSoft,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    NodexaTextField(
                        value = recoveryPass,
                        onValueChange = {
                            recoveryPass = it.filter { ch -> ch.isDigit() }.take(12)
                            recoveryError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "12-digit recovery passphrase",
                        placeholder = "1234 5678 9012",
                    )
                    Spacer(Modifier.height(8.dp))
                    NodexaTextField(
                        value = recoveryNewPin,
                        onValueChange = {
                            recoveryNewPin = it.filter { ch -> ch.isDigit() }.take(4)
                            recoveryError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "New 4-digit PIN",
                        placeholder = "****",
                    )
                    recoveryError?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red)
                    }
                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = if (recovering) "Resetting..." else "Reset PIN & unlock",
                        icon = Icons.Rounded.Lock,
                        enabled = !recovering && recoveryPass.length == 12 && recoveryNewPin.length == 4,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            recovering = true
                            lockScope.launch {
                                val ok = onResetWithRecovery(recoveryPass, recoveryNewPin)
                                recovering = false
                                if (ok) {
                                    showForgot = false
                                    recoveryPass = ""
                                    recoveryNewPin = ""
                                } else {
                                    recoveryError = "Invalid passphrase — check your saved nodexa passphrase.txt"
                                }
                            }
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassButton(
                        text = "Close",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showForgot = false },
                    )
                }
            }
        }
    }
}


@Composable
private fun PinDialog(
    title: String,
    subtitle: String,
    entry: String,
    error: String?,
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            Modifier.width(320.dp).padding(8.dp),
            shape = RoundedCornerShape(22.dp),
        ) {
            Column(
                Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(4) { index ->
                        val filled = index < entry.length
                        val dotSize by animateDpAsState(
                            targetValue = if (filled) 14.dp else 10.dp,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
                            label = "pinDialogDot",
                        )
                        Box(
                            Modifier
                                .size(16.dp),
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
                // Fixed-height prompt slot: the keypad must not move when the
                // prompt text appears between the two entry passes.
                Box(
                    Modifier.height(34.dp).padding(top = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (error != null) {
                        Text(
                            error,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (
                                error.contains("Confirm") ||
                                error.contains("Re-enter") ||
                                error.contains("Enter your")
                            ) {
                                NodexaPalette.TextSoft
                            } else {
                                NodexaPalette.Red
                            },
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "del")
                for (row in 0 until 4) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(vertical = 3.dp),
                    ) {
                        for (col in 0 until 3) {
                            val key = keys[row * 3 + col]
                            Box(
                                Modifier
                                    .size(width = 56.dp, height = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (key.isEmpty()) Color.Transparent else NodexaPalette.Tint,
                                        RoundedCornerShape(12.dp),
                                    )
                                    .then(
                                        if (key.isNotEmpty()) Modifier.border(
                                            1.dp, NodexaPalette.TintStroke, RoundedCornerShape(12.dp),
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
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else if (key.isNotEmpty()) {
                                    Text(key, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                GlassButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
