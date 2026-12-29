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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.data.model.AgentPersona
import com.hermes.nativeagent.data.model.DefaultPersonas
import com.hermes.nativeagent.ui.components.AgentTileAvatar
import com.hermes.nativeagent.ui.components.PortalPageHeader
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import java.util.UUID

/**
 * Hermes Desktop Agents (Profiles) manager with Overview / History / Settings tabs inside
 * each selected agent, matching DESIGN.md profile management concepts.
 */
@Composable
fun AgentsScreen(
    viewModel: MainViewModel,
    onOpenSidebar: () -> Unit,
    onOpenPalette: () -> Unit,
    onOpenChat: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val ext = HermesTokens.colors
    val agents = remember(settings.customPersonas) { viewModel.allPersonas() }
    var selectedAgentId by remember { mutableStateOf(settings.defaultAgentId.ifBlank { "default" }) }
    var detailTab by remember { mutableIntStateOf(0) } // 0 Overview, 1 History, 2 Settings
    var editingAgent by remember { mutableStateOf<AgentPersona?>(null) }

    val selectedAgent = agents.firstOrNull { it.id == selectedAgentId } ?: agents.first()
    val agentSessions = remember(sessions, settings.sessionAgentMap, settings.defaultAgentId, selectedAgent.id) {
        sessions.filter { viewModel.agentIdForSession(it.id) == selectedAgent.id }
    }
    val isDefault = settings.defaultAgentId == selectedAgent.id
    val isHidden = selectedAgent.id in settings.hiddenAgentIds
    val isBuiltIn = DefaultPersonas.all.any { it.id == selectedAgent.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PortalPageHeader(
            title = "Agents",
            subtitle = "${agents.size} profil agen • atur persona, model & riwayat per agen",
            onOpenSidebar = onOpenSidebar,
            onOpenPalette = onOpenPalette,
            actions = {
                IconButton(
                    onClick = {
                        editingAgent = AgentPersona(
                            id = "custom_${UUID.randomUUID().toString().take(8)}",
                            name = "",
                            subtitle = "",
                            systemInstruction = "",
                            accentHex = 0xFF8585FF
                        )
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Rounded.Add, "Buat agent", tint = MaterialTheme.colorScheme.primary)
                }
            }
        )

        // Agent selector strip
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    agents.forEach { agent ->
                        val active = agent.id == selectedAgent.id
                        val count = sessions.count { viewModel.agentIdForSession(it.id) == agent.id }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (active) ext.composerFill else ext.cardSubtle,
                            border = BorderStroke(
                                if (active) 1.dp else 0.8.dp,
                                if (active) Color(agent.accentHex).copy(alpha = 0.55f) else ext.border
                            ),
                            modifier = Modifier.fillMaxWidth().clickable { selectedAgentId = agent.id }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AgentTileAvatar(agent.name, agent.accentHex, size = 30.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(agent.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                                        if (settings.defaultAgentId == agent.id) {
                                            Surface(shape = RoundedCornerShape(3.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                                Text("DEFAULT", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                            }
                                        }
                                        if (agent.id in settings.hiddenAgentIds) {
                                            Text("Disembunyikan", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = ext.textDim)
                                        }
                                    }
                                    Text(agent.subtitle.ifBlank { "Tanpa deskripsi" }, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), color = ext.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text("$count chat", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = ext.textDim)
                            }
                        }
                    }
                }
            }

            // Detail section tabs: Overview / History / Settings
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Overview", "History (${agentSessions.size})", "Settings").forEachIndexed { idx, label ->
                        val selected = detailTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else ext.cardSubtle)
                                .clickable { detailTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (selected) MaterialTheme.colorScheme.primary else ext.textMuted
                            )
                        }
                    }
                }
            }

            when (detailTab) {
                0 -> item {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ext.cardSubtle,
                        border = BorderStroke(0.8.dp, ext.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AgentTileAvatar(selectedAgent.name, selectedAgent.accentHex, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(selectedAgent.name, style = MaterialTheme.typography.titleMedium)
                                    Text(selectedAgent.subtitle.ifBlank { "Profil agen Hermes" }, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        viewModel.createNewSessionForAgent(selectedAgent.id)
                                        onOpenChat()
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.ChatBubbleOutline, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Open chat", fontSize = 12.5.sp)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.duplicateAgentProfile(selectedAgent) },
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, "Duplikat", modifier = Modifier.size(16.dp))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { viewModel.setDefaultAgent(selectedAgent.id) },
                                    enabled = !isDefault,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Star, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text(if (isDefault) "Default" else "Set default", fontSize = 11.5.sp)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.toggleHideAgent(selectedAgent.id) },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text(if (isHidden) "Show" else "Hide", fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (agentSessions.isEmpty()) {
                        item {
                            Text("Belum ada obrolan milik ${selectedAgent.name}.", style = MaterialTheme.typography.bodySmall, color = ext.textDim)
                        }
                    } else {
                        items(agentSessions, key = { it.id }) { s ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ext.cardSubtle,
                                border = BorderStroke(0.8.dp, ext.border),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    viewModel.selectSession(s.id)
                                    onOpenChat()
                                }
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ChatBubbleOutline, null, tint = ext.textMuted, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(10.dp))
                                    Text(s.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                2 -> item {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ext.cardSubtle,
                        border = BorderStroke(0.8.dp, ext.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Model Override", style = MaterialTheme.typography.labelSmall, color = ext.textDim)
                            Text(selectedAgent.modelOverride.ifBlank { "Ikuti model aktif global" }, style = MaterialTheme.typography.bodySmall)
                            Text("Instruksi Sistem", style = MaterialTheme.typography.labelSmall, color = ext.textDim)
                            Text(
                                selectedAgent.systemInstruction.ifBlank { "Default Hermes SOUL.md" },
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { editingAgent = selectedAgent }, shape = RoundedCornerShape(6.dp)) {
                                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text(if (isBuiltIn) "Edit sebagai Salinan" else "Edit", fontSize = 12.sp)
                                }
                                if (!isBuiltIn) {
                                    OutlinedButton(onClick = { viewModel.deleteAgentProfile(selectedAgent.id) }, shape = RoundedCornerShape(6.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, null, tint = ext.danger, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Hapus", color = ext.danger, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingAgent?.let { draft ->
        var name by remember(draft.id) { mutableStateOf(draft.name) }
        var subtitle by remember(draft.id) { mutableStateOf(draft.subtitle) }
        var instr by remember(draft.id) { mutableStateOf(draft.systemInstruction) }
        var modelOverride by remember(draft.id) { mutableStateOf(draft.modelOverride) }
        var accent by remember(draft.id) { mutableLongStateOf(draft.accentHex) }
        val swatches = listOf(0xFF8585FFL, 0xFF00F279L, 0xFFF2C230L, 0xFFFF6B6BL, 0xFF38BDF8L, 0xFFCBA6F7L)

        AlertDialog(
            onDismissRequest = { editingAgent = null },
            containerColor = ext.drawerBg,
            title = { Text("Profil Agent") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama agent") }, singleLine = true)
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Deskripsi singkat") }, singleLine = true)
                    OutlinedTextField(value = modelOverride, onValueChange = { modelOverride = it }, label = { Text("Model override (opsional)") }, singleLine = true)
                    OutlinedTextField(value = instr, onValueChange = { instr = it }, label = { Text("Instruksi / gaya kerja") }, minLines = 3, maxLines = 6)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        swatches.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .clickable { accent = hex }
                                    .padding(2.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveAgentProfile(
                            draft.copy(
                                name = name.trim().ifBlank { "Agent Baru" },
                                subtitle = subtitle.trim(),
                                modelOverride = modelOverride.trim(),
                                systemInstruction = instr.trim(),
                                accentHex = accent
                            )
                        )
                        editingAgent = null
                    }
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editingAgent = null }) { Text("Batal") } }
        )
    }
}
