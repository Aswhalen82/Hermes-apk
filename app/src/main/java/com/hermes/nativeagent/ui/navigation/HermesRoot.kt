package com.hermes.nativeagent.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.data.model.ChatSession
import com.hermes.nativeagent.ui.components.VoiceController
import com.hermes.nativeagent.ui.screens.CapabilitiesScreen
import com.hermes.nativeagent.ui.screens.ChatScreen
import com.hermes.nativeagent.ui.screens.CronScreen
import com.hermes.nativeagent.ui.screens.LinuxScreen
import com.hermes.nativeagent.ui.screens.SettingsScreen
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NavDest(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CHAT("Chat", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    LINUX("Linux", Icons.Rounded.Terminal, Icons.Rounded.Terminal),
    CAPABILITIES("Kapabilitas", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    CRON("Cron", Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    SETTINGS("Setelan", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HermesRoot(
    viewModel: MainViewModel,
    sharedText: String?,
    onSharedTextConsumed: () -> Unit,
    sharedImageUri: android.net.Uri? = null,
    onSharedImageConsumed: () -> Unit = {},
    shortcutAction: String? = null,
    onShortcutConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val voiceController = remember { VoiceController(context) }
    DisposableEffect(Unit) {
        onDispose { voiceController.release() }
    }

    var currentDest by remember { mutableStateOf(NavDest.CHAT) }
    var showSessionsSheet by remember { mutableStateOf(false) }
    var renamingSession by remember { mutableStateOf<ChatSession?>(null) }
    var startLiveVoiceTrigger by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val toast by viewModel.toastMessage.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val activeSessionId by viewModel.activeSessionId.collectAsState()
    val ext = HermesTokens.colors

    LaunchedEffect(toast) {
        toast?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeToast()
        }
    }

    LaunchedEffect(sharedText, sharedImageUri) {
        if (!sharedText.isNullOrBlank() || sharedImageUri != null) {
            currentDest = NavDest.CHAT
        }
    }

    LaunchedEffect(shortcutAction) {
        when (shortcutAction) {
            com.hermes.nativeagent.MainActivity.SHORTCUT_NEW_CHAT -> {
                viewModel.createNewSession()
                currentDest = NavDest.CHAT
                onShortcutConsumed()
            }
            com.hermes.nativeagent.MainActivity.SHORTCUT_LINUX -> {
                currentDest = NavDest.LINUX
                onShortcutConsumed()
            }
            com.hermes.nativeagent.MainActivity.SHORTCUT_LIVE_VOICE -> {
                currentDest = NavDest.CHAT
                startLiveVoiceTrigger = true
                onShortcutConsumed()
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column {
                HorizontalDivider(color = ext.border, thickness = 0.8.dp)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    NavDest.entries.forEach { dest ->
                        val selected = currentDest == dest
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentDest = dest },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = {
                                Text(
                                    dest.label,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = ext.textMuted,
                                unselectedTextColor = ext.textMuted
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (currentDest) {
                NavDest.CHAT -> ChatScreen(
                    viewModel = viewModel,
                    voiceController = voiceController,
                    prefillText = sharedText,
                    onPrefillConsumed = onSharedTextConsumed,
                    sharedImageUri = sharedImageUri,
                    onSharedImageConsumed = onSharedImageConsumed,
                    startLiveVoiceTrigger = startLiveVoiceTrigger,
                    onLiveVoiceTriggerConsumed = { startLiveVoiceTrigger = false },
                    onOpenSessions = { showSessionsSheet = true },
                    onOpenSettings = { currentDest = NavDest.SETTINGS }
                )
                NavDest.LINUX -> LinuxScreen(
                    viewModel = viewModel,
                    onOpenChat = { currentDest = NavDest.CHAT }
                )
                NavDest.CAPABILITIES -> CapabilitiesScreen(viewModel)
                NavDest.CRON -> CronScreen(viewModel)
                NavDest.SETTINGS -> SettingsScreen(viewModel)
            }
        }
    }

    if (showSessionsSheet) {
        val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")) }
        var search by remember { mutableStateOf("") }
        val filtered = remember(sessions, search) {
            val q = search.trim().lowercase()
            if (q.isEmpty()) sessions else sessions.filter { it.title.lowercase().contains(q) }
        }
        ModalBottomSheet(
            onDismissRequest = { showSessionsSheet = false },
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
                    Text("Riwayat Sesi (${sessions.size})", style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = {
                            viewModel.createNewSession()
                            showSessionsSheet = false
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Baru", fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text("Cari obrolan...", fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { session ->
                        val isActive = session.id == activeSessionId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else ext.cardElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else ext.border
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectSession(session.id)
                                    showSessionsSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${fmt.format(Date(session.updatedAt))} • ${session.mode.label}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = ext.textMuted
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.selectSession(session.id)
                                        viewModel.forkActiveSession()
                                        showSessionsSheet = false
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.CallSplit,
                                        contentDescription = "Fork sesi",
                                        tint = ext.textMuted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { renamingSession = session },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Ganti nama",
                                        tint = ext.textMuted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteSession(session.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus sesi",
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
    }

    renamingSession?.let { target ->
        var newTitle by remember(target.id) { mutableStateOf(target.title) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { renamingSession = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Ganti Nama Sesi") },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameSession(target.id, newTitle)
                        renamingSession = null
                    },
                    enabled = newTitle.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { renamingSession = null }) { Text("Batal") }
            }
        )
    }
}
