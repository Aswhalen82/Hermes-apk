package com.hermes.nativeagent.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.MainActivity
import com.hermes.nativeagent.data.model.AgentMode
import com.hermes.nativeagent.data.model.ChatSession
import com.hermes.nativeagent.ui.components.HermesLogo
import com.hermes.nativeagent.ui.components.VoiceController
import com.hermes.nativeagent.ui.screens.CapabilitiesScreen
import com.hermes.nativeagent.ui.screens.ChatScreen
import com.hermes.nativeagent.ui.screens.CronScreen
import com.hermes.nativeagent.ui.screens.LinuxScreen
import com.hermes.nativeagent.ui.screens.SettingsScreen
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NavDest(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CHAT("Chat", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    LINUX("Runtime Ubuntu", Icons.Rounded.Terminal, Icons.Rounded.Terminal),
    CAPABILITIES("Kapabilitas", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    CRON("Cron & Jadwal", Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    SETTINGS("Setelan", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

/**
 * Official Hermes Portal-inspired shell: full-height stage paired with a Cosmic Navy slide-out
 * sidebar drawer containing live synced sessions, engine status, and workspace pages.
 */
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

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var currentDest by remember { mutableStateOf(NavDest.CHAT) }
    var renamingSession by remember { mutableStateOf<ChatSession?>(null) }
    var startLiveVoiceTrigger by remember { mutableStateOf(false) }
    var sessionQuery by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }
    val toast by viewModel.toastMessage.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val activeSessionId by viewModel.activeSessionId.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val linuxState by viewModel.linuxState.collectAsState()
    val ext = HermesTokens.colors
    val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")) }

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
            MainActivity.SHORTCUT_NEW_CHAT -> {
                viewModel.createNewSession()
                currentDest = NavDest.CHAT
                onShortcutConsumed()
            }
            MainActivity.SHORTCUT_LINUX -> {
                currentDest = NavDest.LINUX
                onShortcutConsumed()
            }
            MainActivity.SHORTCUT_LIVE_VOICE -> {
                currentDest = NavDest.CHAT
                startLiveVoiceTrigger = true
                onShortcutConsumed()
            }
        }
    }

    fun openDrawer() {
        if (settings.agentMode == AgentMode.REMOTE_GATEWAY) {
            viewModel.syncRemoteSessions()
        }
        scope.launch { drawerState.open() }
    }

    fun navigateTo(dest: NavDest) {
        currentDest = dest
        scope.launch { drawerState.close() }
    }

    val engineBadgeText = when {
        settings.agentMode == AgentMode.REMOTE_GATEWAY && linuxState.gatewayHealthy -> "Ubuntu • Live"
        settings.agentMode == AgentMode.REMOTE_GATEWAY -> "Gateway"
        else -> "Lokal"
    }
    val engineBadgeOnline =
        (settings.agentMode == AgentMode.REMOTE_GATEWAY && linuxState.gatewayHealthy) ||
            (settings.agentMode == AgentMode.LOCAL_AGENT && viewModel.hasConfiguredBackend())

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = ext.drawerBg,
                drawerContentColor = MaterialTheme.colorScheme.onSurface,
                drawerShape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
                modifier = Modifier.width(304.dp).fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // Brand header + live engine indicator
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HermesLogo(size = 28.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hermes",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.2).sp
                                )
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (engineBadgeOnline) ext.success else ext.warning)
                                )
                                Text(
                                    text = engineBadgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (engineBadgeOnline) ext.success else ext.textMuted
                                )
                            }
                        }
                        if (settings.agentMode == AgentMode.REMOTE_GATEWAY) {
                            IconButton(
                                onClick = { viewModel.syncRemoteSessions() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Sinkron sesi",
                                    tint = ext.textMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Primary New Chat control
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = ext.composerFill,
                        border = BorderStroke(1.dp, ext.borderStrong),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.createNewSession()
                                navigateTo(NavDest.CHAT)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                "Obrolan Baru",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = sessionQuery,
                        onValueChange = { sessionQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(16.dp), tint = ext.textDim) },
                        placeholder = { Text("Cari sesi...", fontSize = 12.5.sp, color = ext.textDim) },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "SESI (${sessions.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                        color = ext.textDim,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )

                    val filtered = remember(sessions, sessionQuery) {
                        val q = sessionQuery.trim().lowercase()
                        if (q.isEmpty()) sessions else sessions.filter { it.title.lowercase().contains(q) }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        items(filtered, key = { it.id }) { session ->
                            val isActive = session.id == activeSessionId && currentDest == NavDest.CHAT
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isActive) ext.composerFill else Color.Transparent,
                                border = if (isActive) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectSession(session.id)
                                        navigateTo(NavDest.CHAT)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 7.dp, bottom = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isActive) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.5.dp)
                                                .height(22.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (isActive) MaterialTheme.colorScheme.onSurface else ext.textMuted
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = fmt.format(Date(session.updatedAt)),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = ext.textDim
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            viewModel.selectSession(session.id)
                                            viewModel.forkActiveSession()
                                            scope.launch { drawerState.close() }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.CallSplit, "Fork", tint = ext.textDim, modifier = Modifier.size(14.dp))
                                    }
                                    IconButton(
                                        onClick = { renamingSession = session },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, "Rename", tint = ext.textDim, modifier = Modifier.size(14.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteSession(session.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = ext.danger.copy(alpha = 0.85f), modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = ext.border, thickness = 0.8.dp)
                    Spacer(Modifier.height(6.dp))

                    // Workspace pages rail (mirrors Hermes Desktop sidebar navigation)
                    NavDest.entries.forEach { dest ->
                        val selected = currentDest == dest
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { navigateTo(dest) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else ext.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else ext.textMuted
                                    )
                                )
                                if (dest == NavDest.LINUX && linuxState.gatewayHealthy) {
                                    Spacer(Modifier.weight(1f))
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(ext.success)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) }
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
                        onOpenSessions = { openDrawer() },
                        onOpenSettings = { currentDest = NavDest.SETTINGS },
                        onOpenLinux = { navigateTo(NavDest.LINUX) }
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
    }

    renamingSession?.let { target ->
        var newTitle by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renamingSession = null },
            containerColor = ext.drawerBg,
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
                TextButton(onClick = { renamingSession = null }) { Text("Batal") }
            }
        )
    }
}
