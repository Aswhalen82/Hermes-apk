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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.hermes.nativeagent.core.agent.ContextCompressor
import com.hermes.nativeagent.core.agent.SlashCommands
import com.hermes.nativeagent.core.desktop.BusySubmitInputs
import com.hermes.nativeagent.core.desktop.BusySubmitResolver
import com.hermes.nativeagent.core.desktop.ComposerBusyAction
import com.hermes.nativeagent.core.llm.ImageAttachment
import com.hermes.nativeagent.core.tools.ApprovalDecision
import com.hermes.nativeagent.data.model.AgentMode
import com.hermes.nativeagent.data.model.ApprovalPolicy
import com.hermes.nativeagent.data.model.AssistantReplyStyle
import com.hermes.nativeagent.data.model.BusySubmitMode
import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.ProviderConfig
import com.hermes.nativeagent.data.model.ReasoningEffort
import com.hermes.nativeagent.data.model.UiMessage
import com.hermes.nativeagent.data.model.WorkspacePaneTab
import com.hermes.nativeagent.ui.components.ApprovalInlineCard
import com.hermes.nativeagent.ui.components.AttachmentEncoder
import com.hermes.nativeagent.ui.components.ClarifyInlineCard
import com.hermes.nativeagent.ui.components.CompressionCheckpointCard
import com.hermes.nativeagent.ui.components.HermesLogo
import com.hermes.nativeagent.ui.components.MarkdownView
import com.hermes.nativeagent.ui.components.PulsingDot
import com.hermes.nativeagent.ui.components.StepGroupCard
import com.hermes.nativeagent.ui.components.ThinkingCard
import com.hermes.nativeagent.ui.components.TodoPlanCard
import com.hermes.nativeagent.ui.components.ToolTraceCard
import com.hermes.nativeagent.ui.components.VoiceController
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Clean, airy ChatScreen modeled directly after Hy4ri/hermes-mobile (`docs/screenshots/chat.png`):
 * - Minimalist top bar: `[≡]  Hermes  ...  [+]  [⋮]`
 * - Calm empty state: centered italic `Session created` (plus setup actions only if unconfigured)
 * - Slim context bar right above the composer: `28.5k / 128k context` left, `22%` teal right
 * - Single sleek `24dp` rounded pill composer: `Type a message...`, `[⊕]` sheet trigger,
 *   unified `[ model-name ⚡ Effort ▾ ]` pill, and solid circular Mic / Send / Queue / Steer / Stop button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: MainViewModel,
    voiceController: VoiceController,
    prefillText: String?,
    onPrefillConsumed: () -> Unit,
    sharedImageUri: android.net.Uri? = null,
    onSharedImageConsumed: () -> Unit = {},
    startLiveVoiceTrigger: Boolean = false,
    onLiveVoiceTriggerConsumed: () -> Unit = {},
    onOpenSessions: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLinux: (() -> Unit)? = null,
    onOpenAgentHub: (() -> Unit)? = null,
    onOpenLogs: () -> Unit = {},
    onOpenPalette: () -> Unit = {},
    onOpenWorkspace: (WorkspacePaneTab?) -> Unit = {},
    workspacePaneOpen: Boolean = false
) {
    val messages by viewModel.messages.collectAsState()
    val providers by viewModel.providers.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()
    val statusText by viewModel.statusText.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val skills by viewModel.skills.collectAsState()
    val activeSessionId by viewModel.activeSessionId.collectAsState()
    val pendingApproval by viewModel.pendingApproval.collectAsState()
    val pendingClarify by viewModel.pendingClarify.collectAsState()
    val todosBySession by viewModel.todosBySession.collectAsState()
    val promptQueue by viewModel.promptQueue.collectAsState()
    val runStartedAtMs by viewModel.runStartedAtMs.collectAsState()
    val streamedCharsCount by viewModel.streamedCharsCount.collectAsState()
    val isLocalSteerable by viewModel.activeTurnIsLocalSteerable.collectAsState()
    val isListening by voiceController.isListening.collectAsState()
    val isSpeaking by voiceController.isSpeaking.collectAsState()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val ext = HermesTokens.colors

    var input by remember { mutableStateOf("") }
    var attachedImages by remember { mutableStateOf<List<ImageAttachment>>(emptyList()) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showQuickSwitch by remember { mutableStateOf(false) }
    var showInsightsSheet by remember { mutableStateOf(false) }
    var liveVoiceActive by remember { mutableStateOf(false) }
    var crashBannerVisible by remember { mutableStateOf(!viewModel.readLastCrashLog().isNullOrBlank()) }
    var elapsedSec by remember { mutableStateOf(0L) }
    val listState = rememberLazyListState()

    LaunchedEffect(isRunning, runStartedAtMs) {
        if (isRunning && runStartedAtMs > 0L) {
            while (true) {
                elapsedSec = ((System.currentTimeMillis() - runStartedAtMs) / 1000L).coerceAtLeast(0L)
                delay(500L)
            }
        } else {
            elapsedSec = 0L
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                AttachmentEncoder.loadImage(context, uri)
                    .onSuccess { img -> attachedImages = attachedImages + img }
                    .onFailure { err -> viewModel.showToast("Gagal memuat gambar: ${err.message}") }
            }
        }
    }

    val textFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                AttachmentEncoder.loadTextFile(context, uri)
                    .onSuccess { (name, body) ->
                        val snippet = "\n\n[File: $name]\n```\n$body\n```"
                        input = (input + snippet).trimStart()
                        viewModel.showToast("Lampiran '$name' ditambahkan.")
                    }
                    .onFailure { err -> viewModel.showToast("Gagal membaca file: ${err.message}") }
            }
        }
    }

    val activeTodos = activeSessionId?.let { todosBySession[it] }.orEmpty()
    val estTokens = remember(messages) { ContextCompressor.estimateHistoryTokens(messages) }
    val ctxLimit = settings.contextWindowLimit.coerceAtLeast(4_000)
    val ctxRatio = (estTokens.toFloat() / ctxLimit.toFloat()).coerceIn(0f, 1f)
    val ctxPct = (ctxRatio * 100f).toInt()

    LaunchedEffect(prefillText) {
        if (!prefillText.isNullOrBlank()) {
            input = prefillText
            onPrefillConsumed()
        }
    }

    LaunchedEffect(sharedImageUri) {
        if (sharedImageUri != null) {
            AttachmentEncoder.loadImage(context, sharedImageUri)
                .onSuccess { img ->
                    attachedImages = attachedImages + img
                    viewModel.showToast("Gambar dari aplikasi lain dilampirkan.")
                }
                .onFailure { err -> viewModel.showToast("Gagal memuat gambar: ${err.message}") }
            onSharedImageConsumed()
        }
    }

    fun startLiveVoiceLoop() {
        if (!liveVoiceActive) return
        voiceController.startListening(
            onResult = { spoken ->
                val clean = spoken.trim().lowercase()
                if (clean in setOf("berhenti", "stop", "selesai", "tutup suara")) {
                    liveVoiceActive = false
                    voiceController.stopListening()
                    voiceController.stopSpeaking()
                    viewModel.showToast("Mode Live Voice dihentikan.")
                } else if (liveVoiceActive) {
                    viewModel.sendMessage(spoken) { reply ->
                        if (liveVoiceActive) {
                            voiceController.speak(reply) {
                                if (liveVoiceActive) startLiveVoiceLoop()
                            }
                        }
                    }
                }
            },
            onError = { msg ->
                if (liveVoiceActive) {
                    viewModel.showToast(msg)
                    liveVoiceActive = false
                }
            }
        )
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
            if (liveVoiceActive) {
                startLiveVoiceLoop()
            } else {
                voiceController.startListening(
                    onResult = { spoken -> input = if (input.isBlank()) spoken else "$input $spoken" },
                    onError = { msg -> viewModel.showToast(msg) }
                )
            }
        } else {
            liveVoiceActive = false
            viewModel.showToast("Izin mikrofon ditolak.")
        }
    }

    LaunchedEffect(startLiveVoiceTrigger) {
        if (startLiveVoiceTrigger) {
            onLiveVoiceTriggerConsumed()
            liveVoiceActive = true
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) startLiveVoiceLoop() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val backendReady = viewModel.hasConfiguredBackend()
    val (_, activeModelId) = remember(providers, settings) { viewModel.activeDisplayModel() }
    val showSlashMenu = input.startsWith("/") && !input.contains(" ")

    fun dispatchInput(raw: String, imgs: List<ImageAttachment> = emptyList()) {
        val text = raw.trim()
        if (text.isEmpty() && imgs.isEmpty()) return
        when (text.lowercase()) {
            "/palette" -> { onOpenPalette(); return }
            "/files" -> { onOpenWorkspace(WorkspacePaneTab.FILES); return }
            "/terminal" -> { onOpenWorkspace(WorkspacePaneTab.TERMINAL); return }
        }
        if (isRunning) {
            val route = BusySubmitResolver.derive(
                BusySubmitInputs(
                    busy = true,
                    hasPayload = true,
                    mode = settings.busySubmitMode,
                    attachmentCount = imgs.size,
                    blockingPrompt = pendingApproval != null || pendingClarify != null,
                    canSteerCurrentEngine = isLocalSteerable,
                    isSlashCommand = text.startsWith("/")
                )
            )
            when (route.action) {
                ComposerBusyAction.STEER -> viewModel.submitSteer(text)
                ComposerBusyAction.INTERRUPT -> viewModel.interruptAndSend(text, imgs) { voiceController.speak(it) }
                ComposerBusyAction.QUEUE -> viewModel.enqueuePrompt(text, imgs)
                ComposerBusyAction.STOP -> viewModel.stopGeneration()
            }
            return
        }
        val handled = if (imgs.isEmpty()) {
            viewModel.handleLocalSlashCommand(
                rawText = text,
                onOpenSessions = onOpenSessions,
                onOpenModelSwitch = { showQuickSwitch = true },
                onExportMarkdown = { md -> clipboard.setText(AnnotatedString(md)) }
            )
        } else false
        if (!handled) {
            viewModel.sendMessage(text, images = imgs) { voiceController.speak(it) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Minimalist Hy4ri/hermes-mobile Top Bar: `[≡]  Hermes  ...  [+]  [⋮]`
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenSessions) {
                Icon(Icons.Rounded.Menu, contentDescription = "Menu", tint = MaterialTheme.colorScheme.onBackground)
            }
            Row(
                modifier = Modifier.weight(1f).padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HermesLogo(size = 24.dp)
                Text(
                    text = "Hermes",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                val hostLabel = when {
                    settings.agentMode == AgentMode.LOCAL_AGENT -> "Lokal"
                    settings.remoteGatewayUrl.contains("127.0.0.1:8642") -> "Ubuntu"
                    else -> "Remote"
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = hostLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            IconButton(onClick = { viewModel.createNewSession() }) {
                Icon(Icons.Rounded.Add, contentDescription = "Obrolan baru", tint = MaterialTheme.colorScheme.onBackground)
            }
            Box {
                IconButton(onClick = { showOverflowMenu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Opsi lainnya", tint = MaterialTheme.colorScheme.onBackground)
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Command Palette") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        onClick = { showOverflowMenu = false; onOpenPalette() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (workspacePaneOpen) "Tutup Workspace" else "Workspace Panel") },
                        leadingIcon = { Icon(Icons.Rounded.Terminal, null) },
                        onClick = { showOverflowMenu = false; onOpenWorkspace(null) }
                    )
                    DropdownMenuItem(
                        text = { Text(if (liveVoiceActive) "Hentikan Live Voice" else "Live Voice") },
                        leadingIcon = { Icon(if (liveVoiceActive) Icons.Rounded.MicOff else Icons.Rounded.Mic, null) },
                        onClick = {
                            showOverflowMenu = false
                            if (liveVoiceActive) {
                                liveVoiceActive = false
                                voiceController.stopListening()
                                voiceController.stopSpeaking()
                            } else {
                                liveVoiceActive = true
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                    PackageManager.PERMISSION_GRANTED
                                if (granted) startLiveVoiceLoop() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Session Insights") },
                        leadingIcon = { Icon(Icons.Rounded.Compress, null) },
                        onClick = { showOverflowMenu = false; showInsightsSheet = true }
                    )
                    if (messages.isNotEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Fork Chat") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.CallSplit, null) },
                            onClick = { showOverflowMenu = false; viewModel.forkActiveSession() }
                        )
                        DropdownMenuItem(
                            text = { Text("Salin Markdown") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                            onClick = {
                                showOverflowMenu = false
                                clipboard.setText(AnnotatedString(viewModel.exportActiveSessionMarkdown()))
                                viewModel.showToast("Obrolan disalin sebagai Markdown.")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Bagikan Chat") },
                            leadingIcon = { Icon(Icons.Rounded.Share, null) },
                            onClick = {
                                showOverflowMenu = false
                                val md = viewModel.exportActiveSessionMarkdown()
                                runCatching {
                                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(android.content.Intent.EXTRA_TEXT, md)
                                    }
                                    context.startActivity(android.content.Intent.createChooser(shareIntent, "Bagikan obrolan"))
                                }.onFailure {
                                    viewModel.showToast("Gagal membuka menu bagikan.")
                                }
                            }
                        )
                    }
                }
            }
        }

        // Non-intrusive crash recovery banner if a previous run recorded an uncaught crash
        AnimatedVisibility(visible = crashBannerVisible) {
            Surface(
                color = ext.dangerSoft,
                border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Aplikasi sempat berhenti pada sesi lalu.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.danger,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        crashBannerVisible = false
                        onOpenLogs()
                    }) { Text("Lihat Log", fontSize = 11.5.sp) }
                    IconButton(onClick = { crashBannerVisible = false }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, "Tutup", tint = ext.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Live Voice banner (only when active)
        AnimatedVisibility(visible = liveVoiceActive) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PulsingDot(if (isListening) ext.danger else MaterialTheme.colorScheme.primary, 8.dp)
                    Text(
                        text = when {
                            isListening -> "Live Voice • Mendengarkan... (ucap 'stop')"
                            isSpeaking -> "Live Voice • Berbicara..."
                            isRunning -> "Live Voice • $statusText"
                            else -> "Live Voice aktif"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        liveVoiceActive = false
                        voiceController.stopListening()
                        voiceController.stopSpeaking()
                    }) { Text("Selesai", color = ext.danger, fontSize = 12.sp) }
                }
            }
        }

        // Transcript / Airy Empty Canvas (`Session created` like `chat.png`)
        if (messages.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "Session created",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic, fontSize = 13.5.sp),
                    color = ext.textMuted,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp)
                )
                if (!backendReady) {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = ext.cardSubtle,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.28f)),
                        modifier = Modifier.align(Alignment.Center).fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        colors = listOf(primaryColor.copy(alpha = 0.12f), Color.Transparent)
                                    )
                                )
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HermesLogo(size = 44.dp, glow = true)
                            Text("Pilih Engine Hermes", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "Jalankan Hermes asli di Ubuntu 24.04, pasang DSH / OpenCode / Claude Code di Agent Hub, atau hubungkan API kustom.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (onOpenLinux != null) {
                                    Button(
                                        onClick = onOpenLinux,
                                        shape = RoundedCornerShape(99.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Ubuntu", fontSize = 12.sp) }
                                }
                                if (onOpenAgentHub != null) {
                                    OutlinedButton(
                                        onClick = onOpenAgentHub,
                                        shape = RoundedCornerShape(99.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Agent Hub", fontSize = 12.sp) }
                                }
                                OutlinedButton(
                                    onClick = onOpenSettings,
                                    shape = RoundedCornerShape(99.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Atur API", fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }
        } else {
            val lastAssistantId = remember(messages) { messages.lastOrNull { it.role == MessageRole.ASSISTANT }?.id }
            val uniqueMessages = remember(messages) { messages.distinctBy { it.id } }
            val showScrollToBottom by remember {
                derivedStateOf {
                    val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    uniqueMessages.size > 3 && lastVisible < uniqueMessages.size - 2
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(uniqueMessages, key = { it.id }) { msg ->
                        if (msg.role == MessageRole.SYSTEM) {
                            CompressionCheckpointCard(summary = msg.content)
                        } else {
                            ChatBubble(
                                message = msg,
                                isLastAssistant = msg.id == lastAssistantId && !isRunning,
                                collapseStepsWhenDone = settings.collapseStepsWhenDone,
                                fontSizeSp = settings.chatFontSizeSp,
                                replyStyle = settings.replyStyle,
                                onSpeak = { voiceController.speak(msg.content) },
                                onRetry = { viewModel.retryLastTurn { voiceController.speak(it) } },
                                onFork = { viewModel.forkActiveSession() },
                                onShare = {
                                    runCatching {
                                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(android.content.Intent.EXTRA_TEXT, msg.content)
                                        }
                                        context.startActivity(android.content.Intent.createChooser(shareIntent, "Bagikan balasan"))
                                    }.onFailure {
                                        viewModel.showToast("Gagal membuka menu bagikan.")
                                    }
                                }
                            )
                        }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showScrollToBottom,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ext.cardElevated,
                        border = BorderStroke(1.dp, ext.borderStrong),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(38.dp).clickable {
                            scope.launch {
                                if (uniqueMessages.isNotEmpty()) {
                                    listState.animateScrollToItem(uniqueMessages.size - 1)
                                }
                            }
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Ke bawah",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        if (activeTodos.isNotEmpty()) {
            TodoPlanCard(items = activeTodos, onClear = { viewModel.clearActiveTodos() })
        }

        AnimatedVisibility(visible = isRunning) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                PulsingDot(MaterialTheme.colorScheme.primary, 6.dp)
                val tokPerSec = if (elapsedSec > 0L) streamedCharsCount / 4f / elapsedSec else 0f
                Text(
                    text = if (elapsedSec > 0L) "$statusText • %02d:%02d • %.1f tok/s".format(elapsedSec / 60, elapsedSec % 60, tokPerSec) else statusText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        pendingClarify?.let { req ->
            ClarifyInlineCard(request = req, onAnswer = { viewModel.answerClarify(it) })
        }

        pendingApproval?.let { req ->
            ApprovalInlineCard(
                request = req,
                onApproveOnce = { viewModel.resolveApproval(ApprovalDecision.APPROVE_ONCE) },
                onAllowSession = { viewModel.resolveApproval(ApprovalDecision.ALLOW_SAFE_SESSION) },
                onDeny = { viewModel.resolveApproval(ApprovalDecision.DENY) }
            )
        }

        // Slash menu palette
        AnimatedVisibility(visible = showSlashMenu) {
            val filter = input.removePrefix("/").lowercase()
            val matchedCmds = SlashCommands.builtIns.filter {
                it.command.contains(filter) || it.description.lowercase().contains(filter)
            }.take(5)
            val matchedSkills = skills.filter {
                it.slug.contains(filter) || it.name.lowercase().contains(filter)
            }.take(4)
            if (matchedCmds.isNotEmpty() || matchedSkills.isNotEmpty()) {
                Surface(
                    color = ext.cardElevated,
                    border = BorderStroke(1.dp, ext.borderStrong),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(((matchedCmds.size + matchedSkills.size).coerceAtMost(5) * 46).dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(matchedCmds, key = { "cmd_${it.command}" }) { spec ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    if (spec.usage.contains('<')) input = "/${spec.command} "
                                    else { input = ""; dispatchInput("/${spec.command}") }
                                }.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Terminal, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(spec.usage, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                    Text(spec.description, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = ext.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        items(matchedSkills, key = { "skill_${it.slug}" }) { skill ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { input = "/${skill.slug} " }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = ext.success, modifier = Modifier.size(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("/${skill.slug}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ext.success)
                                    Text(skill.description, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = ext.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Queue Panel when messages wait while agent runs
        AnimatedVisibility(visible = promptQueue.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.cardSubtle,
                border = BorderStroke(1.dp, ext.borderStrong),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Antrean (${promptQueue.size})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    promptQueue.forEach { qItem ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(qItem.text.ifBlank { "Lampiran gambar" }, style = MaterialTheme.typography.bodySmall, color = ext.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.forceSendQueuedPrompt(qItem.id) { voiceController.speak(it) } }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.PlayArrow, "Kirim paksa", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { viewModel.removeQueuedPrompt(qItem.id) }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.Close, "Hapus", tint = ext.textDim, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // Attached images chips
        AnimatedVisibility(visible = attachedImages.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(attachedImages) { img ->
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Image, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Text(img.fileName.take(18), style = MaterialTheme.typography.labelSmall)
                            IconButton(onClick = { attachedImages = attachedImages - img }, modifier = Modifier.size(20.dp)) {
                                Icon(Icons.Rounded.Close, "Hapus", modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
        }

        // Signature Hy4ri/hermes-mobile Slim Context Progress Bar RIGHT ABOVE composer (`chat.png`)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clickable { showInsightsSheet = true }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${ContextCompressor.formatTokenCount(estTokens)} / ${ContextCompressor.formatTokenCount(ctxLimit)} context",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$ctxPct%",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                    color = if (ctxPct >= 80) ext.warning else MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { ctxRatio.coerceAtLeast(0.015f) },
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(99.dp)),
                color = if (ctxPct >= 80) ext.warning else MaterialTheme.colorScheme.primary,
                trackColor = ext.border
            )
        }

        // Signature Hy4ri/hermes-mobile Rounded `24dp` Pill-Card Composer (`chat.png`)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ext.composerFill,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(
                            text = when {
                                isListening -> "Mendengarkan..."
                                isRunning -> "Ketik untuk ${settings.busySubmitMode.shortLabel}..."
                                else -> "Type a message..."
                            },
                            color = ext.textDim,
                            fontSize = 15.5.sp
                        )
                    },
                    maxLines = 5,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Circular `+` tools/attachment sheet button
                    Surface(
                        shape = CircleShape,
                        color = ext.borderStrong.copy(alpha = 0.55f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        IconButton(onClick = { showToolsSheet = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Lampiran & alat", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Unified `[ model-name ⚡ Effort ▾ ]` pill (`chat.png`)
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = ext.borderStrong.copy(alpha = 0.55f),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clickable { if (backendReady) showQuickSwitch = true else onOpenSettings() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = activeModelId.substringAfterLast('/'),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(Icons.Rounded.Bolt, null, tint = ext.textMuted, modifier = Modifier.size(14.dp))
                            Text(
                                text = settings.reasoningEffort.shortLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                color = ext.textMuted,
                                maxLines = 1
                            )
                            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = ext.textMuted, modifier = Modifier.size(16.dp))
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    // Smart Circular CTA: Mic when empty & idle, Send when typing, Stop when busy & empty
                    val hasPayload = input.isNotBlank() || attachedImages.isNotEmpty()
                    val showMic = !isRunning && !hasPayload
                    val showStop = isRunning && !hasPayload
                    val ctaColor = when {
                        showStop -> ext.danger
                        showMic && isListening -> ext.danger
                        else -> MaterialTheme.colorScheme.onBackground
                    }
                    val ctaTint = when {
                        showStop || (showMic && isListening) -> Color.White
                        else -> MaterialTheme.colorScheme.background
                    }
                    Surface(
                        shape = CircleShape,
                        color = ctaColor,
                        modifier = Modifier.size(40.dp)
                    ) {
                        IconButton(
                            onClick = {
                                when {
                                    showStop -> viewModel.stopGeneration()
                                    showMic -> {
                                        if (isListening) {
                                            voiceController.stopListening()
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                                PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                voiceController.startListening(
                                                    onResult = { spoken -> input = if (input.isBlank()) spoken else "$input $spoken" },
                                                    onError = { msg -> viewModel.showToast(msg) }
                                                )
                                            } else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                    else -> {
                                        val prompt = input
                                        val imgs = attachedImages
                                        input = ""
                                        attachedImages = emptyList()
                                        dispatchInput(prompt, imgs)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = when {
                                    showStop -> Icons.Rounded.Stop
                                    showMic && isListening -> Icons.Rounded.MicOff
                                    showMic -> Icons.Rounded.Mic
                                    else -> Icons.AutoMirrored.Rounded.Send
                                },
                                contentDescription = when {
                                    showStop -> "Hentikan"
                                    showMic -> "Suara"
                                    else -> "Kirim"
                                },
                                tint = ctaTint,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // `+` Composer Tools & Attachment Sheet
    if (showToolsSheet) {
        ModalBottomSheet(onDismissRequest = { showToolsSheet = false }, containerColor = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Lampiran & Alat Cepat", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolSheetAction(Icons.Rounded.Image, "Gambar", Modifier.weight(1f)) {
                        showToolsSheet = false; imagePicker.launch("image/*")
                    }
                    ToolSheetAction(Icons.Rounded.AttachFile, "File", Modifier.weight(1f)) {
                        showToolsSheet = false; textFilePicker.launch("*/*")
                    }
                    ToolSheetAction(Icons.Rounded.AutoAwesome, "Slash /", Modifier.weight(1f)) {
                        showToolsSheet = false; input = if (input.startsWith("/")) "" else "/"
                    }
                    ToolSheetAction(Icons.Rounded.Terminal, "Workspace", Modifier.weight(1f)) {
                        showToolsSheet = false; onOpenWorkspace(null)
                    }
                }
                Text("Mode Izin Alat", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApprovalPolicy.entries.forEach { policy ->
                        FilterChip(
                            selected = settings.approvalPolicy == policy,
                            onClick = { viewModel.updateApprovalPolicyQuick(policy) },
                            label = { Text(policy.label, fontSize = 11.5.sp) },
                            shape = RoundedCornerShape(99.dp)
                        )
                    }
                }
                Text("Saat Agen Sibuk", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BusySubmitMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.busySubmitMode == mode,
                            onClick = { viewModel.updateBusySubmitMode(mode) },
                            label = { Text(mode.shortLabel, fontSize = 11.5.sp) },
                            shape = RoundedCornerShape(99.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showInsightsSheet) {
        val toolCallCount = remember(messages) { messages.sumOf { it.toolTraces.size } }
        val userCount = remember(messages) { messages.count { it.role == MessageRole.USER } }
        val assistantCount = remember(messages) { messages.count { it.role == MessageRole.ASSISTANT } }
        ModalBottomSheet(onDismissRequest = { showInsightsSheet = false }, containerColor = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Context & Insights", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(14.dp), color = ext.cardSubtle, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Token", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text(ContextCompressor.formatTokenCount(estTokens), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = ext.cardSubtle, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Pesan", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text("$userCount / $assistantCount", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = ext.cardSubtle, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Tools", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text("$toolCallCount", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showInsightsSheet = false; viewModel.compressActiveSession() },
                        enabled = !isRunning && messages.size > 4,
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Kompresi") }
                    OutlinedButton(
                        onClick = { showInsightsSheet = false; viewModel.forkActiveSession() },
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Fork") }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(viewModel.exportActiveSessionMarkdown()))
                            viewModel.showToast("Disalin sebagai Markdown.")
                            showInsightsSheet = false
                        },
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Ekspor") }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showQuickSwitch) {
        QuickModelSwitchSheet(
            viewModel = viewModel,
            onDismiss = { showQuickSwitch = false },
            onOpenSettings = { showQuickSwitch = false; onOpenSettings() }
        )
    }
}

@Composable
private fun ToolSheetAction(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val ext = HermesTokens.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.cardSubtle,
        border = BorderStroke(1.dp, ext.border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), maxLines = 1)
        }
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
    val personas = remember(settings.customPersonas) { viewModel.allPersonas() }
    var pickingFor by remember { mutableStateOf<ProviderConfig?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp)) {
            Text("Reasoning Effort", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReasoningEffort.entries.forEach { eff ->
                    FilterChip(
                        selected = settings.reasoningEffort == eff,
                        onClick = { viewModel.updateReasoningEffort(eff) },
                        label = { Text(eff.shortLabel, fontSize = 11.5.sp) },
                        shape = RoundedCornerShape(99.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Profile / Agent", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(personas, key = { it.id }) { persona ->
                    FilterChip(
                        selected = settings.activePersonaId == persona.id,
                        onClick = { viewModel.setActivePersona(persona.id) },
                        label = { Text(persona.name, fontSize = 11.5.sp) },
                        shape = RoundedCornerShape(99.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Switch Model & Provider", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpenSettings) { Text("Kelola", fontSize = 12.5.sp) }
            }
            if (settings.agentMode == AgentMode.REMOTE_GATEWAY) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Hermes Gateway", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        Text(settings.remoteGatewayModel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(settings.remoteGatewayUrl, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                }
            } else {
                sorted.forEachIndexed { idx, provider ->
                    val isPrimary = idx == 0 && provider.enabled
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isPrimary) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else ext.cardSubtle,
                        border = BorderStroke(if (isPrimary) 1.5.dp else 1.dp, if (isPrimary) MaterialTheme.colorScheme.primary else ext.border),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable {
                            viewModel.promoteProviderPrimary(provider)
                            viewModel.recordRecentModel(provider.model)
                            onDismiss()
                        }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                Text(provider.model, style = MaterialTheme.typography.labelSmall, color = if (isPrimary) MaterialTheme.colorScheme.primary else ext.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = {
                                viewModel.clearFetchedModels()
                                viewModel.fetchModels(provider.dialect, provider.baseUrl, "", provider.apiKeyRef)
                                pickingFor = provider
                            }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Refresh, "Ambil daftar model", tint = ext.textMuted, modifier = Modifier.size(18.dp))
                            }
                            if (isPrimary) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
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
            onRefresh = { viewModel.fetchModels(provider.dialect, provider.baseUrl, "", provider.apiKeyRef) },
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

@Composable
private fun ChatBubble(
    message: UiMessage,
    isLastAssistant: Boolean,
    collapseStepsWhenDone: Boolean,
    fontSizeSp: Float,
    replyStyle: AssistantReplyStyle,
    onSpeak: () -> Unit,
    onRetry: () -> Unit,
    onFork: () -> Unit,
    onShare: () -> Unit
) {
    val ext = HermesTokens.colors
    val clipboard = LocalClipboardManager.current

    if (message.role == MessageRole.USER) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ext.userBubble,
                border = BorderStroke(1.dp, ext.userBubbleBorder),
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = fontSizeSp.coerceIn(11f, 22f).sp,
                        lineHeight = (fontSizeSp.coerceIn(11f, 22f) * 1.48f).sp
                    ),
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp)
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val hasSteps = message.reasoning.isNotBlank() || message.toolTraces.isNotEmpty()
            if (hasSteps) {
                if (!message.isStreaming && collapseStepsWhenDone) {
                    StepGroupCard(reasoning = message.reasoning, traces = message.toolTraces)
                } else {
                    if (message.reasoning.isNotBlank()) {
                        ThinkingCard(reasoning = message.reasoning, isStreaming = message.isStreaming)
                    }
                    message.toolTraces.forEach { trace ->
                        ToolTraceCard(trace = trace)
                    }
                }
            }
            if (message.content.isNotBlank()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    when (replyStyle) {
                        AssistantReplyStyle.PLAIN -> {
                            Column(modifier = Modifier.padding(horizontal = 2.dp)) {
                                MarkdownView(markdown = message.content, fontSizeSp = fontSizeSp)
                            }
                        }
                        AssistantReplyStyle.CARD -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ext.cardSubtle,
                                border = BorderStroke(1.dp, ext.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                    MarkdownView(markdown = message.content, fontSizeSp = fontSizeSp)
                                }
                            }
                        }
                        AssistantReplyStyle.SIDE_RULE -> {
                            val ruleColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp)
                                    .drawBehind {
                                        drawRect(
                                            color = ruleColor,
                                            topLeft = androidx.compose.ui.geometry.Offset.Zero,
                                            size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height)
                                        )
                                    }
                                    .padding(start = 12.dp)
                            ) {
                                MarkdownView(
                                    markdown = message.content,
                                    fontSizeSp = fontSizeSp
                                )
                            }
                        }
                    }
                    if (!message.isStreaming) {
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item { ActionPill(Icons.Rounded.ContentCopy, "Salin") { clipboard.setText(AnnotatedString(message.content)) } }
                            item { ActionPill(Icons.Rounded.Share, "Bagikan", onShare) }
                            item { ActionPill(Icons.AutoMirrored.Rounded.VolumeUp, "Bacakan", onSpeak) }
                            if (isLastAssistant) {
                                item { ActionPill(Icons.Rounded.Refresh, "Ulang", onRetry) }
                                item { ActionPill(Icons.AutoMirrored.Rounded.CallSplit, "Fork", onFork) }
                            }
                        }
                    }
                }
            } else if (message.isStreaming && message.toolTraces.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                    Text("Menyusun balasan...", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                }
            }
        }
    }
}

@Composable
private fun ActionPill(icon: ImageVector, label: String, onClick: () -> Unit) {
    val ext = HermesTokens.colors
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = ext.cardSubtle,
        border = BorderStroke(1.dp, ext.border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = ext.textMuted, modifier = Modifier.size(13.dp))
            Text(label, fontSize = 11.sp, color = ext.textMuted)
        }
    }
}
