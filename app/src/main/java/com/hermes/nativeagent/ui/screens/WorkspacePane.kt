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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Difference
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.core.desktop.LibraryExtractor
import com.hermes.nativeagent.data.model.WorkspacePaneTab
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel
import java.io.File

/**
 * Right Workspace Context Pane mirroring Hermes Desktop `app/right-sidebar/`:
 * Files browser, Review (inline diffs), Terminal (Ubuntu or sandbox), and Items (code/docs from this chat).
 */
@Composable
fun WorkspacePane(
    viewModel: MainViewModel,
    selectedTab: WorkspacePaneTab,
    onSelectTab: (WorkspacePaneTab) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = HermesTokens.colors
    val messages by viewModel.messages.collectAsState()
    val files by viewModel.workspaceFiles.collectAsState()
    val linuxState by viewModel.linuxState.collectAsState()
    val linuxLogs by viewModel.linuxLogs.collectAsState()
    val wsTermLogs by viewModel.workspaceTermLogs.collectAsState()
    val clipboard = LocalClipboardManager.current

    var viewingFile by remember { mutableStateOf<File?>(null) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var termInput by remember { mutableStateOf("") }

    val activeItems = remember(messages) {
        LibraryExtractor.extractFromMessages(messages)
    }
    val diffItems = remember(messages) {
        messages.flatMap { msg ->
            msg.toolTraces.filter { !it.diffPreview.isNullOrBlank() }.map { trace ->
                trace.name to trace.diffPreview.orEmpty()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshWorkspaceFiles()
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(ext.drawerBg)
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Workspace",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Close, "Tutup panel", tint = ext.textMuted, modifier = Modifier.size(17.dp))
            }
        }

        // Tab strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WorkspacePaneTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                val count = when (tab) {
                    WorkspacePaneTab.FILES -> files.size
                    WorkspacePaneTab.REVIEW -> diffItems.size
                    WorkspacePaneTab.ITEMS -> activeItems.size
                    WorkspacePaneTab.TERMINAL -> 0
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) ext.composerFill else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (count > 0) "${tab.label} $count" else tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (selected) MaterialTheme.colorScheme.primary else ext.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = ext.border, thickness = 0.8.dp)

        when (selectedTab) {
            WorkspacePaneTab.FILES -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = viewModel.workspacePathDisplay(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textDim
                    )
                    Row {
                        IconButton(onClick = { viewModel.refreshWorkspaceFiles() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Refresh, "Segarkan", tint = ext.textMuted, modifier = Modifier.size(15.dp))
                        }
                        IconButton(onClick = { showNewFileDialog = true }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Add, "File baru", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (files.isEmpty()) {
                    PaneEmptyState("Workspace masih kosong. File buatan Hermes atau catatan baru akan muncul di sini.")
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(files, key = { it.absolutePath }) { file ->
                            val rel = viewModel.relativeWorkspacePath(file)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ext.cardSubtle,
                                border = BorderStroke(0.8.dp, ext.border),
                                modifier = Modifier.fillMaxWidth().clickable { viewingFile = file }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.InsertDriveFile, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rel, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${file.length()} B", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = ext.textDim)
                                    }
                                    IconButton(onClick = { viewModel.deleteWorkspaceFile(file) }, modifier = Modifier.size(26.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = ext.danger.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            WorkspacePaneTab.REVIEW -> {
                if (diffItems.isEmpty()) {
                    PaneEmptyState("Belum ada diff perubahan file di obrolan ini. Saat agen memodifikasi file, diff akan muncul di sini.")
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(diffItems) { (toolName, diff) ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ext.codeBg,
                                border = BorderStroke(0.8.dp, ext.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(ext.cardSubtle)
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Difference, null, tint = ext.warning, modifier = Modifier.size(14.dp))
                                            Text(toolName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(diff))
                                                viewModel.showToast("Diff disalin.")
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, "Salin diff", tint = ext.textMuted, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(8.dp)
                                    ) {
                                        diff.lines().forEach { line ->
                                            val bg = when {
                                                line.startsWith("+") && !line.startsWith("+++") -> ext.successSoft
                                                line.startsWith("-") && !line.startsWith("---") -> ext.dangerSoft
                                                else -> Color.Transparent
                                            }
                                            val fg = when {
                                                line.startsWith("+") && !line.startsWith("+++") -> ext.success
                                                line.startsWith("-") && !line.startsWith("---") -> ext.danger
                                                line.startsWith("@@") -> MaterialTheme.colorScheme.primary
                                                else -> ext.textMuted
                                            }
                                            Text(
                                                text = line.ifEmpty { " " },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.5.sp
                                                ),
                                                color = fg,
                                                modifier = Modifier.background(bg).padding(horizontal = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            WorkspacePaneTab.TERMINAL -> {
                val logs = if (linuxState.hermesInstalled) linuxLogs else wsTermLogs
                val listState = rememberLazyListState()
                LaunchedEffect(logs.size) {
                    if (logs.isNotEmpty()) listState.animateScrollToItem(logs.lastIndex)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Terminal, null, tint = ext.success, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (linuxState.hermesInstalled) "Ubuntu 24.04 Shell" else "Workspace Shell",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textMuted
                        )
                    }
                    IconButton(
                        onClick = { if (linuxState.hermesInstalled) viewModel.clearLinuxLogs() else viewModel.clearWorkspaceTerminal() },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, "Bersihkan", tint = ext.textDim, modifier = Modifier.size(15.dp))
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(ext.codeBg)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (logs.isEmpty()) {
                        item {
                            Text(
                                text = "Ketik perintah shell di bawah (contoh: ls -la, pwd, python3 --version).",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.5.sp),
                                color = ext.textDim
                            )
                        }
                    } else {
                        items(logs) { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp
                                ),
                                color = when {
                                    line.startsWith("$") -> MaterialTheme.colorScheme.primary
                                    line.contains("error", ignoreCase = true) || line.contains("fatal", ignoreCase = true) -> ext.danger
                                    else -> ext.textMuted
                                }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = termInput,
                        onValueChange = { termInput = it },
                        placeholder = { Text("Perintah...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (termInput.isNotBlank()) {
                                viewModel.runWorkspaceTerminalCommand(termInput)
                                termInput = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, "Jalankan", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            WorkspacePaneTab.ITEMS -> {
                if (activeItems.isEmpty()) {
                    PaneEmptyState("Snippet kode, dokumen, dan patch dari obrolan aktif akan terkumpul di sini.")
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(activeItems, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ext.cardSubtle,
                                border = BorderStroke(0.8.dp, ext.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.language == "diff") Icons.Rounded.Difference
                                        else if (item.language == "markdown") Icons.Rounded.Description
                                        else Icons.Rounded.Code,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${item.kind.label} • ${item.language}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = ext.textDim)
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(item.content))
                                            viewModel.showToast("Disalin ke clipboard.")
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, "Salin", tint = ext.textMuted, modifier = Modifier.size(14.dp))
                                    }
                                }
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
            containerColor = ext.drawerBg,
            title = { Text(viewModel.relativeWorkspacePath(file), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 15.sp) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ext.codeBg)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp)
                ) {
                    Text(body, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(body))
                    viewModel.showToast("Isi file disalin.")
                }) { Text("Salin") }
            },
            dismissButton = {
                TextButton(onClick = { viewingFile = null }) { Text("Tutup") }
            }
        )
    }

    if (showNewFileDialog) {
        var path by remember { mutableStateOf("catatan.md") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = ext.drawerBg,
            title = { Text("File Workspace Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = path, onValueChange = { path = it }, label = { Text("Path relatif") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Isi file") }, minLines = 4, maxLines = 8)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (viewModel.writeWorkspaceFile(path, body)) showNewFileDialog = false
                    },
                    enabled = path.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun PaneEmptyState(text: String) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = HermesTokens.colors.textDim)
    }
}
