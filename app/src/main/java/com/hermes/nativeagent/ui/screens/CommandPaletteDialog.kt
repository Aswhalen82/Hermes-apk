package com.hermes.nativeagent.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hermes.nativeagent.data.model.ApprovalPolicy
import com.hermes.nativeagent.data.model.BusySubmitMode
import com.hermes.nativeagent.data.model.ReasoningEffort
import com.hermes.nativeagent.ui.components.AgentTileAvatar
import com.hermes.nativeagent.ui.navigation.NavDest
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel

private data class PaletteEntry(
    val key: String,
    val section: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector? = null,
    val agentAccentHex: Long? = null,
    val onRun: () -> Unit
)

/**
 * Hermes Desktop `⌘K` Command Palette overlay: instant jump across pages, actions, agents,
 * chats, full-text message history, reasoning/approval/queue toggles, and skills.
 */
@Composable
fun CommandPaletteDialog(
    viewModel: MainViewModel,
    onNavigate: (NavDest) -> Unit,
    onOpenWorkspacePane: () -> Unit,
    onInjectSkill: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sessions by viewModel.sessions.collectAsState()
    val skills by viewModel.skills.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val ext = HermesTokens.colors
    var query by remember { mutableStateOf("") }
    val personas = remember(settings.customPersonas) { viewModel.allPersonas() }

    val q = query.trim().lowercase()

    val entries = remember(q, sessions, skills, settings, personas) {
        val list = mutableListOf<PaletteEntry>()

        // Quick actions
        list += PaletteEntry("act_new", "Aksi", "Obrolan Baru", "Mulai percakapan baru", Icons.Rounded.Add) {
            viewModel.createNewSession()
            onNavigate(NavDest.CHAT)
        }
        list += PaletteEntry("act_ws", "Aksi", "Buka Panel Workspace", "Files, Review diff, Terminal & Items", Icons.Rounded.Terminal) {
            onNavigate(NavDest.CHAT)
            onOpenWorkspacePane()
        }
        list += PaletteEntry("act_compress", "Aksi", "Kompresi Konteks", "Ringkas riwayat obrolan aktif", Icons.Rounded.Compress) {
            viewModel.compressActiveSession()
            onNavigate(NavDest.CHAT)
        }
        list += PaletteEntry(
            "act_statusbar", "Aksi",
            if (settings.showStatusBar) "Sembunyikan Status Bar" else "Tampilkan Status Bar",
            "Toggle bar telemetri di bawah chat",
            Icons.Rounded.Settings
        ) {
            viewModel.updateShowStatusBar(!settings.showStatusBar)
        }

        // Reasoning effort toggles
        ReasoningEffort.entries.forEach { effort ->
            list += PaletteEntry(
                "eff_${effort.name}",
                "Reasoning",
                "Reasoning Effort: ${effort.label}",
                if (settings.reasoningEffort == effort) "Aktif saat ini" else "Atur kedalaman penalaran model",
                Icons.Rounded.Psychology
            ) {
                viewModel.updateReasoningEffort(effort)
                viewModel.showToast("Reasoning: ${effort.label}")
            }
        }

        // Busy submit modes
        BusySubmitMode.entries.forEach { mode ->
            list += PaletteEntry(
                "busy_${mode.name}",
                "Kirim Saat Sibuk",
                mode.label,
                mode.description,
                Icons.Rounded.Security
            ) {
                viewModel.updateBusySubmitMode(mode)
                viewModel.showToast("Mode sibuk: ${mode.label}")
            }
        }

        // Approval policy toggles
        ApprovalPolicy.entries.forEach { policy ->
            list += PaletteEntry(
                "app_${policy.name}",
                "Izin Alat",
                "Izin: ${policy.label}",
                policy.description,
                Icons.Rounded.Security
            ) {
                viewModel.updateApprovalPolicyQuick(policy)
            }
        }

        // Navigation pages
        val navMeta = listOf(
            NavDest.CHAT to ("Chat" to Icons.Rounded.ChatBubbleOutline),
            NavDest.HISTORY to ("History" to Icons.Rounded.Search),
            NavDest.AGENTS to ("Profiles (Agents)" to Icons.Rounded.Group),
            NavDest.INBOX to ("Inbox" to Icons.Rounded.Inbox),
            NavDest.CRON to ("Cron" to Icons.Rounded.Schedule),
            NavDest.KANBAN to ("Kanban Board" to Icons.Rounded.FolderOpen),
            NavDest.LIBRARY to ("Library (Artefak & Kode)" to Icons.Rounded.FolderOpen),
            NavDest.SKILLS to ("Skills & Browse Hub" to Icons.Rounded.AutoAwesome),
            NavDest.MODELS to ("Models & Providers" to Icons.Rounded.Psychology),
            NavDest.CAPABILITIES to ("Memory & MCP" to Icons.Rounded.AutoAwesome),
            NavDest.AGENT_HUB to ("Agent Hub (DSH, OpenCode, Claude, Codex, Gemini)" to Icons.Rounded.Terminal),
            NavDest.LINUX to ("Gateway & Ubuntu 24.04" to Icons.Rounded.Terminal),
            NavDest.LOGS to ("Logs" to Icons.Rounded.Terminal),
            NavDest.PROCESSES to ("Processes" to Icons.Rounded.Terminal),
            NavDest.ANALYTICS to ("Analytics" to Icons.Rounded.Settings),
            NavDest.FILES to ("Files" to Icons.Rounded.FolderOpen),
            NavDest.SETTINGS to ("Settings" to Icons.Rounded.Settings)
        )
        navMeta.forEach { (dest, pair) ->
            list += PaletteEntry("nav_${dest.name}", "Halaman", pair.first, "Buka halaman ${dest.label}", pair.second) {
                onNavigate(dest)
            }
        }

        // Agents
        personas.forEach { agent ->
            list += PaletteEntry(
                "agent_${agent.id}",
                "Agents",
                "Chat baru dengan ${agent.name}",
                agent.subtitle,
                agentAccentHex = agent.accentHex
            ) {
                viewModel.createNewSessionForAgent(agent.id)
                onNavigate(NavDest.CHAT)
            }
        }

        // Sessions
        sessions.take(20).forEach { s ->
            list += PaletteEntry("sess_${s.id}", "Chats", s.title, "Lompat ke sesi", Icons.Rounded.ChatBubbleOutline) {
                viewModel.selectSession(s.id)
                onNavigate(NavDest.CHAT)
            }
        }

        // Skills
        skills.forEach { skill ->
            list += PaletteEntry("skill_${skill.slug}", "Skills", "/${skill.slug}", skill.description, Icons.Rounded.AutoAwesome) {
                onNavigate(NavDest.CHAT)
                onInjectSkill("/${skill.slug} ")
            }
        }

        val filtered = if (q.isEmpty()) list.take(24) else list.filter {
            it.title.lowercase().contains(q) ||
                it.subtitle.lowercase().contains(q) ||
                it.section.lowercase().contains(q)
        }

        // Live full-text message search when user types >= 2 chars
        if (q.length >= 2) {
            val hits = viewModel.searchAllMessages(query, limit = 8).map { (title, msg) ->
                PaletteEntry(
                    key = "fts_${msg.id}",
                    section = "Isi Pesan",
                    title = title,
                    subtitle = msg.content.replace('\n', ' ').take(90),
                    icon = Icons.Rounded.Search
                ) {
                    viewModel.selectSession(msg.sessionId)
                    onNavigate(NavDest.CHAT)
                }
            }
            (filtered + hits).take(32)
        } else filtered
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ext.drawerBg,
            border = BorderStroke(1.dp, ext.borderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 28.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text("Cari chat, pesan, agent, perintah, halaman...", fontSize = 13.5.sp, color = ext.textDim)
                        },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Close, "Tutup", tint = ext.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
                HorizontalDivider(color = ext.border, thickness = 0.8.dp)

                if (entries.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Tidak ada hasil cocok dengan \"$query\".", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                } else {
                    val grouped = entries.groupBy { it.section }
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)
                    ) {
                        grouped.forEach { (section, rows) ->
                            item(key = "hdr_$section") {
                                Text(
                                    text = section.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.8.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = ext.textDim,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(ext.cardSubtle)
                                        .padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }
                            items(rows, key = { it.key }) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onDismiss()
                                            item.onRun()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    when {
                                        item.agentAccentHex != null -> AgentTileAvatar(
                                            name = item.title.removePrefix("Chat baru dengan "),
                                            accentHex = item.agentAccentHex,
                                            size = 22.dp
                                        )
                                        item.icon != null -> Icon(
                                            item.icon,
                                            null,
                                            tint = ext.textMuted,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.subtitle.isNotBlank()) {
                                            Text(
                                                text = item.subtitle,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                color = ext.textDim,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(6.dp)) }
                    }
                }
            }
        }
    }
}
