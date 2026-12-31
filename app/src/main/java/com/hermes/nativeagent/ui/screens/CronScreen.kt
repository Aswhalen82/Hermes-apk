package com.hermes.nativeagent.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.data.model.CronJob
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Cron screen modeled directly after Hy4ri/hermes-mobile (`docs/screenshots/cron.png`):
 * - Clean top bar: `[≡] Cron [↻] [+]`
 * - Spacious rounded cards with `● Active` / `● Paused` pill top-right
 * - Bottom-right action icon row: Edit, Run, Pause/Resume, Delete (soft red)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CronScreen(
    viewModel: MainViewModel,
    onOpenSidebar: (() -> Unit)? = null,
    onOpenPalette: (() -> Unit)? = null
) {
    val jobs by viewModel.cronJobs.collectAsState()
    val ext = HermesTokens.colors
    var showCreate by remember { mutableStateOf(false) }
    var editingJob by remember { mutableStateOf<CronJob?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    if (onOpenSidebar != null) {
                        IconButton(onClick = onOpenSidebar) { Icon(Icons.Rounded.Menu, "Menu") }
                    }
                },
                title = {
                    Text("Cron", style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold))
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshAll() }) {
                        Icon(Icons.Rounded.Refresh, "Segarkan")
                    }
                    IconButton(onClick = { showCreate = true }) {
                        Icon(Icons.Rounded.Add, "Tambah tugas cron")
                    }
                }
            )
        }
    ) { padding ->
        if (jobs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text("Belum ada jadwal aktif", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Ketuk + di kanan atas untuk membuat tugas berkala (min. 15 menit). Hasil eksekusi akan dikirim ke notifikasi & Inbox.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")) }
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(jobs, key = { it.id }) { job ->
                    val dotColor = if (job.enabled) ext.success else ext.textMuted
                    val pillBg = if (job.enabled) ext.successSoft else ext.cardElevated
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ext.cardSubtle,
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = job.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Every ${job.intervalMinutes}m",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                        color = ext.textMuted
                                    )
                                    Text(
                                        text = "*/${job.intervalMinutes} * * * * • ${job.lastStatus}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = ext.textDim
                                    )
                                }
                                Surface(shape = RoundedCornerShape(99.dp), color = pillBg) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                                        Text(
                                            text = if (job.enabled) "Active" else "Paused",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
                                            color = if (job.enabled) ext.success else ext.textMuted
                                        )
                                    }
                                }
                            }
                            if (job.lastRunAt != null || job.lastSummary.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = buildString {
                                        job.lastRunAt?.let { append("${fmt.format(Date(it))} • ") }
                                        append(job.lastSummary)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = ext.textDim,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { editingJob = job }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = ext.textMuted, modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { viewModel.runCronNow(job) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Jalankan", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(21.dp))
                                }
                                IconButton(onClick = { viewModel.toggleCronJob(job) }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = if (job.enabled) "Pause" else "Aktifkan", tint = ext.textMuted, modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { viewModel.deleteCronJob(job) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = ext.danger, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CronEditorDialog(
            titleLabel = "Buat Tugas Cron",
            initialTitle = "",
            initialPrompt = "",
            initialInterval = "60",
            onSave = { title, prompt, minutes ->
                viewModel.addCronJob(title, prompt, minutes)
                showCreate = false
            },
            onDismiss = { showCreate = false }
        )
    }

    editingJob?.let { job ->
        CronEditorDialog(
            titleLabel = "Edit Tugas Cron",
            initialTitle = job.title,
            initialPrompt = job.prompt,
            initialInterval = job.intervalMinutes.toString(),
            onSave = { title, prompt, minutes ->
                viewModel.updateCronJob(job, title, prompt, minutes)
                editingJob = null
            },
            onDismiss = { editingJob = null }
        )
    }
}

@Composable
private fun CronEditorDialog(
    titleLabel: String,
    initialTitle: String,
    initialPrompt: String,
    initialInterval: String,
    onSave: (String, String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var prompt by remember { mutableStateOf(initialPrompt) }
    var intervalText by remember { mutableStateOf(initialInterval) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(titleLabel) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Prompt untuk Hermes") }, modifier = Modifier.fillMaxWidth().height(100.dp))
                OutlinedTextField(value = intervalText, onValueChange = { intervalText = it.filter(Char::isDigit) }, label = { Text("Interval menit (min 15)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minutes = intervalText.toLongOrNull()?.coerceAtLeast(15L) ?: 60L
                    onSave(title, prompt, minutes)
                },
                enabled = prompt.isNotBlank()
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
