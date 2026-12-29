package com.hermes.nativeagent.ui.navigation

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.MainActivity
import com.hermes.nativeagent.data.model.AgentMode
import com.hermes.nativeagent.data.model.ChatSession
import com.hermes.nativeagent.data.model.SidebarDensity
import com.hermes.nativeagent.data.model.WorkspacePaneTab
import com.hermes.nativeagent.ui.components.AgentTileAvatar
import com.hermes.nativeagent.ui.components.HermesLogo
import com.hermes.nativeagent.ui.components.VoiceController
import com.hermes.nativeagent.ui.screens.AgentsScreen
import com.hermes.nativeagent.ui.screens.CapabilitiesScreen
import com.hermes.nativeagent.ui.screens.ChatScreen
import com.hermes.nativeagent.ui.screens.CommandPaletteDialog
import com.hermes.nativeagent.ui.screens.CronScreen
import com.hermes.nativeagent.ui.screens.InboxScreen
import com.hermes.nativeagent.ui.screens.LibraryScreen
import com.hermes.nativeagent.ui.screens.LinuxScreen
import com.hermes.nativeagent.ui.screens.SettingsScreen
import com.hermes.nativeagent.ui.screens.WorkspacePane
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NavDest(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CHAT("Chats", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    LIBRARY("Library", Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen),
    AGENTS("Agents", Icons.Rounded.Group, Icons.Outlined.Group),
    CRON("Routines", Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    INBOX("Inbox", Icons.Rounded.Inbox, Icons.Outlined.Inbox),
    CAPABILITIES("Capabilities", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    LINUX("Runtime Ubuntu", Icons.Rounded.Terminal, Icons.Rounded.Terminal),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

/**
 * Full Hermes Desktop shell adapted cleanly for Android phones & tablets:
 * - Wide screens (>= 840dp): persistent docked sidebar + optional docked right Workspace pane.
 * - Phones: slide-out Cosmic Navy drawer + slide-over Workspace sheet + Command Palette overlay.
 * - Sidebar follows DESIGN.md boxed Machine → collapsible Agent → indented nested Chats + guide lines.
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

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isWideDesktop = screenWidthDp >= 840

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var currentDest by remember { mutableStateOf(NavDest.CHAT) }
    var renamingSession by remember { mutableStateOf<ChatSession?>(null) }
    var startLiveVoiceTrigger by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    var showWorkspacePane by remember { mutableStateOf(false) }
    var workspaceTab by remember { mutableStateOf(WorkspacePaneTab.FILES) }
    var palettePrefill by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val toast by viewModel.toastMessage.collectAsState()
    val settings by viewModel.settings.collectAsState()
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

    fun openSidebar() {
        if (settings.agentMode == AgentMode.REMOTE_GATEWAY) {
            viewModel.syncRemoteSessions()
        }
        if (!isWideDesktop) {
            scope.launch { drawerState.open() }
        }
    }

    fun navigateTo(dest: NavDest) {
        currentDest = dest
        if (!isWideDesktop) {
            scope.launch { drawerState.close() }
        }
    }

    val stageContent: @Composable () -> Unit = {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentDest) {
                        NavDest.CHAT -> ChatScreen(
                            viewModel = viewModel,
                            voiceController = voiceController,
                            prefillText = palettePrefill ?: sharedText,
                            onPrefillConsumed = {
                                if (palettePrefill != null) palettePrefill = null
                                else onSharedTextConsumed()
                            },
                            sharedImageUri = sharedImageUri,
                            onSharedImageConsumed = onSharedImageConsumed,
                            startLiveVoiceTrigger = startLiveVoiceTrigger,
                            onLiveVoiceTriggerConsumed = { startLiveVoiceTrigger = false },
                            onOpenSessions = { openSidebar() },
                            onOpenSettings = { navigateTo(NavDest.SETTINGS) },
                            onOpenLinux = { navigateTo(NavDest.LINUX) },
                            onOpenPalette = { showCommandPalette = true },
                            onOpenWorkspace = { tab ->
                                if (tab != null) workspaceTab = tab
                                showWorkspacePane = !showWorkspacePane || (tab != null && !showWorkspacePane)
                            },
                            workspacePaneOpen = showWorkspacePane
                        )
                        NavDest.LIBRARY -> LibraryScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true },
                            onOpenSession = { sid ->
                                viewModel.selectSession(sid)
                                navigateTo(NavDest.CHAT)
                            }
                        )
                        NavDest.AGENTS -> AgentsScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true },
                            onOpenChat = { navigateTo(NavDest.CHAT) }
                        )
                        NavDest.CRON -> CronScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true }
                        )
                        NavDest.INBOX -> InboxScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true },
                            onOpenSession = { sid ->
                                viewModel.selectSession(sid)
                                navigateTo(NavDest.CHAT)
                            }
                        )
                        NavDest.CAPABILITIES -> CapabilitiesScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true }
                        )
                        NavDest.LINUX -> LinuxScreen(
                            viewModel = viewModel,
                            onOpenChat = { navigateTo(NavDest.CHAT) },
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true }
                        )
                        NavDest.SETTINGS -> SettingsScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true }
                        )
                    }
                }

                // Docked Right Workspace Pane on wide / tablet screens
                if (isWideDesktop && currentDest == NavDest.CHAT && showWorkspacePane) {
                    VerticalDivider(color = ext.border, thickness = 0.8.dp)
                    WorkspacePane(
                        viewModel = viewModel,
                        selectedTab = workspaceTab,
                        onSelectTab = { workspaceTab = it },
                        onClose = { showWorkspacePane = false },
                        modifier = Modifier.width(340.dp)
                    )
                }
            }
        }
    }

    if (isWideDesktop) {
        Row(modifier = Modifier.fillMaxSize().background(ext.drawerBg)) {
            Box(
                modifier = Modifier
                    .width(292.dp)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                HermesDesktopSidebarContent(
                    viewModel = viewModel,
                    currentDest = currentDest,
                    onNavigate = { navigateTo(it) },
                    onOpenPalette = { showCommandPalette = true },
                    onRequestRename = { renamingSession = it },
                    onSessionPicked = { sid ->
                        viewModel.selectSession(sid)
                        navigateTo(NavDest.CHAT)
                    }
                )
            }
            VerticalDivider(color = ext.border, thickness = 0.8.dp)
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                stageContent()
            }
        }
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            scrimColor = Color.Black.copy(alpha = 0.62f),
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = ext.drawerBg,
                    drawerContentColor = MaterialTheme.colorScheme.onSurface,
                    drawerShape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
                    modifier = Modifier.width(310.dp).fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        HermesDesktopSidebarContent(
                            viewModel = viewModel,
                            currentDest = currentDest,
                            onNavigate = { navigateTo(it) },
                            onOpenPalette = {
                                scope.launch { drawerState.close() }
                                showCommandPalette = true
                            },
                            onRequestRename = { renamingSession = it },
                            onSessionPicked = { sid ->
                                viewModel.selectSession(sid)
                                navigateTo(NavDest.CHAT)
                            }
                        )
                    }
                }
            }
        ) {
            stageContent()
        }
    }

    // Slide-over Right Workspace Pane on phone screens
    if (!isWideDesktop && showWorkspacePane && currentDest == NavDest.CHAT) {
        ModalBottomSheet(
            onDismissRequest = { showWorkspacePane = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ext.drawerBg
        ) {
            WorkspacePane(
                viewModel = viewModel,
                selectedTab = workspaceTab,
                onSelectTab = { workspaceTab = it },
                onClose = { showWorkspacePane = false },
                modifier = Modifier.fillMaxWidth().height(540.dp)
            )
        }
    }

    if (showCommandPalette) {
        CommandPaletteDialog(
            viewModel = viewModel,
            onNavigate = { navigateTo(it) },
            onOpenWorkspacePane = { showWorkspacePane = true },
            onInjectSkill = { text -> palettePrefill = text },
            onDismiss = { showCommandPalette = false }
        )
    }

    renamingSession?.let { target ->
        var newTitle by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renamingSession = null },
            containerColor = ext.drawerBg,
            title = { Text("Ganti Nama Chat") },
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

@Composable
private fun HermesDesktopSidebarContent(
    viewModel: MainViewModel,
    currentDest: NavDest,
    onNavigate: (NavDest) -> Unit,
    onOpenPalette: () -> Unit,
    onRequestRename: (ChatSession) -> Unit,
    onSessionPicked: (String) -> Unit
) {
    val sessions by viewModel.sessions.collectAsState()
    val activeSessionId by viewModel.activeSessionId.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val linuxState by viewModel.linuxState.collectAsState()
    val inboxEntries by viewModel.inboxEntries.collectAsState()
    val ext = HermesTokens.colors
    val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")) }

    var sessionQuery by remember { mutableStateOf("") }
    var machineExpanded by remember { mutableStateOf(true) }
    var hiddenExpanded by remember { mutableStateOf(false) }
    val expandedAgents = remember { mutableStateMapOf<String, Boolean>() }

    val unreadInbox = remember(inboxEntries) { inboxEntries.count { !it.isRead } }
    val personas = remember(settings.customPersonas) { viewModel.allPersonas() }
    val visibleAgents = remember(personas, settings.hiddenAgentIds) {
        personas.filterNot { it.id in settings.hiddenAgentIds }
    }
    val hiddenAgents = remember(personas, settings.hiddenAgentIds) {
        personas.filter { it.id in settings.hiddenAgentIds }
    }

    val engineTitle = when {
        settings.agentMode == AgentMode.REMOTE_GATEWAY && linuxState.gatewayHealthy -> "Ubuntu 24.04 Lokal"
        settings.agentMode == AgentMode.REMOTE_GATEWAY -> "Remote Gateway"
        else -> "On-Device Engine"
    }
    val engineOnline = (settings.agentMode == AgentMode.REMOTE_GATEWAY && linuxState.gatewayHealthy) ||
        (settings.agentMode == AgentMode.LOCAL_AGENT && viewModel.hasConfiguredBackend())

    val filtered = remember(sessions, sessionQuery) {
        val q = sessionQuery.trim().lowercase()
        if (q.isEmpty()) sessions else sessions.filter { it.title.lowercase().contains(q) }
    }
    val pinned = remember(filtered, settings.pinnedSessionIds) {
        filtered.filter { it.id in settings.pinnedSessionIds }
    }

    val rowVerticalPad = when (settings.sidebarDensity) {
        SidebarDensity.CARDS -> 7.dp
        SidebarDensity.SLIM -> 5.dp
        SidebarDensity.ROWS -> 3.dp
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ext.drawerBg)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        // 1. Brand header + Command Palette trigger
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HermesLogo(size = 26.dp)
            Text(
                text = "Hermes",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp
                ),
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = ext.cardSubtle,
                border = BorderStroke(0.8.dp, ext.border),
                modifier = Modifier.clickable(onClick = onOpenPalette)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Search, null, tint = ext.textMuted, modifier = Modifier.size(13.dp))
                    Text("⌘K", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = ext.textMuted)
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // 2. Global Navigation Rail (Desktop destinations order)
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            NavDest.entries.forEach { dest ->
                val selected = currentDest == dest
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .clickable { onNavigate(dest) }
                        .padding(horizontal = 10.dp, vertical = 6.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label,
                        tint = if (selected) MaterialTheme.colorScheme.primary else ext.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onSurface else ext.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                    when {
                        dest == NavDest.INBOX && unreadInbox > 0 -> {
                            Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.primary) {
                                Text(
                                    text = unreadInbox.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        dest == NavDest.LINUX && linuxState.gatewayHealthy -> {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(ext.success))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = ext.border, thickness = 0.8.dp)
        Spacer(Modifier.height(8.dp))

        // 3. New chat + inline session filter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = ext.composerFill,
                border = BorderStroke(0.8.dp, ext.borderStrong),
                modifier = Modifier.weight(1f).clickable {
                    viewModel.createNewSessionForAgent(settings.defaultAgentId.ifBlank { "default" })
                    onNavigate(NavDest.CHAT)
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text("New chat", style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = sessionQuery,
            onValueChange = { sessionQuery = it },
            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(15.dp), tint = ext.textDim) },
            placeholder = { Text("Filter chats...", fontSize = 12.sp, color = ext.textDim) },
            singleLine = true,
            shape = RoundedCornerShape(5.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        // 4. Scroll viewport: Pinned Chats + Grouped Machine Box -> Agents -> nested Chats
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (pinned.isNotEmpty()) {
                item(key = "pinned_hdr") {
                    Text(
                        text = "PINNED (${pinned.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.8.sp),
                        color = ext.textDim,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                items(pinned, key = { "pin_${it.id}" }) { session ->
                    DesktopSessionRow(
                        session = session,
                        isActive = session.id == activeSessionId && currentDest == NavDest.CHAT,
                        isPinned = true,
                        showIndentGuide = false,
                        verticalPad = rowVerticalPad,
                        timestamp = fmt.format(Date(session.updatedAt)),
                        onSelect = { onSessionPicked(session.id) },
                        onPin = { viewModel.togglePinSession(session.id) },
                        onFork = {
                            viewModel.selectSession(session.id)
                            viewModel.forkActiveSession()
                        },
                        onRename = { onRequestRename(session) },
                        onDelete = { viewModel.deleteSession(session.id) }
                    )
                }
            }

            // Boxed Machine container (mirrors DESIGN.md Figma Desktop 10 machine box)
            item(key = "machine_box") {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ext.cardSubtle,
                    border = BorderStroke(0.8.dp, ext.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ext.composerFill.copy(alpha = 0.85f))
                                .clickable { machineExpanded = !machineExpanded }
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (machineExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = ext.textDim,
                                modifier = Modifier.size(15.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (engineOnline) ext.success else ext.warning)
                            )
                            Text(
                                text = engineTitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (settings.agentMode == AgentMode.REMOTE_GATEWAY) {
                                IconButton(
                                    onClick = { viewModel.syncRemoteSessions() },
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, "Sinkron", tint = ext.textMuted, modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        AnimatedVisibility(visible = machineExpanded) {
                            Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                                visibleAgents.forEach { agent ->
                                    val agentChats = filtered.filter {
                                        it.id !in settings.pinnedSessionIds &&
                                            viewModel.agentIdForSession(it.id) == agent.id
                                    }
                                    val isExpanded = expandedAgents[agent.id] ?: true
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(4.dp))
                                                .clickable {
                                                    expandedAgents[agent.id] = !isExpanded
                                                }
                                                .padding(horizontal = 4.dp, vertical = if (settings.sidebarDensity == SidebarDensity.CARDS) 6.dp else 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                                                contentDescription = null,
                                                tint = ext.textDim,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            AgentTileAvatar(agent.name, agent.accentHex, size = 20.dp)
                                            Text(
                                                text = agent.name,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (agentChats.isNotEmpty()) {
                                                Text(
                                                    text = agentChats.size.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                    color = ext.textDim
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    viewModel.createNewSessionForAgent(agent.id)
                                                    onNavigate(NavDest.CHAT)
                                                },
                                                modifier = Modifier.size(22.dp)
                                            ) {
                                                Icon(Icons.Rounded.Add, "Chat baru", tint = ext.textMuted, modifier = Modifier.size(14.dp))
                                            }
                                        }

                                        AnimatedVisibility(visible = isExpanded && agentChats.isNotEmpty()) {
                                            Column {
                                                agentChats.forEach { session ->
                                                    DesktopSessionRow(
                                                        session = session,
                                                        isActive = session.id == activeSessionId && currentDest == NavDest.CHAT,
                                                        isPinned = false,
                                                        showIndentGuide = true,
                                                        verticalPad = rowVerticalPad,
                                                        timestamp = fmt.format(Date(session.updatedAt)),
                                                        onSelect = { onSessionPicked(session.id) },
                                                        onPin = { viewModel.togglePinSession(session.id) },
                                                        onFork = {
                                                            viewModel.selectSession(session.id)
                                                            viewModel.forkActiveSession()
                                                        },
                                                        onRename = { onRequestRename(session) },
                                                        onDelete = { viewModel.deleteSession(session.id) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Hidden agents disclosure kept OUTSIDE scroll viewport (per DESIGN.md)
        if (hiddenAgents.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = ext.border, thickness = 0.8.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { hiddenExpanded = !hiddenExpanded }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (hiddenExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                    null, tint = ext.textDim, modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "Hidden agents (${hiddenAgents.size})",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = ext.textDim
                )
            }
            AnimatedVisibility(visible = hiddenExpanded) {
                Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
                    hiddenAgents.forEach { agent ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AgentTileAvatar(agent.name, agent.accentHex, size = 18.dp)
                            Text(agent.name, style = MaterialTheme.typography.bodySmall, color = ext.textMuted, modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.toggleHideAgent(agent.id) }) {
                                Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Show", fontSize = 10.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopSessionRow(
    session: ChatSession,
    isActive: Boolean,
    isPinned: Boolean,
    showIndentGuide: Boolean,
    verticalPad: androidx.compose.ui.unit.Dp,
    timestamp: String,
    onSelect: () -> Unit,
    onPin: () -> Unit,
    onFork: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = HermesTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (isActive) ext.composerFill else Color.Transparent)
            .clickable(onClick = onSelect)
            .padding(start = if (showIndentGuide) 22.dp else 6.dp, end = 2.dp, top = verticalPad, bottom = verticalPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showIndentGuide) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(if (isActive) MaterialTheme.colorScheme.primary else ext.borderStrong)
            )
            Spacer(Modifier.width(10.dp))
        } else if (isActive) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(Modifier.width(7.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = session.title,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (isActive) MaterialTheme.colorScheme.onSurface else ext.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = timestamp,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = ext.textDim
            )
        }
        IconButton(onClick = onPin, modifier = Modifier.size(22.dp)) {
            Icon(
                Icons.Rounded.PushPin,
                if (isPinned) "Lepas pin" else "Pin",
                tint = if (isPinned) MaterialTheme.colorScheme.primary else ext.textDim,
                modifier = Modifier.size(12.dp)
            )
        }
        IconButton(onClick = onFork, modifier = Modifier.size(22.dp)) {
            Icon(Icons.AutoMirrored.Rounded.CallSplit, "Fork", tint = ext.textDim, modifier = Modifier.size(12.dp))
        }
        IconButton(onClick = onRename, modifier = Modifier.size(22.dp)) {
            Icon(Icons.Rounded.Edit, "Rename", tint = ext.textDim, modifier = Modifier.size(12.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(22.dp)) {
            Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = ext.danger.copy(alpha = 0.8f), modifier = Modifier.size(13.dp))
        }
    }
}
