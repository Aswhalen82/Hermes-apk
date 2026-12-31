package com.hermes.nativeagent.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.data.model.ApprovalPolicy
import com.hermes.nativeagent.data.model.ProviderConfig
import com.hermes.nativeagent.data.model.ReasoningEffort
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel

/**
 * Dedicated Models screen modeled after Hy4ri/hermes-mobile (`docs/screenshots/model.png`):
 * - Model Settings card (Main model, Reasoning effort, Approval mode)
 * - Pill search field
 * - Collapsible Pinned Models with teal border & checkmark on the active model
 * - Collapsible Provider accordions with live auto-fetch
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsScreen(
    viewModel: MainViewModel,
    onOpenSidebar: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val providers by viewModel.providers.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val fetchedModels by viewModel.fetchedModels.collectAsState()
    val isFetching by viewModel.isFetchingModels.collectAsState()
    val fetchError by viewModel.fetchModelsError.collectAsState()
    val ext = HermesTokens.colors

    var query by remember { mutableStateOf("") }
    var pinnedExpanded by remember { mutableStateOf(true) }
    val expandedProviders = remember { mutableStateMapOf<String, Boolean>() }
    var pickingFor by remember { mutableStateOf<ProviderConfig?>(null) }
    var showEffortDialog by remember { mutableStateOf(false) }
    var showApprovalDialog by remember { mutableStateOf(false) }

    val (activeProviderName, activeModelId) = remember(providers, settings) {
        viewModel.activeDisplayModel()
    }
    val sortedProviders = remember(providers) { providers.sortedBy { it.priority } }
    val q = query.trim().lowercase()
    val pinnedList = remember(settings.starredModels, activeModelId, q) {
        (settings.starredModels + activeModelId)
            .filter { it.isNotBlank() && it != "Pilih model" }
            .distinct()
            .filter { q.isEmpty() || it.lowercase().contains(q) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onOpenSidebar) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Menu")
                    }
                },
                title = {
                    Text(
                        text = "Models",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    )
                },
                actions = {
                    IconButton(onClick = {
                        val first = sortedProviders.firstOrNull { it.enabled }
                        if (first != null) {
                            viewModel.clearFetchedModels()
                            viewModel.fetchModels(first.dialect, first.baseUrl, "", first.apiKeyRef)
                            pickingFor = first
                        } else {
                            onOpenSettings()
                        }
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Segarkan model")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Model Settings Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ext.cardSubtle,
                    border = BorderStroke(1.dp, ext.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Settings, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("Model Settings", style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold))
                            Text("applies to new sessions", style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), color = ext.textDim)
                        }
                        ModelSettingRow(
                            icon = Icons.Rounded.Star,
                            title = "Main model",
                            subtitle = "$activeProviderName · ${activeModelId.substringAfterLast('/')}",
                            actionLabel = "Change",
                            onClick = {
                                val first = sortedProviders.firstOrNull { it.enabled }
                                if (first != null) {
                                    viewModel.clearFetchedModels()
                                    viewModel.fetchModels(first.dialect, first.baseUrl, "", first.apiKeyRef)
                                    pickingFor = first
                                } else onOpenSettings()
                            }
                        )
                        ModelSettingRow(
                            icon = Icons.Rounded.Build,
                            title = "Reasoning effort",
                            subtitle = "${settings.reasoningEffort.label} (${settings.reasoningEffort.shortLabel})",
                            actionLabel = "Configure",
                            onClick = { showEffortDialog = true }
                        )
                        ModelSettingRow(
                            icon = Icons.Rounded.Psychology,
                            title = "Tool approval",
                            subtitle = settings.approvalPolicy.label,
                            actionLabel = "Configure",
                            onClick = { showApprovalDialog = true }
                        )
                    }
                }
            }

            // Rounded pill search field
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ext.textDim, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text("Search models...", color = ext.textDim, fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Pinned Models accordion
            if (pinnedList.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ext.cardSubtle,
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { pinnedExpanded = !pinnedExpanded },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.PushPin, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Pinned Models", style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
                                Icon(if (pinnedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = ext.textMuted)
                            }
                            AnimatedVisibility(visible = pinnedExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pinnedList.forEach { modelId ->
                                        val isActive = modelId == activeModelId
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else ext.cardElevated,
                                            border = BorderStroke(
                                                width = if (isActive) 1.5.dp else 1.dp,
                                                color = if (isActive) MaterialTheme.colorScheme.primary else ext.border
                                            ),
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                val primary = sortedProviders.firstOrNull { it.enabled }
                                                if (primary != null) {
                                                    viewModel.updateProviderModel(primary, modelId)
                                                    viewModel.recordRecentModel(modelId)
                                                }
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = modelId,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = if (isActive) "$activeProviderName · aktif" else "Model tersimpan",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                                        color = ext.textDim
                                                    )
                                                }
                                                if (isActive) {
                                                    Icon(Icons.Rounded.Check, "Aktif", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                }
                                                IconButton(
                                                    onClick = { viewModel.toggleStarredModel(modelId) },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.PushPin,
                                                        "Pin/Unpin",
                                                        tint = if (modelId in settings.starredModels) MaterialTheme.colorScheme.primary else ext.textDim,
                                                        modifier = Modifier.size(18.dp)
                                                    )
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

            // Provider Accordions
            items(sortedProviders, key = { it.id }) { provider ->
                val expanded = expandedProviders[provider.id] ?: false
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ext.cardSubtle,
                    border = BorderStroke(1.dp, ext.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { expandedProviders[provider.id] = !expanded },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                                Text("Slug: ${provider.dialect.name.lowercase()} • ${provider.model}", style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), color = ext.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = ext.textMuted)
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = ext.border, thickness = 0.8.dp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { viewModel.promoteProviderPrimary(provider) },
                                        shape = RoundedCornerShape(99.dp),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Jadikan Utama", fontSize = 12.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.clearFetchedModels()
                                            viewModel.fetchModels(provider.dialect, provider.baseUrl, "", provider.apiKeyRef)
                                            pickingFor = provider
                                        },
                                        shape = RoundedCornerShape(99.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isFetching && pickingFor?.id == provider.id) {
                                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                        } else {
                                            Text("Ambil Model", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (sortedProviders.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ext.cardSubtle,
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSettings)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Belum ada provider terkonfigurasi", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text("Ketuk di sini untuk menambahkan OpenRouter, Nous, OpenAI, Anthropic, atau Ollama.", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    pickingFor?.let { provider ->
        ModelPickerDialog(
            title = "Model • ${provider.name}",
            models = fetchedModels,
            isLoading = isFetching,
            error = fetchError,
            currentModel = provider.model,
            onRefresh = { viewModel.fetchModels(provider.dialect, provider.baseUrl, "", provider.apiKeyRef) },
            onSelect = { modelId ->
                viewModel.updateProviderModel(provider, modelId)
                viewModel.promoteProviderPrimary(provider.copy(model = modelId))
                viewModel.recordRecentModel(modelId)
                pickingFor = null
            },
            onDismiss = { pickingFor = null }
        )
    }

    if (showEffortDialog) {
        AlertDialog(
            onDismissRequest = { showEffortDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Reasoning Effort") },
            text = {
                Column {
                    ReasoningEffort.entries.forEach { eff ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.updateReasoningEffort(eff)
                                showEffortDialog = false
                            }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = settings.reasoningEffort == eff, onClick = {
                                viewModel.updateReasoningEffort(eff)
                                showEffortDialog = false
                            })
                            Spacer(Modifier.width(6.dp))
                            Text("${eff.label} (${eff.shortLabel})")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showEffortDialog = false }) { Text("Tutup") } }
        )
    }

    if (showApprovalDialog) {
        AlertDialog(
            onDismissRequest = { showApprovalDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Tool Approval Mode") },
            text = {
                Column {
                    ApprovalPolicy.entries.forEach { policy ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.updateApprovalPolicyQuick(policy)
                                showApprovalDialog = false
                            }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = settings.approvalPolicy == policy, onClick = {
                                viewModel.updateApprovalPolicyQuick(policy)
                                showApprovalDialog = false
                            })
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(policy.label, fontWeight = FontWeight.SemiBold)
                                Text(policy.description, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showApprovalDialog = false }) { Text("Tutup") } }
        )
    }
}

@Composable
private fun ModelSettingRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    val ext = HermesTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), color = ext.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(99.dp),
            border = BorderStroke(1.dp, ext.borderStrong),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Text(actionLabel, fontSize = 12.sp)
        }
    }
}
