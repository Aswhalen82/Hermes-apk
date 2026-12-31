package com.hermes.nativeagent.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.core.llm.RemoteModelInfo
import com.hermes.nativeagent.data.model.AgentMode
import com.hermes.nativeagent.data.model.ApiDialect
import com.hermes.nativeagent.data.model.ApprovalPolicy
import com.hermes.nativeagent.data.model.ProviderConfig
import com.hermes.nativeagent.data.model.ProviderPreset
import com.hermes.nativeagent.data.model.ProviderPresets
import com.hermes.nativeagent.data.model.ThemeMode
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onOpenSidebar: (() -> Unit)? = null,
    onOpenPalette: (() -> Unit)? = null
) {
    val settings by viewModel.settings.collectAsState()
    val providers by viewModel.providers.collectAsState()
    val testStatus by viewModel.testingStatus.collectAsState()
    val fetchedModels by viewModel.fetchedModels.collectAsState()
    val isFetchingModels by viewModel.isFetchingModels.collectAsState()
    val fetchModelsError by viewModel.fetchModelsError.collectAsState()
    val rootProbe by viewModel.rootProbe.collectAsState()
    val isProbingRoot by viewModel.isProbingRoot.collectAsState()
    val gatewayStatus by viewModel.gatewayStatus.collectAsState()
    val ext = HermesTokens.colors
    val clipboard = LocalClipboardManager.current

    var showPresetPicker by remember { mutableStateOf(false) }
    var editingProvider by remember { mutableStateOf<ProviderConfig?>(null) }
    var selectedPreset by remember { mutableStateOf<ProviderPreset?>(null) }
    var quickPickProvider by remember { mutableStateOf<ProviderConfig?>(null) }
    var showGatewayModelPicker by remember { mutableStateOf(false) }

    var gatewayUrl by remember(settings.remoteGatewayUrl) { mutableStateOf(settings.remoteGatewayUrl) }
    var gatewayModel by remember(settings.remoteGatewayModel) { mutableStateOf(settings.remoteGatewayModel) }
    var gatewayToken by remember { mutableStateOf("") }
    var chrootDraft by remember(settings.chrootPath) { mutableStateOf(settings.chrootPath) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            com.hermes.nativeagent.ui.components.PortalPageHeader(
                title = "Settings",
                subtitle = "Provider, model, desktop workspace, keamanan & tampilan",
                onOpenSidebar = onOpenSidebar,
                onOpenPalette = onOpenPalette
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mode Eksekusi
            item {
                SectionCard("Mode Eksekusi") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AgentMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.agentMode == mode,
                                onClick = { viewModel.updateMode(mode) },
                                label = { Text(mode.label, fontSize = 12.sp) }
                            )
                        }
                    }
                    if (settings.agentMode == AgentMode.REMOTE_GATEWAY) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Hubungkan ke endpoint OpenAI-compatible milik server Hermes Agent.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = gatewayUrl,
                            onValueChange = { gatewayUrl = it },
                            label = { Text("Gateway Base URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = gatewayModel,
                                onValueChange = { gatewayModel = it },
                                label = { Text("Model") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    viewModel.clearFetchedModels()
                                    viewModel.fetchModelsForRemoteGateway(gatewayUrl, gatewayToken)
                                    showGatewayModelPicker = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                            ) {
                                Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = gatewayToken,
                            onValueChange = { gatewayToken = it },
                            label = {
                                Text(if (viewModel.hasRemoteGatewayToken()) "Token (tersimpan)" else "Token / API Key")
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isInsecureRemoteHttp(gatewayUrl)) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "⚠ HTTP tidak terenkripsi. Pakai HTTPS atau VPN/Tailscale untuk host non-lokal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.warning
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.updateRemoteGateway(gatewayUrl, gatewayModel, gatewayToken)
                                    gatewayToken = ""
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Simpan Gateway")
                            }
                            OutlinedButton(
                                onClick = { viewModel.probeRemoteGateway(gatewayUrl, gatewayToken) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.NetworkCheck, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Cek Status")
                            }
                        }
                        gatewayStatus?.let { status ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = status,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (status.startsWith("✓")) ext.success else if (status.startsWith("✗")) ext.danger else ext.textMuted
                            )
                        }
                    }
                }
            }

            // Provider List & Auto-Fetch Models (also feeds Hermes Ubuntu / CLI agents)
            item {
                val linuxState by viewModel.linuxState.collectAsState()
                SectionCard("Provider AI & Custom API Key") {
                    Text(
                        text = if (settings.agentMode == AgentMode.REMOTE_GATEWAY) {
                            "Provider utama otomatis disinkronkan ke /root/.hermes/.env dan config.yaml saat kamu menjalankan Hermes Ubuntu."
                        } else {
                            "Tambahkan OpenRouter, Nous, OpenAI, Anthropic, Gemini, Groq, DeepSeek, Ollama, atau endpoint OpenAI-compatible kustom."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                    if (linuxState.rootfsInstalled) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = linuxState.syncedProviderSummary.ifBlank { "Belum disinkronkan ke Ubuntu" },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = if (linuxState.syncedProviderSummary.isNotBlank()) ext.success else ext.warning,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { viewModel.syncProviderToUbuntu(silent = false) },
                                enabled = !linuxState.busy && providers.any { it.enabled },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sync Ubuntu", fontSize = 11.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (providers.isEmpty()) {
                        Text(
                            text = "Belum ada provider. Ketuk tombol Tambah Provider di bawah untuk memasukkan custom Base URL dan API Key.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textDim
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                providers.sortedBy { it.priority }.forEachIndexed { idx, provider ->
                                    val hasKey = viewModel.getMaskedKeyStatus(provider)
                                    val isPrimary = idx == 0 && provider.enabled
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = ext.codeBg,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isPrimary) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else ext.border
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(
                                                            if (isPrimary) MaterialTheme.colorScheme.primaryContainer
                                                            else ext.cardElevated
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = provider.name.take(2).uppercase(),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isPrimary) MaterialTheme.colorScheme.primary else ext.textMuted
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "#${idx + 1} ${provider.name}",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    Text(
                                                        text = provider.model,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = (if (hasKey) "Kunci aktif • " else "Tanpa kunci • ") +
                                                            if (provider.dialect == ApiDialect.ANTHROPIC_MESSAGES) "Anthropic" else "OpenAI-compatible",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = ext.textDim
                                                    )
                                                }
                                                Switch(
                                                    checked = provider.enabled,
                                                    onCheckedChange = { viewModel.toggleProvider(provider) }
                                                )
                                            }
                                            if (isInsecureRemoteHttp(provider.baseUrl)) {
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = "⚠ Endpoint memakai HTTP non-lokal",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = ext.warning
                                                )
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            HorizontalDivider(color = ext.border.copy(alpha = 0.6f))
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TextButton(
                                                    onClick = {
                                                        viewModel.clearFetchedModels()
                                                        viewModel.fetchModels(provider.dialect, provider.baseUrl, "", provider.apiKeyRef)
                                                        quickPickProvider = provider
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Pilih Model", fontSize = 11.5.sp)
                                                }
                                                Row {
                                                    IconButton(onClick = { viewModel.moveProviderPriority(provider, -1) }, modifier = Modifier.size(32.dp)) {
                                                        Icon(Icons.Rounded.ArrowUpward, "Naik", modifier = Modifier.size(16.dp))
                                                    }
                                                    IconButton(onClick = { viewModel.moveProviderPriority(provider, 1) }, modifier = Modifier.size(32.dp)) {
                                                        Icon(Icons.Rounded.ArrowDownward, "Turun", modifier = Modifier.size(16.dp))
                                                    }
                                                    IconButton(onClick = { viewModel.testProvider(provider) }, modifier = Modifier.size(32.dp)) {
                                                        Icon(Icons.Rounded.NetworkCheck, "Uji", modifier = Modifier.size(16.dp), tint = ext.success)
                                                    }
                                                    IconButton(onClick = {
                                                        selectedPreset = null
                                                        viewModel.clearFetchedModels()
                                                        editingProvider = provider
                                                    }, modifier = Modifier.size(32.dp)) {
                                                        Icon(Icons.Rounded.Edit, "Edit", modifier = Modifier.size(16.dp))
                                                    }
                                                    IconButton(onClick = { viewModel.deleteProvider(provider) }, modifier = Modifier.size(32.dp)) {
                                                        Icon(Icons.Rounded.DeleteOutline, "Hapus", modifier = Modifier.size(16.dp), tint = ext.danger)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { showPresetPicker = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tambah Provider")
                        }
                        testStatus?.let { msg ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (msg.startsWith("✓")) ext.success else if (msg.startsWith("✗")) ext.danger else ext.textMuted
                            )
                        }
                    }
                }

            // Lingkungan & Hak Akses (Root / Non-Root / Chroot)
            item {
                SectionCard("Lingkungan & Hak Akses (Root / Non-Root)") {
                    Text(
                        text = "Pilih apakah Hermes berjalan aman tanpa root atau diberi akses root (su / Linux chroot).",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    com.hermes.nativeagent.core.env.ExecutionProfile.entries.forEach { profile ->
                        val selected = settings.executionProfile == profile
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
                                .clickable { viewModel.updateExecutionProfile(profile) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { viewModel.updateExecutionProfile(profile) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text(profile.description, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = ext.textMuted)
                                }
                            }
                        }
                    }

                    if (settings.executionProfile == com.hermes.nativeagent.core.env.ExecutionProfile.ROOT_CHROOT) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = chrootDraft,
                                onValueChange = { chrootDraft = it },
                                label = { Text("Path Rootfs Chroot") },
                                placeholder = { Text("/data/local/ubuntu") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    viewModel.updateChrootPath(chrootDraft)
                                    viewModel.showToast("Path chroot disimpan.")
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) { Text("Simpan") }
                        }
                        Spacer(Modifier.height(6.dp))
                    }

                    if (settings.enableRootShell) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Selalu konfirmasi perintah Root", style = MaterialTheme.typography.bodySmall)
                                Text("Direkomendasikan aktif demi keamanan perangkat", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = ext.textDim)
                            }
                            Switch(
                                checked = settings.rootAlwaysConfirm,
                                onCheckedChange = { viewModel.updateRootAlwaysConfirm(it) }
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { viewModel.probeRootEnvironment() },
                        enabled = !isProbingRoot,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isProbingRoot) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Memeriksa perangkat...")
                        } else {
                            Icon(Icons.Rounded.WarningAmber, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Deteksi & Uji Akses Root / Termux / Chroot")
                        }
                    }

                    rootProbe?.let { probe ->
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.codeBg,
                            border = BorderStroke(1.dp, ext.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Root Manager: ${probe.rootManager}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = "Akses su: " + if (probe.granted) "DIIZINKAN (${probe.idOutput})" else "Tidak aktif / ditolak (${probe.idOutput})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (probe.granted) ext.success else ext.warning
                                )
                                Text(
                                    text = "Termux: ${if (probe.termuxDetected) "Terdeteksi" else "Tidak ada"} • Chroot: ${if (probe.chrootReady) "Siap" else "Belum ditemukan"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.textMuted
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = ext.border)
                    Spacer(Modifier.height(8.dp))
                    Text("Kebijakan Konfirmasi Alat", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                    ApprovalPolicy.entries.forEach { policy ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.updatePolicy(policy) }
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.approvalPolicy == policy,
                                onClick = { viewModel.updatePolicy(policy) }
                            )
                            Column {
                                Text(policy.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(policy.description, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            }
                        }
                    }
                }
            }

            // Tampilan & Agen (official Hermes Desktop skins & accents)
            item {
                SectionCard("Tampilan & Perilaku Agen") {
                    Text("Skin", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.hermes.nativeagent.data.model.SkinPreset.entries.forEach { preset ->
                            val selected = settings.skinPreset == preset
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else ext.codeBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else ext.border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.updateSkinPreset(preset) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(preset.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                                        Text(preset.subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = ext.textMuted)
                                    }
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Material You (Warna Dinamis)", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text("Ikuti warna wallpaper sistem Android 12+", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = ext.textDim)
                            }
                            Switch(
                                checked = settings.useDynamicColor,
                                onCheckedChange = { viewModel.updateUseDynamicColor(it) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Aksen Warna", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(com.hermes.nativeagent.data.model.AccentSwatch.entries, key = { it.id }) { swatch ->
                            val selected = settings.accentSwatch == swatch
                            val color = androidx.compose.ui.graphics.Color(
                                if (settings.skinPreset.isDark) swatch.darkHex else swatch.lightHex
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { viewModel.updateAccentSwatch(swatch) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(color),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Surface(
                                            shape = androidx.compose.foundation.shape.CircleShape,
                                            color = MaterialTheme.colorScheme.background,
                                            modifier = Modifier.size(12.dp)
                                        ) {}
                                    }
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = swatch.label.substringBefore(' '),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else ext.textDim
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Kompresi konteks otomatis", style = MaterialTheme.typography.bodySmall)
                            Text("Ringkas riwayat panjang jadi checkpoint", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = ext.textDim)
                        }
                        Switch(
                            checked = settings.autoCompress,
                            onCheckedChange = { viewModel.updateAutoCompress(it) }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Bacakan balasan otomatis (TTS)", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = settings.autoTts,
                            onCheckedChange = { viewModel.updateAutoTts(it) }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Batas langkah otonom per giliran: ${settings.maxAgentSteps}", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.maxAgentSteps.toFloat(),
                        onValueChange = { viewModel.updateMaxSteps(it.toInt()) },
                        valueRange = 2f..24f,
                        steps = 21
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Gaya Balasan Asisten", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.hermes.nativeagent.data.model.AssistantReplyStyle.entries.forEach { st ->
                            FilterChip(
                                selected = settings.replyStyle == st,
                                onClick = { viewModel.updateReplyStyle(st) },
                                label = { Text(st.label, fontSize = 11.5.sp) },
                                shape = RoundedCornerShape(99.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Ukuran teks chat: ${"%.1f".format(settings.chatFontSizeSp)} sp", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.chatFontSizeSp,
                        onValueChange = { viewModel.updateChatFontSizeSp(it) },
                        valueRange = 12f..20f,
                        steps = 15
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Lipat langkah saat selesai", style = MaterialTheme.typography.bodySmall)
                            Text("Ringkas penalaran & tool call jadi 1 baris rapi", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = ext.textDim)
                        }
                        Switch(
                            checked = settings.collapseStepsWhenDone,
                            onCheckedChange = { viewModel.updateCollapseStepsWhenDone(it) }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mode Sederhana (Simple Mode)", style = MaterialTheme.typography.bodySmall)
                            Text("Sembunyikan menu lanjutan di sidebar", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = ext.textDim)
                        }
                        Switch(
                            checked = settings.simpleMode,
                            onCheckedChange = { viewModel.updateSimpleMode(it) }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sembunyikan pratinjau di Recents", style = MaterialTheme.typography.bodySmall)
                            Text("Lindungi isi layar saat berpindah aplikasi", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = ext.textDim)
                        }
                        Switch(
                            checked = settings.hideRecentsPreview,
                            onCheckedChange = { viewModel.updateHideRecentsPreview(it) }
                        )
                    }
                }
            }

            // Desktop Workspace (v4.0.0)
            item {
                SectionCard("Desktop Workspace") {
                    Text("Kerapatan Sidebar (Sidebar view)", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.hermes.nativeagent.data.model.SidebarDensity.entries.forEach { density ->
                            FilterChip(
                                selected = settings.sidebarDensity == density,
                                onClick = { viewModel.updateSidebarDensity(density) },
                                label = { Text(density.label, fontSize = 11.5.sp) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Mode Kirim Saat Agen Sibuk", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.hermes.nativeagent.data.model.BusySubmitMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.busySubmitMode == mode,
                                onClick = { viewModel.updateBusySubmitMode(mode) },
                                label = { Text(mode.shortLabel, fontSize = 11.5.sp) }
                            )
                        }
                    }
                    Text(
                        text = settings.busySubmitMode.description,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = ext.textDim
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Default Reasoning Effort", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.hermes.nativeagent.data.model.ReasoningEffort.entries.forEach { eff ->
                            FilterChip(
                                selected = settings.reasoningEffort == eff,
                                onClick = { viewModel.updateReasoningEffort(eff) },
                                label = { Text(eff.shortLabel, fontSize = 11.5.sp) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tampilkan Status Bar", style = MaterialTheme.typography.bodyMedium)
                            Text("Timer live, tok/s, meter konteks & mode izin di bawah chat", style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = ext.textMuted)
                        }
                        Switch(checked = settings.showStatusBar, onCheckedChange = { viewModel.updateShowStatusBar(it) })
                    }
                }
            }

            // Backup & Info
            item {
                SectionCard("Ekspor & Info") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(viewModel.exportFullBackupJson()))
                                viewModel.showToast("Backup konfigurasi (JSON) disalin.")
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salin JSON", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(viewModel.exportActiveSessionMarkdown()))
                                viewModel.showToast("Obrolan aktif disalin sebagai Markdown.")
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salin Chat MD", fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val updateInfo by viewModel.updateInfo.collectAsState()
                    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
                    val updateError by viewModel.updateError.collectAsState()
                    val context = androidx.compose.ui.platform.LocalContext.current
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.checkForAppUpdate() },
                            enabled = !isCheckingUpdate,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            if (isCheckingUpdate) {
                                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Cek Update", fontSize = 12.sp)
                        }
                        updateInfo?.takeIf { it.hasUpdate }?.let { info ->
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse(info.releasePageUrl)
                                            )
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Unduh v${info.latestVersion}", fontSize = 12.sp)
                            }
                        }
                    }
                    updateError?.let { err ->
                        Spacer(Modifier.height(6.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = ext.danger)
                    }
                    updateInfo?.let { info ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (info.hasUpdate) "Tersedia versi baru v${info.latestVersion} (sekarang v${info.currentVersion})."
                            else "Kamu sudah memakai versi terbaru (v${info.currentVersion}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (info.hasUpdate) ext.success else ext.textMuted
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Hermes Native v5.3.0 • MIT License\nKredensial disimpan terenkripsi lokal di perangkat dan tidak ikut dalam ekspor JSON.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                }
            }
        }
    }

    if (showPresetPicker) {
        ProviderPresetPickerDialog(
            onSelect = { preset ->
                viewModel.clearFetchedModels()
                selectedPreset = preset
                editingProvider = null
                showPresetPicker = false
            },
            onDismiss = { showPresetPicker = false }
        )
    }

    if (editingProvider != null || selectedPreset != null) {
        ProviderEditorDialog(
            existing = editingProvider,
            preset = selectedPreset,
            hasStoredKey = editingProvider?.let { viewModel.getMaskedKeyStatus(it) } == true,
            fetchedModels = fetchedModels,
            isFetchingModels = isFetchingModels,
            fetchModelsError = fetchModelsError,
            onFetchModels = { dialect, url, keyInput ->
                viewModel.fetchModels(dialect, url, keyInput, editingProvider?.apiKeyRef.orEmpty())
            },
            onDismiss = {
                viewModel.clearFetchedModels()
                editingProvider = null
                selectedPreset = null
            },
            onSave = { name, dialect, url, model, key, tools ->
                viewModel.saveProvider(
                    existingId = editingProvider?.id,
                    name = name,
                    dialect = dialect,
                    baseUrl = url,
                    model = model,
                    apiKeyInput = key,
                    supportsTools = tools
                )
                viewModel.clearFetchedModels()
                editingProvider = null
                selectedPreset = null
            }
        )
    }

    quickPickProvider?.let { provider ->
        ModelPickerDialog(
            title = "Model • ${provider.name}",
            models = fetchedModels,
            isLoading = isFetchingModels,
            error = fetchModelsError,
            currentModel = provider.model,
            onRefresh = {
                viewModel.fetchModels(provider.dialect, provider.baseUrl, "", provider.apiKeyRef)
            },
            onSelect = { modelId ->
                viewModel.updateProviderModel(provider, modelId)
                quickPickProvider = null
            },
            onDismiss = {
                quickPickProvider = null
                viewModel.clearFetchedModels()
            }
        )
    }

    if (showGatewayModelPicker) {
        ModelPickerDialog(
            title = "Model • Remote Gateway",
            models = fetchedModels,
            isLoading = isFetchingModels,
            error = fetchModelsError,
            currentModel = gatewayModel,
            onRefresh = { viewModel.fetchModelsForRemoteGateway(gatewayUrl, gatewayToken) },
            onSelect = { modelId ->
                gatewayModel = modelId
                showGatewayModelPicker = false
            },
            onDismiss = {
                showGatewayModelPicker = false
                viewModel.clearFetchedModels()
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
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
internal fun ProviderPresetPickerDialog(
    onSelect: (ProviderPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = HermesTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Pilih Provider / Custom API") },
        text = {
            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(ProviderPresets.all, key = { it.id }) { preset ->
                    val isCustom = preset.id == "custom"
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCustom) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else ext.cardElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isCustom) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else ext.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(preset) }
                    ) {
                        Row(
                            modifier = Modifier.padding(11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    preset.name.take(2).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    if (isCustom) "Base URL & API Key bebas (OpenAI-compatible / proxy)" else preset.baseUrl,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = ext.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
internal fun ProviderEditorDialog(
    existing: ProviderConfig?,
    preset: ProviderPreset?,
    hasStoredKey: Boolean,
    fetchedModels: List<RemoteModelInfo>,
    isFetchingModels: Boolean,
    fetchModelsError: String?,
    onFetchModels: (ApiDialect, String, String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, ApiDialect, String, String, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: preset?.name.orEmpty()) }
    var baseUrl by remember { mutableStateOf(existing?.baseUrl ?: preset?.baseUrl ?: "https://") }
    var model by remember { mutableStateOf(existing?.model ?: preset?.defaultModel.orEmpty()) }
    var apiKey by remember { mutableStateOf("") }
    var dialect by remember { mutableStateOf(existing?.dialect ?: preset?.dialect ?: ApiDialect.OPENAI_COMPATIBLE) }
    var supportsTools by remember { mutableStateOf(existing?.supportsTools ?: true) }
    var showModelPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (existing == null) "Tambah Provider" else "Edit Provider") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = {
                        Text(if (hasStoredKey) "API Key baru (kosongkan untuk pertahankan)" else preset?.keyHint ?: "API Key")
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Model ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            onFetchModels(dialect, baseUrl, apiKey)
                            showModelPicker = true
                        },
                        enabled = baseUrl.startsWith("http") && !isFetchingModels,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 14.dp)
                    ) {
                        if (isFetchingModels) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Sync, contentDescription = "Ambil daftar model", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Text(
                    text = "Ketuk ikon sinkron untuk mengambil daftar model langsung dari API provider.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = HermesTokens.colors.textDim
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = dialect == ApiDialect.OPENAI_COMPATIBLE,
                        onClick = { dialect = ApiDialect.OPENAI_COMPATIBLE },
                        label = { Text("OpenAI", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = dialect == ApiDialect.ANTHROPIC_MESSAGES,
                        onClick = { dialect = ApiDialect.ANTHROPIC_MESSAGES },
                        label = { Text("Anthropic", fontSize = 11.sp) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Dukung Tool Calling", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = supportsTools, onCheckedChange = { supportsTools = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, dialect, baseUrl, model, apiKey, supportsTools) },
                enabled = baseUrl.startsWith("http") && model.isNotBlank()
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    if (showModelPicker) {
        ModelPickerDialog(
            title = "Pilih Model • ${name.ifBlank { "Provider" }}",
            models = fetchedModels,
            isLoading = isFetchingModels,
            error = fetchModelsError,
            currentModel = model,
            onRefresh = { onFetchModels(dialect, baseUrl, apiKey) },
            onSelect = { chosen ->
                model = chosen
                showModelPicker = false
            },
            onDismiss = { showModelPicker = false }
        )
    }
}

@Composable
fun ModelPickerDialog(
    title: String,
    models: List<RemoteModelInfo>,
    isLoading: Boolean,
    error: String?,
    currentModel: String,
    onRefresh: () -> Unit,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = HermesTokens.colors
    var query by remember { mutableStateOf("") }
    val filtered = remember(models, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) models
        else models.filter {
            it.id.lowercase().contains(q) || it.displayName.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRefresh, enabled = !isLoading, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Muat ulang", modifier = Modifier.size(18.dp))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text("Cari model (${models.size})...", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                when {
                    isLoading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Mengambil daftar model...", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        }
                    }
                    !error.isNullOrBlank() -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.dangerSoft,
                            border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.danger,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    filtered.isEmpty() -> {
                        Text(
                            text = if (models.isEmpty()) "Belum ada model ditemukan." else "Tidak cocok dengan \"$query\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().height(300.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items(filtered, key = { it.id }) { info ->
                                val selected = info.id == currentModel
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else ext.codeBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else ext.border
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelect(info.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = info.displayName,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (info.displayName != info.id || info.subtitle.isNotBlank()) {
                                                Text(
                                                    text = buildList {
                                                        if (info.displayName != info.id) add(info.id)
                                                        if (info.subtitle.isNotBlank()) add(info.subtitle)
                                                    }.joinToString(" • "),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = ext.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

private fun isInsecureRemoteHttp(rawUrl: String): Boolean {
    val u = rawUrl.trim().lowercase()
    if (!u.startsWith("http://")) return false
    return !(u.startsWith("http://127.0.0.1") ||
        u.startsWith("http://localhost") ||
        u.startsWith("http://10.0.2.2"))
}
