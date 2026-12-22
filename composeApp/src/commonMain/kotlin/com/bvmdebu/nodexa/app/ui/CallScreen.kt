package com.bvmdebu.nodexa.app.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.bvmdebu.nodexa.app.platform.CallTone
import com.bvmdebu.nodexa.app.platform.playCallTone
import com.bvmdebu.nodexa.app.platform.setProximityScreenOff
import com.bvmdebu.nodexa.app.theme.LocalNodexaColors
import com.bvmdebu.nodexa.app.theme.NodexaDarkColors
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import com.bvmdebu.nodexa.app.ui.components.Avatar
import com.bvmdebu.nodexa.app.ui.components.GlassButton
import com.bvmdebu.nodexa.app.ui.components.GlassCard
import com.bvmdebu.nodexa.app.ui.components.GlassChip
import com.bvmdebu.nodexa.app.ui.components.GlassIconButton
import com.bvmdebu.nodexa.app.ui.components.formatDurationSeconds
import com.bvmdebu.nodexa.core.model.AudioRoutes
import com.bvmdebu.nodexa.core.model.CallInfo
import com.bvmdebu.nodexa.core.model.CallQualityProfile
import com.bvmdebu.nodexa.core.model.CallState
import com.bvmdebu.nodexa.core.model.callQualityProfile
import com.bvmdebu.nodexa.core.model.decodeQuickReplies
import com.bvmdebu.nodexa.core.model.displayName
import com.bvmdebu.nodexa.core.tox.ToxClient
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val CallBackdrop = Brush.linearGradient(
    listOf(Color(0xFF071421), Color(0xFF0D1B33), Color(0xFF1B1036), Color(0xFF071018)),
)

private val DangerGradient = listOf(Color(0xFFE5484D), Color(0xFFB91C1C))

@Composable
fun CallScreen(
    client: ToxClient,
    onMinimize: (() -> Unit)? = null,
) {
    val call by client.calls.collectAsState()
    val contacts by client.contacts.collectAsState()
    val groupMembers by client.groupMembers.collectAsState()
    val myName by client.myName.collectAsState()
    val muted by client.muted.collectAsState()
    val speakerOn by client.speakerOn.collectAsState()
    val audioRoute by client.audioRoute.collectAsState()
    val cameraOn by client.cameraOn.collectAsState()
    val settings by client.settings.collectAsState()
    val scope = rememberCoroutineScope()
    var remoteVideo by remember { mutableStateOf<ImageBitmap?>(null) }
    var localVideo by remember { mutableStateOf<ImageBitmap?>(null) }
    var seconds by remember { mutableIntStateOf(0) }
    var showStats by remember { mutableStateOf(false) }
    var routeOpen by remember { mutableStateOf(false) }
    var replyOpen by remember { mutableStateOf(false) }
    var waitingLeft by remember { mutableIntStateOf(30) }

    val current = call ?: return
    val contact = contacts.firstOrNull { it.id == current.contactId }
    val groupCall = current.conference && contacts.any { it.id == current.contactId && it.isGroup }
    val isConference = current.conference || contact?.isGroup == true
    val title = when {
        contact?.isGroup == true -> contact.displayName
        isConference -> "Conference call"
        else -> contact?.displayName ?: current.contactId
    }
    val participantIds = current.participants.ifEmpty {
        if (contact?.isGroup == true) {
            groupMembers[current.contactId].orEmpty().map { it.contactId }.filter { it != "me" }
        } else {
            listOf(current.contactId)
        }
    }
    val memberNames = remember(current.contactId, groupMembers) {
        groupMembers[current.contactId].orEmpty().associate { it.contactId to it.name }
    }

    LaunchedEffect(current.state, current.startedAt) {
        seconds = 0
        while (current.state == CallState.ACTIVE) {
            delay(1000)
            seconds++
        }
    }

    // Abstract sound cues: ringback for outgoing calls, ringtone for incoming ones.
    LaunchedEffect(current.state, current.outgoing) {
        if (current.state == CallState.RINGING || current.state == CallState.ACTIVE) {
            com.bvmdebu.nodexa.app.platform.requestMediaPermissions()
        }
        if (current.state == CallState.RINGING && !current.outgoing) {
            com.bvmdebu.nodexa.app.platform.playTone(
                com.bvmdebu.nodexa.core.model.ToneLibrary.normalize(settings.callRingtone, true),
                ringtone = true,
                loop = true,
            )
        } else {
            com.bvmdebu.nodexa.app.platform.stopTone()
        }
        when {
            current.state == CallState.RINGING && current.outgoing -> playCallTone(CallTone.RINGBACK)
            current.state == CallState.RINGING && !current.outgoing -> playCallTone(CallTone.RINGTONE)
        }
    }

    // ToxAV video media frames: render incoming I420 frames and stream local
    // camera frames while the camera toggle is on.
    LaunchedEffect(current.state, current.contactId, groupCall) {
        if (current.state == CallState.ACTIVE && current.video && (!current.conference || groupCall)) {
            val job = launch {
                client.callVideoFrames.collect { frame ->
                    com.bvmdebu.nodexa.app.platform.yuvToImageBitmap(
                        frame.width, frame.height, frame.y, frame.u, frame.v,
                    )?.let { remoteVideo = it }
                }
            }
            try {
                awaitCancellation()
            } finally {
                job.cancel()
                remoteVideo = null
            }
        } else {
            remoteVideo = null
        }
    }

    LaunchedEffect(current.state, current.video, cameraOn, current.conference, groupCall) {
        if (current.state == CallState.ACTIVE && current.video && cameraOn && (!current.conference || groupCall)) {
            com.bvmdebu.nodexa.app.platform.startCallVideoCapture { w, h, y, u, v ->
                scope.launch {
                    client.sendCallVideoFrame(w, h, y, u, v)
                    com.bvmdebu.nodexa.app.platform.yuvToImageBitmap(w, h, y, u, v)?.let { localVideo = it }
                }
            }
        } else {
            com.bvmdebu.nodexa.app.platform.stopCallVideoCapture()
            localVideo = null
        }
    }

    // Real ToxAV audio media frames: capture microphone PCM, send 20 ms frames,
    // and play decoded frames received from the peer.
    LaunchedEffect(current.state, current.contactId) {
        if (current.state == CallState.ACTIVE && (!current.conference || groupCall)) {
            val playbackJob = launch {
                client.callAudioFrames.collect { frame ->
                    com.bvmdebu.nodexa.app.platform.playCallAudioFrame(
                        frame.pcm, frame.sampleCount, frame.channels, frame.sampleRate,
                    )
                }
            }
            val started = com.bvmdebu.nodexa.app.platform.startCallAudio { pcm, count, rate ->
                if (!client.muted.value) {
                    scope.launch { client.sendCallAudioFrame(pcm, count, 1, rate) }
                }
            }
            try {
                awaitCancellation()
            } finally {
                playbackJob.cancel()
                com.bvmdebu.nodexa.app.platform.stopCallAudio()
            }
        } else {
            com.bvmdebu.nodexa.app.platform.stopCallAudio()
        }
    }

    // Proximity blanking engages for voice calls routed to the earpiece.
    val proximityHold = current.state == CallState.ACTIVE && !current.video && audioRoute == AudioRoutes.EARPIECE
    LaunchedEffect(proximityHold) { setProximityScreenOff(proximityHold) }
    DisposableEffect(Unit) {
        onDispose {
            setProximityScreenOff(false)
            com.bvmdebu.nodexa.app.platform.stopTone()
        }
    }

    // Countdown shown while waiting for an offline friend (30s ring timeout).
    LaunchedEffect(current.waiting, current.state) {
        waitingLeft = 30
        if (current.waiting && current.state == CallState.RINGING) {
            while (waitingLeft > 0) {
                delay(1000)
                waitingLeft--
            }
        }
    }

    // Calls stay a cinematic dark stage in both appearances, like native dialers.
    CompositionLocalProvider(
        LocalNodexaColors provides NodexaDarkColors,
        LocalContentColor provides NodexaDarkColors.text,
    ) {
    BoxWithConstraints(Modifier.fillMaxSize().background(CallBackdrop)) {
        val boundsWidthPx = constraints.maxWidth.toFloat()
        val boundsHeightPx = constraints.maxHeight.toFloat()
        Box(
            Modifier
                .size(360.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.radialGradient(listOf(NodexaPalette.Teal.copy(alpha = 0.22f), Color.Transparent)),
                    CircleShape,
                ),
        )
        Box(
            Modifier
                .size(420.dp)
                .align(Alignment.BottomEnd)
                .background(
                    Brush.radialGradient(listOf(NodexaPalette.Violet.copy(alpha = 0.22f), Color.Transparent)),
                    CircleShape,
                ),
        )

        if (remoteVideo != null && current.video && current.state == CallState.ACTIVE) {
            Image(
                bitmap = remoteVideo!!,
                contentDescription = "Remote video",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.58f),
            )
        }

        Column(
            Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onMinimize != null) {
                    GlassIconButton(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        contentDescription = "Minimize call",
                        onClick = onMinimize,
                        size = 38.dp,
                        iconSize = 18.dp,
                    )
                } else {
                    Spacer(Modifier.width(38.dp))
                }
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier
                        .background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(50))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = NodexaPalette.Teal,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        "End-to-end encrypted",
                        style = MaterialTheme.typography.labelSmall,
                        color = NodexaPalette.TextSoft,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (current.state == CallState.ACTIVE) {
                    GlassIconButton(
                        icon = Icons.Rounded.DataUsage,
                        contentDescription = if (showStats) "Hide call stats" else "Show call stats",
                        onClick = { showStats = !showStats },
                        size = 38.dp,
                        iconSize = 18.dp,
                        tint = if (showStats) NodexaPalette.Teal else NodexaPalette.Text,
                        container = if (showStats) NodexaPalette.Teal.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.07f),
                        border = if (showStats) NodexaPalette.Teal.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.10f),
                    )
                } else {
                    Spacer(Modifier.width(38.dp))
                }
            }

            if (isConference) {
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = NodexaPalette.Violet,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    when (current.state) {
                        CallState.RINGING -> "Ringing participants · ${participantIds.size + 1} seats"
                        CallState.ACTIVE -> "${formatDurationSeconds(seconds)} · ${participantIds.size + 1} participants · ${if (current.video) "Video" else "Voice"}"
                        CallState.ENDED -> "Call ended"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val tiles = listOf(ParticipantTile("me", myName, true)) + participantIds.map { id ->
                        ParticipantTile(
                            id = id,
                            name = if (id == "me") "You" else memberNames[id]?.takeIf { it.isNotBlank() }
                                ?: contacts.firstOrNull { it.id == id }?.name
                                ?: id,
                            isMe = false,
                        )
                    }
                    tiles.chunked(2).forEach { pair ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { tile ->
                                ParticipantTileCard(
                                    tile = tile,
                                    active = current.state == CallState.ACTIVE,
                                    video = current.video,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PulsingAvatar(
                            name = title,
                            ringing = current.state == CallState.RINGING && !current.waiting,
                        )
                        Spacer(Modifier.height(22.dp))
                        Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            when {
                                current.state == CallState.RINGING && current.outgoing && current.waiting ->
                                    "Waiting for $title to come online…"
                                current.state == CallState.RINGING && current.outgoing -> "Ringing..."
                                current.state == CallState.RINGING -> "Incoming ${if (current.video) "video" else "voice"} call"
                                current.state == CallState.ACTIVE -> {
                                    val mode = if (current.video) "Video call" else "Voice call"
                                    "${formatDurationSeconds(seconds)} · $mode"
                                }
                                else -> "Call ended"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = NodexaPalette.Teal,
                        )
                        if (current.waiting && current.state == CallState.RINGING && current.outgoing) {
                            Spacer(Modifier.height(14.dp))
                            Column(
                                Modifier
                                    .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 16.dp, vertical = 11.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    "${waitingLeft}s until this is logged as missed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NodexaPalette.TextSoft,
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "They'll connect as soon as they're back online.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NodexaPalette.TextDim,
                                )
                            }
                        }
                        if (contact?.about?.isNotBlank() == true) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                contact.about,
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                        if (current.video && current.state == CallState.ACTIVE && !cameraOn) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                Modifier
                                    .background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(50))
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.VideocamOff,
                                    contentDescription = null,
                                    tint = NodexaPalette.Red,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    "Camera off",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NodexaPalette.TextSoft,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            CallControls(
                current = current,
                video = current.video,
                muted = muted,
                audioRoute = audioRoute,
                cameraOn = cameraOn,
                onAnswer = { scope.launch { client.answerCall() } },
                onEnd = {
                    playCallTone(CallTone.END)
                    scope.launch { client.endCall() }
                },
                onMute = { scope.launch { client.toggleMute() } },
                onRoute = { routeOpen = !routeOpen },
                onReplyWithMessage = { replyOpen = true },
                onCamera = { scope.launch { client.toggleCamera() } },
            )
            Spacer(Modifier.height(10.dp))
        }

        if ((!current.conference || groupCall) && current.video && (current.state == CallState.ACTIVE || current.state == CallState.RINGING)) {
            SelfViewPip(
                cameraOn = cameraOn,
                localVideo = localVideo,
                boundsWidthPx = boundsWidthPx,
                boundsHeightPx = boundsHeightPx,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 66.dp, end = 18.dp),
            )
        }

        if (showStats && current.state == CallState.ACTIVE) {
            CallStatsOverlay(
                profile = callQualityProfile(settings.callAudioQuality, settings.callVideoQuality, current.video),
                video = current.video,
                muted = muted,
                route = audioRoute,
                seconds = seconds,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 62.dp, start = 16.dp, end = 16.dp),
            )
        }

        if (routeOpen && current.state == CallState.ACTIVE) {
            GlassCard(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 118.dp),
                shape = RoundedCornerShape(50),
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AudioRoutes.options.forEach { route ->
                        GlassChip(
                            text = route,
                            selected = audioRoute == route,
                            tint = NodexaPalette.Teal,
                            onClick = {
                                scope.launch { client.setAudioRoute(route) }
                                routeOpen = false
                            },
                        )
                    }
                }
            }
        }

        if (replyOpen && current.state == CallState.RINGING && !current.outgoing) {
            QuickReplyDialog(
                replies = decodeQuickReplies(settings.quickCallReplies),
                onPick = { text ->
                    replyOpen = false
                    playCallTone(CallTone.END)
                    scope.launch { client.declineCallWithMessage(text) }
                },
                onDismiss = { replyOpen = false },
            )
        }
    }
    }
}

private data class ParticipantTile(val id: String, val name: String, val isMe: Boolean)

@Composable
private fun PulsingAvatar(name: String, ringing: Boolean) {
    val transition = rememberInfiniteTransition(label = "callPulse")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (ringing) 1.14f else 1.03f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulseScale",
    )
    val ringAlpha by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.12f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulseAlpha",
    )
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(188.dp)
                .scale(scale)
                .alpha(ringAlpha)
                .background(
                    Brush.radialGradient(listOf(NodexaPalette.Teal, Color.Transparent)),
                    CircleShape,
                ),
        )
        Box(
            Modifier
                .size(148.dp)
                .background(
                    Brush.linearGradient(listOf(NodexaPalette.Teal, NodexaPalette.Violet)),
                    CircleShape,
                )
                .padding(3.dp),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0B1526), CircleShape)
                    .padding(4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Avatar(name = name, status = null, sizeDp = 126.dp)
            }
        }
    }
}

@Composable
private fun ParticipantTileCard(
    tile: ParticipantTile,
    active: Boolean,
    video: Boolean,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier, shape = RoundedCornerShape(18.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (tile.isMe) NodexaPalette.Teal.copy(alpha = 0.14f) else NodexaPalette.Violet.copy(alpha = 0.12f),
                            Color.Transparent,
                        ),
                    ),
                )
                .padding(vertical = 16.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box {
                Avatar(name = if (tile.isMe) "You" else tile.name, status = null, sizeDp = 54.dp)
                if (!active) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(Color(0x66070B14), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (video) Icons.Rounded.Videocam else Icons.Rounded.Call,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (tile.isMe) "You" else tile.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                when {
                    tile.isMe -> "Host"
                    active -> if (video) "Connected · Video" else "Connected"
                    else -> "Invited"
                },
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    tile.isMe -> NodexaPalette.Teal
                    active -> NodexaPalette.Green
                    else -> NodexaPalette.TextDim
                },
            )
        }
    }
}

@Composable
private fun CallControls(
    current: CallInfo,
    video: Boolean,
    muted: Boolean,
    audioRoute: String,
    cameraOn: Boolean,
    onAnswer: () -> Unit,
    onEnd: () -> Unit,
    onMute: () -> Unit,
    onRoute: () -> Unit,
    onReplyWithMessage: () -> Unit,
    onCamera: () -> Unit,
) {
    when {
        current.state == CallState.RINGING && !current.outgoing -> {
            Column(
                Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GlassButton(
                    text = "Reply with message",
                    icon = Icons.Rounded.ChatBubble,
                    height = 38.dp,
                    onClick = onReplyWithMessage,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CallCircleButton(
                        icon = Icons.Rounded.Call,
                        contentDescription = "Answer call",
                        onClick = onAnswer,
                        size = 66.dp,
                        gradient = listOf(NodexaPalette.Green, NodexaPalette.Teal),
                        tint = NodexaPalette.TealDeep,
                    )
                    CallCircleButton(
                        icon = Icons.Rounded.CallEnd,
                        contentDescription = "Decline call",
                        onClick = onEnd,
                        size = 66.dp,
                        gradient = DangerGradient,
                        tint = Color.White,
                    )
                }
            }
        }
        current.state == CallState.RINGING -> {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                CallCircleButton(
                    icon = Icons.Rounded.CallEnd,
                    contentDescription = "Cancel call",
                    onClick = onEnd,
                    size = 66.dp,
                    gradient = DangerGradient,
                    tint = Color.White,
                )
            }
        }
        current.state == CallState.ACTIVE -> {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ControlToggle(
                    icon = if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = if (muted) "Unmute microphone" else "Mute microphone",
                    active = muted,
                    onClick = onMute,
                )
                ControlToggle(
                    icon = audioRouteIcon(audioRoute),
                    contentDescription = "Audio output: $audioRoute",
                    active = audioRoute != AudioRoutes.EARPIECE,
                    onClick = onRoute,
                )
                if (video) {
                    ControlToggle(
                        icon = if (cameraOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        contentDescription = if (cameraOn) "Turn camera off" else "Turn camera on",
                        active = cameraOn,
                        onClick = onCamera,
                    )
                }
                CallCircleButton(
                    icon = Icons.Rounded.CallEnd,
                    contentDescription = "End call",
                    onClick = onEnd,
                    size = 58.dp,
                    gradient = DangerGradient,
                    tint = Color.White,
                )
            }
        }
        else -> {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                CallCircleButton(
                    icon = Icons.Rounded.CallEnd,
                    contentDescription = "Close",
                    onClick = onEnd,
                    size = 62.dp,
                    gradient = DangerGradient,
                    tint = Color.White,
                )
            }
        }
    }
}

@Composable
private fun ControlToggle(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(54.dp)
            .background(
                if (active) NodexaPalette.Teal.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                CircleShape,
            )
            .border(
                1.dp,
                if (active) NodexaPalette.Teal.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
                CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (active) NodexaPalette.Teal else Color.White,
            modifier = Modifier.size(23.dp),
        )
    }
}

@Composable
private fun CallCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp,
    gradient: List<Color>,
    tint: Color,
) {
    Box(
        Modifier
            .size(size)
            .background(Brush.linearGradient(gradient), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size * 0.42f))
    }
}

private fun audioRouteIcon(route: String): ImageVector = when (route) {
    AudioRoutes.SPEAKER -> Icons.Rounded.VolumeUp
    AudioRoutes.HEADSET -> Icons.Rounded.Headset
    AudioRoutes.BLUETOOTH -> Icons.Rounded.Bluetooth
    else -> Icons.Rounded.Call
}

/** Draggable picture-in-picture self-view shown during video calls (camera preview is a stub). */
@Composable
private fun SelfViewPip(
    cameraOn: Boolean,
    localVideo: ImageBitmap?,
    boundsWidthPx: Float,
    boundsHeightPx: Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val pipWidthPx = with(density) { 96.dp.toPx() }
    val pipHeightPx = with(density) { 128.dp.toPx() }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier
            .offset { IntOffset(offset.x.roundToInt(), offset.y.roundToInt()) }
            .size(96.dp, 128.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        if (cameraOn) Color(0xFF115E59) else Color(0xFF1F2937),
                        Color(0xFF0D1B33),
                    ),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
            .pointerInput(boundsWidthPx, boundsHeightPx) {
                detectDragGestures { change, drag ->
                    change.consume()
                    offset = Offset(
                        x = (offset.x + drag.x).coerceIn(-(boundsWidthPx - pipWidthPx - 36f), 0f),
                        y = (offset.y + drag.y).coerceIn(-30f, (boundsHeightPx - pipHeightPx - 150f).coerceAtLeast(0f)),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (cameraOn && localVideo != null) {
            Image(
                bitmap = localVideo,
                contentDescription = "Self-view camera preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                if (cameraOn) Icons.Rounded.CameraAlt else Icons.Rounded.VideocamOff,
                contentDescription = if (cameraOn) "Self-view camera on" else "Self-view camera off",
                tint = if (cameraOn) Color.White else NodexaPalette.Red,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.height(5.dp))
            Text(
                if (cameraOn) "You" else "Camera off",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
            )
        }
        }
    }
}

@Composable
private fun CallStatsOverlay(
    profile: CallQualityProfile,
    video: Boolean,
    muted: Boolean,
    route: String,
    seconds: Int,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Call stats", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("LIVE", style = MaterialTheme.typography.labelSmall, color = NodexaPalette.Green)
            }
            StatLine("Duration", formatDurationSeconds(seconds))
            StatLine("Audio", "${profile.audioCodec} · ${profile.audioBitrateKbps} kbps")
            if (video && profile.videoCodec != null) {
                StatLine(
                    "Video",
                    "${profile.videoCodec} · ${profile.videoResolution} · ${profile.videoBitrateKbps} kbps · ${profile.videoFps} fps",
                )
            }
            StatLine("Route", route)
            StatLine("Transport", "UDP · end-to-end encrypted")
            VuMeterRow(muted)
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = NodexaPalette.TextDim,
            modifier = Modifier.width(66.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.labelSmall,
            color = NodexaPalette.TextSoft,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VuMeterRow(muted: Boolean) {
    val transition = rememberInfiniteTransition(label = "vu")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "VU",
            style = MaterialTheme.typography.labelSmall,
            color = NodexaPalette.TextDim,
            modifier = Modifier.width(66.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(10) { index ->
                val level by transition.animateFloat(
                    initialValue = 0.25f + (index % 3) * 0.1f,
                    targetValue = 1f - (index % 4) * 0.08f,
                    animationSpec = infiniteRepeatable(tween(320 + index * 30, delayMillis = index * 45), RepeatMode.Reverse),
                    label = "vuBar$index",
                )
                val lit = !muted && (index + 1) / 10f <= level
                Box(
                    Modifier
                        .width(7.dp)
                        .height(12.dp)
                        .background(
                            if (lit) (if (index >= 7) NodexaPalette.Amber else NodexaPalette.Teal) else Color.White.copy(alpha = 0.12f),
                            RoundedCornerShape(2.dp),
                        ),
                )
            }
        }
    }
}

@Composable
private fun QuickReplyDialog(replies: List<String>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(340.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Reply with message", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    GlassIconButton(Icons.Rounded.Close, "Close", onDismiss, size = 30.dp, iconSize = 15.dp)
                }
                Text(
                    "Declines the call and sends this message to the caller.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                )
                replies.forEach { reply ->
                    GlassButton(
                        text = reply,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onPick(reply) },
                    )
                }
                Text(
                    "Edit this list in Settings → Calls → Quick replies.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NodexaPalette.TextDim,
                )
            }
        }
    }
}

/** Floating call bar shown while a call is minimized. */
@Composable
fun CallMiniBar(client: ToxClient, onExpand: () -> Unit) {
    val call by client.calls.collectAsState()
    val contacts by client.contacts.collectAsState()
    val scope = rememberCoroutineScope()
    val current = call ?: return
    val contact = contacts.firstOrNull { it.id == current.contactId }
    val isConference = current.conference || contact?.isGroup == true
    val title = when {
        contact?.isGroup == true -> contact.displayName
        isConference -> "Conference call"
        else -> contact?.displayName ?: current.contactId
    }
    var seconds by remember(current.state) { mutableIntStateOf(0) }
    LaunchedEffect(current.state) {
        while (current.state == CallState.ACTIVE) {
            delay(1000)
            seconds++
        }
    }
    GlassCard(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        shape = RoundedCornerShape(50),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.padding(start = 2.dp).clickable(onClick = onExpand)) {
                Avatar(
                    name = if (isConference) title else title,
                    status = null,
                    sizeDp = 36.dp,
                    isGroup = isConference,
                    avatarKey = contact?.avatarKey,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).clickable(onClick = onExpand)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when (current.state) {
                        CallState.RINGING -> if (current.outgoing) "Ringing..." else "Incoming call"
                        CallState.ACTIVE -> formatDurationSeconds(seconds) + if (isConference) " · Conference" else " · Active"
                        else -> "Ended"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = NodexaPalette.Teal,
                )
            }
            GlassIconButton(
                icon = Icons.Rounded.Fullscreen,
                contentDescription = "Expand call",
                onClick = onExpand,
                size = 34.dp,
                iconSize = 16.dp,
                tint = NodexaPalette.Teal,
                container = NodexaPalette.Teal.copy(alpha = 0.12f),
                border = NodexaPalette.Teal.copy(alpha = 0.25f),
            )
            Spacer(Modifier.width(6.dp))
            GlassIconButton(
                icon = Icons.Rounded.CallEnd,
                contentDescription = "End call",
                onClick = {
                    playCallTone(CallTone.END)
                    scope.launch { client.endCall() }
                },
                size = 34.dp,
                iconSize = 16.dp,
                tint = NodexaPalette.Red,
                container = NodexaPalette.Red.copy(alpha = 0.14f),
                border = NodexaPalette.Red.copy(alpha = 0.28f),
            )
        }
    }
}

@Suppress("unused")
private val UnusedCallIcons = listOf(Icons.Rounded.CameraAlt, Icons.Rounded.Groups)
