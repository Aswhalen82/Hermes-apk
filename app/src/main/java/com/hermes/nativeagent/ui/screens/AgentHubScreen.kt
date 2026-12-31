package com.hermes.nativeagent.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.core.linux.ExternalAgentCatalog
import com.hermes.nativeagent.core.linux.ExternalAgentSpec
import com.hermes.nativeagent.core.linux.ExternalAgentStatus
import com.hermes.nativeagent.core.linux.UbuntuConstants
import com.hermes.nativeagent.ui.components.PortalPageHeader
import com.hermes.nativeagent.ui.components.PulsingDot
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel

private enum class AgentFilter(val label: String) {
    ALL("Semua"),
    INSTALLED("Terpasang"),
    WEB_UI("Web UI"),
    TERMINAL("Terminal")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentHubScreen(
    viewModel: MainViewModel,
    onOpenSidebar: () -> Unit,
    onOpenPalette: () -> Unit,
    onOpenLinux: () -> Unit,
    onOpenModels: () -> Unit
) {
    val linuxState by viewModel.linuxState.collectAsState()
    val agentStatuses by viewModel.externalAgents.collectAsState()
    val providers by viewModel.providers.collectAsState()
    val ext = HermesTokens.colors
    val context = LocalContext.current

    var selectedFilter by remember { mutableStateOf(AgentFilter.ALL) }
    var activeWebUi by remember { mutableStateOf<Pair<String, String>?>(null) }
    var uninstallTarget by remember { mutableStateOf<ExternalAgentSpec?>(null) }

    LaunchedEffect(linuxState.rootfsInstalled) {
        if (linuxState.rootfsInstalled) {
            viewModel.probeExternalAgents()
        }
    }

    val installedCount = remember(agentStatuses, linuxState.hermesInstalled) {
        agentStatuses.values.count { it.installed } + if (linuxState.hermesInstalled) 1 else 0
    }
    val filteredAgents = remember(selectedFilter, agentStatuses) {
        ExternalAgentCatalog.all.filter { spec ->
            val st = agentStatuses[spec.id]
            when (selectedFilter) {
                AgentFilter.ALL -> true
                AgentFilter.INSTALLED -> st?.installed == true
                AgentFilter.WEB_UI -> spec.webUiUrl != null
                AgentFilter.TERMINAL -> spec.webUiUrl == null
            }
        }
    }
    val nodeReady = linuxState.nodeVersion.removePrefix("v").substringBefore('.').toIntOrNull()?.let { it >= 22 } == true

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PortalPageHeader(
                title = "Agent Hub",
                subtitle = "$installedCount agen terpasang di Ubuntu 24.04 ARM64",
                onOpenSidebar = onOpenSidebar,
                onOpenPalette = onOpenPalette,
                actions = {
                    IconButton(
                        onClick = { viewModel.probeExternalAgents() },
                        enabled = linuxState.rootfsInstalled,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Pindai ulang agen",
                            tint = ext.textMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Status Banner
            item(key = "hero") {
                val primaryColor = MaterialTheme.colorScheme.primary
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ext.cardElevated,
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        primaryColor.copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Multi-Agent Runtime",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp
                                    )
                                )
                                Text(
                                    text = if (linuxState.rootfsInstalled) {
                                        "Pasang Hermes, DSH, OpenCode, Claude Code, Codex, Gemini CLI & Aider dalam satu Linux sandbox."
                                    } else {
                                        "Siapkan Ubuntu 24.04 ARM64 terlebih dahulu agar agen CLI dapat dipasang."
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = ext.textMuted
                                )
                            }
                        }

                        // Compact runtime pills
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item(key = "pill_ubuntu") {
                                HubStatusPill(
                                    label = if (linuxState.rootfsInstalled) "Ubuntu 24.04 ✓" else "Ubuntu belum siap",
                                    tint = if (linuxState.rootfsInstalled) ext.success else ext.warning
                                )
                            }
                            item(key = "pill_node") {
                                HubStatusPill(
                                    label = when {
                                        nodeReady -> "Node ${linuxState.nodeVersion} ✓"
                                        linuxState.nodeVersion.isNotBlank() -> "Node ${linuxState.nodeVersion} (lama)"
                                        else -> "Node 22 belum dipasang"
                                    },
                                    tint = if (nodeReady) ext.success else ext.warning
                                )
                            }
                            item(key = "pill_sync") {
                                HubStatusPill(
                                    label = if (linuxState.syncedProviderSummary.isNotBlank()) "API Tersinkron ✓" else "API belum sinkron",
                                    tint = if (linuxState.syncedProviderSummary.isNotBlank()) primaryColor else ext.textDim
                                )
                            }
                        }

                        // Progress bar while busy
                        AnimatedVisibility(visible = linuxState.busy) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = linuxState.currentTask.ifBlank { "Memproses..." },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = primaryColor
                                )
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }

                        // Quick action buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!linuxState.rootfsInstalled) {
                                Button(
                                    onClick = onOpenLinux,
                                    shape = RoundedCornerShape(99.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Siapkan Ubuntu", fontSize = 12.sp)
                                }
                            } else if (!nodeReady) {
                                Button(
                                    onClick = { viewModel.ensureNode22InUbuntu() },
                                    enabled = !linuxState.busy,
                                    shape = RoundedCornerShape(99.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Pasang Node 22", fontSize = 12.sp)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    if (providers.any { it.enabled }) viewModel.syncProviderToUbuntu(silent = false)
                                    else onOpenModels()
                                },
                                enabled = !linuxState.busy,
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    if (providers.any { it.enabled }) "Sync API Key" else "Atur Provider",
                                    fontSize = 12.sp
                                )
                            }
                        }

                        linuxState.lastError?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ext.dangerSoft,
                                border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = ext.danger,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Filter chips
            item(key = "filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AgentFilter.entries, key = { it.name }) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            shape = RoundedCornerShape(99.dp),
                            label = { Text(filter.label, fontSize = 12.sp) }
                        )
                    }
                }
            }

            // Pinned Hermes Agent card
            if (selectedFilter == AgentFilter.ALL ||
                selectedFilter == AgentFilter.WEB_UI ||
                (selectedFilter == AgentFilter.INSTALLED && linuxState.hermesInstalled)
            ) {
                item(key = "agent_hermes_core") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ext.cardSubtle,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "HM",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            "Hermes Agent",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        HubStatusPill(
                                            label = when {
                                                linuxState.gatewayHealthy -> "Live :8642"
                                                linuxState.hermesInstalled -> "Terpasang"
                                                else -> "Utama"
                                            },
                                            tint = if (linuxState.gatewayHealthy) ext.success else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        "NousResearch/hermes-agent • Python • Gateway :8642 & WebUI :9120",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = ext.textMuted
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onOpenLinux,
                                    shape = RoundedCornerShape(99.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Kelola Gateway", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { activeWebUi = "Hermes WebUI" to UbuntuConstants.WEBAPP_URL },
                                    enabled = linuxState.hermesInstalled,
                                    shape = RoundedCornerShape(99.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("WebUI :9120", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            // External Agents Cards
            items(filteredAgents, key = { "ext_${it.id}" }) { spec ->
                val status = agentStatuses[spec.id] ?: ExternalAgentStatus(id = spec.id)
                ExternalAgentCard(
                    spec = spec,
                    status = status,
                    rootfsReady = linuxState.rootfsInstalled,
                    globalBusy = linuxState.busy,
                    onInstall = { viewModel.installExternalAgent(spec.id) },
                    onUpdate = { viewModel.updateExternalAgent(spec.id) },
                    onUninstall = { uninstallTarget = spec },
                    onToggleWeb = {
                        if (spec.id == "dsh") {
                            if (status.webRunning || linuxState.dshWebRunning) viewModel.stopDshWeb()
                            else viewModel.startDshWeb()
                        }
                    },
                    onOpenWebUi = { url -> activeWebUi = spec.name to url },
                    onOpenTerminal = {
                        viewModel.runLinuxShellCommand("${spec.binaryName} --help | head -n 40")
                        onOpenLinux()
                    },
                    onOpenDocs = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(spec.docsUrl)))
                        }
                    }
                )
            }

            // Honest device caveat footer
            item(key = "hub_note") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ext.cardSubtle,
                    border = BorderStroke(1.dp, ext.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Catatan Instalasi",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ext.textMuted
                        )
                        Text(
                            "Semua agen berjalan di dalam Ubuntu 24.04 ARM64 lokal. Unduhan pertama (Node.js 22 + paket npm/uv) memerlukan koneksi internet stabil & ruang penyimpanan cukup. Cek log lengkap di menu Gateway & Ubuntu jika proses berhenti.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = ext.textDim
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    activeWebUi?.let { (title, url) ->
        WebUiDialog(
            url = url,
            title = title,
            onDismiss = { activeWebUi = null },
            onToast = { viewModel.showToast(it) }
        )
    }

    uninstallTarget?.let { spec ->
        AlertDialog(
            onDismissRequest = { uninstallTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Hapus ${spec.name}?") },
            text = {
                Text(
                    "Paket ${spec.packageRef} akan dihapus dari lingkungan Ubuntu. Konfigurasi provider & riwayat chat tetap aman.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        uninstallTarget = null
                        viewModel.uninstallExternalAgent(spec.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.danger)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { uninstallTarget = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ExternalAgentCard(
    spec: ExternalAgentSpec,
    status: ExternalAgentStatus,
    rootfsReady: Boolean,
    globalBusy: Boolean,
    onInstall: () -> Unit,
    onUpdate: () -> Unit,
    onUninstall: () -> Unit,
    onToggleWeb: () -> Unit,
    onOpenWebUi: (String) -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenDocs: () -> Unit
) {
    val ext = HermesTokens.colors
    val accent = Color(spec.accentHex)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.cardSubtle,
        border = BorderStroke(
            width = 1.dp,
            color = if (status.installed) accent.copy(alpha = 0.45f) else ext.border
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = spec.shortCode,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = spec.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (status.busy) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else if (status.installed) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Terpasang",
                                tint = ext.success,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = if (status.installed && status.version.isNotBlank()) {
                            "${spec.badge} • ${status.version}"
                        } else {
                            spec.badge
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = if (status.installed) ext.success else ext.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onOpenDocs,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Dokumentasi",
                        tint = ext.textDim,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = spec.description,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.5.sp),
                color = ext.textMuted
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.codeBg,
                border = BorderStroke(0.8.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = spec.packageRef,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.5.sp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (status.webRunning) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PulsingDot(ext.success, 6.dp)
                            Text("Web Live", fontSize = 10.sp, color = ext.success, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            HorizontalDivider(color = ext.border.copy(alpha = 0.5f))

            if (!status.installed) {
                Button(
                    onClick = onInstall,
                    enabled = rootfsReady && !globalBusy,
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (rootfsReady) "Pasang ${spec.name}" else "Siapkan Ubuntu Dulu", fontSize = 12.5.sp)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    spec.webUiUrl?.let { url ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onToggleWeb,
                                colors = if (status.webRunning) ButtonDefaults.buttonColors(containerColor = ext.danger)
                                else ButtonDefaults.buttonColors(),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    if (status.webRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (status.webRunning) "Stop Web" else "Start Web", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onOpenWebUi(url) },
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Buka UI", fontSize = 12.sp)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onOpenTerminal,
                            enabled = !globalBusy,
                            shape = RoundedCornerShape(99.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Terminal, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Uji CLI", fontSize = 11.5.sp)
                        }
                        OutlinedButton(
                            onClick = onUpdate,
                            enabled = !globalBusy,
                            shape = RoundedCornerShape(99.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Update, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Update", fontSize = 11.5.sp)
                        }
                        IconButton(
                            onClick = onUninstall,
                            enabled = !globalBusy,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus ${spec.name}",
                                tint = ext.danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubStatusPill(label: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.42f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
            color = tint,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
