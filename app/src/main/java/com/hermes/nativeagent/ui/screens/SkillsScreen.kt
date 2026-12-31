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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel

/**
 * Dedicated Skills screen modeled directly after Hy4ri/hermes-mobile (`docs/screenshots/skills.png`):
 * - Segmented pill switch: `Installed` | `Browse Hub`
 * - Rounded search bar
 * - Connected sources chips (Official Nous, categories)
 * - Spacious cards with solid pill `Install` button downloading real SKILL.md from GitHub
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillsScreen(
    viewModel: MainViewModel,
    onOpenSidebar: () -> Unit
) {
    val installed by viewModel.skills.collectAsState()
    val hubSkills by viewModel.hubSkills.collectAsState()
    val isLoadingHub by viewModel.isLoadingHub.collectAsState()
    val hubError by viewModel.hubError.collectAsState()
    val installingSlug by viewModel.installingSkillSlug.collectAsState()
    val ext = HermesTokens.colors

    var mode by remember { mutableIntStateOf(1) } // 0 Installed, 1 Browse Hub
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    LaunchedEffect(mode) {
        if (mode == 1 && hubSkills.size <= 14) {
            viewModel.refreshOfficialSkillHub()
        }
    }

    val installedSlugs = remember(installed) { installed.map { it.slug }.toSet() }
    val categories = remember(hubSkills) { hubSkills.map { it.category }.distinct().sorted() }
    val q = query.trim().lowercase()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onOpenSidebar) { Icon(Icons.Rounded.Menu, "Menu") }
                },
                title = {
                    Text("Skills", style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold))
                },
                actions = {
                    IconButton(onClick = { showCreate = true }) { Icon(Icons.Rounded.Add, "Skill baru") }
                    IconButton(onClick = { viewModel.refreshOfficialSkillHub() }) { Icon(Icons.Rounded.Refresh, "Segarkan") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            // Pill Segmented Bar (`Installed | ✓ Browse Hub`)
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = ext.cardSubtle,
                border = BorderStroke(1.dp, ext.borderStrong),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Installed (${installed.size})", "Browse Hub").forEachIndexed { idx, label ->
                        val selected = mode == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { mode = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else ext.textMuted
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ext.textDim, modifier = Modifier.size(18.dp)) },
                placeholder = { Text(if (mode == 0) "Search installed skills..." else "Search skill hub...", color = ext.textDim, fontSize = 14.sp) },
                singleLine = true,
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (mode == 1) {
                Text(
                    text = "Connected sources",
                    style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = categoryFilter == null,
                            onClick = { categoryFilter = null },
                            label = { Text("Official (Nous)", fontSize = 11.5.sp) },
                            shape = RoundedCornerShape(99.dp)
                        )
                    }
                    items(categories) { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                            label = { Text(cat, fontSize = 11.5.sp) },
                            shape = RoundedCornerShape(99.dp)
                        )
                    }
                }
                hubError?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = ext.warning, modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp))
                }
                val filteredHub = remember(hubSkills, q, categoryFilter) {
                    hubSkills.filter { s ->
                        (categoryFilter == null || s.category == categoryFilter) &&
                            (q.isEmpty() || s.slug.lowercase().contains(q) || s.description.lowercase().contains(q) || s.category.lowercase().contains(q))
                    }
                }
                if (isLoadingHub && hubSkills.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredHub, key = { "${it.category}/${it.slug}" }) { entry ->
                            val isInstalled = entry.slug in installedSlugs
                            val isBusy = installingSlug == entry.slug
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ext.cardSubtle,
                                border = BorderStroke(1.dp, ext.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(entry.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold))
                                    Text(entry.description, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = ext.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(shape = RoundedCornerShape(99.dp), color = ext.cardElevated) {
                                                Text(entry.source, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = ext.textMuted, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                            }
                                            Surface(shape = RoundedCornerShape(99.dp), color = ext.cardElevated) {
                                                Text(entry.category, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = ext.textDim, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                            }
                                        }
                                        Button(
                                            onClick = { viewModel.installOfficialSkill(entry) },
                                            enabled = !isBusy && !isInstalled,
                                            shape = RoundedCornerShape(99.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isInstalled) ext.successSoft else MaterialTheme.colorScheme.primary,
                                                contentColor = if (isInstalled) ext.success else MaterialTheme.colorScheme.onPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                        ) {
                                            if (isBusy) {
                                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                            } else {
                                                Icon(if (isInstalled) Icons.Rounded.Check else Icons.Rounded.CloudDownload, null, modifier = Modifier.size(16.dp))
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isInstalled) "Installed" else "Install", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val filteredLocal = remember(installed, q) {
                    installed.filter { q.isEmpty() || it.slug.contains(q) || it.name.lowercase().contains(q) || it.description.lowercase().contains(q) }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredLocal, key = { it.slug }) { skill ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ext.cardSubtle,
                            border = BorderStroke(1.dp, ext.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("/${skill.slug}", style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                    Text(skill.description, style = MaterialTheme.typography.bodySmall, color = ext.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                if (!skill.isBuiltIn) {
                                    IconButton(onClick = { viewModel.deleteSkill(skill.slug) }) {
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

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Skill Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama skill") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Deskripsi") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Instruksi Markdown") }, minLines = 4, maxLines = 8)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveSkill(name, desc, "custom", body)
                    showCreate = false
                }, enabled = name.isNotBlank() && body.isNotBlank()) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Batal") } }
        )
    }
}
