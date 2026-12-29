package com.hermes.nativeagent.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.data.model.InboxKind
import com.hermes.nativeagent.ui.components.PortalPageHeader
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Hermes Desktop Inbox page: collects Routine/Cron results, Approval requests, background replies,
 * and warnings with persistent read/unread state.
 */
@Composable
fun InboxScreen(
    viewModel: MainViewModel,
    onOpenSidebar: () -> Unit,
    onOpenPalette: () -> Unit,
    onOpenSession: (String) -> Unit
) {
    val entries by viewModel.inboxEntries.collectAsState()
    val ext = HermesTokens.colors
    var onlyUnread by remember { mutableStateOf(false) }
    val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")) }
    val unread = remember(entries) { entries.count { !it.isRead } }
    val shown = remember(entries, onlyUnread) {
        if (onlyUnread) entries.filter { !it.isRead } else entries
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PortalPageHeader(
            title = "Inbox",
            subtitle = if (unread > 0) "$unread aktivitas belum dibaca" else "Semua aktivitas sudah terbaca",
            onOpenSidebar = onOpenSidebar,
            onOpenPalette = onOpenPalette,
            actions = {
                if (unread > 0) {
                    IconButton(onClick = { viewModel.markAllInboxRead() }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.DoneAll, "Tandai semua dibaca", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                    }
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !onlyUnread,
                onClick = { onlyUnread = false },
                label = { Text("Semua (${entries.size})", fontSize = 11.5.sp) }
            )
            FilterChip(
                selected = onlyUnread,
                onClick = { onlyUnread = true },
                label = { Text("Belum dibaca ($unread)", fontSize = 11.5.sp) }
            )
            Spacer(Modifier.weight(1f))
            if (entries.isNotEmpty()) {
                TextButton(onClick = { viewModel.clearInbox() }) {
                    Text("Bersihkan", color = ext.danger, fontSize = 11.5.sp)
                }
            }
        }

        if (shown.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Inbox, null, tint = ext.textDim, modifier = Modifier.size(44.dp))
                    Text("Inbox bersih", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Hasil Routine terjadwal, permintaan izin alat, balasan latar belakang, dan peringatan akan masuk ke sini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(shown, key = { it.id }) { entry ->
                    val (icon, tint) = when (entry.kind) {
                        InboxKind.ROUTINE -> Icons.Rounded.Schedule to ext.success
                        InboxKind.APPROVAL -> Icons.Rounded.Security to ext.warning
                        InboxKind.REPLY -> Icons.Rounded.ChatBubbleOutline to MaterialTheme.colorScheme.primary
                        InboxKind.ERROR -> Icons.Rounded.WarningAmber to ext.danger
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (!entry.isRead) ext.composerFill else ext.cardSubtle,
                        border = BorderStroke(0.8.dp, if (!entry.isRead) tint.copy(alpha = 0.45f) else ext.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.markInboxRead(entry.id)
                                entry.sessionId?.let { onOpenSession(it) }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (!entry.isRead) {
                                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(tint))
                                    }
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = fmt.format(Date(entry.createdAt)),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = ext.textDim
                                    )
                                }
                                Text(
                                    text = entry.body,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = ext.textMuted,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteInboxEntry(entry.id) },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = ext.textDim, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
