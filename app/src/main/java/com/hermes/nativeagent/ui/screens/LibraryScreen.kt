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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Difference
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.data.model.LibraryItem
import com.hermes.nativeagent.data.model.LibraryKind
import com.hermes.nativeagent.ui.components.PortalPageHeader
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel

/**
 * Hermes Desktop Library (Artifacts) page: indexes code blocks, diffs, markdown docs,
 * and workspace files across every conversation.
 */
@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    onOpenSidebar: () -> Unit,
    onOpenPalette: () -> Unit,
    onOpenSession: (String) -> Unit
) {
    val items by viewModel.libraryItems.collectAsState()
    val ext = HermesTokens.colors
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var filterKind by remember { mutableStateOf<LibraryKind?>(null) }
    var preview by remember { mutableStateOf<LibraryItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshLibrary()
    }

    val filtered = remember(items, query, filterKind) {
        val q = query.trim().lowercase()
        items.filter { item ->
            (filterKind == null || item.kind == filterKind) &&
                (q.isEmpty() || item.title.lowercase().contains(q) || item.content.lowercase().contains(q) || item.language.lowercase().contains(q))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PortalPageHeader(
            title = "Library",
            subtitle = "${items.size} artefak kode, diff, dokumen & file workspace",
            onOpenSidebar = onOpenSidebar,
            onOpenPalette = onOpenPalette,
            actions = {
                IconButton(onClick = { viewModel.refreshLibrary() }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Refresh, "Segarkan", tint = ext.textMuted, modifier = Modifier.size(19.dp))
                }
            }
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ext.textDim, modifier = Modifier.size(17.dp)) },
            placeholder = { Text("Cari kode, dokumen, atau nama file...", fontSize = 13.sp, color = ext.textDim) },
            singleLine = true,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filterKind == null,
                    onClick = { filterKind = null },
                    label = { Text("Semua (${items.size})", fontSize = 11.5.sp) }
                )
            }
            items(LibraryKind.entries) { kind ->
                val count = items.count { it.kind == kind }
                FilterChip(
                    selected = filterKind == kind,
                    onClick = { filterKind = if (filterKind == kind) null else kind },
                    label = { Text("${kind.label} ($count)", fontSize = 11.5.sp) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.FolderOpen, null, tint = ext.textDim, modifier = Modifier.size(44.dp))
                    Text("Belum ada artefak yang cocok", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Blok kode, diff patch, dokumen markdown, dan file workspace dari seluruh obrolan otomatis terindeks di sini.",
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
                items(filtered, key = { it.id }) { item ->
                    val icon = when (item.kind) {
                        LibraryKind.CODE -> Icons.Rounded.Code
                        LibraryKind.DIFF -> Icons.Rounded.Difference
                        LibraryKind.DOC -> Icons.Rounded.Description
                        LibraryKind.FILE -> androidx.compose.material.icons.Icons.AutoMirrored.Rounded.InsertDriveFile
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ext.cardSubtle,
                        border = BorderStroke(0.8.dp, ext.border),
                        modifier = Modifier.fillMaxWidth().clickable { preview = item }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(shape = RoundedCornerShape(3.dp), color = ext.composerFill) {
                                    Text(
                                        text = item.language.ifBlank { item.kind.label },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = ext.textMuted,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.content.lines().take(3).joinToString("\n"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.5.sp
                                ),
                                color = ext.textDim,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.sourceTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = ext.textMuted
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(item.content))
                                        viewModel.showToast("Disalin ke clipboard.")
                                    },
                                    modifier = Modifier.size(26.dp)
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

    preview?.let { item ->
        AlertDialog(
            onDismissRequest = { preview = null },
            containerColor = ext.drawerBg,
            title = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 15.sp) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ext.codeBg)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp)
                ) {
                    Text(item.content, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp))
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (item.sourceSessionId != null) {
                        TextButton(onClick = {
                            val sid = item.sourceSessionId
                            preview = null
                            onOpenSession(sid)
                        }) { Text("Buka Chat") }
                    }
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString(item.content))
                        viewModel.showToast("Konten disalin.")
                    }) { Text("Salin") }
                }
            },
            dismissButton = { TextButton(onClick = { preview = null }) { Text("Tutup") } }
        )
    }
}
