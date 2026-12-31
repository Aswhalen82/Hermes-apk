package com.hermes.nativeagent.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.core.linux.UbuntuProviderConfigBuilder
import com.hermes.nativeagent.data.model.ApprovalPolicy
import com.hermes.nativeagent.data.model.ProviderConfig
import com.hermes.nativeagent.data.model.ProviderPreset
import com.hermes.nativeagent.ui.theme.HermesTokens
import com.hermes.nativeagent.ui.viewmodel.MainViewModel

/**
 * Dedicated Models & Providers screen:
 * - Inline + Tambah Provider (including Custom OpenAI-Compatible API Key)
 * - Live Ubuntu Hermes Sync card showing exact base_url / model pushed into `/root/.hermes/`
 * - Model Settings card, pill search, Pinned Models, and Provider accordions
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
    val linuxState by viewModel.linuxState.collectAsState()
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
    var showPresetPicker by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf<ProviderPreset?>(null) }
    var editingProvider by remember { mutableStateOf<ProviderConfig?>(null) }

    val (activeProviderName, activeModelId) = remember(providers, settings) {
        viewModel.activeDisplayModel()
    }
    val sortedProviders = remember(providers) { providers.sortedBy { it.priority } }
    val primaryProvider = remember(sortedProviders) { sortedProviders.firstOrNull { it.enabled } }
    val q = query.trim().lowercase()
    val pinnedList = remember(settings.starredModels, activeModelId, q) {
        (settings.starredModels + activeModelId)
            .filter { it.isNotBlank() && it != "Pilih model" && it != "hermes-agent" }
            .distinct()
            .filter { q.isEmpty() || it.lowercase().contains(q) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showPresetPicker = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(99.dp),
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Tambah Provider", fontWeight = FontWeight.SemiBold) }
            )
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onOpenSidebar) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Menu")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Models & Providers",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${providers.size} provider • ${if (linuxState.rootfsInstalled) "Ubuntu siap sinkron" else "On-device"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = ext.textMuted
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (primaryProvider != null) {
                            viewModel.clearFetchedModels()
                            viewModel.fetchModels(primaryProvider.dialect, primaryProvider.baseUrl, "", primaryProvider.apiKeyRef)
                            pickingFor = primaryProvider
                        } else {
                            showPresetPicker = true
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Ubuntu Hermes Sync Card
            item(key = "ubuntu_sync_card") {
                val primaryColor = MaterialTheme.colorScheme.primary
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ext.cardElevated,
                    border = BorderStroke(
                        1.dp,
                        if (linuxState.rootfsInstalled) primaryColor.copy(alpha = 0.4f) else ext.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Sync, null, tint = primaryColor, modifier = Modifier.size(18.dp))
                            Text(
                                "Sinkronisasi Hermes Ubuntu",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = (if (linuxState.syncedProviderSummary.isNotBlank()) ext.success else ext.warning).copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = when {
                                        !linuxState.rootfsInstalled -> "Ubuntu belum ada"
                                        linuxState.syncedProviderSummary.isNotBlank() -> "Tersinkron"
                                        else -> "Perlu Sync"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                    color = if (linuxState.syncedProviderSummary.isNotBlank()) ext.success else ext.warning,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = if (primaryProvider != null) {
                                UbuntuProviderConfigBuilder.describeSyncTarget(primaryProvider)
                            } else {
                                "Tambahkan provider (termasuk Custom API Key & Base URL) lalu sinkronkan ke /root/.hermes/config.yaml & .env."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (primaryProvider != null) FontFamily.Monospace else FontFamily.Default,
                                fontSize = 11.sp
                            ),
                            color = ext.textMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.syncProviderToUbuntu(silent = false) },
                                enabled = linuxState.rootfsInstalled && !linuxState.busy && primaryProvider != null,
                                shape = RoundedCornerShape(99.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Sinkron ke Ubuntu", fontSize = 12.sp)
                            }
                            if (linuxState.gatewayRunning) {
                                OutlinedButton(
                                    onClick = { viewModel.restartLinuxGateway() },
                                    enabled = !linuxState.busy,
                                    shape = RoundedCornerShape(99.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Restart GW", fontSize = 12.sp)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onOpenSettings,
                                    shape = RoundedCornerShape(99.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Setelan", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Model Settings Card
            item(key = "model_settings") {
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
                            Text("berlaku ke sesi baru", style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = ext.textDim)
                        }
                        ModelSettingRow(
                            icon = Icons.Rounded.Star,
                            title = "Main model",
                            subtitle = "$activeProviderName · ${activeModelId.substringAfterLast('/')}",
                            actionLabel = "Ganti",
                            onClick = {
                                if (primaryProvider != null) {
                                    viewModel.clearFetchedModels()
                                    viewModel.fetchModels(primaryProvider.dialect, primaryProvider.baseUrl, "", primaryProvider.apiKeyRef)
                                    pickingFor = primaryProvider
                                } else showPresetPicker = true
                            }
                        )
                        ModelSettingRow(
                            icon = Icons.Rounded.Build,
                            title = "Reasoning effort",
                            subtitle = "${settings.reasoningEffort.label} (${settings.reasoningEffort.shortLabel})",
                            actionLabel = "Atur",
                            onClick = { showEffortDialog = true }
                        )
                        ModelSettingRow(
                            icon = Icons.Rounded.Psychology,
                            title = "Tool approval",
                            subtitle = settings.approvalPolicy.label,
                            actionLabel = "Atur",
                            onClick = { showApprovalDialog = true }
                        )
                    }
                }
            }

            // Rounded pill search field
            item(key = "search_bar") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ext.textDim, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text("Cari model tersimpan atau provider...", color = ext.textDim, fontSize = 13.5.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Pinned Models accordion
            if (pinnedList.isNotEmpty()) {
                item(key = "pinned_models") {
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
                                                if (primaryProvider != null) {
                                                    viewModel.updateProviderModel(primaryProvider, modelId)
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
            val visibleProviders = sortedProviders.filter { p ->
                q.isEmpty() || p.name.lowercase().contains(q) || p.model.lowercase().contains(q) || p.baseUrl.lowercase().contains(q)
            }
            items(visibleProviders, key = { it.id }) { provider ->
                val expanded = expandedProviders[provider.id] ?: (provider.priority == 0)
                val hasKey = viewModel.getMaskedKeyStatus(provider)
                val isPrimary = provider.priority == 0 && provider.enabled
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ext.cardSubtle,
                    border = BorderStroke(
                        1.dp,
                        if (isPrimary) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else ext.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { expandedProviders[provider.id] = !expanded },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isPrimary) MaterialTheme.colorScheme.primaryContainer else ext.cardElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    provider.name.take(2).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isPrimary) MaterialTheme.colorScheme.primary else ext.textMuted
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(provider.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold))
                                    if (isPrimary) {
                                        Surface(shape = RoundedCornerShape(99.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)) {
                                            Text("Utama", fontSize = 9.5.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                }
                                Text(
                                    text = "${provider.model} • ${if (hasKey) "Key aktif" else "Tanpa key"}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = ext.textDim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = ext.textMuted)
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = ext.border, thickness = 0.8.dp)
                                Text(
                                    text = UbuntuProviderConfigBuilder.normalizeBaseUrl(provider.baseUrl),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.5.sp),
                                    color = ext.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { viewModel.promoteProviderPrimary(provider) },
                                        enabled = !isPrimary,
                                        shape = RoundedCornerShape(99.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) { Text(if (isPrimary) "Aktif" else "Jadikan Utama", fontSize = 11.5.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.clearFetchedModels()
                                            viewModel.fetchModels(provider.dialect, provider.baseUrl, "", provider.apiKeyRef)
                                            pickingFor = provider
                                        },
                                        shape = RoundedCornerShape(99.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isFetching && pickingFor?.id == provider.id) {
                                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                        } else {
                                            Text("Ambil Model", fontSize = 11.5.sp)
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            viewModel.clearFetchedModels()
                                            selectedPreset = null
                                            editingProvider = provider
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, "Edit", modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteProvider(provider) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = ext.danger, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (sortedProviders.isEmpty()) {
                item(key = "empty_providers") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ext.cardSubtle,
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier.fillMaxWidth().clickable { showPresetPicker = true }
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Belum ada provider terkonfigurasi", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tambahkan OpenRouter, Nous, OpenAI, Anthropic, DeepSeek, Ollama, atau Custom API Key + Base URL.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted
                            )
                            Button(
                                onClick = { showPresetPicker = true },
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Tambah Custom / Preset")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPresetPicker) {
        ProviderPresetPickerDialog(
            onSelect = { preset ->
                viewModel.clearFetchedModels()
                selectedPreset = preset
                editingProvider = null
                showPresetPicker = false
            },
            onDismiss = { showPresetPicker = false }
        )
    }

    if (editingProvider != null || selectedPreset != null) {
        ProviderEditorDialog(
            existing = editingProvider,
            preset = selectedPreset,
            hasStoredKey = editingProvider?.let { viewModel.getMaskedKeyStatus(it) } == true,
            fetchedModels = fetchedModels,
            isFetchingModels = isFetching,
            fetchModelsError = fetchError,
            onFetchModels = { dialect, url, keyInput ->
                viewModel.fetchModels(dialect, url, keyInput, editingProvider?.apiKeyRef.orEmpty())
            },
            onDismiss = {
                viewModel.clearFetchedModels()
                editingProvider = null
                selectedPreset = null
            },
            onSave = { name, dialect, url, model, key, tools ->
                viewModel.saveProvider(
                    existingId = editingProvider?.id,
                    name = name,
                    dialect = dialect,
                    baseUrl = url,
                    model = model,
                    apiKeyInput = key,
                    supportsTools = tools,
                    promotePrimary = editingProvider == null
                )
                viewModel.clearFetchedModels()
                editingProvider = null
                selectedPreset = null
            }
        )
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
                    com.hermes.nativeagent.data.model.ReasoningEffort.entries.forEach { eff ->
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
