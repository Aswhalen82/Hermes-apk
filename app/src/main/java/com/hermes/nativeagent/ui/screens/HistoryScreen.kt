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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    onOpenSidebar: () -> Unit,
    onOpenChat: () -> Unit
) {
    val sessions by viewModel.sessions.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val ext = HermesTokens.colors
    var query by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")) }
    val q = query.trim().lowercase()

    val filtered = remember(sessions, q) {
        if (q.isEmpty()) sessions else sessions.filter { it.title.lowercase().contains(q) }
    }
    val ftsHits = remember(q) {
        if (q.length >= 2) viewModel.searchAllMessages(query, limit = 10) else emptyList()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = { IconButton(onClick = onOpenSidebar) { Icon(Icons.Rounded.Menu, "Menu") } },
                title = { Text("History", style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)) },
                actions = {
                    IconButton(onClick = {
                        viewModel.createNewSession()
                        onOpenChat()
                    }) { Icon(Icons.Rounded.Add, "Obrolan baru") }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ext.textDim, modifier = Modifier.size(18.dp)) },
                placeholder = { Text("Search sessions & messages...", color = ext.textDim, fontSize = 14.sp) },
                singleLine = true,
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { session ->
                    val pinned = session.id in settings.pinnedSessionIds
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ext.cardSubtle,
                        border = BorderStroke(1.dp, if (pinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else ext.border),
                        modifier = Modifier.fillMaxWidth().clickable {
                            viewModel.selectSession(session.id)
                            onOpenChat()
                        }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(fmt.format(Date(session.updatedAt)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = ext.textDim)
                            }
                            IconButton(onClick = { viewModel.togglePinSession(session.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.PushPin, "Pin", tint = if (pinned) MaterialTheme.colorScheme.primary else ext.textDim, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = {
                                viewModel.selectSession(session.id)
                                viewModel.forkActiveSession()
                                onOpenChat()
                            }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.CallSplit, "Fork", tint = ext.textMuted, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { viewModel.deleteSession(session.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = ext.danger, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
                if (ftsHits.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("Cocok di isi pesan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    items(ftsHits.distinctBy { it.second.id }, key = { "fts_${it.second.id}" }) { (title, msg) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ext.cardElevated,
                            border = BorderStroke(1.dp, ext.border),
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.selectSession(msg.sessionId)
                                onOpenChat()
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                                Text(msg.content.replace('\n', ' ').take(120), style = MaterialTheme.typography.bodySmall, color = ext.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
