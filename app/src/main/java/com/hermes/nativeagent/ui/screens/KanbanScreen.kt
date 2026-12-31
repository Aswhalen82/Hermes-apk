package com.hermes.nativeagent.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.ViewKanban
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.hermes.nativeagent.data.model.KanbanStatus
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanbanScreen(
    viewModel: MainViewModel,
    onOpenSidebar: () -> Unit,
    onSendTaskToChat: (String) -> Unit
) {
    val tasks by viewModel.kanbanTasks.collectAsState()
    val ext = HermesTokens.colors
    var selectedLane by remember { mutableStateOf(KanbanStatus.TODO) }
    var showCreate by remember { mutableStateOf(false) }

    val laneTasks = remember(tasks, selectedLane) { tasks.filter { it.status == selectedLane } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = { IconButton(onClick = onOpenSidebar) { Icon(Icons.Rounded.Menu, "Menu") } },
                title = { Text("Kanban", style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)) },
                actions = {
                    IconButton(onClick = { showCreate = true }) { Icon(Icons.Rounded.Add, "Tambah tugas") }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KanbanStatus.entries.forEach { st ->
                    val count = tasks.count { it.status == st }
                    FilterChip(
                        selected = selectedLane == st,
                        onClick = { selectedLane = st },
                        label = { Text("${st.label} ($count)", fontSize = 12.sp) },
                        shape = RoundedCornerShape(99.dp)
                    )
                }
            }
            if (laneTasks.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ViewKanban, null, tint = ext.textDim, modifier = Modifier.size(44.dp))
                        Text("Kolom ${selectedLane.label} kosong", style = MaterialTheme.typography.titleMedium)
                        Text("Tambahkan tugas baru atau geser tugas dari kolom lain, lalu kirim langsung ke Chat.", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(laneTasks, key = { it.id }) { task ->
                        val nextStatus = when (task.status) {
                            KanbanStatus.TODO -> KanbanStatus.IN_PROGRESS
                            KanbanStatus.IN_PROGRESS -> KanbanStatus.DONE
                            KanbanStatus.DONE -> KanbanStatus.TODO
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ext.cardSubtle,
                            border = BorderStroke(1.dp, ext.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(task.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Bold))
                                if (task.description.isNotBlank()) {
                                    Text(task.description, style = MaterialTheme.typography.bodySmall, color = ext.textMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { onSendTaskToChat("Kerjakan tugas berikut:\n\n**${task.title}**\n${task.description}".trim()) },
                                        shape = RoundedCornerShape(99.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Kirim ke Chat", fontSize = 11.5.sp)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { viewModel.moveKanbanTask(task.id, nextStatus) }) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Pindah ke ${nextStatus.label}", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = { viewModel.deleteKanbanTask(task.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = ext.danger)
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

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Tugas Kanban Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul tugas") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Deskripsi (opsional)") }, minLines = 3, maxLines = 6)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addKanbanTask(title, desc, selectedLane)
                    showCreate = false
                }, enabled = title.isNotBlank()) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Batal") } }
        )
    }
}
