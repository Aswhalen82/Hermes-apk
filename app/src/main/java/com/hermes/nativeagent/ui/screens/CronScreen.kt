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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CronScreen(viewModel: MainViewModel) {
    val jobs by viewModel.cronJobs.collectAsState()
    val ext = HermesTokens.colors
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = {
                    Column {
                        Text("Tugas Terjadwal", style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold))
                        Text("Otomatisasi berkala via WorkManager", style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), color = ext.textMuted)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah tugas cron")
            }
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
                    "Buat tugas berkala (min. 15 menit) agar Hermes berjalan otomatis di background dan mengirim notifikasi hasilnya.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")) }
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(jobs, key = { it.id }) { job ->
                    val statusColor = when (job.lastStatus) {
                        "Berhasil" -> ext.success
                        "Gagal" -> ext.danger
                        else -> ext.textMuted
                    }
                    val statusBg = when (job.lastStatus) {
                        "Berhasil" -> ext.successSoft
                        "Gagal" -> ext.dangerSoft
                        else -> ext.codeBg
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ext.cardElevated,
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Schedule, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(job.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Tiap ${job.intervalMinutes} mnt",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                            color = ext.textMuted
                                        )
                                        Surface(shape = RoundedCornerShape(6.dp), color = statusBg) {
                                            Text(
                                                text = job.lastStatus,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = statusColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Switch(
                                    checked = job.enabled,
                                    onCheckedChange = { viewModel.toggleCronJob(job) }
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = job.prompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (job.lastRunAt != null || job.lastSummary.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = buildString {
                                        job.lastRunAt?.let { append("Terakhir ${fmt.format(Date(it))}: ") }
                                        append(job.lastSummary)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = ext.textMuted,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(ext.codeBg, RoundedCornerShape(9.dp))
                                        .padding(9.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { viewModel.runCronNow(job) }) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                    Text("Jalankan sekarang", fontSize = 12.sp)
                                }
                                IconButton(onClick = { viewModel.deleteCronJob(job) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = ext.danger)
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
        var prompt by remember { mutableStateOf("") }
        var intervalText by remember { mutableStateOf("60") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Buat Tugas Terjadwal") },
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
                        viewModel.addCronJob(title, prompt, minutes)
                        showCreate = false
                    },
                    enabled = prompt.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Batal") }
            }
        )
    }
}
