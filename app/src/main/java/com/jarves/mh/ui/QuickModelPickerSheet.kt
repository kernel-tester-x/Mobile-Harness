package com.jarves.mh.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarves.mh.R
import com.jarves.mh.model.AgentKind
import com.jarves.mh.model.ProviderKind
import com.jarves.mh.model.ProviderProfile
import com.jarves.mh.model.providersForAgent
import com.jarves.mh.network.DiscoveredModel
import com.jarves.mh.network.ModelDiscoveryResult
import com.jarves.mh.runtime.LocalEnginePhase
import com.jarves.mh.runtime.LocalLlmService
import com.jarves.mh.runtime.LocalModelManager
import com.jarves.mh.ui.theme.ExpressiveMonoFontFamily
import com.jarves.mh.ui.theme.PocketGreen
import kotlinx.coroutines.launch
import java.io.File

/**
 * In-workspace modal sheet opened from the Chat composer's Model & Effort/Status pill.
 * Lets the user switch coding agents, swap Local AI GGUF models, start/stop llama-server,
 * or change cloud/Antigravity models and reasoning effort without leaving Chat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickModelPickerSheet(
    state: AppUiState,
    onDismiss: () -> Unit,
    onSelectAgent: (AgentKind) -> Unit,
    onInstallAgent: (AgentKind) -> Unit,
    onSaveProvider: (ProviderProfile, String) -> Unit,
    getSavedApiKey: (ProviderKind) -> String,
    onDiscoverModels: suspend (ProviderProfile, String) -> ModelDiscoveryResult,
    onSetAntigravityModel: (String) -> Unit,
    onSetAntigravityEffort: (String) -> Unit,
    onRefreshAntigravityModels: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val engineState by LocalLlmService.engineState.collectAsStateWithLifecycle()

    var localModels by remember { mutableStateOf<List<File>>(LocalModelManager.listDownloadedModels(context)) }
    var discoveredModels by remember(state.provider.kind) { mutableStateOf<List<DiscoveredModel>>(emptyList()) }
    var discovering by remember { mutableStateOf(false) }
    var discoveryMessage by remember { mutableStateOf<String?>(null) }
    var modelInput by remember(state.provider.kind, state.provider.model) {
        mutableStateOf(state.provider.model)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ws_quick_model_picker_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.ws_quick_model_picker_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Coding Agent Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.tab_agent),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AgentKind.entries.forEach { agent ->
                        val installed = state.installedAgentVersions.containsKey(agent)
                        val selected = state.agentKind == agent
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (installed) onSelectAgent(agent) else onInstallAgent(agent)
                            },
                            enabled = !state.isRunning && state.agentInstalling == null,
                            shape = CircleShape,
                            leadingIcon = {
                                Icon(
                                    imageVector = if (selected) Icons.Default.Check else Icons.Default.SmartToy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = if (installed) agent.localizedTitle() else "${agent.localizedTitle()} · Install",
                                    maxLines = 1,
                                )
                            },
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            if (state.agentKind == AgentKind.ANTIGRAVITY) {
                // Antigravity effort pills + model selection
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.ws_effort_level),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("low" to R.string.vm_effort_low, "medium" to R.string.vm_effort_medium, "high" to R.string.vm_effort_high).forEach { (key, labelRes) ->
                            val selected = state.antigravityEffort.equals(key, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onSetAntigravityEffort(key) },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f),
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Default.Check, null, Modifier.size(15.dp)) }
                                } else null,
                                label = { Text(stringResource(labelRes), maxLines = 1) },
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.ws_available_models),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onRefreshAntigravityModels, enabled = !state.antigravityModelsLoading) {
                            Icon(Icons.Default.Refresh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.st_refresh))
                        }
                    }
                    val models = state.antigravityModels.ifEmpty {
                        listOf("gemini-3.8-flash-high", "gemini-3.8-flash-medium", "claude-sonnet-4-6")
                    }
                    models.forEach { modelId ->
                        val isSelected = modelId == state.antigravityModel
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSetAntigravityModel(modelId) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(formatAntigravityModelName(modelId), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                    Text(modelId, style = MaterialTheme.typography.labelSmall, fontFamily = ExpressiveMonoFontFamily, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isSelected) Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            } else {
                // Provider Switcher for Claude Code / DeepSeek Harness
                val supportedProviders = remember(state.agentKind) { providersForAgent(state.agentKind) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.ws_provider),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        supportedProviders.forEach { kind ->
                            val selected = state.provider.kind == kind
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val savedKey = if (kind == ProviderKind.LOCAL_AI) "local-offline" else getSavedApiKey(kind)
                                    val nextModel = if (kind == ProviderKind.LOCAL_AI) {
                                        localModels.firstOrNull()?.absolutePath ?: kind.defaultModel
                                    } else {
                                        kind.defaultModel
                                    }
                                    onSaveProvider(
                                        ProviderProfile(
                                            kind = kind,
                                            baseUrl = kind.defaultBaseUrl,
                                            model = nextModel,
                                            hasSecret = savedKey.isNotBlank(),
                                        ),
                                        savedKey,
                                    )
                                },
                                enabled = !state.isRunning,
                                shape = CircleShape,
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (kind == ProviderKind.LOCAL_AI) Icons.Default.Memory else Icons.Default.Cloud,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text(kind.localizedTitle(), maxLines = 1) },
                            )
                        }
                    }
                }

                if (state.provider.kind == ProviderKind.LOCAL_AI) {
                    val (statusLabel, statusDot, statusPulse) = localEngineStatusTokens(engineState)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, statusDot.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                ExpressiveStatusPill(
                                    label = if (engineState.ramRssMb > 0) "$statusLabel · ${engineState.ramRssMb} MB" else statusLabel,
                                    dotColor = statusDot,
                                    pulse = statusPulse,
                                )
                                Text(
                                    text = engineState.formatModelDisplayName().ifBlank {
                                        state.provider.model.substringAfterLast('/').ifBlank { "No local model selected" }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if ((engineState.phase.name == "READY" || engineState.phase.name == "RUNNING") || engineState.isStartingOrLoading) {
                                OutlinedButton(
                                    onClick = { LocalLlmService.stop(context) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                ) {
                                    Icon(Icons.Default.Stop, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Stop")
                                }
                            } else {
                                val targetPath = state.provider.model.takeIf { File(it).isFile }
                                    ?: localModels.firstOrNull()?.absolutePath.orEmpty()
                                Button(
                                    onClick = {
                                        if (targetPath.isNotBlank()) LocalLlmService.start(context, targetPath)
                                    },
                                    enabled = targetPath.isNotBlank(),
                                    shape = CircleShape,
                                ) {
                                    Icon(Icons.Default.PlayArrow, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Start")
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Downloaded GGUF Models (${localModels.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { localModels = LocalModelManager.listDownloadedModels(context) }) {
                            Icon(Icons.Default.Refresh, null, Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.st_refresh))
                        }
                    }
                    if (localModels.isEmpty()) {
                        Text(
                            text = "No GGUF models downloaded yet. Download or import one in the Agent tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        localModels.forEach { file ->
                            val isSelected = state.provider.model == file.absolutePath
                            val mb = file.length() / (1024L * 1024L)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onSaveProvider(
                                            state.provider.copy(
                                                kind = ProviderKind.LOCAL_AI,
                                                baseUrl = "http://127.0.0.1:8080/v1",
                                                model = file.absolutePath,
                                                dshApi = "openai-completions",
                                            ),
                                            "local-offline",
                                        )
                                        LocalLlmService.start(context, file.absolutePath)
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(file.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${mb} MB · Offline GGUF", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (isSelected) Icon(Icons.Default.Check, null, tint = PocketGreen)
                                }
                            }
                        }
                    }
                } else {
                    // Cloud provider model input & quick discovery
                    OutlinedTextField(
                        value = modelInput,
                        onValueChange = { modelInput = it },
                        label = { Text(stringResource(R.string.ws_model_name)) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    discovering = true
                                    discoveryMessage = null
                                    val key = getSavedApiKey(state.provider.kind)
                                    val res = onDiscoverModels(state.provider, key)
                                    discovering = false
                                    when (res) {
                                        is com.jarves.mh.network.ModelDiscoveryResult.Success -> {
                                            discoveredModels = res.models
                                            discoveryMessage = null
                                        }
                                        is com.jarves.mh.network.ModelDiscoveryResult.Failure -> {
                                            discoveryMessage = res.message
                                        }
                                    }
                                }
                            },
                            enabled = !discovering,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            if (discovering) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Refresh, null, Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.st_discover_models), maxLines = 1)
                        }
                        Button(
                            onClick = {
                                val cleaned = modelInput.trim()
                                if (cleaned.isNotEmpty()) {
                                    val savedKey = getSavedApiKey(state.provider.kind)
                                    onSaveProvider(state.provider.copy(model = cleaned), savedKey)
                                    onDismiss()
                                }
                            },
                            enabled = modelInput.isNotBlank() && !state.isRunning,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.action_save))
                        }
                    }
                    discoveryMessage?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (discoveredModels.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            discoveredModels.take(16).forEach { dm ->
                                val selected = dm.id == state.provider.model
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            modelInput = dm.id
                                            val savedKey = getSavedApiKey(state.provider.kind)
                                            onSaveProvider(state.provider.copy(model = dm.id), savedKey)
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = dm.displayName.ifBlank { dm.id },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (selected) Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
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
