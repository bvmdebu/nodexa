package com.bvmdebu.nodexa.app

import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bvmdebu.nodexa.app.platform.AddFriendPrefill
import com.bvmdebu.nodexa.app.platform.ExternalIntake
import com.bvmdebu.nodexa.app.platform.NodexaRuntime
import com.bvmdebu.nodexa.app.platform.authenticateBiometric
import com.bvmdebu.nodexa.app.platform.protectBiometricToken
import com.bvmdebu.nodexa.app.platform.unprotectBiometricToken
import com.bvmdebu.nodexa.app.platform.exitApp
import com.bvmdebu.nodexa.app.platform.postMessageNotification
import com.bvmdebu.nodexa.app.platform.requestNotificationPermission
import com.bvmdebu.nodexa.app.platform.setBackgroundService
import com.bvmdebu.nodexa.app.platform.setSecureWindow
import com.bvmdebu.nodexa.app.theme.NodexaTheme
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import com.bvmdebu.nodexa.app.theme.rememberSystemDarkTheme
import com.bvmdebu.nodexa.app.ui.components.GlassButton
import com.bvmdebu.nodexa.app.ui.components.GradientButton
import com.bvmdebu.nodexa.app.ui.AboutScreen
import com.bvmdebu.nodexa.app.ui.AddFriendScreen
import com.bvmdebu.nodexa.app.ui.ArchiveScreen
import com.bvmdebu.nodexa.app.ui.BackupScreen
import com.bvmdebu.nodexa.app.ui.BlockedScreen
import com.bvmdebu.nodexa.app.ui.CallMiniBar
import com.bvmdebu.nodexa.app.ui.CallScreen
import com.bvmdebu.nodexa.app.ui.AllContactsScreen
import com.bvmdebu.nodexa.app.ui.ChatScreen
import com.bvmdebu.nodexa.app.ui.BootstrapNodesScreen
import com.bvmdebu.nodexa.app.ui.ChatsScreen
import com.bvmdebu.nodexa.app.ui.NodexaBottomBar
import com.bvmdebu.nodexa.app.ui.ContactsScreen
import com.bvmdebu.nodexa.app.ui.FriendInfoScreen
import com.bvmdebu.nodexa.app.ui.FriendRequestsScreen
import com.bvmdebu.nodexa.app.ui.GroupInfoScreen
import com.bvmdebu.nodexa.app.ui.GroupsScreen
import com.bvmdebu.nodexa.app.ui.LockScreen
import com.bvmdebu.nodexa.app.ui.NewConferenceScreen
import com.bvmdebu.nodexa.app.ui.OnboardingScreen
import com.bvmdebu.nodexa.app.ui.PlatformBackHandler
import com.bvmdebu.nodexa.app.ui.LanguageScreen
import com.bvmdebu.nodexa.app.ui.ProfileScreen
import com.bvmdebu.nodexa.app.ui.RecentsScreen
import com.bvmdebu.nodexa.app.ui.SettingsScreen
import com.bvmdebu.nodexa.app.ui.SocialHubScreen
import com.bvmdebu.nodexa.app.ui.StoryEditorScreen
import com.bvmdebu.nodexa.app.ui.StoryViewerScreen
import com.bvmdebu.nodexa.app.ui.components.GlassBackground
import com.bvmdebu.nodexa.core.model.ConnectionStatus
import com.bvmdebu.nodexa.core.model.FontSizes
import com.bvmdebu.nodexa.core.tox.ToxEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import com.bvmdebu.nodexa.core.store.decodeChatSeenMarks
import com.bvmdebu.nodexa.core.store.encodeChatSeenMarks
import com.bvmdebu.nodexa.core.tox.createToxClient
import kotlinx.datetime.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Screen {
    data object Contacts : Screen
    data object Chats : Screen
    data object AllContacts : Screen
    data object BootstrapNodes : Screen
    data class Chat(val contactId: String) : Screen
    data object AddFriend : Screen
    data object Requests : Screen
    data object Blocked : Screen
    data object Archive : Screen
    data object Groups : Screen
    data class GroupInfo(val groupId: String) : Screen
    data class FriendInfo(val contactId: String) : Screen
    data object Profile : Screen
    data object Settings : Screen
    data object Language : Screen
    data object NotificationSound : Screen
    data object CallRingtone : Screen
    data object Backup : Screen
    data object About : Screen
    data object SocialHub : Screen
    data object StoryEditor : Screen
    data object Recents : Screen
    data object NewConference : Screen
    data class StoryViewer(val index: Int) : Screen
}

@Composable
fun App(
    initialScreen: Screen = Screen.Contacts,
    startLocked: Boolean = false,
    startOnboarding: Boolean = false,
) {
    val client = remember { createToxClient() }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by client.settings.collectAsState()
    val connection by client.connectionStatus.collectAsState()
    val call by client.calls.collectAsState()
    val systemDark = rememberSystemDarkTheme()
    val darkTheme = when (settings.themeMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }

    LaunchedEffect(settings.windowSecurity) {
        setSecureWindow(settings.windowSecurity)
    }
    DisposableEffect(client) {
        NodexaRuntime.client = client
        onDispose {
            if (NodexaRuntime.client === client) NodexaRuntime.client = null
        }
    }
    LaunchedEffect(settings.notificationsEnabled) {
        if (settings.notificationsEnabled) requestNotificationPermission()
    }
    DisposableEffect(settings.backgroundKeepAlive) {
        setBackgroundService(settings.backgroundKeepAlive)
        onDispose {
            if (settings.backgroundKeepAlive) setBackgroundService(false)
        }
    }
    LaunchedEffect(client) {
        client.events.collect { event ->
            val message = when (event) {
                is ToxEvent.MessageReceived -> {
                    val name = client.contacts.value.firstOrNull { it.id == event.contactId }?.name ?: "a friend"
                    "New message from $name"
                }
                is ToxEvent.FriendRequestReceived -> "New friend request"
                is ToxEvent.GroupInviteReceived -> "New group invite: ${event.invite.groupName}"
                is ToxEvent.IncomingCall -> {
                    val name = client.contacts.value.firstOrNull { it.id == event.contactId }?.name ?: "a friend"
                    "Incoming call from $name"
                }
                else -> null
            }
            if (message != null) snackbarHostState.showSnackbar(message)
        }
    }

    var backStack by remember { mutableStateOf(listOf<Screen>(initialScreen)) }
    val screen = backStack.last()
    // Top-level tabs reset the stack; everything else pushes so Back returns
    // to the exact screen the user came from.
    fun go(target: Screen) {
        // Visiting a chat / the calls list / requests is what "reads" a Recents
        // entry — persisted in settings so it stays cleared across restarts.
        when (target) {
            is Screen.Chat -> {
                val last = client.messages.value[target.contactId]?.lastOrNull()?.timestamp
                if (last != null) scope.launch {
                    val s = client.settings.value
                    val marks = decodeChatSeenMarks(s.recentsChatSeen).toMutableMap()
                    if (last > (marks[target.contactId] ?: 0L)) {
                        marks[target.contactId] = last
                        client.saveSettings(s.copy(recentsChatSeen = encodeChatSeenMarks(marks)))
                    }
                }
            }
            Screen.Recents -> scope.launch {
                val s = client.settings.value
                val now = Clock.System.now().toEpochMilliseconds()
                if (now > s.recentsCallsSeenAt) client.saveSettings(s.copy(recentsCallsSeenAt = now))
            }
            Screen.Requests -> scope.launch {
                val s = client.settings.value
                val now = Clock.System.now().toEpochMilliseconds()
                if (now > s.recentsRequestsSeenAt) client.saveSettings(s.copy(recentsRequestsSeenAt = now))
            }
            else -> Unit
        }
        backStack = if (target == Screen.Contacts || target == Screen.SocialHub || target == Screen.Recents) {
            listOf(target)
        } else {
            backStack + target
        }
    }
    fun goBack() {
        backStack = if (backStack.size > 1) backStack.dropLast(1) else listOf(Screen.Contacts)
    }

    LaunchedEffect(Unit) {
        ExternalIntake.pendingChatId?.let { chatId ->
            ExternalIntake.pendingChatId = null
            if (backStack.lastOrNull() != Screen.Chat(chatId)) backStack = backStack + Screen.Chat(chatId)
        }
        val pending = ExternalIntake.pendingText
        if (pending != null) {
            ExternalIntake.pendingText = null
            val candidate = Regex("tox:[0-9A-Fa-f]{76}").find(pending)?.value
                ?: Regex("\\b[0-9A-Fa-f]{76}\\b").find(pending)?.value
                ?: pending
            AddFriendPrefill.text = candidate
            backStack = backStack + Screen.AddFriend
        }
    }

    // PIN lock + database encryption are mandatory on persistent platforms:
    // a fresh install (or a legacy plaintext database) must complete setup.
    val setupRequired = remember {
        client.security.persistent && (!client.security.hasPin() || !client.security.isEncrypted())
    }
    var onboarding by remember { mutableStateOf(setupRequired || startOnboarding) }
    var locked by remember { mutableStateOf(startLocked || client.security.isEncrypted()) }
    var unlockTick by remember { mutableStateOf(0) }
    var callMinimized by remember { mutableStateOf(false) }
    var quitConfirmOpen by remember { mutableStateOf(false) }
    var recoveryDialogCode by remember { mutableStateOf<String?>(null) }
    val appFocus = remember { FocusRequester() }

    // System back (Android button/gesture) closes the top screen or asks before quitting when enabled.
    PlatformBackHandler(enabled = !onboarding && !locked && (backStack.size > 1 || settings.confirmQuit)) {
        if (backStack.size > 1) goBack() else quitConfirmOpen = true
    }
    // Desktop/hardware keyboard: Esc closes the top screen on the stack.
    LaunchedEffect(backStack.size, onboarding, locked) {
        if (!onboarding && !locked) runCatching { appFocus.requestFocus() }
    }

    // An encrypted database stays locked until the PIN unwraps it; only then
    // does the backend load (and persist) any data. During onboarding the
    // plaintext profile is seeded first so migrating it to encrypted form
    // keeps everything.
    LaunchedEffect(locked) {
        if (!locked) client.start()
    }
    LaunchedEffect(call == null) {
        if (call == null) callMinimized = false
    }

    LaunchedEffect(client, locked, settings.notificationsEnabled, settings.showNotificationContent) {
        client.events.collect { event ->
            if (event is ToxEvent.MessageReceived) {
                val contact = client.contacts.value.firstOrNull { it.id == event.contactId }
                val viewingChat = !locked && backStack.lastOrNull() == Screen.Chat(event.contactId)
                if (!viewingChat && settings.notificationsEnabled && contact?.muted != true && contact?.blocked != true) {
                    com.bvmdebu.nodexa.app.platform.playTone(
                        com.bvmdebu.nodexa.core.model.ToneLibrary.normalize(settings.notificationSound, false),
                        false,
                    )
                    val senderName = if (contact?.isGroup == true) {
                        val incoming = client.messages.value[event.contactId]?.lastOrNull { it.id == event.messageId }
                        val from = incoming?.senderName?.takeIf { it.isNotBlank() } ?: "Member"
                        "${contact.name} · $from"
                    } else {
                        contact?.name?.ifBlank { "Nodexa" } ?: "Nodexa"
                    }
                    postMessageNotification(
                        contactId = event.contactId,
                        sender = senderName,
                        text = event.text,
                        showContent = settings.showNotificationContent,
                    )
                }
            }
        }
    }

    NodexaTheme(
        darkTheme = darkTheme,
        accentKey = settings.accentColor,
        fontScale = FontSizes.scale(settings.fontSize),
    ) {
        GlassBackground(backdrop = settings.chatBackground) {
            Box(
                Modifier
                    .fillMaxSize()
                    .focusRequester(appFocus)
                    .focusable()
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown &&
                            event.key == Key.Escape &&
                            !onboarding && !locked &&
                            backStack.size > 1
                        ) {
                            goBack()
                            true
                        } else {
                            false
                        }
                    },
            ) {
                if (onboarding) {
                    OnboardingScreen(
                        client = client,
                        onComplete = { name, about, pin, biometric ->
                            val finish: (Boolean) -> Unit = { bioApproved ->
                                scope.launch {
                                    val result = withContext(Dispatchers.Default) {
                                        val security = client.security
                                        security.setPin(pin)
                                        if (!security.encryptWithPin(pin)) return@withContext null
                                        val bioReady = biometric && bioApproved &&
                                            security.enableBiometricUnlock(::protectBiometricToken)
                                        val code = security.generateRecoveryPassphrase() ?: ""
                                        code to bioReady
                                    }
                                    if (result != null) {
                                        client.setName(name)
                                        if (about.isNotBlank()) client.setAbout(about)
                                        client.saveSettings(client.settings.value.copy(biometricEnabled = result.second))
                                        onboarding = false
                                        locked = false
                                        if (result.first.isNotEmpty()) recoveryDialogCode = result.first
                                    }
                                }
                            }
                            if (biometric) authenticateBiometric(finish) else finish(false)
                        },
                    )
                } else if (locked) {
                    LockScreen(
                        failureTick = unlockTick,
                        biometricEnabled = settings.biometricEnabled,
                        onBiometric = {
                            authenticateBiometric { approved ->
                                if (!approved) {
                                    unlockTick++
                                } else {
                                    scope.launch {
                                        val unlocked = withContext(Dispatchers.Default) {
                                            client.security.unlockWithBiometric(::unprotectBiometricToken)
                                        }
                                        if (unlocked) locked = false else unlockTick++
                                    }
                                }
                            }
                        },
                        onResetWithRecovery = { pass, newPin ->
                            val ok = withContext(Dispatchers.Default) {
                                client.security.resetPinWithRecovery(pass, newPin)
                            }
                            if (ok) locked = false
                            ok
                        },
                        onUnlock = { candidate ->
                            // The PIN check is slow (210k PBKDF2 rounds) so it
                            // runs off the main thread; a bump of unlockTick
                            // tells the lock screen the attempt failed.
                            scope.launch {
                                val unlocked = withContext(Dispatchers.Default) {
                                    client.security.unlockWithPin(candidate)
                                }
                                if (unlocked) locked = false else unlockTick++
                            }
                        },
                    )
                } else if (call != null && !callMinimized) {
                    CallScreen(client = client, onMinimize = { callMinimized = true })
                } else {
                    // Gentle fade + lift between screens: quick enough to feel
                    // instant, enough motion to make navigation feel alive.
                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = {
                            (fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 48 }) togetherWith
                                fadeOut(tween(150))
                        },
                        label = "screen",
                    ) { s ->
                        Box(Modifier.fillMaxSize()) {
                            when (s) {
                                Screen.Contacts -> ContactsScreen(
                                    client = client,
                                    onOpenChat = { go(Screen.Chat(it)) },
                                    onNavigate = { go(it) },
                                )
                                Screen.Chats -> ChatsScreen(
                                    client = client,
                                    onBack = { goBack() },
                                    onOpenChat = { go(Screen.Chat(it)) },
                                    onAddChat = { go(Screen.AllContacts) },
                                )
                                Screen.AllContacts -> AllContactsScreen(
                                    client = client,
                                    onBack = { goBack() },
                                    onOpenChat = { go(Screen.Chat(it)) },
                                )
                                is Screen.Chat -> ChatScreen(
                                    client = client,
                                    contactId = s.contactId,
                                    onBack = { goBack() },
                                    enterToSend = settings.enterToSend,
                                    onOpenInfo = { id ->
                                        val contact = client.contacts.value.firstOrNull { it.id == id }
                                        go(if (contact?.isGroup == true) Screen.GroupInfo(id) else Screen.FriendInfo(id))
                                    },
                                )
                                Screen.AddFriend -> AddFriendScreen(
                                    client = client,
                                    onBack = { goBack() },
                                    onAdded = { go(Screen.Contacts) },
                                )
                                Screen.Requests -> FriendRequestsScreen(
                                    client = client,
                                    onBack = { goBack() },
                                )
                                Screen.Blocked -> BlockedScreen(
                                    client = client,
                                    onBack = { goBack() },
                                )
                                Screen.Archive -> ArchiveScreen(
                                    client = client,
                                    onBack = { goBack() },
                                    onOpenChat = { go(Screen.Chat(it)) },
                                )
                                Screen.Groups -> GroupsScreen(
                                    client = client,
                                    onBack = { goBack() },
                                    onOpenChat = { go(Screen.Chat(it)) },
                                    onOpenGroupInfo = { go(Screen.GroupInfo(it)) },
                                )
                                is Screen.GroupInfo -> GroupInfoScreen(
                                    client = client,
                                    groupId = s.groupId,
                                    onBack = { goBack() },
                                    onOpenChat = { go(Screen.Chat(it)) },
                                )
                                is Screen.FriendInfo -> FriendInfoScreen(
                                    client = client,
                                    contactId = s.contactId,
                                    onBack = { goBack() },
                                    onOpenChat = { go(Screen.Chat(it)) },
                                )
                                Screen.Profile -> ProfileScreen(
                                    client = client,
                                    onBack = { goBack() },
                                )
                                Screen.Settings -> SettingsScreen(
                                    client = client,
                                    onBack = { goBack() },
                                    onNavigate = { go(it) },
                                    onLockNow = { locked = true },
                                )
                                Screen.Language -> LanguageScreen(
                                    client = client,
                                    onBack = { goBack() },
                                )
                                Screen.NotificationSound -> com.bvmdebu.nodexa.app.ui.ToneSettingsScreen(
                                    client = client,
                                    ringtone = false,
                                    onBack = { goBack() },
                                )
                                Screen.CallRingtone -> com.bvmdebu.nodexa.app.ui.ToneSettingsScreen(
                                    client = client,
                                    ringtone = true,
                                    onBack = { goBack() },
                                )
                                Screen.Backup -> BackupScreen(
                                    client = client,
                                    onBack = { goBack() },
                                )
                                Screen.BootstrapNodes -> BootstrapNodesScreen(
                                    client = client,
                                    onBack = { goBack() },
                                )
                                Screen.About -> AboutScreen(onBack = { goBack() })
                                Screen.Recents -> RecentsScreen(
                                    client = client,
                                    onBack = { go(Screen.Contacts) },
                                    onNewConference = { go(Screen.NewConference) },
                                    bottomBar = {
                                        NodexaBottomBar(
                                            selected = "calls",
                                            showSocial = !settings.disableSocialHub,
                                            onNavigate = { go(it) },
                                            language = settings.language,
                                        )
                                    },
                                )
                                Screen.NewConference -> NewConferenceScreen(
                                    client = client,
                                    onBack = { goBack() },
                                )
                                Screen.SocialHub -> SocialHubScreen(
                                    client = client,
                                    onBack = { go(Screen.Contacts) },
                                    onOpenStory = { go(Screen.StoryViewer(it)) },
                                    onComposeStory = { go(Screen.StoryEditor) },
                                    onOpenChat = { go(Screen.Chat(it)) },
                                    bottomBar = {
                                        NodexaBottomBar(
                                            selected = "social",
                                            showSocial = !settings.disableSocialHub,
                                            onNavigate = { go(it) },
                                            language = settings.language,
                                        )
                                    },
                                )
                                Screen.StoryEditor -> StoryEditorScreen(
                                    client = client,
                                    onBack = { go(Screen.SocialHub) },
                                    onSaved = { go(Screen.SocialHub) },
                                )
                                is Screen.StoryViewer -> StoryViewerScreen(
                                    client = client,
                                    startIndex = s.index,
                                    onClose = { go(Screen.SocialHub) },
                                )
                            }
                        }
                    }

                    if (call != null && callMinimized) {
                        Box(Modifier.align(Alignment.BottomCenter)) {
                            CallMiniBar(client = client, onExpand = { callMinimized = false })
                        }
                    }
                }

                // Swipe in from the left edge to go back (touch or mouse drag).
                if (!onboarding && !locked && backStack.size > 1) {
                    var swipe by remember(backStack.size) { mutableStateOf(0f) }
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(16.dp)
                            .pointerInput(backStack.size) {
                                detectHorizontalDragGestures(
                                    onDragStart = { swipe = 0f },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        swipe += dragAmount
                                    },
                                    onDragEnd = {
                                        if (swipe > 72.dp.toPx()) goBack()
                                        swipe = 0f
                                    },
                                    onDragCancel = { swipe = 0f },
                                )
                            },
                    )
                }

                if (!locked && call == null) {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 16.dp, vertical = 56.dp),
                    )
                }
            }
        }

        recoveryDialogCode?.let { code ->
            com.bvmdebu.nodexa.app.ui.RecoveryPassphraseDialog(code) { recoveryDialogCode = null }
        }

        if (quitConfirmOpen) {
            AlertDialog(
                onDismissRequest = { quitConfirmOpen = false },
                containerColor = NodexaPalette.Surface,
                title = { Text("Quit Nodexa?") },
                text = {
                    Text(
                        "Messages and transfers in progress will stop. Queued messages are kept for the next launch.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        color = NodexaPalette.TextSoft,
                    )
                },
                confirmButton = {
                    GradientButton(
                        text = "Quit",
                        height = 42.dp,
                        onClick = {
                            quitConfirmOpen = false
                            exitApp()
                        },
                    )
                },
                dismissButton = {
                    GlassButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { quitConfirmOpen = false },
                    )
                },
            )
        }
    }
}
