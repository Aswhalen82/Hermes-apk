package com.hermes.nativeagent.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.core.agent.ContextCompressor
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsScreen(viewModel: MainViewModel, onOpenSidebar: () -> Unit) {
    val linuxLogs by viewModel.linuxLogs.collectAsState()
    val wsLogs by viewModel.workspaceTermLogs.collectAsState()
    val ext = HermesTokens.colors
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var onlyErrors by remember { mutableStateOf(false) }
    var crashLog by remember { mutableStateOf(viewModel.readLastCrashLog()) }

    val merged = remember(linuxLogs, wsLogs, query, onlyErrors) {
        val q = query.trim().lowercase()
        (linuxLogs + wsLogs).filter { line ->
            val errMatch = !onlyErrors || line.contains("error", true) || line.contains("fatal", true) || line.contains("fail", true)
            errMatch && (q.isEmpty() || line.lowercase().contains(q))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = { IconButton(onClick = onOpenSidebar) { Icon(Icons.Rounded.Menu, "Menu") } },
                title = { Text("Logs", style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)) },
                actions = {
                    IconButton(onClick = {
                        viewModel.clearLinuxLogs()
                        viewModel.clearWorkspaceTerminal()
                        crashLog = viewModel.readLastCrashLog()
                    }) { Icon(Icons.Rounded.DeleteSweep, "Bersihkan log") }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            crashLog?.let { report ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.dangerSoft,
                    border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Last Crash Log",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ext.danger,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                clipboard.setText(AnnotatedString(report))
                                viewModel.showToast("Crash log disalin.")
                            }) { Text("Salin", fontSize = 12.sp) }
                            TextButton(onClick = {
                                viewModel.clearLastCrashLog()
                                crashLog = null
                            }) { Text("Hapus", fontSize = 12.sp, color = ext.danger) }
                        }
                        Text(
                            text = report,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter log...", fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = onlyErrors,
                    onClick = { onlyErrors = !onlyErrors },
                    label = { Text("Error", fontSize = 11.5.sp) },
                    shape = RoundedCornerShape(99.dp)
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(14.dp)).background(ext.codeBg),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (merged.isEmpty()) {
                    item { Text("Belum ada log.", color = ext.textDim, style = MaterialTheme.typography.labelSmall) }
                } else {
                    items(merged) { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                            color = if (line.contains("error", true) || line.contains("fatal", true)) ext.danger else ext.textMuted
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProcessesScreen(viewModel: MainViewModel, onOpenSidebar: () -> Unit) {
    val linuxState by viewModel.linuxState.collectAsState()
    val ext = HermesTokens.colors
    var tick by remember { mutableIntStateOf(0) }
    val processes = remember(tick) { viewModel.listManagedProcesses() }
    var viewingLog by remember { mutableStateOf<Pair<String, String>?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = { IconButton(onClick = onOpenSidebar) { Icon(Icons.Rounded.Menu, "Menu") } },
                title = { Text("Processes", style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)) },
                actions = { IconButton(onClick = { tick++ }) { Icon(Icons.Rounded.Refresh, "Segarkan") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = ext.cardSubtle, border = BorderStroke(1.dp, ext.border), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ubuntu Hermes Gateway", style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold))
                            Text(if (linuxState.gatewayHealthy) "Berjalan • 127.0.0.1:8642" else "Berhenti", color = if (linuxState.gatewayHealthy) ext.success else ext.textMuted, style = MaterialTheme.typography.bodySmall)
                        }
                        if (linuxState.gatewayRunning) {
                            IconButton(onClick = { viewModel.stopLinuxGateway() }) { Icon(Icons.Rounded.Stop, "Stop", tint = ext.danger) }
                        }
                    }
                }
            }
            if (processes.isEmpty()) {
                item { Text("Tidak ada background shell job dari agen saat ini.", style = MaterialTheme.typography.bodySmall, color = ext.textDim, modifier = Modifier.padding(top = 8.dp)) }
            } else {
                items(processes, key = { it.id }) { proc ->
                    Surface(shape = RoundedCornerShape(16.dp), color = ext.cardSubtle, border = BorderStroke(1.dp, ext.border), modifier = Modifier.fillMaxWidth().clickable {
                        viewingLog = proc.id to viewModel.readManagedProcessLog(proc.id)
                    }) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proc.command, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (proc.alive) "${proc.id} • Running" else "${proc.id} • Exit ${proc.exitCode}", style = MaterialTheme.typography.labelSmall, color = if (proc.alive) ext.success else ext.textDim)
                            }
                            if (proc.alive) {
                                IconButton(onClick = {
                                    viewModel.killManagedProcess(proc.id)
                                    tick++
                                }) { Icon(Icons.Rounded.Stop, "Hentikan", tint = ext.danger) }
                            }
                        }
                    }
                }
            }
        }
    }

    viewingLog?.let { (id, text) ->
        AlertDialog(
            onDismissRequest = { viewingLog = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Log $id") },
            text = {
                Box(modifier = Modifier.fillMaxWidth().height(260.dp).background(ext.codeBg, RoundedCornerShape(8.dp)).verticalScroll(rememberScrollState()).padding(10.dp)) {
                    Text(text, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                }
            },
            confirmButton = { TextButton(onClick = { viewingLog = null }) { Text("Tutup") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(viewModel: MainViewModel, onOpenSidebar: () -> Unit) {
    val sessions by viewModel.sessions.collectAsState()
    val summary = remember(sessions.size) { viewModel.computeAnalytics() }
    val ext = HermesTokens.colors

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = { IconButton(onClick = onOpenSidebar) { Icon(Icons.Rounded.Menu, "Menu") } },
                title = { Text("Analytics", style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Sessions", "${summary.sessionCount}", Modifier.weight(1f))
                    MetricCard("Messages", "${summary.messageCount}", Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("Est. Tokens", ContextCompressor.formatTokenCount(summary.estimatedTokens), Modifier.weight(1f))
                    MetricCard("Tool Calls", "${summary.toolCallCount}", Modifier.weight(1f))
                }
            }
            if (summary.topModels.isNotEmpty()) {
                item {
                    BarListCard("Model Teraktif", summary.topModels)
                }
            }
            if (summary.topTools.isNotEmpty()) {
                item {
                    BarListCard("Tool Paling Sering Dipakai", summary.topTools)
                }
            }
            if (summary.topModels.isEmpty() && summary.topTools.isEmpty()) {
                item { Text("Mulai mengobrol dengan Hermes untuk melihat statistik pemakaian lokal.", color = ext.textDim, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    val ext = HermesTokens.colors
    Surface(shape = RoundedCornerShape(18.dp), color = ext.cardSubtle, border = BorderStroke(1.dp, ext.border), modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun BarListCard(title: String, rows: List<Pair<String, Int>>) {
    val ext = HermesTokens.colors
    val maxVal = rows.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    Surface(shape = RoundedCornerShape(18.dp), color = ext.cardSubtle, border = BorderStroke(1.dp, ext.border), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold))
            rows.forEach { (name, count) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("$count", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                    }
                    LinearProgressIndicator(
                        progress = { count.toFloat() / maxVal },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesScreen(viewModel: MainViewModel, onOpenSidebar: () -> Unit) {
    val files by viewModel.workspaceFiles.collectAsState()
    val ext = HermesTokens.colors
    val clipboard = LocalClipboardManager.current
    var viewingFile by remember { mutableStateOf<File?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.refreshWorkspaceFiles() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = { IconButton(onClick = onOpenSidebar) { Icon(Icons.Rounded.Menu, "Menu") } },
                title = { Text("Files", style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)) },
                actions = {
                    IconButton(onClick = { viewModel.refreshWorkspaceFiles() }) { Icon(Icons.Rounded.Refresh, "Segarkan") }
                    IconButton(onClick = { showCreate = true }) { Icon(Icons.Rounded.Add, "File baru") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (files.isEmpty()) {
                item { Text("Folder workspace masih kosong.", color = ext.textDim, style = MaterialTheme.typography.bodySmall) }
            } else {
                items(files, key = { it.absolutePath }) { file ->
                    Surface(shape = RoundedCornerShape(16.dp), color = ext.cardSubtle, border = BorderStroke(1.dp, ext.border), modifier = Modifier.fillMaxWidth().clickable { viewingFile = file }) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Description, null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(viewModel.relativeWorkspacePath(file), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${file.length()} bytes", style = MaterialTheme.typography.labelSmall, color = ext.textDim)
                            }
                            IconButton(onClick = { viewModel.deleteWorkspaceFile(file) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = ext.danger)
                            }
                        }
                    }
                }
            }
        }
    }

    viewingFile?.let { file ->
        val body = remember(file.absolutePath, file.lastModified()) { viewModel.readWorkspaceFile(file) }
        AlertDialog(
            onDismissRequest = { viewingFile = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(viewModel.relativeWorkspacePath(file), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Box(modifier = Modifier.fillMaxWidth().height(300.dp).background(ext.codeBg, RoundedCornerShape(8.dp)).verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(10.dp)) {
                    Text(body, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(body))
                    viewModel.showToast("File disalin.")
                }) { Text("Salin") }
            },
            dismissButton = { TextButton(onClick = { viewingFile = null }) { Text("Tutup") } }
        )
    }

    if (showCreate) {
        var path by remember { mutableStateOf("catatan.md") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("File Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = path, onValueChange = { path = it }, label = { Text("Path relatif") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Isi file") }, minLines = 4, maxLines = 8)
                }
            },
            confirmButton = {
                Button(onClick = { if (viewModel.writeWorkspaceFile(path, body)) showCreate = false }, enabled = path.isNotBlank()) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Batal") } }
        )
    }
}
