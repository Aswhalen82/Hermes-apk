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
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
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
import com.hermes.nativeagent.core.agent.ContextCompressor
import com.hermes.nativeagent.core.agent.SlashCommands
import com.hermes.nativeagent.core.tools.ApprovalDecision
import com.hermes.nativeagent.data.model.AgentMode
import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.ProviderConfig
import com.hermes.nativeagent.data.model.UiMessage
import com.hermes.nativeagent.ui.components.ApprovalInlineCard
import com.hermes.nativeagent.ui.components.ClarifyInlineCard
import com.hermes.nativeagent.ui.components.CompressionCheckpointCard
import com.hermes.nativeagent.ui.components.HermesLogo
import com.hermes.nativeagent.ui.components.MarkdownView
import com.hermes.nativeagent.ui.components.PulsingDot
import com.hermes.nativeagent.ui.components.ThinkingCard
import com.hermes.nativeagent.ui.components.TodoPlanCard
import com.hermes.nativeagent.ui.components.ToolTraceCard
import com.hermes.nativeagent.ui.components.VoiceController
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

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
    onOpenPalette: () -> Unit = {},
    onOpenWorkspace: (com.hermes.nativeagent.data.model.WorkspacePaneTab?) -> Unit = {},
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
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val ext = HermesTokens.colors
    var input by remember { mutableStateOf("") }
    var attachedImages by remember { mutableStateOf<List<com.hermes.nativeagent.core.llm.ImageAttachment>>(emptyList()) }
    var showQuickSwitch by remember { mutableStateOf(false) }
    var showInsightsSheet by remember { mutableStateOf(false) }
    var liveVoiceActive by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableStateOf(0L) }
    val listState = rememberLazyListState()

    LaunchedEffect(isRunning, runStartedAtMs) {
        if (isRunning && runStartedAtMs > 0L) {
            while (true) {
                elapsedSec = ((System.currentTimeMillis() - runStartedAtMs) / 1000L).coerceAtLeast(0L)
                kotlinx.coroutines.delay(500L)
            }
        } else {
            elapsedSec = 0L
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                com.hermes.nativeagent.ui.components.AttachmentEncoder.loadImage(context, uri)
                    .onSuccess { img -> attachedImages = attachedImages + img }
                    .onFailure { err -> viewModel.showToast("Gagal memuat gambar: ${err.message}") }
            }
        }
    }

    val textFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                com.hermes.nativeagent.ui.components.AttachmentEncoder.loadTextFile(context, uri)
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

    LaunchedEffect(prefillText) {
        if (!prefillText.isNullOrBlank()) {
            input = prefillText
            onPrefillConsumed()
        }
    }

    LaunchedEffect(sharedImageUri) {
        if (sharedImageUri != null) {
            com.hermes.nativeagent.ui.components.AttachmentEncoder.loadImage(context, sharedImageUri)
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
    val (activeProviderName, activeModelId) = remember(providers, settings) {
        viewModel.activeDisplayModel()
    }
    val showSlashMenu = input.startsWith("/") && !input.contains(" ")

    fun dispatchInput(raw: String, imgs: List<com.hermes.nativeagent.core.llm.ImageAttachment> = emptyList()) {
        val text = raw.trim()
        if (text.isEmpty() && imgs.isEmpty()) return
        if (text.equals("/palette", ignoreCase = true)) {
            onOpenPalette()
            return
        }
        if (text.equals("/files", ignoreCase = true)) {
            onOpenWorkspace(com.hermes.nativeagent.data.model.WorkspacePaneTab.FILES)
            return
        }
        if (text.equals("/terminal", ignoreCase = true)) {
            onOpenWorkspace(com.hermes.nativeagent.data.model.WorkspacePaneTab.TERMINAL)
            return
        }

        if (isRunning) {
            val route = com.hermes.nativeagent.core.desktop.BusySubmitResolver.derive(
                com.hermes.nativeagent.core.desktop.BusySubmitInputs(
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
                com.hermes.nativeagent.core.desktop.ComposerBusyAction.STEER -> viewModel.submitSteer(text)
                com.hermes.nativeagent.core.desktop.ComposerBusyAction.INTERRUPT -> viewModel.interruptAndSend(text, imgs) { voiceController.speak(it) }
                com.hermes.nativeagent.core.desktop.ComposerBusyAction.QUEUE -> viewModel.enqueuePrompt(text, imgs)
                com.hermes.nativeagent.core.desktop.ComposerBusyAction.STOP -> viewModel.stopGeneration()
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

    val diffCount = remember(messages) {
        messages.sumOf { msg -> msg.toolTraces.count { !it.diffPreview.isNullOrBlank() } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Hermes Desktop top bar with Agent/Model switcher, Workspace pane & Command Palette
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onOpenSessions, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Sidebar & Sesi")
                    }

                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = ext.cardElevated,
                        border = BorderStroke(1.dp, if (backendReady) ext.borderStrong else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 4.dp)
                            .clickable {
                                if (backendReady) showQuickSwitch = true else onOpenSettings()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                    fontSize = 12.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 135.dp)
                            )
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Ganti model",
                                tint = ext.textMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenPalette, modifier = Modifier.size(36.dp)) {
                            Icon(
                                androidx.compose.material.icons.Icons.Rounded.Search,
                                contentDescription = "Command Palette",
                                tint = ext.textMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = { onOpenWorkspace(null) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box {
                                Icon(
                                    Icons.Rounded.Terminal,
                                    contentDescription = "Workspace Pane",
                                    tint = if (workspacePaneOpen) MaterialTheme.colorScheme.primary else ext.textMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                                if (diffCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(ext.warning)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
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
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (liveVoiceActive) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = if (liveVoiceActive) "Hentikan Live Voice" else "Mode Live Voice",
                                tint = if (liveVoiceActive) ext.danger else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(onClick = { viewModel.createNewSession() }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = "Obrolan baru", modifier = Modifier.size(20.dp))
                        }
                    }
                }
                AnimatedVisibility(visible = liveVoiceActive) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PulsingDot(
                                color = if (isListening) ext.danger else MaterialTheme.colorScheme.primary,
                                size = 9.dp
                            )
                            Text(
                                text = when {
                                    isListening -> "Live Voice • Mendengarkan... (ucap 'stop' untuk keluar)"
                                    isSpeaking -> "Live Voice • Berbicara..."
                                    isRunning -> "Live Voice • $statusText"
                                    else -> "Live Voice aktif"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    liveVoiceActive = false
                                    voiceController.stopListening()
                                    voiceController.stopSpeaking()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Selesai", color = ext.danger, fontSize = 11.5.sp)
                            }
                        }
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
                onOpenLinux = onOpenLinux,
                onPickPrompt = { prompt ->
                    if (backendReady) dispatchInput(prompt)
                    else {
                        input = prompt
                        onOpenSettings()
                    }
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            val lastAssistantId = remember(messages) {
                messages.lastOrNull { it.role == MessageRole.ASSISTANT }?.id
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    if (msg.role == MessageRole.SYSTEM) {
                        CompressionCheckpointCard(summary = msg.content)
                    } else {
                        ChatBubble(
                            message = msg,
                            isLastAssistant = msg.id == lastAssistantId && !isRunning,
                            onSpeak = { voiceController.speak(msg.content) },
                            onRetry = { viewModel.retryLastTurn { voiceController.speak(it) } },
                            onFork = { viewModel.forkActiveSession() }
                        )
                    }
                }
            }
        }

        // Live Todo Plan Card (mirrors upstream todo_tool.py)
        if (activeTodos.isNotEmpty()) {
            TodoPlanCard(
                items = activeTodos,
                onClear = { viewModel.clearActiveTodos() }
            )
        }

        // Live Agent status pill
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

        // Interactive Clarify card (upstream clarify_tool.py parity)
        pendingClarify?.let { req ->
            ClarifyInlineCard(
                request = req,
                onAnswer = { reply -> viewModel.answerClarify(reply) }
            )
        }

        // Inline Approval banner
        pendingApproval?.let { req ->
            ApprovalInlineCard(
                request = req,
                onApproveOnce = { viewModel.resolveApproval(ApprovalDecision.APPROVE_ONCE) },
                onAllowSession = { viewModel.resolveApproval(ApprovalDecision.ALLOW_SAFE_SESSION) },
                onDeny = { viewModel.resolveApproval(ApprovalDecision.DENY) }
            )
        }

        // Categorized Slash Command & Skills palette
        AnimatedVisibility(visible = showSlashMenu) {
            val filter = input.removePrefix("/").lowercase()
            val matchedCmds = SlashCommands.builtIns.filter {
                it.command.contains(filter) || it.description.lowercase().contains(filter)
            }.take(6)
            val matchedSkills = skills.filter {
                it.slug.contains(filter) || it.name.lowercase().contains(filter)
            }.take(4)

            if (matchedCmds.isNotEmpty() || matchedSkills.isNotEmpty()) {
                Surface(
                    color = ext.cardElevated,
                    border = BorderStroke(1.dp, ext.borderStrong),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height((matchedCmds.size + matchedSkills.size).coerceAtMost(6) * 46.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(matchedCmds, key = { "cmd_${it.command}" }) { spec ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (spec.usage.contains('<')) {
                                            input = "/${spec.command} "
                                        } else {
                                            input = ""
                                            dispatchInput("/${spec.command}")
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Terminal, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(spec.usage, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                    Text(spec.description, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = ext.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(spec.category, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = ext.textDim)
                            }
                        }
                        items(matchedSkills, key = { "skill_${it.slug}" }) { skill ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { input = "/${skill.slug} " }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = ext.success, modifier = Modifier.size(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("/${skill.slug}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ext.success)
                                    Text(skill.description, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = ext.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("Skill", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = ext.textDim)
                            }
                        }
                    }
                }
            }
        }

        // Attachment chips above composer
        AnimatedVisibility(visible = attachedImages.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                attachedImages.forEach { img ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Image, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Text(img.fileName.take(18), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), maxLines = 1)
                            IconButton(
                                onClick = { attachedImages = attachedImages - img },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus lampiran", modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
        }

        // Queue Panel (Hermes Desktop `queue-panel.tsx`): visible whenever messages wait while agent works
        AnimatedVisibility(visible = promptQueue.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ext.cardSubtle,
                border = BorderStroke(0.8.dp, ext.borderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "ANTREAN (${promptQueue.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    promptQueue.forEach { qItem ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = qItem.text.ifBlank { "📎 ${qItem.images.size} gambar" },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = ext.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.forceSendQueuedPrompt(qItem.id) { voiceController.speak(it) } },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, "Kirim paksa", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                            }
                            IconButton(
                                onClick = { viewModel.removeQueuedPrompt(qItem.id) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Rounded.Close, "Hapus antrean", tint = ext.textDim, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // Official Hermes Portal composer (#171635 card, 12dp top corners, 2dp spectrum bottom edge)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                color = ext.composerFill,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Row 1: Agent/Model + Reasoning Effort + Approval + Busy Mode pills
                    val currentEffort = settings.reasoningEffort
                    val currentBusyMode = settings.busySubmitMode
                    val currentApproval = settings.approvalPolicy
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, top = 9.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clickable {
                                    if (backendReady) showQuickSwitch = true else onOpenSettings()
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (backendReady) ext.success else ext.warning)
                            )
                            Text(
                                text = "${viewModel.allPersonas().firstOrNull { it.id == settings.activePersonaId }?.name ?: "Hermes"} • ${activeModelId.substringAfterLast('/')}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = ext.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 130.dp)
                            )
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = ext.textDim,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        com.hermes.nativeagent.ui.components.PortalChipControl(
                            label = currentEffort.shortLabel,
                            icon = Icons.Rounded.Psychology,
                            active = currentEffort != com.hermes.nativeagent.data.model.ReasoningEffort.OFF,
                            onClick = {
                                val list = com.hermes.nativeagent.data.model.ReasoningEffort.entries
                                val next = list[(currentEffort.ordinal + 1) % list.size]
                                viewModel.updateReasoningEffort(next)
                                viewModel.showToast("Reasoning effort: ${next.label}")
                            }
                        )
                        com.hermes.nativeagent.ui.components.PortalChipControl(
                            label = when (currentApproval) {
                                com.hermes.nativeagent.data.model.ApprovalPolicy.ASK_ALL -> "Manual"
                                com.hermes.nativeagent.data.model.ApprovalPolicy.AUTO_SAFE -> "Smart"
                                com.hermes.nativeagent.data.model.ApprovalPolicy.FULL_AUTO -> "Auto"
                            },
                            icon = Icons.Rounded.Security,
                            accent = when (currentApproval) {
                                com.hermes.nativeagent.data.model.ApprovalPolicy.ASK_ALL -> ext.warning
                                com.hermes.nativeagent.data.model.ApprovalPolicy.AUTO_SAFE -> MaterialTheme.colorScheme.primary
                                com.hermes.nativeagent.data.model.ApprovalPolicy.FULL_AUTO -> ext.danger
                            },
                            active = true,
                            onClick = {
                                val list = com.hermes.nativeagent.data.model.ApprovalPolicy.entries
                                val next = list[(currentApproval.ordinal + 1) % list.size]
                                viewModel.updateApprovalPolicyQuick(next)
                            }
                        )
                        com.hermes.nativeagent.ui.components.PortalChipControl(
                            label = currentBusyMode.shortLabel,
                            active = isRunning,
                            onClick = {
                                val list = com.hermes.nativeagent.data.model.BusySubmitMode.entries
                                val next = list[(currentBusyMode.ordinal + 1) % list.size]
                                viewModel.updateBusySubmitMode(next)
                                viewModel.showToast("Saat sibuk: ${next.label}")
                            }
                        )
                    }

                    // Row 2: full-width clean multi-line editor
                    TextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                when {
                                    isListening -> "Mendengarkan..."
                                    isRunning -> "Ketik untuk ${currentBusyMode.shortLabel} saat Hermes bekerja..."
                                    else -> "Tanya Hermes atau ketik / untuk perintah..."
                                },
                                color = ext.textDim,
                                fontSize = 14.sp
                            )
                        },
                        maxLines = 5,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Row 3: 36dp squircle controls (10dp radius) + BusySubmitResolver circular CTA
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ComposerSquircleButton(Icons.Rounded.Image, "Gambar") {
                                imagePicker.launch("image/*")
                            }
                            ComposerSquircleButton(Icons.Rounded.AttachFile, "File") {
                                textFilePicker.launch("*/*")
                            }
                            ComposerSquircleButton(
                                icon = Icons.Rounded.AutoAwesome,
                                contentDesc = "Perintah & skill",
                                tint = if (showSlashMenu) MaterialTheme.colorScheme.primary else ext.textMuted
                            ) {
                                input = if (input.startsWith("/")) "" else "/"
                            }
                            ComposerSquircleButton(
                                icon = Icons.Rounded.Terminal,
                                contentDesc = "Workspace Pane",
                                tint = if (workspacePaneOpen) MaterialTheme.colorScheme.primary else ext.textMuted
                            ) {
                                onOpenWorkspace(null)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ComposerSquircleButton(
                                icon = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDesc = "Dikte suara",
                                tint = if (isListening) ext.danger else ext.textMuted
                            ) {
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
                            }

                            val hasPayload = input.isNotBlank() || attachedImages.isNotEmpty()
                            val submitState = com.hermes.nativeagent.core.desktop.BusySubmitResolver.derive(
                                com.hermes.nativeagent.core.desktop.BusySubmitInputs(
                                    busy = isRunning,
                                    hasPayload = hasPayload,
                                    mode = settings.busySubmitMode,
                                    attachmentCount = attachedImages.size,
                                    blockingPrompt = pendingApproval != null || pendingClarify != null,
                                    canSteerCurrentEngine = isLocalSteerable,
                                    isSlashCommand = input.trim().startsWith("/")
                                )
                            )
                            val showStop = isRunning && submitState.action == com.hermes.nativeagent.core.desktop.ComposerBusyAction.STOP
                            val ctaFill = when {
                                showStop -> ext.danger
                                isRunning && submitState.action == com.hermes.nativeagent.core.desktop.ComposerBusyAction.STEER -> ext.warning
                                submitState.canSubmit -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f)
                                else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.22f)
                            }
                            val ctaInk = when {
                                showStop -> Color.White
                                else -> ext.composerFill
                            }
                            Surface(
                                shape = CircleShape,
                                color = ctaFill,
                                modifier = Modifier.size(36.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (showStop) {
                                            viewModel.stopGeneration()
                                        } else if (hasPayload) {
                                            val prompt = input
                                            val imgs = attachedImages
                                            input = ""
                                            attachedImages = emptyList()
                                            dispatchInput(prompt, imgs)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (showStop) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = when {
                                            showStop -> "Hentikan"
                                            isRunning -> submitState.action.name
                                            else -> "Kirim"
                                        },
                                        tint = ctaInk,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Signature 2dp Hermes Portal spectrum bottom edge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ext.spectrumStart, ext.spectrumEnd, MaterialTheme.colorScheme.primary)
                                )
                            )
                    )
                }
            }
        }

        // Collapsible Hermes Desktop Portal Status Bar
        if (settings.showStatusBar) {
            val ctxPct = ((estTokens / 16000f).coerceIn(0f, 1f) * 100).toInt()
            val tokPerSec = if (isRunning && elapsedSec > 0L) (streamedCharsCount / 4f / elapsedSec) else 0f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ext.drawerBg)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable { onOpenWorkspace(com.hermes.nativeagent.data.model.WorkspacePaneTab.FILES) }
                ) {
                    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(if (backendReady) ext.success else ext.warning))
                    Text(
                        text = viewModel.workspacePathDisplay(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = ext.textDim
                    )
                }
                Text(
                    text = "ctx $ctxPct% (${ContextCompressor.formatTokenCount(estTokens)})",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (ctxPct >= 80) ext.warning else ext.textMuted,
                    modifier = Modifier.clickable { showInsightsSheet = true }
                )
                if (isRunning) {
                    Text(
                        text = "%02d:%02d • %.1f tok/s".format(elapsedSec / 60, elapsedSec % 60, tokPerSec),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "v4.0.0",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = ext.textDim
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Sembunyikan Status Bar",
                    tint = ext.textDim,
                    modifier = Modifier.size(14.dp).clickable { viewModel.updateShowStatusBar(false) }
                )
            }
        } else {
            Box(
                modifier = Modifier.fillMaxWidth().padding(end = 12.dp, bottom = 2.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Tampilkan Status Bar",
                    tint = ext.textDim,
                    modifier = Modifier.size(16.dp).clickable { viewModel.updateShowStatusBar(true) }
                )
            }
        }
    }

    if (showInsightsSheet) {
        val toolCallCount = remember(messages) { messages.sumOf { it.toolTraces.size } }
        val userCount = remember(messages) { messages.count { it.role == MessageRole.USER } }
        val assistantCount = remember(messages) { messages.count { it.role == MessageRole.ASSISTANT } }
        val ctxRatio = (estTokens / 16000f).coerceIn(0f, 1f)
        ModalBottomSheet(
            onDismissRequest = { showInsightsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Insight Sesi Aktif", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = ext.codeBg, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Estimasi Token", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text(ContextCompressor.formatTokenCount(estTokens), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = ext.codeBg, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Pesan", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text("$userCount / $assistantCount", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = ext.codeBg, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Tool Call", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text("$toolCallCount", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { ctxRatio },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = "Penggunaan konteks estimasi terhadap batas ringkas 16k (${(ctxRatio * 100).toInt()}%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            showInsightsSheet = false
                            viewModel.compressActiveSession()
                        },
                        enabled = !isRunning && messages.size > 4,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Kompresi") }
                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            showInsightsSheet = false
                            viewModel.forkActiveSession()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Fork") }
                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(viewModel.exportActiveSessionMarkdown()))
                            viewModel.showToast("Obrolan diekspor ke clipboard.")
                            showInsightsSheet = false
                        },
                        shape = RoundedCornerShape(10.dp),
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
            onOpenSettings = {
                showQuickSwitch = false
                onOpenSettings()
            }
        )
    }
}

private operator fun Int.times(dp: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp =
    (this * dp.value).dp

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Text("Persona Agen", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(personas, key = { it.id }) { persona ->
                    androidx.compose.material3.FilterChip(
                        selected = settings.activePersonaId == persona.id,
                        onClick = { viewModel.setActivePersona(persona.id) },
                        label = { Text(persona.name, fontSize = 11.5.sp) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ganti Provider & Model", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpenSettings) { Text("Kelola", fontSize = 12.5.sp) }
            }
            if (settings.starredModels.isNotEmpty()) {
                Text("Favorit", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                Spacer(Modifier.height(4.dp))
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(settings.starredModels.toList()) { modelId ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.clickable {
                                val primary = sorted.firstOrNull { it.enabled }
                                if (primary != null) {
                                    viewModel.updateProviderModel(primary, modelId)
                                    viewModel.recordRecentModel(modelId)
                                    onDismiss()
                                }
                            }
                        ) {
                            Text(
                                text = "★ ${modelId.substringAfterLast('/')}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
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
                    val starred = provider.model in settings.starredModels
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
                                viewModel.recordRecentModel(provider.model)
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
                                onClick = { viewModel.toggleStarredModel(provider.model) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Text(
                                    text = if (starred) "★" else "☆",
                                    color = if (starred) MaterialTheme.colorScheme.primary else ext.textMuted,
                                    fontSize = 16.sp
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
    onOpenLinux: (() -> Unit)? = null,
    onPickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = HermesTokens.colors
    val starters = listOf(
        StarterItem(Icons.Rounded.PhoneAndroid, "Audit HP", "Baterai, RAM & storage", "/device-audit cek kondisi baterai, RAM, dan storage saat ini"),
        StarterItem(Icons.Rounded.Public, "Riset Web", "Info terbaru lewat web", "/web-research berita AI open-source terbaru minggu ini"),
        StarterItem(Icons.Rounded.Psychology, "Mode Goal", "Rencana & eksekusi otonom", "/goal audit perangkat lalu simpan ringkasannya ke MEMORY.md"),
        StarterItem(Icons.Rounded.Schedule, "Perintah Cepat", "Lihat semua slash command", "/help")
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
            text = "Hermes Agent",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (backendReady) "Terhubung ke $activeProviderName — sesi, memori, skill & tool aktif."
            else "Agen AI native dengan runtime Ubuntu Linux, protokol sesi Hermes, memori, skill & MCP.",
            style = MaterialTheme.typography.bodySmall,
            color = ext.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 310.dp)
        )

        if (!backendReady) {
            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ext.composerFill,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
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
                            Icon(Icons.Rounded.Terminal, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pilih Engine Hermes",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Jalankan Hermes asli di Ubuntu 24.04 lokal atau hubungkan API / Gateway remote.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = ext.textMuted
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onOpenLinux != null) {
                            Button(
                                onClick = onOpenLinux,
                                shape = RoundedCornerShape(9.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Runtime Ubuntu", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        androidx.compose.material3.OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, ext.borderStrong),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Atur API / Gateway", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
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
    isLastAssistant: Boolean,
    onSpeak: () -> Unit,
    onRetry: () -> Unit,
    onFork: () -> Unit
) {
    val ext = HermesTokens.colors
    val clipboard = LocalClipboardManager.current

    if (message.role == MessageRole.USER) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.composerFill,
                border = BorderStroke(1.dp, ext.userBubbleBorder),
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    } else {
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
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ActionPill(Icons.Rounded.ContentCopy, "Salin") {
                                clipboard.setText(AnnotatedString(message.content))
                            }
                            ActionPill(Icons.AutoMirrored.Rounded.VolumeUp, "Bacakan", onSpeak)
                            if (isLastAssistant) {
                                ActionPill(Icons.Rounded.Refresh, "Ulang", onRetry)
                                ActionPill(Icons.AutoMirrored.Rounded.CallSplit, "Fork", onFork)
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

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val ext = HermesTokens.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ext.cardSubtle,
        border = BorderStroke(1.dp, ext.border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = ext.textMuted, modifier = Modifier.size(13.dp))
            Text(label, fontSize = 11.sp, color = ext.textMuted)
        }
    }
}

@Composable
private fun ComposerSquircleButton(
    icon: ImageVector,
    contentDesc: String,
    tint: Color = HermesTokens.colors.textMuted,
    onClick: () -> Unit
) {
    val ext = HermesTokens.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ext.cardElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, ext.border),
        modifier = Modifier.size(36.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
