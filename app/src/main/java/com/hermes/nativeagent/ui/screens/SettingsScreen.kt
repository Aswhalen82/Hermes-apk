package com.hermes.nativeagent.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
fun SettingsScreen(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsState()
    val providers by viewModel.providers.collectAsState()
    val testStatus by viewModel.testingStatus.collectAsState()
    val ext = HermesTokens.colors
    val clipboard = LocalClipboardManager.current

    var showPresetPicker by remember { mutableStateOf(false) }
    var editingProvider by remember { mutableStateOf<ProviderConfig?>(null) }
    var selectedPreset by remember { mutableStateOf<ProviderPreset?>(null) }

    var gatewayUrl by remember(settings.remoteGatewayUrl) { mutableStateOf(settings.remoteGatewayUrl) }
    var gatewayModel by remember(settings.remoteGatewayModel) { mutableStateOf(settings.remoteGatewayModel) }
    var gatewayToken by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = { Text("Pengaturan", style = MaterialTheme.typography.titleMedium) }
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
                            text = "Hubungkan ke gateway OpenAI-compatible dari Hermes Agent di PC/VPS/PocketVPS.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = gatewayUrl,
                            onValueChange = { gatewayUrl = it },
                            label = { Text("Gateway Base URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = gatewayModel,
                            onValueChange = { gatewayModel = it },
                            label = { Text("Nama Model") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = gatewayToken,
                            onValueChange = { gatewayToken = it },
                            label = {
                                Text(if (viewModel.hasRemoteGatewayToken()) "API Key / Token (tersimpan di Keystore)" else "API Key / Token")
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isInsecureRemoteHttp(gatewayUrl)) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "⚠ Koneksi HTTP tidak terenkripsi. Gunakan HTTPS atau Tailscale/WireGuard untuk host non-lokal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.warning
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = {
                            viewModel.updateRemoteGateway(gatewayUrl, gatewayModel, gatewayToken)
                            gatewayToken = ""
                        }) {
                            Text("Simpan Gateway")
                        }
                    }
                }
            }

            // Provider List & Failover
            if (settings.agentMode == AgentMode.LOCAL_AGENT) {
                item {
                    SectionCard("Provider AI & Fallback (Keystore AES-256)") {
                        if (providers.isEmpty()) {
                            Text(
                                text = "Belum ada provider. Tambahkan OpenRouter, Nous Portal, OpenAI, Anthropic, Mistral, Gemini, Groq, DeepSeek, atau Ollama lokal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                providers.sortedBy { it.priority }.forEachIndexed { idx, provider ->
                                    val hasKey = viewModel.getMaskedKeyStatus(provider)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ext.codeBg,
                                        border = BorderStroke(1.dp, ext.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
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
                                                        text = (if (hasKey) "Key terenkripsi • " else "Tanpa key • ") +
                                                            if (provider.dialect == ApiDialect.ANTHROPIC_MESSAGES) "Anthropic" else "OpenAI-compatible",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = ext.textMuted
                                                    )
                                                }
                                                Switch(
                                                    checked = provider.enabled,
                                                    onCheckedChange = { viewModel.toggleProvider(provider) }
                                                )
                                            }
                                            if (isInsecureRemoteHttp(provider.baseUrl)) {
                                                Text(
                                                    text = "⚠ Endpoint memakai HTTP non-lokal",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = ext.warning
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                IconButton(onClick = { viewModel.moveProviderPriority(provider, -1) }, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.Rounded.ArrowUpward, "Naikkan prioritas", modifier = Modifier.size(16.dp))
                                                }
                                                IconButton(onClick = { viewModel.moveProviderPriority(provider, 1) }, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.Rounded.ArrowDownward, "Turunkan prioritas", modifier = Modifier.size(16.dp))
                                                }
                                                IconButton(onClick = { viewModel.testProvider(provider) }, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.Rounded.NetworkCheck, "Uji koneksi", modifier = Modifier.size(16.dp), tint = ext.success)
                                                }
                                                IconButton(onClick = {
                                                    selectedPreset = null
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
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { showPresetPicker = true }) {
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
            }

            // Keamanan & Izin
            item {
                SectionCard("Kebijakan Izin Alat") {
                    ApprovalPolicy.entries.forEach { policy ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.updatePolicy(policy) }
                                .padding(vertical = 4.dp),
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
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.WarningAmber, null, tint = ext.warning, modifier = Modifier.size(16.dp))
                                Text("Aktifkan Tool Root (su)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                            }
                            Text(
                                "Khusus HP rooted (Magisk/KernelSU). Setiap perintah `su` selalu meminta konfirmasi manual.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted
                            )
                        }
                        Switch(
                            checked = settings.enableRootShell,
                            onCheckedChange = { viewModel.updateRootShell(it) }
                        )
                    }
                }
            }

            // Tampilan & Agen
            item {
                SectionCard("Tampilan & Perilaku Agent") {
                    Text("Tema", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.updateTheme(mode) },
                                label = { Text(mode.label, fontSize = 12.sp) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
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
                }
            }

            // Backup & Info
            item {
                SectionCard("Backup & Tentang") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            clipboard.setText(AnnotatedString(viewModel.exportFullBackupJson()))
                            viewModel.showToast("Backup JSON (tanpa API key) disalin ke clipboard.")
                        }) {
                            Icon(Icons.Rounded.Key, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salin Backup JSON", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = {
                            clipboard.setText(AnnotatedString(viewModel.exportActiveSessionMarkdown()))
                            viewModel.showToast("Obrolan aktif disalin sebagai Markdown.")
                        }) {
                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salin Chat MD", fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Hermes Native v1.0.0 • MIT License\nTerinspirasi oleh NousResearch/hermes-agent. Semua API key disegel di Android Keystore (AES-256-GCM) dan tidak pernah masuk ke backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                }
            }
        }
    }

    if (showPresetPicker) {
        AlertDialog(
            onDismissRequest = { showPresetPicker = false },
            title = { Text("Pilih Preset Provider") },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    items(ProviderPresets.all, key = { it.id }) { preset ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedPreset = preset
                                    editingProvider = null
                                    showPresetPicker = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                        ) {
                            Text(preset.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            Text(preset.baseUrl, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPresetPicker = false }) { Text("Tutup") }
            }
        )
    }

    if (editingProvider != null || selectedPreset != null) {
        ProviderEditorDialog(
            existing = editingProvider,
            preset = selectedPreset,
            hasStoredKey = editingProvider?.let { viewModel.getMaskedKeyStatus(it) } == true,
            onDismiss = {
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
                editingProvider = null
                selectedPreset = null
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
        shape = RoundedCornerShape(14.dp),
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
private fun ProviderEditorDialog(
    existing: ProviderConfig?,
    preset: ProviderPreset?,
    hasStoredKey: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, ApiDialect, String, String, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: preset?.name.orEmpty()) }
    var baseUrl by remember { mutableStateOf(existing?.baseUrl ?: preset?.baseUrl ?: "https://") }
    var model by remember { mutableStateOf(existing?.model ?: preset?.defaultModel.orEmpty()) }
    var apiKey by remember { mutableStateOf("") }
    var dialect by remember { mutableStateOf(existing?.dialect ?: preset?.dialect ?: ApiDialect.OPENAI_COMPATIBLE) }
    var supportsTools by remember { mutableStateOf(existing?.supportsTools ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Provider" else "Edit Provider") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
}

private fun isInsecureRemoteHttp(rawUrl: String): Boolean {
    val u = rawUrl.trim().lowercase()
    if (!u.startsWith("http://")) return false
    return !(u.startsWith("http://127.0.0.1") ||
        u.startsWith("http://localhost") ||
        u.startsWith("http://10.0.2.2"))
}
