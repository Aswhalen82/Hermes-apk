package com.hermes.nativeagent.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.data.model.MemoryDocument
import com.hermes.nativeagent.data.model.SkillDoc
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapabilitiesScreen(viewModel: MainViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Memori", "Skill", "Tool & MCP")
    var showAddSkill by remember { mutableStateOf(false) }
    var editingSkill by remember { mutableStateOf<SkillDoc?>(null) }
    var showAddMcp by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    title = { Text("Kapabilitas", style = MaterialTheme.typography.titleMedium) }
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 1 || selectedTab == 2) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 1) {
                            editingSkill = null
                            showAddSkill = true
                        } else {
                            showAddMcp = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah")
                }
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> MemoryTab(viewModel, Modifier.padding(padding))
            1 -> SkillsTab(
                viewModel = viewModel,
                onEdit = {
                    editingSkill = it
                    showAddSkill = true
                },
                modifier = Modifier.padding(padding)
            )
            2 -> ToolsMcpTab(viewModel, Modifier.padding(padding))
        }
    }

    if (showAddSkill) {
        SkillEditorDialog(
            initial = editingSkill,
            onDismiss = { showAddSkill = false },
            onSave = { name, desc, tags, body ->
                viewModel.saveSkill(name, desc, tags, body)
                showAddSkill = false
            }
        )
    }

    if (showAddMcp) {
        AddMcpDialog(
            onDismiss = { showAddMcp = false },
            onAdd = { name, url, token ->
                viewModel.addMcpServer(name, url, token)
                showAddMcp = false
            }
        )
    }
}

@Composable
private fun MemoryTab(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val docs by viewModel.memoryDocs.collectAsState()
    var editingDoc by remember { mutableStateOf<MemoryDocument?>(null) }
    val ext = HermesTokens.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(docs, key = { it.fileName }) { doc ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.cardElevated,
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp))
                            Text(
                                text = "${doc.content.lines().size} baris",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.textMuted
                            )
                        }
                        IconButton(onClick = { editingDoc = doc }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = doc.content.trim().ifBlank { "(kosong)" },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ext.codeBg, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    )
                }
            }
        }
    }

    editingDoc?.let { doc ->
        var draft by remember(doc.fileName) { mutableStateOf(doc.content) }
        AlertDialog(
            onDismissRequest = { editingDoc = null },
            title = { Text(doc.fileName) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth().height(260.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveMemory(doc.fileName, draft)
                    editingDoc = null
                }) {
                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingDoc = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SkillsTab(
    viewModel: MainViewModel,
    onEdit: (SkillDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val skills by viewModel.skills.collectAsState()
    val ext = HermesTokens.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(skills, key = { it.slug }) { skill ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.cardElevated,
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = skill.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp)
                            )
                            Text(
                                text = "/${skill.slug}" + if (skill.isBuiltIn) " • bawaan" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onEdit(skill) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit skill", tint = ext.textMuted)
                        }
                        IconButton(onClick = { viewModel.deleteSkill(skill.slug) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = ext.danger)
                        }
                    }
                    if (skill.description.isNotBlank()) {
                        Text(
                            text = skill.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolsMcpTab(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val settings by viewModel.settings.collectAsState()
    val mcpServers by viewModel.mcpServers.collectAsState()
    val tools = remember(mcpServers, settings.enableRootShell) { viewModel.listRegisteredTools() }
    val ext = HermesTokens.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Server MCP (Streamable HTTP)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        if (mcpServers.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.cardElevated,
                    border = BorderStroke(1.dp, ext.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada server MCP. Tekan + untuk menghubungkan server JSON-RPC HTTP eksternal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(mcpServers, key = { it.id }) { server ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.cardElevated,
                    border = BorderStroke(1.dp, ext.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(server.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            Text(server.url, style = MaterialTheme.typography.labelSmall, color = ext.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${server.cachedToolCount} tool aktif", style = MaterialTheme.typography.labelSmall, color = ext.success)
                        }
                        IconButton(onClick = { viewModel.syncMcpServer(server) }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Sync MCP")
                        }
                        IconButton(onClick = { viewModel.deleteMcpServer(server) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus MCP", tint = ext.danger)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Daftar Tool (${tools.size})",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        items(tools, key = { it.name }) { tool ->
            val enabled = tool.name !in settings.disabledTools && (!tool.isRootOnly || settings.enableRootShell)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ext.cardElevated,
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${tool.name} • ${tool.riskLevel.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tool.description,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = ext.textMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = enabled,
                        enabled = !tool.isRootOnly || settings.enableRootShell,
                        onCheckedChange = { viewModel.toggleTool(tool.name) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SkillEditorDialog(
    initial: SkillDoc?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var tags by remember { mutableStateOf(initial?.tags?.joinToString(", ").orEmpty()) }
    var body by remember { mutableStateOf(initial?.body.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Skill Baru" else "Edit Skill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Deskripsi singkat") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tag (pisahkan koma)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Instruksi (Markdown)") }, modifier = Modifier.fillMaxWidth().height(150.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, desc, tags, body) },
                enabled = name.isNotBlank() && body.isNotBlank()
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun AddMcpDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://") }
    var token by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Server MCP") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Server") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Endpoint URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = token, onValueChange = { token = it }, label = { Text("Bearer Token (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, url, token) },
                enabled = name.isNotBlank() && url.startsWith("http")
            ) { Text("Simpan & Sync") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
