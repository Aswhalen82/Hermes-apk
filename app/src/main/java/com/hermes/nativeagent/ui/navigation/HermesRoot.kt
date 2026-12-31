package com.hermes.nativeagent.ui.navigation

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewKanban
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.MainActivity
import com.hermes.nativeagent.data.model.AgentMode
import com.hermes.nativeagent.data.model.ChatSession
import com.hermes.nativeagent.data.model.WorkspacePaneTab
import com.hermes.nativeagent.ui.components.HermesLogo
import com.hermes.nativeagent.ui.components.VoiceController
import com.hermes.nativeagent.ui.screens.AgentHubScreen
import com.hermes.nativeagent.ui.screens.AgentsScreen
import com.hermes.nativeagent.ui.screens.AnalyticsScreen
import com.hermes.nativeagent.ui.screens.CapabilitiesScreen
import com.hermes.nativeagent.ui.screens.ChatScreen
import com.hermes.nativeagent.ui.screens.CommandPaletteDialog
import com.hermes.nativeagent.ui.screens.CronScreen
import com.hermes.nativeagent.ui.screens.FilesScreen
import com.hermes.nativeagent.ui.screens.HistoryScreen
import com.hermes.nativeagent.ui.screens.InboxScreen
import com.hermes.nativeagent.ui.screens.KanbanScreen
import com.hermes.nativeagent.ui.screens.LibraryScreen
import com.hermes.nativeagent.ui.screens.LinuxScreen
import com.hermes.nativeagent.ui.screens.LogsScreen
import com.hermes.nativeagent.ui.screens.ModelsScreen
import com.hermes.nativeagent.ui.screens.ProcessesScreen
import com.hermes.nativeagent.ui.screens.SettingsScreen
import com.hermes.nativeagent.ui.screens.SkillsScreen
import com.hermes.nativeagent.ui.screens.WorkspacePane
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

enum class NavDest(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val section: String
) {
    // CONVERSE
    CHAT("Chat", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "CONVERSE"),
    HISTORY("History", Icons.Rounded.History, Icons.Outlined.History, "CONVERSE"),
    AGENTS("Profiles", Icons.Rounded.Group, Icons.Outlined.Group, "CONVERSE"),
    INBOX("Inbox", Icons.Rounded.Inbox, Icons.Outlined.Inbox, "CONVERSE"),
    // AUTOMATE
    CRON("Cron", Icons.Rounded.Schedule, Icons.Outlined.Schedule, "AUTOMATE"),
    KANBAN("Kanban", Icons.Rounded.ViewKanban, Icons.Outlined.ViewKanban, "AUTOMATE"),
    LIBRARY("Library", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, "AUTOMATE"),
    // CONFIGURE
    SKILLS("Skills", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "CONFIGURE"),
    MODELS("Models", Icons.Rounded.Psychology, Icons.Rounded.Psychology, "CONFIGURE"),
    CAPABILITIES("Memory & MCP", Icons.Rounded.Memory, Icons.Outlined.Memory, "CONFIGURE"),
    // INSPECT
    AGENT_HUB("Agent Hub", Icons.Rounded.Tune, Icons.Outlined.Tune, "INSPECT"),
    LINUX("Gateway & Ubuntu", Icons.Rounded.Terminal, Icons.Outlined.Terminal, "INSPECT"),
    LOGS("Logs", Icons.Rounded.Description, Icons.Rounded.Description, "INSPECT"),
    PROCESSES("Processes", Icons.Rounded.Build, Icons.Rounded.Build, "INSPECT"),
    ANALYTICS("Analytics", Icons.Rounded.Analytics, Icons.Outlined.Analytics, "INSPECT"),
    FILES("Files", Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen, "INSPECT"),
    // BOTTOM PILL
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "FOOTER")
}

/**
 * Grouped AI Agent Control navigation shell modeled after Hy4ri/hermes-mobile
 * (`docs/screenshots/sidebar-1.png` & `sidebar-2.png`), while preserving persistent split-pane
 * support on tablets (>= 840dp).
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
    DisposableEffect(Unit) { onDispose { voiceController.release() } }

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
    var pendingPrefill by remember { mutableStateOf<String?>(null) }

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
        if (!isWideDesktop) scope.launch { drawerState.open() }
    }

    fun navigateTo(dest: NavDest) {
        currentDest = dest
        if (!isWideDesktop) scope.launch { drawerState.close() }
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
                            prefillText = pendingPrefill ?: sharedText,
                            onPrefillConsumed = {
                                if (pendingPrefill != null) pendingPrefill = null
                                else onSharedTextConsumed()
                            },
                            sharedImageUri = sharedImageUri,
                            onSharedImageConsumed = onSharedImageConsumed,
                            startLiveVoiceTrigger = startLiveVoiceTrigger,
                            onLiveVoiceTriggerConsumed = { startLiveVoiceTrigger = false },
                            onOpenSessions = { openSidebar() },
                            onOpenSettings = { navigateTo(NavDest.SETTINGS) },
                            onOpenLinux = { navigateTo(NavDest.LINUX) },
                            onOpenAgentHub = { navigateTo(NavDest.AGENT_HUB) },
                            onOpenLogs = { navigateTo(NavDest.LOGS) },
                            onOpenPalette = { showCommandPalette = true },
                            onOpenWorkspace = { tab ->
                                if (tab != null) workspaceTab = tab
                                showWorkspacePane = !showWorkspacePane || (tab != null && !showWorkspacePane)
                            },
                            workspacePaneOpen = showWorkspacePane
                        )
                        NavDest.HISTORY -> HistoryScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenChat = { navigateTo(NavDest.CHAT) }
                        )
                        NavDest.AGENTS -> AgentsScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true },
                            onOpenChat = { navigateTo(NavDest.CHAT) }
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
                        NavDest.CRON -> CronScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true }
                        )
                        NavDest.KANBAN -> KanbanScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onSendTaskToChat = { prompt ->
                                pendingPrefill = prompt
                                navigateTo(NavDest.CHAT)
                            }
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
                        NavDest.SKILLS -> SkillsScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() }
                        )
                        NavDest.MODELS -> ModelsScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenSettings = { navigateTo(NavDest.SETTINGS) }
                        )
                        NavDest.CAPABILITIES -> CapabilitiesScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true }
                        )
                        NavDest.AGENT_HUB -> AgentHubScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true },
                            onOpenLinux = { navigateTo(NavDest.LINUX) },
                            onOpenModels = { navigateTo(NavDest.MODELS) }
                        )
                        NavDest.LINUX -> LinuxScreen(
                            viewModel = viewModel,
                            onOpenChat = { navigateTo(NavDest.CHAT) },
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true },
                            onOpenAgentHub = { navigateTo(NavDest.AGENT_HUB) },
                            onOpenModels = { navigateTo(NavDest.MODELS) }
                        )
                        NavDest.LOGS -> LogsScreen(viewModel = viewModel, onOpenSidebar = { openSidebar() })
                        NavDest.PROCESSES -> ProcessesScreen(viewModel = viewModel, onOpenSidebar = { openSidebar() })
                        NavDest.ANALYTICS -> AnalyticsScreen(viewModel = viewModel, onOpenSidebar = { openSidebar() })
                        NavDest.FILES -> FilesScreen(viewModel = viewModel, onOpenSidebar = { openSidebar() })
                        NavDest.SETTINGS -> SettingsScreen(
                            viewModel = viewModel,
                            onOpenSidebar = { openSidebar() },
                            onOpenPalette = { showCommandPalette = true }
                        )
                    }
                }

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
                    .width(276.dp)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                ControlCenterSidebar(
                    viewModel = viewModel,
                    currentDest = currentDest,
                    onNavigate = { navigateTo(it) }
                )
            }
            VerticalDivider(color = ext.border, thickness = 0.8.dp)
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) { stageContent() }
        }
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            scrimColor = Color.Black.copy(alpha = 0.56f),
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = ext.drawerBg,
                    drawerContentColor = MaterialTheme.colorScheme.onSurface,
                    drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
                    modifier = Modifier.width(292.dp).fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        ControlCenterSidebar(
                            viewModel = viewModel,
                            currentDest = currentDest,
                            onNavigate = { navigateTo(it) }
                        )
                    }
                }
            }
        ) { stageContent() }
    }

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
            onInjectSkill = { text -> pendingPrefill = text },
            onDismiss = { showCommandPalette = false }
        )
    }

    renamingSession?.let { target ->
        var newTitle by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renamingSession = null },
            containerColor = MaterialTheme.colorScheme.surface,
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
            dismissButton = { TextButton(onClick = { renamingSession = null }) { Text("Batal") } }
        )
    }
}

@Composable
private fun ControlCenterSidebar(
    viewModel: MainViewModel,
    currentDest: NavDest,
    onNavigate: (NavDest) -> Unit
) {
    val ext = HermesTokens.colors
    val settings by viewModel.settings.collectAsState()
    val linuxState by viewModel.linuxState.collectAsState()
    val externalAgents by viewModel.externalAgents.collectAsState()
    val inboxEntries by viewModel.inboxEntries.collectAsState()
    val unreadInbox = remember(inboxEntries) { inboxEntries.count { !it.isRead } }
    val installedExternalCount = remember(externalAgents) { externalAgents.values.count { it.installed } }

    val online = (settings.agentMode == AgentMode.REMOTE_GATEWAY && linuxState.gatewayHealthy) ||
        (settings.agentMode == AgentMode.LOCAL_AGENT && viewModel.hasConfiguredBackend())

    val sections = listOf("CONVERSE", "AUTOMATE", "CONFIGURE", "INSPECT")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ext.drawerBg)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // Header (`[logo] Hermes ●` + `AI Agent Control`)
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HermesLogo(size = 34.dp, glow = true)
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        text = "Hermes",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 21.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (online) ext.success else ext.warning)
                    )
                }
                Text(
                    text = when {
                        linuxState.gatewayHealthy -> "Ubuntu 24.04 • Live"
                        settings.agentMode == AgentMode.REMOTE_GATEWAY -> "Remote Gateway"
                        else -> "AI Agent Control"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = ext.textMuted
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // One-tap Host Switcher (inspired by dsh-go): Local / Ubuntu / Remote
        val activeHost = when {
            settings.agentMode == AgentMode.LOCAL_AGENT -> "LOCAL"
            settings.remoteGatewayUrl.contains("127.0.0.1:8642") -> "UBUNTU"
            else -> "REMOTE"
        }
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = ext.cardSubtle,
            border = androidx.compose.foundation.BorderStroke(1.dp, ext.border),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(2.dp)) {
                listOf("LOCAL" to "Lokal", "UBUNTU" to "Ubuntu", "REMOTE" to "Remote").forEach { (id, label) ->
                    val selected = activeHost == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable { viewModel.switchHostQuick(id) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) MaterialTheme.colorScheme.primary else ext.textMuted
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        val hiddenInSimple = setOf(NavDest.KANBAN, NavDest.LIBRARY, NavDest.PROCESSES, NavDest.ANALYTICS, NavDest.FILES, NavDest.LOGS)

        // Scrollable grouped sections
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            sections.forEach { section ->
                val sectionItems = NavDest.entries.filter {
                    it.section == section && (!settings.simpleMode || it !in hiddenInSimple)
                }
                if (sectionItems.isEmpty()) return@forEach
                Text(
                    text = section,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = ext.textMuted,
                    modifier = Modifier.padding(start = 10.dp, top = 12.dp, bottom = 6.dp)
                )
                sectionItems.forEach { dest ->
                    val selected = currentDest == dest
                    val rowColor = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(99.dp))
                            .background(rowColor)
                            .clickable { onNavigate(dest) }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                            modifier = Modifier.weight(1f)
                        )
                        if (dest == NavDest.INBOX && unreadInbox > 0) {
                            Surface(shape = RoundedCornerShape(99.dp), color = MaterialTheme.colorScheme.primary) {
                                Text(
                                    text = unreadInbox.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        } else if (dest == NavDest.AGENT_HUB && installedExternalCount > 0) {
                            Surface(shape = RoundedCornerShape(99.dp), color = ext.success.copy(alpha = 0.18f)) {
                                Text(
                                    text = installedExternalCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = ext.success,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        } else if (dest == NavDest.LINUX && linuxState.gatewayHealthy) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(ext.success))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Bottom anchored Settings pill (`sidebar-2.png`)
        val settingsSelected = currentDest == NavDest.SETTINGS
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = if (settingsSelected) MaterialTheme.colorScheme.primaryContainer else ext.cardElevated,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .clickable { onNavigate(NavDest.SETTINGS) }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp)
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
