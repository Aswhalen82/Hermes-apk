package com.hermes.nativeagent.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.hermes.nativeagent.core.tools.ApprovalDecision
import com.hermes.nativeagent.data.model.AgentMode
import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.UiMessage
import com.hermes.nativeagent.ui.components.ApprovalInlineCard
import com.hermes.nativeagent.ui.components.HermesLogo
import com.hermes.nativeagent.ui.components.MarkdownView
import com.hermes.nativeagent.ui.components.PulsingDot
import com.hermes.nativeagent.ui.components.ThinkingCard
import com.hermes.nativeagent.ui.components.ToolTraceCard
import com.hermes.nativeagent.ui.components.VoiceController
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: MainViewModel,
    voiceController: VoiceController,
    prefillText: String?,
    onPrefillConsumed: () -> Unit,
    onOpenSessions: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val messages by viewModel.messages.collectAsState()
    val providers by viewModel.providers.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()
    val statusText by viewModel.statusText.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val skills by viewModel.skills.collectAsState()
    val pendingApproval by viewModel.pendingApproval.collectAsState()
    val isListening by voiceController.isListening.collectAsState()

    val context = LocalContext.current
    val ext = HermesTokens.colors
    var input by remember { mutableStateOf("") }
    var showQuickSwitch by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(prefillText) {
        if (!prefillText.isNullOrBlank()) {
            input = prefillText
            onPrefillConsumed()
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceController.startListening(
                onResult = { spoken -> input = if (input.isBlank()) spoken else "$input $spoken" },
                onError = { msg -> viewModel.showToast(msg) }
            )
        } else {
            viewModel.showToast("Izin mikrofon ditolak.")
        }
    }

    val backendReady = viewModel.hasConfiguredBackend()
    val (activeProviderName, activeModelId) = remember(providers, settings) {
        viewModel.activeDisplayModel()
    }
    val showSlashMenu = input.startsWith("/") && !input.contains(" ")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Minimal, elevated top header with interactive model switcher pill
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onOpenSessions) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Sesi obrolan")
                    }

                    // Active Model Pill Switcher
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = ext.cardElevated,
                        border = BorderStroke(1.dp, if (backendReady) ext.borderStrong else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 6.dp)
                            .clickable {
                                if (backendReady) showQuickSwitch = true else onOpenSettings()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            if (isRunning) {
                                PulsingDot(MaterialTheme.colorScheme.primary, 7.dp)
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (backendReady) ext.success else ext.warning)
                                )
                            }
                            Text(
                                text = activeModelId.substringAfterLast('/'),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 180.dp)
                            )
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Ganti model",
                                tint = ext.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    IconButton(onClick = { viewModel.createNewSession() }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Obrolan baru")
                    }
                }
                HorizontalDivider(color = ext.border, thickness = 0.8.dp)
            }
        }

        if (messages.isEmpty()) {
            EmptyChatWelcome(
                backendReady = backendReady,
                activeProviderName = activeProviderName,
                onOpenSettings = onOpenSettings,
                onPickPrompt = { prompt ->
                    if (backendReady) {
                        viewModel.sendMessage(prompt) { voiceController.speak(it) }
                    } else {
                        input = prompt
                        onOpenSettings()
                    }
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onSpeak = { voiceController.speak(msg.content) }
                    )
                }
            }
        }

        // Subtle live agent status chip
        AnimatedVisibility(visible = isRunning) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        PulsingDot(MaterialTheme.colorScheme.primary, 6.dp)
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Inline approval banner
        pendingApproval?.let { req ->
            ApprovalInlineCard(
                request = req,
                onApproveOnce = { viewModel.resolveApproval(ApprovalDecision.APPROVE_ONCE) },
                onAllowSession = { viewModel.resolveApproval(ApprovalDecision.ALLOW_SAFE_SESSION) },
                onDeny = { viewModel.resolveApproval(ApprovalDecision.DENY) }
            )
        }

        // Slash skill autocomplete
        AnimatedVisibility(visible = showSlashMenu && skills.isNotEmpty()) {
            Surface(
                color = ext.cardElevated,
                border = BorderStroke(1.dp, ext.borderStrong),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                val filter = input.removePrefix("/").lowercase()
                val matches = skills.filter {
                    it.slug.contains(filter) || it.name.lowercase().contains(filter)
                }.take(5)
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    matches.forEach { skill ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { input = "/${skill.slug} " }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "/${skill.slug}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = skill.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Elevated floating pill composer dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = ext.cardElevated,
                border = BorderStroke(
                    1.dp,
                    if (isRunning) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else ext.borderStrong
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(
                        onClick = { input = if (input.startsWith("/")) "" else "/" },
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Pilih skill",
                            tint = if (showSlashMenu) MaterialTheme.colorScheme.primary else ext.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    TextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                if (isListening) "Mendengarkan..." else "Tanya Hermes...",
                                color = ext.textDim,
                                fontSize = 14.5.sp
                            )
                        },
                        maxLines = 5,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = {
                            if (isListening) {
                                voiceController.stopListening()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    voiceController.startListening(
                                        onResult = { spoken ->
                                            input = if (input.isBlank()) spoken else "$input $spoken"
                                        },
                                        onError = { msg -> viewModel.showToast(msg) }
                                    )
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = "Input suara",
                            tint = if (isListening) ext.danger else ext.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = when {
                            isRunning -> ext.danger
                            input.isNotBlank() -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier
                            .padding(start = 2.dp, bottom = 2.dp)
                            .size(40.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (isRunning) {
                                    viewModel.stopGeneration()
                                } else if (input.isNotBlank()) {
                                    val prompt = input
                                    input = ""
                                    viewModel.sendMessage(prompt) { voiceController.speak(it) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                                contentDescription = if (isRunning) "Hentikan" else "Kirim",
                                tint = when {
                                    isRunning -> Color.White
                                    input.isNotBlank() -> MaterialTheme.colorScheme.onPrimary
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuickSwitch) {
        QuickModelSwitchSheet(
            viewModel = viewModel,
            onDismiss = { showQuickSwitch = false },
            onOpenSettings = {
                showQuickSwitch = false
                onOpenSettings()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickModelSwitchSheet(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val providers by viewModel.providers.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val ext = HermesTokens.colors
    val sorted = remember(providers) { providers.sortedBy { it.priority } }
    var pickingFor by remember { mutableStateOf<com.hermes.nativeagent.data.model.ProviderConfig?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ganti Provider & Model", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpenSettings) { Text("Kelola", fontSize = 12.5.sp) }
            }
            Spacer(Modifier.height(6.dp))
            if (settings.agentMode == AgentMode.REMOTE_GATEWAY) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Remote Hermes Gateway", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        Text(settings.remoteGatewayModel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(settings.remoteGatewayUrl, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                }
            } else {
                sorted.forEachIndexed { idx, provider ->
                    val isPrimary = idx == 0 && provider.enabled
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isPrimary) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else ext.cardElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isPrimary) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else ext.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clickable {
                                viewModel.promoteProviderPrimary(provider)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    text = provider.model,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPrimary) MaterialTheme.colorScheme.primary else ext.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.clearFetchedModels()
                                    viewModel.fetchModels(provider.dialect, provider.baseUrl, "", provider.apiKeyRef)
                                    pickingFor = provider
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Ambil daftar model", tint = ext.textMuted, modifier = Modifier.size(18.dp))
                            }
                            if (isPrimary) {
                                Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    pickingFor?.let { provider ->
        val fetched by viewModel.fetchedModels.collectAsState()
        val loading by viewModel.isFetchingModels.collectAsState()
        val err by viewModel.fetchModelsError.collectAsState()
        ModelPickerDialog(
            title = "Model • ${provider.name}",
            models = fetched,
            isLoading = loading,
            error = err,
            currentModel = provider.model,
            onRefresh = {
                viewModel.fetchModels(provider.dialect, provider.baseUrl, "", provider.apiKeyRef)
            },
            onSelect = { modelId ->
                viewModel.updateProviderModel(provider, modelId)
                viewModel.promoteProviderPrimary(provider.copy(model = modelId))
                pickingFor = null
                onDismiss()
            },
            onDismiss = { pickingFor = null }
        )
    }
}

private data class StarterItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val prompt: String
)

@Composable
private fun EmptyChatWelcome(
    backendReady: Boolean,
    activeProviderName: String,
    onOpenSettings: () -> Unit,
    onPickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = HermesTokens.colors
    val starters = listOf(
        StarterItem(Icons.Rounded.PhoneAndroid, "Audit HP", "Baterai, RAM & storage", "/device-audit cek kondisi baterai, RAM, dan storage saat ini"),
        StarterItem(Icons.Rounded.Public, "Riset Web", "Info terbaru lewat web", "/web-research berita AI open-source terbaru minggu ini"),
        StarterItem(Icons.Rounded.Psychology, "Ingat Preferensi", "Simpan ke MEMORY.md", "Simpan ke memori bahwa saya suka jawaban ringkas dan teknis."),
        StarterItem(Icons.Rounded.Schedule, "Jadwal Rutin", "Otomatis tiap 60 menit", "Jadwalkan cek info perangkat setiap 60 menit.")
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HermesLogo(size = 96.dp, glow = true)
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Hermes Native",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (backendReady) "Terhubung ke $activeProviderName — siap membantu secara native."
            else "Agen AI native ringan untuk Android dengan memori, skill, tool, MCP & cron.",
            style = MaterialTheme.typography.bodySmall,
            color = ext.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 310.dp)
        )

        if (!backendReady) {
            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Settings, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hubungkan Provider",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Pilih OpenRouter, Nous, OpenAI, Anthropic, Gemini, Ollama, atau Gateway.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = ext.textMuted
                        )
                    }
                    Button(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Atur", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            starters.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ext.cardElevated,
                            border = BorderStroke(1.dp, ext.border),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onPickPrompt(item.prompt) }
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.primaryContainer,
                                                    ext.codeBg
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(item.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                }
                                Spacer(Modifier.height(9.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = ext.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: UiMessage,
    onSpeak: () -> Unit
) {
    val ext = HermesTokens.colors
    val clipboard = LocalClipboardManager.current

    if (message.role == MessageRole.USER) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp, 6.dp, 18.dp, 18.dp),
                color = ext.userBubble,
                border = BorderStroke(1.dp, ext.userBubbleBorder),
                modifier = Modifier.widthIn(max = 315.dp)
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp)
                )
            }
        }
    } else {
        // Editorial full-width assistant response with mini Hermes badge
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HermesLogo(size = 24.dp)
                Text(
                    text = "Hermes",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (message.modelUsed.isNotBlank()) {
                    Text(
                        text = "• ${message.modelUsed.substringAfterLast('/')}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = ext.textDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (message.reasoning.isNotBlank()) {
                ThinkingCard(reasoning = message.reasoning, isStreaming = message.isStreaming)
            }
            message.toolTraces.forEach { trace ->
                ToolTraceCard(trace = trace)
            }
            if (message.content.isNotBlank()) {
                Column(modifier = Modifier.padding(start = 2.dp)) {
                    MarkdownView(markdown = message.content)
                    if (!message.isStreaming) {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ext.cardSubtle,
                                border = BorderStroke(1.dp, ext.border),
                                modifier = Modifier.clickable {
                                    clipboard.setText(AnnotatedString(message.content))
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, null, tint = ext.textMuted, modifier = Modifier.size(13.dp))
                                    Text("Salin", fontSize = 11.sp, color = ext.textMuted)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ext.cardSubtle,
                                border = BorderStroke(1.dp, ext.border),
                                modifier = Modifier.clickable { onSpeak() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = ext.textMuted, modifier = Modifier.size(13.dp))
                                    Text("Bacakan", fontSize = 11.sp, color = ext.textMuted)
                                }
                            }
                        }
                    }
                }
            } else if (message.isStreaming && message.toolTraces.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Menyusun balasan...",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                }
            }
        }
    }
}
