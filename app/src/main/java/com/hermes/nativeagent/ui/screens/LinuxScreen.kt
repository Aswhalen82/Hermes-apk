package com.hermes.nativeagent.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.core.linux.LinuxRuntimeMode
import com.hermes.nativeagent.core.linux.UbuntuConstants
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinuxScreen(
    viewModel: MainViewModel,
    onOpenChat: () -> Unit,
    onOpenSidebar: (() -> Unit)? = null,
    onOpenPalette: (() -> Unit)? = null,
    onOpenAgentHub: (() -> Unit)? = null,
    onOpenModels: (() -> Unit)? = null
) {
    val state by viewModel.linuxState.collectAsState()
    val logs by viewModel.linuxLogs.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val providers by viewModel.providers.collectAsState()
    val ext = HermesTokens.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var chrootDraft by remember(settings.linuxChrootPath) { mutableStateOf(settings.linuxChrootPath) }
    var shellInput by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }
    var showWebUiDialog by remember { mutableStateOf(false) }

    val logListState = rememberLazyListState()
    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            logListState.animateScrollToItem(logs.lastIndex)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshLinuxStatus()
    }

    val freeGb = "%.1f GB".format(state.freeSpaceMb / 1024f)
    val lowDisk = state.freeSpaceMb in 1 until UbuntuConstants.MIN_RECOMMENDED_MB

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            com.hermes.nativeagent.ui.components.PortalPageHeader(
                title = "Runtime Ubuntu",
                subtitle = "Hermes Agent asli + Multi-Agent Hub (PRoot / chroot ARM64)",
                onOpenSidebar = onOpenSidebar,
                onOpenPalette = onOpenPalette,
                actions = {
                    IconButton(onClick = { viewModel.refreshLinuxStatus() }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Segarkan status", tint = ext.textMuted, modifier = Modifier.size(19.dp))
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
            // 1. Hardware & Status Overview Hero Card
            item {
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
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    colors = listOf(primaryColor.copy(alpha = 0.12f), androidx.compose.ui.graphics.Color.Transparent)
                                )
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Status Perangkat & Runtime",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = primaryColor
                            )
                            Text(
                                text = if (state.gatewayHealthy) "● Gateway Live" else "○ Idle",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp),
                                color = if (state.gatewayHealthy) ext.success else ext.textMuted
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item(key = "c_abi") {
                                StatusChip(
                                    label = if (state.abiSupported) "ARM64 ✓" else "ABI: ${state.primaryAbi}",
                                    ok = state.abiSupported
                                )
                            }
                            item(key = "c_disk") {
                                StatusChip(label = "Ruang: $freeGb", ok = !lowDisk)
                            }
                            item(key = "c_node") {
                                StatusChip(
                                    label = if (state.nodeVersion.isNotBlank()) "Node ${state.nodeVersion}" else "Node: belum",
                                    ok = state.nodeVersion.removePrefix("v").substringBefore('.').toIntOrNull()?.let { it >= 22 } == true
                                )
                            }
                            item(key = "c_gw") {
                                StatusChip(
                                    label = if (state.gatewayHealthy) "Gateway :8642" else "Gateway Mati",
                                    ok = state.gatewayHealthy
                                )
                            }
                        }
                        // Quick jump to Agent Hub & Custom API Sync
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onOpenAgentHub != null) {
                                Button(
                                    onClick = onOpenAgentHub,
                                    shape = RoundedCornerShape(99.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Terminal, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Agent Hub (DSH/OC)", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    if (providers.any { it.enabled }) viewModel.syncProviderToUbuntu(silent = false)
                                    else onOpenModels?.invoke()
                                },
                                enabled = !state.busy,
                                shape = RoundedCornerShape(99.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (providers.any { it.enabled }) "Sinkron API" else "Tambah API",
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        Text(
                            text = "Provider Ubuntu: " + state.syncedProviderSummary.ifBlank { "Belum disinkronkan (tambahkan di Models / Settings)" },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = if (state.syncedProviderSummary.isNotBlank()) ext.success else ext.textMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!state.abiSupported) {
                            WarningBanner("Perangkat ini bukan ARM64 (arm64-v8a). Mode Ubuntu Linux hanya mendukung perangkat 64-bit ARM; gunakan On-Device Agent di tab Chat.")
                        } else if (lowDisk) {
                            WarningBanner("Ruang penyimpanan tersisa $freeGb. Disarankan minimal 2,5 GB untuk Ubuntu 24.04 + Python 3.14 + hermes-agent.")
                        }
                        Text(
                            text = "Rootfs: ${state.rootfsPath}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                            color = ext.textDim,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        state.lastError?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ext.dangerSoft,
                                border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.danger,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Mode Selector (Non-Root PRoot vs Root Chroot)
            item {
                LinuxCard("Mode Linux (Root & Non-Root)") {
                    LinuxRuntimeMode.entries.forEach { mode ->
                        val selected = state.mode == mode
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else ext.codeBg,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else ext.border
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clickable(enabled = !state.busy) { viewModel.setLinuxRuntimeMode(mode) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    enabled = !state.busy,
                                    onClick = { viewModel.setLinuxRuntimeMode(mode) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        mode.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        mode.description,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = ext.textMuted
                                    )
                                }
                            }
                        }
                    }
                    if (state.mode == LinuxRuntimeMode.PROOT) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mode kompatibilitas PRoot (non-seccomp)", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Aktifkan hanya jika PRoot macet/crash di ROM tertentu",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = ext.textDim
                                )
                            }
                            Switch(
                                checked = state.prootNoSeccomp,
                                onCheckedChange = { viewModel.setProotNoSeccomp(it) }
                            )
                        }
                    } else {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = chrootDraft,
                                onValueChange = { chrootDraft = it },
                                label = { Text("Path Rootfs Ubuntu Chroot") },
                                placeholder = { Text(UbuntuConstants.DEFAULT_CHROOT_PATH) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { viewModel.setLinuxChrootPath(chrootDraft) },
                                shape = RoundedCornerShape(10.dp)
                            ) { Text("Simpan") }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = ext.border.copy(alpha = 0.5f))
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Jalankan Gateway otomatis", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Otomatis hidupkan Ubuntu Gateway saat aplikasi dibuka",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = ext.textDim
                            )
                        }
                        Switch(
                            checked = settings.linuxAutostart,
                            onCheckedChange = { viewModel.updateLinuxAutostart(it) }
                        )
                    }
                }
            }

            // 3. 4-Step Visual Installer Wizard
            item {
                LinuxCard("Wizard Instalasi (4 Langkah)") {
                    if (state.busy) {
                        Text(
                            text = state.currentTask.ifBlank { "Memproses..." },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        if (state.progressPct > 0) {
                            LinearProgressIndicator(
                                progress = { (state.progressPct / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = { viewModel.cancelLinuxTask() }) {
                            Text("Batalkan proses", color = ext.danger)
                        }
                        Spacer(Modifier.height(6.dp))
                    }

                    WizardStepRow(
                        step = 1,
                        title = "Ubuntu Base 24.04.5 ARM64",
                        subtitle = "Unduh ~30 MB dari Canonical & verifikasi SHA-256",
                        done = state.rootfsInstalled,
                        enabled = !state.busy && state.abiSupported,
                        actionLabel = if (state.rootfsInstalled) "Ulang" else "Unduh",
                        onAction = { viewModel.installLinuxRootfs() }
                    )
                    WizardStepRow(
                        step = 2,
                        title = "Dependensi Linux (apt)",
                        subtitle = "curl, git, SSL, C++, build-essential, ca-certificates",
                        done = state.depsInstalled,
                        enabled = !state.busy && state.rootfsInstalled,
                        actionLabel = if (state.depsInstalled) "Ulang" else "Pasang",
                        onAction = { viewModel.installLinuxDeps() }
                    )
                    WizardStepRow(
                        step = 3,
                        title = "NousResearch/hermes-agent",
                        subtitle = "Clone & instal CLI resmi + Python 3.14 via uv",
                        done = state.hermesInstalled,
                        enabled = !state.busy && state.rootfsInstalled,
                        actionLabel = if (state.hermesInstalled) "Reinstall" else "Pasang",
                        onAction = { viewModel.installLinuxHermes() }
                    )
                    WizardStepRow(
                        step = 4,
                        title = "Hermes Gateway Daemon",
                        subtitle = "Server lokal ${UbuntuConstants.GATEWAY_HOST}:${UbuntuConstants.GATEWAY_PORT}",
                        done = state.gatewayHealthy,
                        enabled = !state.busy && state.hermesInstalled,
                        actionLabel = if (state.gatewayRunning) "Stop" else "Start",
                        onAction = {
                            if (state.gatewayRunning) viewModel.stopLinuxGateway()
                            else viewModel.startLinuxGateway()
                        }
                    )

                    if (!(state.rootfsInstalled && state.depsInstalled && state.hermesInstalled)) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.runLinuxFullSetup() },
                            enabled = !state.busy && state.abiSupported,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pasang Otomatis Semua (Langkah 1–4)")
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Total unduhan awal sekitar 500 MB–1 GB (apt + Python 3.14 + dependensi hermes-agent). Disarankan memakai Wi-Fi.",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = ext.textDim
                        )
                    }
                }
            }

            // 4. Gateway Controls & Connect to Native Chat
            item {
                LinuxCard("Kontrol Gateway & Integrasi Chat") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        state.gatewayHealthy -> ext.success
                                        state.gatewayRunning -> ext.warning
                                        else -> ext.textDim
                                    }
                                )
                        )
                        Text(
                            text = state.gatewaySummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.gatewayHealthy) ext.success else ext.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (state.gatewayRunning) viewModel.stopLinuxGateway()
                                else viewModel.startLinuxGateway()
                            },
                            enabled = !state.busy && state.hermesInstalled,
                            shape = RoundedCornerShape(10.dp),
                            colors = if (state.gatewayRunning) {
                                ButtonDefaults.buttonColors(containerColor = ext.danger)
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (state.gatewayRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(if (state.gatewayRunning) "Hentikan" else "Mulai")
                        }
                        OutlinedButton(
                            onClick = { viewModel.probeLinuxGatewayHealth() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.NetworkCheck, null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Cek Health")
                        }
                        if (state.gatewayRunning) {
                            OutlinedButton(
                                onClick = { viewModel.restartLinuxGateway() },
                                enabled = !state.busy,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, "Restart Gateway", modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            viewModel.connectChatToUbuntuGateway()
                            onOpenChat()
                        },
                        enabled = state.hermesInstalled,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Link, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hubungkan ke Chat")
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.updateLinuxHermes() },
                            enabled = !state.busy && state.hermesInstalled,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Update, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Update Hermes", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { showWebUiDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Buka WebUI", fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tip: Jalankan `hermes webapp` di shell Ubuntu di bawah untuk mengaktifkan WebUI di ${UbuntuConstants.WEBAPP_URL}.",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = ext.textDim
                    )
                }
            }

            // 5. Interactive Ubuntu Shell
            item {
                LinuxCard("Shell Ubuntu Interaktif") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val presets = listOf(
                            "Alat Umum" to com.hermes.nativeagent.core.linux.UbuntuRuntimeManager.COMMON_TOOLS_CMD,
                            "hermes --version" to "hermes --version",
                            "hermes doctor" to "hermes doctor",
                            "uname -a" to "uname -a",
                            "ls -la /workspace" to "ls -la /workspace"
                        )
                        items(presets) { (label, cmd) ->
                            FilterChip(
                                selected = false,
                                enabled = !state.busy && state.rootfsInstalled,
                                onClick = { shellInput = cmd },
                                label = {
                                    Text(
                                        label,
                                        fontSize = 10.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = shellInput,
                            onValueChange = { shellInput = it },
                            leadingIcon = { Icon(Icons.Rounded.Terminal, null, modifier = Modifier.size(18.dp)) },
                            placeholder = { Text("root@hermes-ubuntu:~#", fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val cmd = shellInput.trim()
                                if (cmd.isNotEmpty()) {
                                    viewModel.runLinuxShellCommand(cmd)
                                    shellInput = ""
                                }
                            },
                            enabled = !state.busy && state.rootfsInstalled && shellInput.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Jalankan", modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    var proxyDraft by remember(settings.linuxHttpProxy) { mutableStateOf(settings.linuxHttpProxy) }
                    Text("Network Proxy (opsional)", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = proxyDraft,
                            onValueChange = { proxyDraft = it },
                            placeholder = { Text("http://127.0.0.1:7890", fontFamily = FontFamily.Monospace, fontSize = 11.5.sp) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { viewModel.updateLinuxHttpProxy(proxyDraft) },
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Simpan", fontSize = 12.sp) }
                    }
                }
            }

            // 6. Live Monospace Log Terminal
            item {
                LinuxCard("Log Terminal (${logs.size} baris)") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(logs.joinToString("\n")))
                                viewModel.showToast("Log disalin ke clipboard.")
                            },
                            enabled = logs.isNotEmpty()
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Salin", fontSize = 11.5.sp)
                        }
                        TextButton(
                            onClick = { viewModel.clearLinuxLogs() },
                            enabled = logs.isNotEmpty()
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bersihkan", fontSize = 11.5.sp)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.codeBg,
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier.fillMaxWidth().height(230.dp)
                    ) {
                        if (logs.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Belum ada log. Mulai instalasi atau jalankan perintah Ubuntu.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                                    color = ext.textDim
                                )
                            }
                        } else {
                            LazyColumn(
                                state = logListState,
                                contentPadding = PaddingValues(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                items(logs) { line ->
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.5.sp,
                                            lineHeight = 14.sp
                                        ),
                                        color = when {
                                            line.contains("✗") || line.contains("ERROR") -> ext.danger
                                            line.contains("✓") -> ext.success
                                            line.contains("[gw]") -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Reset Rootfs
            item {
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    enabled = !state.busy && state.rootfsInstalled,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.danger),
                    border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset Rootfs Ubuntu")
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Reset Rootfs Ubuntu?") },
            text = {
                Text(
                    "Semua file Linux, dependensi, dan instalasi hermes-agent di ${state.rootfsPath} akan dihapus. Sesi Chat native tetap aman.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetLinuxRootfs()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.danger)
                ) { Text("Hapus Rootfs") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showWebUiDialog) {
        WebUiDialog(
            url = UbuntuConstants.WEBAPP_URL,
            title = "Hermes WebUI",
            onDismiss = { showWebUiDialog = false },
            onToast = { viewModel.showToast(it) }
        )
    }
}

@Composable
private fun LinuxCard(title: String, content: @Composable () -> Unit) {
    val ext = HermesTokens.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.cardElevated,
        border = BorderStroke(1.dp, ext.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun StatusChip(label: String, ok: Boolean) {
    val ext = HermesTokens.colors
    val tint = if (ok) ext.success else ext.warning
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
            color = tint,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun WarningBanner(text: String) {
    val ext = HermesTokens.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ext.warning.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Rounded.WarningAmber, null, tint = ext.warning, modifier = Modifier.size(16.dp))
            Text(text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), color = ext.warning)
        }
    }
}

@Composable
private fun WizardStepRow(
    step: Int,
    title: String,
    subtitle: String,
    done: Boolean,
    enabled: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    val ext = HermesTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) ext.success else ext.textDim,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$step. $title",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = ext.textMuted
            )
        }
        OutlinedButton(
            onClick = onAction,
            enabled = enabled,
            shape = RoundedCornerShape(9.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(actionLabel, fontSize = 11.5.sp)
        }
    }
    if (step < 4) HorizontalDivider(color = ext.border.copy(alpha = 0.45f))
}
