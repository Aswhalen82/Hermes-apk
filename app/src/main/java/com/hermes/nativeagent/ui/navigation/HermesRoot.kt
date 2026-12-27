package com.hermes.nativeagent.ui.navigation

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import com.hermes.nativeagent.ui.components.VoiceController
import com.hermes.nativeagent.ui.screens.CapabilitiesScreen
import com.hermes.nativeagent.ui.screens.ChatScreen
import com.hermes.nativeagent.ui.screens.CronScreen
import com.hermes.nativeagent.ui.screens.SettingsScreen
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NavDest(val label: String, val icon: ImageVector) {
    CHAT("Chat", Icons.Rounded.ChatBubbleOutline),
    CAPABILITIES("Kapabilitas", Icons.Rounded.AutoAwesome),
    CRON("Cron", Icons.Rounded.Schedule),
    SETTINGS("Setelan", Icons.Rounded.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HermesRoot(
    viewModel: MainViewModel,
    sharedText: String?,
    onSharedTextConsumed: () -> Unit
) {
    val context = LocalContext.current
    val voiceController = remember { VoiceController(context) }
    DisposableEffect(Unit) {
        onDispose { voiceController.release() }
    }

    var currentDest by remember { mutableStateOf(NavDest.CHAT) }
    var showSessionsSheet by remember { mutableStateOf(false) }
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

    LaunchedEffect(sharedText) {
        if (!sharedText.isNullOrBlank()) {
            currentDest = NavDest.CHAT
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                NavDest.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = currentDest == dest,
                        onClick = { currentDest = dest },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label, fontSize = 11.sp) }
                    )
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
                    onOpenSessions = { showSessionsSheet = true },
                    onOpenSettings = { currentDest = NavDest.SETTINGS }
                )
                NavDest.CAPABILITIES -> CapabilitiesScreen(viewModel)
                NavDest.CRON -> CronScreen(viewModel)
                NavDest.SETTINGS -> SettingsScreen(viewModel)
            }
        }
    }

    if (showSessionsSheet) {
        val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")) }
        ModalBottomSheet(
            onDismissRequest = { showSessionsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Riwayat Sesi", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = {
                        viewModel.createNewSession()
                        showSessionsSheet = false
                    }) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Text("Baru", fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = ext.border)
                LazyColumn(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                    items(sessions, key = { it.id }) { session ->
                        val isActive = session.id == activeSessionId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectSession(session.id)
                                    showSessionsSheet = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${fmt.format(Date(session.updatedAt))} • ${session.mode.label}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = ext.textMuted
                                )
                            }
                            IconButton(onClick = { viewModel.deleteSession(session.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus sesi",
                                    tint = ext.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = ext.border.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}
