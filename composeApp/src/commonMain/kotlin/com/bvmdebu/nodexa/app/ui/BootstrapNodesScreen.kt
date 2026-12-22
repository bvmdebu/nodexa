package com.bvmdebu.nodexa.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import com.bvmdebu.nodexa.app.ui.components.GlassButton
import com.bvmdebu.nodexa.app.ui.components.GlassCard
import com.bvmdebu.nodexa.app.ui.components.GlassIconButton
import com.bvmdebu.nodexa.app.ui.components.GradientButton
import com.bvmdebu.nodexa.app.ui.components.GradientCircleButton
import com.bvmdebu.nodexa.app.ui.components.Hairline
import com.bvmdebu.nodexa.app.ui.components.IconTile
import com.bvmdebu.nodexa.app.ui.components.NodexaSwitch
import com.bvmdebu.nodexa.app.ui.components.NodexaTextField
import com.bvmdebu.nodexa.app.ui.components.NodexaTopBar
import com.bvmdebu.nodexa.app.ui.components.SectionHeader
import com.bvmdebu.nodexa.app.ui.components.formatRelativeTime
import com.bvmdebu.nodexa.core.model.BootstrapNode
import com.bvmdebu.nodexa.core.model.NodexaSettings
import com.bvmdebu.nodexa.core.model.activeBootstrapNodes
import com.bvmdebu.nodexa.core.model.communityNodesFor
import com.bvmdebu.nodexa.core.model.decodeCustomBootstrapNodes
import com.bvmdebu.nodexa.core.model.encodeCustomBootstrapNodes
import com.bvmdebu.nodexa.core.model.parseBootstrapNodeInput
import com.bvmdebu.nodexa.core.model.parseNodesJson
import com.bvmdebu.nodexa.core.tox.ToxClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Dedicated bootstrap-node management page:
 * - community nodes (bundled 8 + a cached fresh directory from nodes.tox.chat)
 *   can be switched off together with the "Disable Community Nodes" switch,
 * - dynamic refresh validates nodes.tox.chat and falls back silently to bundled,
 * - users can add their own nodes manually or import a nodes.tox.chat JSON list,
 * - fallback order: custom -> fresh community -> bundled static.
 */
@Composable
fun BootstrapNodesScreen(client: ToxClient, onBack: () -> Unit) {
    val settings by client.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val customNodes = decodeCustomBootstrapNodes(settings.customBootstrapNodes)
    val communityDisabled = settings.communityNodesDisabled
    val communitySource = if (communityDisabled) {
        communityNodesFor(settings.copy(communityNodesDisabled = false))
    } else {
        communityNodesFor(settings)
    }
    val activeNodes = activeBootstrapNodes(settings)

    var showAdd by remember { mutableStateOf(false) }
    var newHost by remember { mutableStateOf("") }
    var newPort by remember { mutableStateOf("33445") }
    var newKey by remember { mutableStateOf("") }
    var addError by remember { mutableStateOf<String?>(null) }
    var showAllCommunity by remember { mutableStateOf(false) }
    var importOpen by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var refreshing by remember { mutableStateOf(false) }

    fun update(transform: (NodexaSettings) -> NodexaSettings) {
        scope.launch { client.saveSettings(transform(client.settings.value)) }
    }

    fun openAdd() {
        newHost = ""
        newPort = "33445"
        newKey = ""
        addError = null
        showAdd = true
    }

    fun submitAdd() {
        val parsed = parseBootstrapNodeInput(newHost, newPort, newKey)
        parsed.onFailure { addError = it.message ?: "Invalid node details" }
        parsed.onSuccess { node ->
            val current = decodeCustomBootstrapNodes(settings.customBootstrapNodes)
            if (current.any { it.host == node.host && it.port == node.port && it.publicKey == node.publicKey }) {
                addError = "This node is already in your list"
                return
            }
            update { it.copy(customBootstrapNodes = encodeCustomBootstrapNodes(current + node)) }
            showAdd = false
        }
    }

    fun refreshCommunity() {
        if (refreshing) return
        if (communityDisabled) {
            notice = "Community nodes are disabled — re-enable them to refresh the directory"
            return
        }
        refreshing = true
        scope.launch {
            client.refreshCommunityNodes().fold(
                onSuccess = { count -> notice = "Community list refreshed from nodes.tox.chat · $count nodes" },
                onFailure = { notice = it.message ?: "Refresh failed — using bundled nodes" },
            )
            refreshing = false
        }
    }

    LaunchedEffect(notice) {
        if (notice != null) {
            delay(3200)
            notice = null
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = "Bootstrap nodes",
                subtitle = if (activeNodes.isEmpty()) "No nodes active" else "${activeNodes.size} active · automatic fallback",
                onBack = onBack,
            )
        },
        floatingActionButton = {
            GradientCircleButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Add node",
                onClick = { openAdd() },
                size = 58.dp,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            notice?.let { message ->
                item(key = "notice") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(NodexaPalette.Teal.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(message, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Teal)
                    }
                }
            }

            item(key = "intro") {
                GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Rounded.Public, NodexaPalette.TextSoft, size = 40.dp, corner = 13.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Tox DHT bootstrap nodes", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "The only external touchpoint: they help peers discover each other. Each attempt tries a shuffled batch of ~5 nodes in fallback order: your nodes first, then the fresh community directory, then the bundled static list.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                    }
                }
            }

            if (activeNodes.isEmpty()) {
                item(key = "no-nodes-warning") {
                    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = NodexaPalette.Amber,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "No bootstrap nodes are active. You stay disconnected until you add your own node or re-enable the community nodes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.Amber,
                            )
                        }
                    }
                }
            }

            item(key = "community-header") {
                SectionHeader("Community nodes · ${communitySource.size}")
            }
            item(key = "community-card") {
                GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconTile(Icons.Rounded.Public, NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Disable Community Nodes", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Turn off all built-in and fetched nodes in one switch",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NodexaPalette.TextSoft,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            NodexaSwitch(
                                checked = communityDisabled,
                                onCheckedChange = { disabled ->
                                    update { it.copy(communityNodesDisabled = disabled) }
                                },
                            )
                        }
                        if (settings.communityNodesRefreshedAt > 0L && settings.fetchedCommunityNodes.isNotBlank()) {
                            Text(
                                "Fresh directory cached ${formatRelativeTime(settings.communityNodesRefreshedAt)} · bundled list stays as fallback",
                                style = MaterialTheme.typography.labelSmall,
                                color = NodexaPalette.Teal,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                            )
                        }
                        val visibleCommunity = if (!showAllCommunity && communitySource.size > 7) {
                            communitySource.take(5)
                        } else {
                            communitySource
                        }
                        Hairline(Modifier.padding(horizontal = 14.dp))
                        visibleCommunity.forEachIndexed { index, node ->
                            if (index > 0) Hairline(Modifier.padding(horizontal = 14.dp))
                            NodeRow(node = node, enabled = !communityDisabled, onRemove = null)
                        }
                        if (communitySource.size > 7) {
                            Hairline(Modifier.padding(horizontal = 14.dp))
                            Box(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                GlassButton(
                                    text = if (showAllCommunity) "Show fewer" else "Show all ${communitySource.size}",
                                    height = 34.dp,
                                    onClick = { showAllCommunity = !showAllCommunity },
                                )
                            }
                        }
                        Hairline(Modifier.padding(horizontal = 14.dp))
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GlassButton(
                                text = if (refreshing) "Refreshing…" else "Refresh list",
                                icon = Icons.Rounded.Refresh,
                                height = 38.dp,
                                modifier = Modifier.weight(1f),
                                contentColor = if (refreshing || communityDisabled) NodexaPalette.TextDim else NodexaPalette.Teal,
                                onClick = { refreshCommunity() },
                            )
                            GlassButton(
                                text = "Import JSON",
                                icon = Icons.Rounded.Upload,
                                height = 38.dp,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    importText = ""
                                    importError = null
                                    importOpen = true
                                },
                            )
                        }
                    }
                }
            }

            item(key = "custom-header") {
                SectionHeader("Your nodes · ${customNodes.size}")
            }
            if (customNodes.isEmpty()) {
                item(key = "custom-empty") {
                    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                Icons.Rounded.Public,
                                contentDescription = null,
                                tint = NodexaPalette.TextDim,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("No custom nodes yet", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Add your own nodes as backups — Nodexa rotates through all active nodes automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(customNodes, key = { "${it.host}:${it.port}:${it.publicKey}" }) { node ->
                    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        NodeRow(
                            node = node,
                            enabled = true,
                            onRemove = {
                                update {
                                    it.copy(
                                        customBootstrapNodes = encodeCustomBootstrapNodes(
                                            decodeCustomBootstrapNodes(it.customBootstrapNodes)
                                                .filterNot { n ->
                                                    n.host == node.host &&
                                                        n.port == node.port &&
                                                        n.publicKey == node.publicKey
                                                },
                                        ),
                                    )
                                }
                            },
                        )
                    }
                }
            }

            item(key = "fallback-note") {
                Text(
                    "Fallback order: custom nodes are tried first, then the fresh community directory (or bundled static nodes if no refresh succeeded). Disabling community nodes affects built-in and fetched nodes only — your own nodes stay active.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NodexaPalette.TextDim,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }
    }

    if (showAdd) {
        Dialog(onDismissRequest = { showAdd = false }) {
            GlassCard(
                Modifier.width(340.dp).padding(8.dp),
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Add a bootstrap node", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Use the details from a trusted node operator. The public key is 64 hex characters.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextSoft,
                    )
                    NodexaTextField(
                        value = newHost,
                        onValueChange = {
                            newHost = it
                            addError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Host",
                        placeholder = "tox.example.org or 203.0.113.5",
                    )
                    NodexaTextField(
                        value = newPort,
                        onValueChange = {
                            newPort = it.filter { ch -> ch.isDigit() }.take(5)
                            addError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Port",
                        placeholder = "33445",
                    )
                    NodexaTextField(
                        value = newKey,
                        onValueChange = {
                            newKey = it.trim()
                            addError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Public key",
                        placeholder = "64 hex characters",
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                        ),
                    )
                    addError?.let { message ->
                        Text(
                            message,
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.Red,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Cancel",
                            modifier = Modifier.weight(1f),
                            onClick = { showAdd = false },
                        )
                        GradientButton(
                            text = "Add node",
                            icon = Icons.Rounded.Add,
                            modifier = Modifier.weight(1f),
                            height = 44.dp,
                            onClick = { submitAdd() },
                        )
                    }
                }
            }
        }
    }

    if (importOpen) {
        Dialog(onDismissRequest = { importOpen = false }) {
            GlassCard(Modifier.width(350.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Import node list", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Paste a nodes.tox.chat JSON document (or any JSON with ipv4, port and public_key fields). Valid entries are added to your custom nodes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextSoft,
                    )
                    NodexaTextField(
                        value = importText,
                        onValueChange = {
                            importText = it
                            importError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "{\"nodes\":[ … ]}",
                        singleLine = false,
                        minLines = 5,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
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
                            onClick = { importOpen = false },
                        )
                        GradientButton(
                            text = "Import",
                            icon = Icons.Rounded.Upload,
                            height = 40.dp,
                            modifier = Modifier.weight(1f),
                            enabled = importText.isNotBlank(),
                            onClick = {
                                val parsed = parseNodesJson(importText)
                                if (parsed.isEmpty()) {
                                    importError = "No valid nodes found — check the JSON format"
                                } else {
                                    val current = decodeCustomBootstrapNodes(settings.customBootstrapNodes)
                                    val merged = (current + parsed).distinctBy { "${it.host}:${it.port}:${it.publicKey}" }
                                    val added = merged.size - current.size
                                    update { it.copy(customBootstrapNodes = encodeCustomBootstrapNodes(merged)) }
                                    importOpen = false
                                    notice = "Imported $added new node${if (added == 1) "" else "s"} (${parsed.size} valid)"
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
private fun NodeRow(
    node: BootstrapNode,
    enabled: Boolean,
    onRemove: (() -> Unit)?,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(7.dp)
                .background(
                    if (enabled) NodexaPalette.Green else NodexaPalette.TextDim,
                    CircleShape,
                ),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${node.host}:${node.port}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = if (enabled) NodexaPalette.Text else NodexaPalette.TextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${node.publicKey.take(16)}…${node.publicKey.takeLast(6)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = NodexaPalette.TextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onRemove != null) {
            Spacer(Modifier.width(6.dp))
            GlassIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Remove ${node.host}",
                onClick = onRemove,
                size = 34.dp,
                iconSize = 15.dp,
                tint = NodexaPalette.TextSoft,
                container = Color.Transparent,
                border = Color.Transparent,
            )
        } else if (!enabled) {
            Text(
                "OFF",
                style = MaterialTheme.typography.labelSmall,
                color = NodexaPalette.TextDim,
                letterSpacing = 0.8.sp,
            )
        }
    }
}
