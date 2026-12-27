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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
    val sessions by viewModel.sessions.collectAsState()
    val activeSessionId by viewModel.activeSessionId.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()
    val statusText by viewModel.statusText.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val skills by viewModel.skills.collectAsState()
    val pendingApproval by viewModel.pendingApproval.collectAsState()
    val isListening by voiceController.isListening.collectAsState()

    val context = LocalContext.current
    val ext = HermesTokens.colors
    var input by remember { mutableStateOf("") }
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

    val activeTitle = sessions.firstOrNull { it.id == activeSessionId }?.title ?: "Hermes"
    val backendReady = viewModel.hasConfiguredBackend()
    val showSlashMenu = input.startsWith("/") && !input.contains(" ")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            navigationIcon = {
                IconButton(onClick = onOpenSessions) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Sesi obrolan")
                }
            },
            title = {
                Column {
                    Text(
                        text = activeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isRunning -> MaterialTheme.colorScheme.primary
                                        backendReady -> ext.success
                                        else -> ext.warning
                                    }
                                )
                        )
                        Text(
                            text = if (isRunning) statusText else if (settings.agentMode == AgentMode.REMOTE_GATEWAY) "Remote Gateway" else "On-Device Native",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = ext.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            actions = {
                IconButton(onClick = { viewModel.createNewSession() }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Obrolan baru")
                }
            }
        )

        if (messages.isEmpty()) {
            EmptyChatWelcome(
                backendReady = backendReady,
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
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onSpeak = { voiceController.speak(msg.content) }
                    )
                }
            }
        }

        // Inline approval banner pauses the tool loop until tapped.
        pendingApproval?.let { req ->
            ApprovalInlineCard(
                request = req,
                onApproveOnce = { viewModel.resolveApproval(ApprovalDecision.APPROVE_ONCE) },
                onAllowSession = { viewModel.resolveApproval(ApprovalDecision.ALLOW_SAFE_SESSION) },
                onDeny = { viewModel.resolveApproval(ApprovalDecision.DENY) }
            )
        }

        // Quick slash-command skill picker.
        AnimatedVisibility(visible = showSlashMenu && skills.isNotEmpty()) {
            Surface(
                color = ext.cardElevated,
                border = BorderStroke(1.dp, ext.border),
                shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)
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
                                .padding(horizontal = 14.dp, vertical = 9.dp),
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

        // Composer bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = "Input suara",
                        tint = if (isListening) ext.danger else ext.textMuted
                    )
                }

                TextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(
                            if (isListening) "Mendengarkan..." else "Tanya Hermes atau ketik /skill...",
                            color = ext.textMuted,
                            fontSize = 14.sp
                        )
                    },
                    maxLines = 5,
                    shape = RoundedCornerShape(22.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = ext.cardElevated,
                        unfocusedContainerColor = ext.cardElevated,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = CircleShape,
                    color = if (isRunning) ext.danger else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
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
                            tint = if (isRunning) Color.White else MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChatWelcome(
    backendReady: Boolean,
    onOpenSettings: () -> Unit,
    onPickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = HermesTokens.colors
    val starters = listOf(
        "Audit HP" to "/device-audit cek kondisi baterai, RAM, dan storage saat ini",
        "Riset Web" to "/web-research berita AI open-source terbaru minggu ini",
        "Ingat Profil" to "Simpan ke memori bahwa saya suka jawaban ringkas dan teknis.",
        "Tugas Rutin" to "Jadwalkan cek info perangkat setiap 60 menit."
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HermesLogo(size = 76.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Hermes Native",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Agent AI otonom native di Android — memori persisten, skill reusable, tool lokal, MCP, dan cron.",
            style = MaterialTheme.typography.bodySmall,
            color = ext.textMuted,
            modifier = Modifier.widthIn(max = 300.dp)
        )

        if (!backendReady) {
            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Provider belum diatur",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Tambahkan API key (OpenRouter, Nous, OpenAI, Anthropic, Ollama) atau Remote Gateway.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                    }
                    Button(
                        onClick = onOpenSettings,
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            starters.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { (title, prompt) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.cardElevated,
                            border = BorderStroke(1.dp, ext.border),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onPickPrompt(prompt) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = ext.textMuted,
                                    maxLines = 2,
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
                shape = RoundedCornerShape(16.dp, 4.dp, 16.dp, 16.dp),
                color = ext.userBubble,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.widthIn(max = 310.dp)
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
            if (message.reasoning.isNotBlank()) {
                ThinkingCard(reasoning = message.reasoning, isStreaming = message.isStreaming)
            }
            message.toolTraces.forEach { trace ->
                ToolTraceCard(trace = trace)
            }
            if (message.content.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp),
                    color = ext.assistantSurface,
                    border = BorderStroke(1.dp, ext.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        MarkdownView(markdown = message.content)
                        if (!message.isStreaming) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = message.modelUsed.ifBlank { "Hermes" },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = ext.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(
                                        onClick = onSpeak,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Bacakan",
                                            tint = ext.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(message.content)) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "Salin",
                                            tint = ext.textMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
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
                        text = "Menyusun respons...",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                }
            }
        }
    }
}
