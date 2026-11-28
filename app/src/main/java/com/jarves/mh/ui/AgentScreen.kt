package com.jarves.mh.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarves.mh.R
import com.jarves.mh.data.ApiKeyInfo
import com.jarves.mh.model.AgentKind
import com.jarves.mh.model.DSH_PROTOCOL_PROVIDERS
import com.jarves.mh.model.ProviderKind
import com.jarves.mh.model.ProviderProfile
import com.jarves.mh.model.defaultDshApiForProvider
import com.jarves.mh.model.inferredDshApiForUrl
import com.jarves.mh.model.providersForAgent
import com.jarves.mh.network.ConnectionValidation
import com.jarves.mh.network.DiscoveredModel
import com.jarves.mh.network.ModelDiscoveryResult
import com.jarves.mh.runtime.AntigravityAuthStatus
import com.jarves.mh.runtime.LocalLlmService
import com.jarves.mh.ui.theme.ExpressiveMonoFontFamily
import com.jarves.mh.ui.theme.PocketGreen
import com.jarves.mh.ui.theme.PocketOrange
import kotlinx.coroutines.launch

private data class KeyConnectionStatus(
    val message: String,
    val successful: Boolean? = null,
    val providerMessage: String? = null,
    val label: String = if (successful == true) "Verified" else "Failed",
)

@Composable
private fun localizeAgentInstallMessage(message: String): String {
    val trimmed = message.trim().removePrefix("• ").removePrefix("- ").trim()
    return if (trimmed.startsWith("Downloading ") && trimmed.endsWith(" bundle")) {
        stringResource(
            R.string.runtime_msg_downloading_bundle,
            trimmed.removePrefix("Downloading ").removeSuffix(" bundle"),
        )
    } else {
        message
    }
}

/** Formats Antigravity model identifiers into clean, human-friendly names. */
internal fun formatAntigravityModelName(id: String): String = when (id) {
    "gemini-3.8-flash-high" -> "Gemini 3.8 Flash (High)"
    "gemini-3.8-flash-medium" -> "Gemini 3.8 Flash"
    "gemini-3.8-flash-low" -> "Gemini 3.8 Flash (Low)"
    "gemini-3.6-flash-high" -> "Gemini 3.6 Flash (High)"
    "gemini-3.6-flash-medium" -> "Gemini 3.6 Flash"
    "gemini-3.6-flash-low" -> "Gemini 3.6 Flash (Low)"
    "gemini-3.1-pro-high" -> "Gemini 3.1 Pro (High)"
    "gemini-3.1-pro-low" -> "Gemini 3.1 Pro (Low)"
    "claude-sonnet-4-6" -> "Claude 3.7 Sonnet"
    "claude-opus-4-6-thinking" -> "Claude 3.7 Opus (Thinking)"
    "gpt-oss-120b-medium" -> "GPT-OSS 120B"
    else -> id.split("-").joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.ROOT) else it.toString() }
    }
}

/** Returns tier classification badges for Antigravity models. */
@Composable
internal fun formatAntigravityModelTier(id: String): String = when {
    id.contains("3.8") -> stringResource(R.string.agent_recommended)
    id.contains("3.6") -> stringResource(R.string.st_tier_stable)
    id.contains("3.1-pro") -> stringResource(R.string.st_tier_pro_reasoning)
    id.contains("claude") -> "Anthropic"
    id.contains("gpt") -> stringResource(R.string.st_tier_open_source)
    else -> ""
}

/**
 * Dedicated Agent + AI connection hub (Material 3 Expressive).
 * Model & access controls live strictly in the top section below the engine selector.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentScreen(
    state: AppUiState,
    onSaveProvider: (ProviderProfile, String) -> Unit,
    onDiscoverModels: suspend (ProviderProfile, String) -> ModelDiscoveryResult,
    onValidateProvider: suspend (ProviderProfile, String, List<DiscoveredModel>) -> ConnectionValidation,
    onPing: () -> Unit,
    getSavedApiKey: (ProviderKind) -> String,
    getSavedApiKeys: (ProviderKind) -> List<ApiKeyInfo>,
    onAddApiKey: (ProviderKind, String, String) -> List<ApiKeyInfo>,
    onActivateApiKey: (ProviderKind, String) -> List<ApiKeyInfo>,
    onRemoveApiKey: (ProviderKind, String) -> List<ApiKeyInfo>,
    onSelectAgent: (AgentKind) -> Unit = {},
    onInstallAgent: (AgentKind) -> Unit = {},
    onCheckAgentUpdates: () -> Unit = {},
    onUpdateAgent: (AgentKind) -> Unit = {},
    onStartAntigravityLogin: () -> Unit = {},
    onSubmitAntigravityCode: (String) -> Unit = {},
    onLogoutAntigravity: () -> Unit = {},
    onRefreshAntigravityModels: () -> Unit = {},
    onSetAntigravityModel: (String) -> Unit = {},
    onSetAntigravityEffort: (String) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var selectedKind by rememberSaveable(state.provider.kind) { mutableStateOf(state.provider.kind) }
    var localAiTabSelected by rememberSaveable(state.provider.kind) {
        mutableStateOf(state.provider.kind == ProviderKind.LOCAL_AI)
    }
    val selectedProviderTitle = stringResource(selectedKind.titleRes())
    val selectedProviderVerifiedMessage = stringResource(
        R.string.agent_connection_verified,
        selectedProviderTitle,
    )
    val verifiedStatusLabel = stringResource(R.string.agent_status_verified)
    var baseUrl by rememberSaveable(state.provider.baseUrl) { mutableStateOf(state.provider.baseUrl) }
    var model by rememberSaveable(state.provider.model) { mutableStateOf(state.provider.model) }
    var dshApi by rememberSaveable(state.provider.dshApi) { mutableStateOf(state.provider.dshApi) }
    var openRouterProviderOrder by rememberSaveable(state.provider.openRouterProviderOrder) {
        mutableStateOf(state.provider.openRouterProviderOrder)
    }
    var openRouterAllowFallbacks by rememberSaveable(state.provider.openRouterAllowFallbacks) {
        mutableStateOf(state.provider.openRouterAllowFallbacks)
    }
    var apiKey by rememberSaveable(selectedKind) { mutableStateOf(getSavedApiKey(selectedKind)) }
    var savedKeys by remember(selectedKind, state.activeApiKeyName) {
        mutableStateOf(getSavedApiKeys(selectedKind))
    }
    var newKeyName by rememberSaveable(selectedKind) { mutableStateOf("") }
    var newApiKey by rememberSaveable(selectedKind) { mutableStateOf("") }
    var newKeyVisible by rememberSaveable(selectedKind, savedKeys.isEmpty()) { mutableStateOf(savedKeys.isEmpty()) }
    var models by remember(selectedKind, baseUrl) { mutableStateOf(emptyList<DiscoveredModel>()) }
    var modelSearch by rememberSaveable(selectedKind) { mutableStateOf("") }
    var showModels by rememberSaveable { mutableStateOf(false) }
    var isDiscovering by remember { mutableStateOf(false) }
    var isValidating by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusOk by remember { mutableStateOf(false) }
    var statusProviderMessage by remember { mutableStateOf<String?>(null) }
    var keyConnectionStatuses by remember(selectedKind) {
        mutableStateOf<Map<String, KeyConnectionStatus>>(emptyMap())
    }
    var showAntigravityModelSheet by rememberSaveable { mutableStateOf(false) }
    var antigravitySearch by rememberSaveable { mutableStateOf("") }
    var antigravityCode by rememberSaveable { mutableStateOf("") }
    var viewedAgent by rememberSaveable { mutableStateOf(state.agentKind) }

    val orderedAgents = remember(state.primaryAgentKind) {
        listOf(state.primaryAgentKind) + AgentKind.entries.filterNot { it == state.primaryAgentKind }
    }
    val viewedAgentInstalled = state.installedAgentVersions.containsKey(viewedAgent)

    val providerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val antigravitySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bottomInset = LocalExpressiveBottomInset.current

    val filteredModels = remember(models, modelSearch) {
        val q = modelSearch.trim()
        if (q.isBlank()) models else models.filter {
            it.id.contains(q, true) || it.displayName.contains(q, true)
        }
    }

    val antigravityModelList = remember(state.antigravityModels) {
        if (state.antigravityModels.isNotEmpty()) state.antigravityModels
        else listOf(
            "gemini-3.8-flash-high",
            "gemini-3.8-flash-medium",
            "gemini-3.6-flash-high",
            "gemini-3.6-flash-medium",
            "gemini-3.6-flash-low",
            "gemini-3.1-pro-high",
            "gemini-3.1-pro-low",
            "claude-sonnet-4-6",
            "claude-opus-4-6-thinking",
            "gpt-oss-120b-medium",
        )
    }

    val filteredAntigravityModels = remember(antigravityModelList, antigravitySearch) {
        val q = antigravitySearch.trim()
        if (q.isBlank()) antigravityModelList
        else antigravityModelList.filter {
            it.contains(q, true) || formatAntigravityModelName(it).contains(q, true)
        }
    }

    fun discoverModels() {
        val effectiveKey = apiKey.trim().ifBlank { newApiKey.trim() }
        val supportsPublicDiscovery = selectedKind == ProviderKind.LLM_ROUTER ||
            selectedKind == ProviderKind.OPENCODE_ZEN ||
            selectedKind == ProviderKind.CUSTOM
        if (effectiveKey.isBlank() && !supportsPublicDiscovery) {
            status = context.getString(R.string.st_discover_need_key)
            statusOk = false
            statusProviderMessage = null
            newKeyVisible = true
            showModels = true
            return
        }
        scope.launch {
            isDiscovering = true
            status = context.getString(R.string.st_discovering_models_from, context.getString(selectedKind.titleRes()))
            statusOk = true
            statusProviderMessage = null
            val kind = selectedKind
            val url = if (kind.fixedBaseUrl) kind.defaultBaseUrl else baseUrl.trim()
            val profile = ProviderProfile(
                kind,
                url,
                model.trim(),
                dshApi = dshApi,
                openRouterProviderOrder = openRouterProviderOrder,
                openRouterAllowFallbacks = openRouterAllowFallbacks,
            )
            when (val result = onDiscoverModels(profile, effectiveKey)) {
                is ModelDiscoveryResult.Success -> {
                    models = result.models
                    if (apiKey.isBlank() && newApiKey.isNotBlank()) {
                        val keyName = newKeyName.trim().ifBlank {
                            context.getString(R.string.st_key_default_name, context.getString(kind.titleRes()))
                        }
                        savedKeys = onAddApiKey(kind, keyName, newApiKey.trim())
                        apiKey = getSavedApiKey(kind)
                        newKeyName = ""
                        newApiKey = ""
                        newKeyVisible = false
                    }
                    status = context.getString(R.string.st_discovered_models_from, result.models.size, context.getString(selectedKind.titleRes()))
                    statusOk = true
                    statusProviderMessage = null
                    showModels = true
                }
                is ModelDiscoveryResult.Failure -> {
                    status = result.message
                    statusOk = false
                    statusProviderMessage = result.providerMessage
                }
            }
            isDiscovering = false
        }
    }

    val localEngineState by LocalLlmService.engineState.collectAsStateWithLifecycle()
    val (localStatusLabel, localStatusDot, localStatusPulse) = localEngineStatusTokens(localEngineState)

    val isAntigravity = state.agentKind == AgentKind.ANTIGRAVITY && !localAiTabSelected
    val antigravityTesting = isAntigravity && state.apiPingStatus == ApiPingStatus.PINGING
    val antigravityHelloFailed = isAntigravity && state.apiPingStatus == ApiPingStatus.FAILED
    val pillLoading = !localAiTabSelected && (antigravityTesting || (!isAntigravity && state.apiPingStatus == ApiPingStatus.PINGING))

    val (dot, label, pillBg) = when {
        localAiTabSelected -> Triple(
            localStatusDot,
            localStatusLabel,
            localStatusDot.copy(alpha = 0.14f),
        )
        isAntigravity -> when {
            antigravityTesting -> Triple(MaterialTheme.colorScheme.primary, stringResource(R.string.agent_status_testing), MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            state.antigravityAuth.status != AntigravityAuthStatus.SIGNED_IN || antigravityHelloFailed ->
                Triple(MaterialTheme.colorScheme.error, stringResource(R.string.agent_status_attention), MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f))
            else -> Triple(PocketGreen, stringResource(R.string.agent_status_online), PocketGreen.copy(alpha = 0.14f))
        }
        else -> when (state.apiPingStatus) {
            ApiPingStatus.OK -> Triple(PocketGreen, stringResource(R.string.agent_status_online), PocketGreen.copy(alpha = 0.14f))
            ApiPingStatus.FAILED -> Triple(MaterialTheme.colorScheme.error, stringResource(R.string.agent_status_attention), MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f))
            ApiPingStatus.PINGING -> Triple(MaterialTheme.colorScheme.primary, stringResource(R.string.agent_status_testing), MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            ApiPingStatus.IDLE -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, stringResource(R.string.agent_status_not_tested), MaterialTheme.colorScheme.surfaceContainerHigh)
        }
    }

    // ── Antigravity Model Modal Bottom Sheet ──
    if (showAntigravityModelSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAntigravityModelSheet = false },
            sheetState = antigravitySheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .padding(horizontal = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.st_select_model),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            stringResource(R.string.st_available_for_antigravity, filteredAntigravityModels.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onRefreshAntigravityModels,
                        enabled = !state.antigravityModelsLoading,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        if (state.antigravityModelsLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Refresh, stringResource(R.string.provider_refresh_models))
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = antigravitySearch,
                    onValueChange = { antigravitySearch = it },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    placeholder = { Text(stringResource(R.string.st_search_model_or_series)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                )
                Spacer(Modifier.height(12.dp))

                if (filteredAntigravityModels.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.st_no_matching_models_found), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filteredAntigravityModels, key = { it }) { modelId ->
                            val isSelected = state.antigravityModel == modelId
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        onSetAntigravityModel(modelId)
                                        showAntigravityModelSheet = false
                                    },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                formatAntigravityModelName(modelId),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            )
                                            val tier = formatAntigravityModelTier(modelId)
                                            if (tier.isNotEmpty()) {
                                                Spacer(Modifier.width(8.dp))
                                                Surface(
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                                                    shape = CircleShape,
                                                ) {
                                                    Text(
                                                        tier,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            modelId,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = ExpressiveMonoFontFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    AgentSelectionDot(selected = isSelected)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Provider Models Modal Bottom Sheet ──
    if (showModels) {
        ModalBottomSheet(
            onDismissRequest = { showModels = false },
            sheetState = providerSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .padding(horizontal = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.provider_available_models),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            if (models.isEmpty()) selectedKind.localizedTitle() else stringResource(R.string.st_models_filtered_count, filteredModels.size, models.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = ::discoverModels,
                        enabled = !isDiscovering,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        if (isDiscovering) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                        } else {
                            Icon(Icons.Default.Refresh, stringResource(R.string.provider_refresh_models))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = modelSearch,
                    onValueChange = { modelSearch = it },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    placeholder = { Text(stringResource(R.string.st_search_model_or_custom)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                )
                Spacer(Modifier.height(12.dp))

                if (status != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (statusOk) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
                        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (statusOk) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isDiscovering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 1.6.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    Icon(
                                        if (statusOk) Icons.Default.Info else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = if (statusOk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    status.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (statusOk) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            statusProviderMessage?.let { providerMessage ->
                                Text(
                                    stringResource(R.string.st_provider_message, providerMessage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 23.dp, top = 5.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (isDiscovering) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(Modifier.size(32.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 3.dp)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                stringResource(R.string.st_discovering_models_from, selectedKind.localizedTitle()),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else if (filteredModels.isEmpty()) {
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (modelSearch.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        model = modelSearch.trim()
                                        modelSearch = ""
                                        showModels = false
                                    },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(R.string.st_use_custom_model_id), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(modelSearch.trim(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, fontFamily = ExpressiveMonoFontFamily, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = ::discoverModels,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = CircleShape,
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.st_discover_models_from_api))
                        }

                        val recommended = remember(selectedKind, context) { defaultModelsForProvider(selectedKind, context) }
                        if (recommended.isNotEmpty()) {
                            Text(
                                stringResource(R.string.st_recommended_models),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            recommended.forEach { opt ->
                                val isSelected = model == opt.id
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            model = opt.id
                                            modelSearch = ""
                                            showModels = false
                                        },
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                opt.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                opt.id,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = ExpressiveMonoFontFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        AgentSelectionDot(selected = isSelected)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (modelSearch.isNotBlank() && filteredModels.none { it.id.equals(modelSearch.trim(), ignoreCase = true) }) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            model = modelSearch.trim()
                                            modelSearch = ""
                                            showModels = false
                                        },
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(stringResource(R.string.st_use_custom_model_id), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(modelSearch.trim(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, fontFamily = ExpressiveMonoFontFamily, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                        items(filteredModels, key = { it.id }) { option ->
                            val isSelected = model == option.id
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        model = option.id
                                        modelSearch = ""
                                        showModels = false
                                    },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                option.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (option.isFree) {
                                                Spacer(Modifier.width(8.dp))
                                                Surface(
                                                    shape = CircleShape,
                                                    color = PocketGreen.copy(alpha = 0.16f),
                                                ) {
                                                    Text(
                                                        stringResource(R.string.st_free),
                                                        color = PocketGreen,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                        }
                                        if (option.displayName != option.id) {
                                            Text(
                                                option.id,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = ExpressiveMonoFontFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    AgentSelectionDot(selected = isSelected)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding().padding(top = 4.dp),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SmartToy,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                stringResource(R.string.agent_screen_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                when {
                                    localAiTabSelected -> "Local AI · ${localEngineState.modelName.ifBlank { state.provider.model.substringAfterLast('/').removeSuffix(".gguf").ifBlank { "Offline GGUF" } }}"
                                    isAntigravity -> "Antigravity · ${formatAntigravityModelName(state.antigravityModel)}"
                                    else -> "${state.agentKind.localizedTitle()} · ${model.ifBlank { selectedKind.localizedTitle() }}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    ExpressiveStatusPill(
                        label = if (pillLoading) stringResource(R.string.provider_checking) else label,
                        dotColor = dot,
                        containerColor = pillBg,
                        pulse = (localAiTabSelected && localStatusPulse) || pillLoading,
                        modifier = Modifier.padding(end = 14.dp),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
                    .imePadding(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 8.dp,
                    end = 16.dp,
                    bottom = bottomInset + 20.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // ── 1. Top Segmented Engine Selector + Top Model & Access Hub ──
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(5.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                orderedAgents.forEach { agent ->
                                    val isSelected = !localAiTabSelected && viewedAgent == agent
                                    val installedVersion = state.installedAgentVersions[agent]
                                    val isInstalled = installedVersion != null
                                    val updateAvailable = state.agentUpdates.containsKey(agent)
                                    val shortTitle = when (agent) {
                                        AgentKind.ANTIGRAVITY -> "Antigravity"
                                        AgentKind.DEEPSEEK_HARNESS -> "DeepSeek"
                                        AgentKind.CLAUDE_CODE -> "Claude Code"
                                    }
                                    val pillBgColor by animateColorAsState(
                                        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                        label = "engineBg",
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(17.dp),
                                        color = pillBgColor,
                                        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("agent_tab_${agent.name.lowercase()}")
                                            .clip(RoundedCornerShape(17.dp))
                                            .clickable(enabled = state.agentInstalling == null) {
                                                localAiTabSelected = false
                                                viewedAgent = agent
                                                if (selectedKind == ProviderKind.LOCAL_AI) {
                                                    selectedKind = ProviderKind.DEEPSEEK
                                                    baseUrl = ProviderKind.DEEPSEEK.defaultBaseUrl
                                                    model = ProviderKind.DEEPSEEK.defaultModel
                                                }
                                                if (isInstalled) onSelectAgent(agent)
                                            },
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    shortTitle,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (updateAvailable) {
                                                    Spacer(Modifier.width(4.dp))
                                                    Box(Modifier.size(6.dp).background(PocketOrange, CircleShape))
                                                }
                                            }
                                        }
                                    }
                                }

                                val localTabBg by animateColorAsState(
                                    targetValue = if (localAiTabSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                    label = "localTabBg",
                                )
                                Surface(
                                    shape = RoundedCornerShape(17.dp),
                                    color = localTabBg,
                                    border = if (localAiTabSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("agent_tab_local_ai")
                                        .clip(RoundedCornerShape(17.dp))
                                        .clickable {
                                            localAiTabSelected = true
                                            viewedAgent = AgentKind.DEEPSEEK_HARNESS
                                            selectedKind = ProviderKind.LOCAL_AI
                                            onSelectAgent(AgentKind.DEEPSEEK_HARNESS)
                                        },
                                ) {
                                    Box(
                                        Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "Local AI",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (localAiTabSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (localAiTabSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        // Top Model & Access hub or install guidance — ONLY at the top.
                        when {
                            localAiTabSelected -> {
                                LocalAiCard(
                                    context = context,
                                    provider = state.provider,
                                    onSaveProvider = onSaveProvider,
                                    scope = scope,
                                )
                            }
                            state.agentInstalling == viewedAgent -> {
                                ExpressiveTonalCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                state.agentMessage?.let { localizeAgentInstallMessage(it) }
                                                    ?: stringResource(R.string.agent_installing_binary),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { state.agentProgress.coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                        )
                                        val downloaded = state.agentDownloadedBytes
                                        val total = state.agentTotalBytes
                                        Row(Modifier.fillMaxWidth()) {
                                            Text(
                                                if (downloaded != null || total != null) {
                                                    buildString {
                                                        append(formatAgentBytes(downloaded ?: 0L))
                                                        total?.let { append(" / ${formatAgentBytes(it)}") }
                                                    }
                                                } else {
                                                    stringResource(R.string.st_processing_files)
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = ExpressiveMonoFontFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                buildString {
                                                    append("${(state.agentProgress * 100).toInt()}%")
                                                    state.agentBytesPerSecond?.takeIf { it > 0L }?.let {
                                                        append(" · ${formatAgentBytes(it)}/s")
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = ExpressiveMonoFontFamily,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                            !viewedAgentInstalled -> {
                                val viewedAgentTitle = stringResource(
                                    when (viewedAgent) {
                                        AgentKind.CLAUDE_CODE -> R.string.agent_title_claude
                                        AgentKind.DEEPSEEK_HARNESS -> R.string.agent_title_deepseek
                                        AgentKind.ANTIGRAVITY -> R.string.agent_title_antigravity
                                    },
                                )
                                ExpressiveHeroCard(accent = MaterialTheme.colorScheme.primary) {
                                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            stringResource(R.string.agent_not_installed, viewedAgentTitle),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            stringResource(R.string.agent_install_description, viewedAgent.downloadNote),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Button(
                                            onClick = { onInstallAgent(viewedAgent) },
                                            enabled = state.agentInstalling == null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("install_agent_button"),
                                            shape = CircleShape,
                                        ) {
                                            Text(stringResource(R.string.agent_install_action, viewedAgentTitle), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            viewedAgent == state.agentKind && state.agentKind == AgentKind.ANTIGRAVITY -> {
                                AgentAntigravityCard(
                                    state = state,
                                    code = antigravityCode,
                                    onCode = { antigravityCode = it },
                                    onStartLogin = onStartAntigravityLogin,
                                    onSubmitCode = { onSubmitAntigravityCode(antigravityCode); antigravityCode = "" },
                                    onLogout = onLogoutAntigravity,
                                    onRefreshModels = onRefreshAntigravityModels,
                                    onOpenModelSheet = { showAntigravityModelSheet = true },
                                    onSetEffort = onSetAntigravityEffort,
                                    onTest = onPing,
                                )
                            }
                            viewedAgent == state.agentKind -> {
                                AgentProviderCard(
                                    onTest = onPing,
                                    state = state,
                                    selectedKind = selectedKind,
                                    baseUrl = baseUrl,
                                    model = model,
                                    dshApi = dshApi,
                                    openRouterProviderOrder = openRouterProviderOrder,
                                    openRouterAllowFallbacks = openRouterAllowFallbacks,
                                    apiKey = apiKey,
                                    models = models,
                                    isDiscovering = isDiscovering,
                                    isValidating = isValidating,
                                    status = status,
                                    statusOk = statusOk,
                                    statusProviderMessage = statusProviderMessage,
                                    keyConnectionStatuses = keyConnectionStatuses,
                                    savedKeys = savedKeys,
                                    newKeyName = newKeyName,
                                    newApiKey = newApiKey,
                                    newKeyVisible = newKeyVisible,
                                    onProvider = { kind ->
                                        if (kind == ProviderKind.LOCAL_AI) {
                                            localAiTabSelected = true
                                            selectedKind = ProviderKind.LOCAL_AI
                                        } else {
                                            selectedKind = kind
                                            baseUrl = kind.defaultBaseUrl
                                            model = kind.defaultModel
                                            dshApi = defaultDshApiForProvider(kind)
                                            openRouterProviderOrder = ""
                                            openRouterAllowFallbacks = true
                                            models = emptyList()
                                            modelSearch = ""
                                            showModels = false
                                            newKeyName = ""
                                            newApiKey = ""
                                            status = null
                                            statusProviderMessage = null
                                        }
                                    },
                                    onBaseUrl = {
                                        baseUrl = it
                                        if (state.agentKind == AgentKind.DEEPSEEK_HARNESS && selectedKind == ProviderKind.CUSTOM) {
                                            dshApi = inferredDshApiForUrl(it)
                                        }
                                        models = emptyList()
                                        status = null
                                        statusProviderMessage = null
                                        keyConnectionStatuses = emptyMap()
                                    },
                                    onModel = { model = it; status = null; statusProviderMessage = null; keyConnectionStatuses = emptyMap() },
                                    onDshApi = { dshApi = it; status = null; statusProviderMessage = null; keyConnectionStatuses = emptyMap() },
                                    onOpenRouterProviderOrder = {
                                        openRouterProviderOrder = it
                                        status = null
                                        statusProviderMessage = null
                                        keyConnectionStatuses = emptyMap()
                                    },
                                    onOpenRouterAllowFallbacks = {
                                        openRouterAllowFallbacks = it
                                        status = null
                                        statusProviderMessage = null
                                        keyConnectionStatuses = emptyMap()
                                    },
                                    onNewKeyName = { newKeyName = it },
                                    onNewApiKey = { newApiKey = it },
                                    onToggleNewKey = { newKeyVisible = !newKeyVisible },
                                    onAddKey = {
                                        savedKeys = onAddApiKey(selectedKind, newKeyName, newApiKey.trim())
                                        newKeyName = ""
                                        newApiKey = ""
                                        apiKey = getSavedApiKey(selectedKind)
                                        status = context.getString(R.string.st_api_key_added_for, context.getString(selectedKind.titleRes()))
                                        statusOk = true
                                    },
                                    onActivateKey = { keyId ->
                                        savedKeys = onActivateApiKey(selectedKind, keyId)
                                        apiKey = getSavedApiKey(selectedKind)
                                        status = context.getString(R.string.st_active_key_changed_for, context.getString(selectedKind.titleRes()))
                                        statusOk = true
                                    },
                                    onRemoveKey = { keyId ->
                                        savedKeys = onRemoveApiKey(selectedKind, keyId)
                                        apiKey = getSavedApiKey(selectedKind)
                                        keyConnectionStatuses = keyConnectionStatuses - keyId
                                        status = context.getString(R.string.st_api_key_removed_from, context.getString(selectedKind.titleRes()))
                                        statusOk = true
                                    },
                                    onOpenModelSheet = { showModels = true },
                                    onDiscover = ::discoverModels,
                                    onValidate = {
                                        scope.launch {
                                            isValidating = true
                                            val activeKeyId = savedKeys.firstOrNull { it.isActive }?.id
                                            if (activeKeyId != null) {
                                                keyConnectionStatuses = keyConnectionStatuses +
                                                    (activeKeyId to KeyConnectionStatus(context.getString(R.string.st_checking_connection)))
                                                status = null
                                            } else {
                                                status = context.getString(R.string.st_checking_connection)
                                                statusOk = true
                                            }
                                            val kind = selectedKind
                                            val url = if (kind.fixedBaseUrl) kind.defaultBaseUrl else baseUrl.trim()
                                            val profile = ProviderProfile(
                                                kind,
                                                url,
                                                model.trim(),
                                                dshApi = dshApi,
                                                openRouterProviderOrder = openRouterProviderOrder,
                                                openRouterAllowFallbacks = openRouterAllowFallbacks,
                                            )
                                            if (kind == ProviderKind.CLAUDE) {
                                                onSaveProvider(profile, apiKey.trim())
                                                status = context.getString(R.string.st_claude_token_saved_status)
                                                statusOk = true
                                                activeKeyId?.let {
                                                    keyConnectionStatuses = keyConnectionStatuses +
                                                        (it to KeyConnectionStatus(context.getString(R.string.st_subscription_token_saved), true, label = context.getString(R.string.st_saved)))
                                                }
                                            } else when (val result = onValidateProvider(profile, apiKey.trim(), models)) {
                                                is ConnectionValidation.Success -> {
                                                    onSaveProvider(profile, apiKey.trim())
                                                    if (activeKeyId != null) {
                                                        keyConnectionStatuses = keyConnectionStatuses +
                                                            (activeKeyId to KeyConnectionStatus(selectedProviderVerifiedMessage, true, label = verifiedStatusLabel))
                                                    } else {
                                                        status = selectedProviderVerifiedMessage
                                                        statusOk = true
                                                    }
                                                }
                                                is ConnectionValidation.Failure -> {
                                                    if (activeKeyId != null) {
                                                        keyConnectionStatuses = keyConnectionStatuses +
                                                            (activeKeyId to KeyConnectionStatus(result.message, false, result.providerMessage, result.label))
                                                    } else {
                                                        status = result.message
                                                        statusOk = false
                                                        statusProviderMessage = result.providerMessage
                                                    }
                                                }
                                            }
                                            isValidating = false
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                // ── 2. Runtime Updates Card ──
                item {
                    AgentUpdateBlock(
                        state = state,
                        onCheck = onCheckAgentUpdates,
                        onUpdate = onUpdateAgent,
                    )
                }

                // ── 3. Subtle Footer ──
                item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            stringResource(R.string.agent_security_footer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Top Model & Access card for Antigravity with collapsible setup details.
 */
@Composable
private fun AgentAntigravityCard(
    state: AppUiState,
    code: String,
    onCode: (String) -> Unit,
    onStartLogin: () -> Unit,
    onSubmitCode: () -> Unit,
    onLogout: () -> Unit,
    onRefreshModels: () -> Unit,
    onOpenModelSheet: () -> Unit,
    onSetEffort: (String) -> Unit,
    onTest: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val auth = state.antigravityAuth
    var setupExpanded by rememberSaveable(auth.status) {
        mutableStateOf(auth.status != AntigravityAuthStatus.SIGNED_IN)
    }

    ExpressiveHeroCard(accent = MaterialTheme.colorScheme.primary) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { setupExpanded = !setupExpanded }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.agent_model_access),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        if (auth.status == AntigravityAuthStatus.SIGNED_IN) {
                            "${formatAntigravityModelName(state.antigravityModel)} · ${auth.accountEmail ?: stringResource(R.string.st_connected)}"
                        } else {
                            stringResource(R.string.st_required_for_antigravity)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val (agLabel, agDot, agPulse) = when {
                    state.apiPingStatus == ApiPingStatus.PINGING -> Triple("Testing", MaterialTheme.colorScheme.primary, true)
                    auth.status == AntigravityAuthStatus.AWAITING_CODE ||
                        auth.status == AntigravityAuthStatus.STARTING ||
                        auth.status == AntigravityAuthStatus.COMPLETING -> Triple("Signing in", MaterialTheme.colorScheme.primary, true)
                    auth.status != AntigravityAuthStatus.SIGNED_IN || state.apiPingStatus == ApiPingStatus.FAILED ->
                        Triple("Error", MaterialTheme.colorScheme.error, false)
                    else -> Triple("Ready", PocketGreen, false)
                }
                ExpressiveStatusPill(label = agLabel, dotColor = agDot, pulse = agPulse)
                Icon(
                    if (setupExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (setupExpanded) stringResource(R.string.st_collapse) else stringResource(R.string.st_expand),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(
                visible = setupExpanded,
                enter = fadeIn(tween(160)) + expandVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
                exit = fadeOut(tween(120)) + shrinkVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    // Google Account Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(PocketGreen.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                .border(1.dp, PocketGreen.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("G", color = PocketGreen, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            val email = auth.accountEmail
                            Text(
                                email ?: if (auth.status == AntigravityAuthStatus.SIGNED_IN) stringResource(R.string.st_connected) else stringResource(R.string.st_not_signed_in),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (auth.status == AntigravityAuthStatus.SIGNED_IN) stringResource(R.string.st_connected_with_google) else stringResource(R.string.st_required_for_antigravity),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (auth.status == AntigravityAuthStatus.SIGNED_IN) PocketGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (auth.status == AntigravityAuthStatus.SIGNED_IN) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { onLogout() },
                            ) {
                                Text(
                                    stringResource(R.string.st_disconnect),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    when (auth.status) {
                        AntigravityAuthStatus.STARTING, AntigravityAuthStatus.COMPLETING -> {
                            LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape))
                        }
                        AntigravityAuthStatus.AWAITING_CODE -> {
                            auth.authorizationUrl?.let { url ->
                                OutlinedButton(
                                    onClick = { clipboard.setText(AnnotatedString(url)) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = CircleShape,
                                ) {
                                    Text(stringResource(R.string.st_copy_google_signin_url))
                                }
                            }
                            OutlinedTextField(
                                value = code,
                                onValueChange = onCode,
                                label = { Text(stringResource(R.string.st_one_time_auth_code)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                            )
                            Button(
                                onClick = onSubmitCode,
                                enabled = code.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = CircleShape,
                            ) {
                                Text(stringResource(R.string.st_complete_signin), fontWeight = FontWeight.Bold)
                            }
                        }
                        AntigravityAuthStatus.SIGNED_OUT, AntigravityAuthStatus.ERROR -> {
                            Button(
                                onClick = onStartLogin,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = CircleShape,
                            ) {
                                Text(
                                    if (auth.status == AntigravityAuthStatus.ERROR) stringResource(R.string.st_reconnect_google) else stringResource(R.string.agent_google_signin),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        AntigravityAuthStatus.SIGNED_IN -> Unit
                    }

                    if (auth.status == AntigravityAuthStatus.SIGNED_IN) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.st_active_intelligence_model),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(enabled = !state.antigravityModelsLoading) { onRefreshModels() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    if (state.antigravityModelsLoading) {
                                        CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.6.dp)
                                        Spacer(Modifier.width(5.dp))
                                    }
                                    Text(
                                        stringResource(R.string.st_sync),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onOpenModelSheet() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(11.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        val currentModel = state.antigravityModel.ifBlank { stringResource(R.string.st_select_model_placeholder) }
                                        Text(
                                            formatAntigravityModelName(currentModel),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            currentModel,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = ExpressiveMonoFontFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.st_choose_model),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Column(modifier = Modifier.fillMaxWidth()) {
                            val effortCaption = when (state.antigravityEffort) {
                                "low" -> stringResource(R.string.st_effort_low_caption)
                                "medium" -> stringResource(R.string.st_effort_medium_caption)
                                "high" -> stringResource(R.string.st_effort_high_caption)
                                else -> stringResource(R.string.st_effort_medium_caption)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.st_reasoning_depth),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    effortCaption,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    listOf("low", "medium", "high").forEach { effort ->
                                        val isSelected = state.antigravityEffort == effort
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CircleShape)
                                                .clickable { onSetEffort(effort) },
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 9.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    when (effort) {
                                                        "low" -> stringResource(R.string.st_effort_low)
                                                        "medium" -> stringResource(R.string.st_effort_medium)
                                                        "high" -> stringResource(R.string.st_effort_high)
                                                        else -> effort
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onTest,
                            enabled = state.apiPingStatus != ApiPingStatus.PINGING,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                        ) {
                            if (state.apiPingStatus == ApiPingStatus.PINGING) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Default.Refresh, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                if (state.apiPingStatus == ApiPingStatus.PINGING) stringResource(R.string.st_testing_connection) else stringResource(R.string.agent_test_connection),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        state.apiPingMessage?.takeIf { state.apiPingStatus != ApiPingStatus.IDLE }?.let { message ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (state.apiPingStatus == ApiPingStatus.FAILED) Icons.Default.Warning else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else PocketGreen,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    Text(
                        stringResource(R.string.agent_approval_footer),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/**
 * Top Model & Access card for DeepSeek Harness & Claude Code with collapsible setup.
 */
@Composable
private fun AgentProviderCard(
    onTest: () -> Unit = {},
    state: AppUiState,
    selectedKind: ProviderKind,
    baseUrl: String,
    model: String,
    dshApi: String,
    openRouterProviderOrder: String,
    openRouterAllowFallbacks: Boolean,
    apiKey: String,
    models: List<DiscoveredModel>,
    isDiscovering: Boolean,
    isValidating: Boolean,
    status: String?,
    statusOk: Boolean,
    statusProviderMessage: String?,
    keyConnectionStatuses: Map<String, KeyConnectionStatus>,
    savedKeys: List<ApiKeyInfo>,
    newKeyName: String,
    newApiKey: String,
    newKeyVisible: Boolean,
    onProvider: (ProviderKind) -> Unit,
    onBaseUrl: (String) -> Unit,
    onModel: (String) -> Unit,
    onDshApi: (String) -> Unit,
    onOpenRouterProviderOrder: (String) -> Unit,
    onOpenRouterAllowFallbacks: (Boolean) -> Unit,
    onNewKeyName: (String) -> Unit,
    onNewApiKey: (String) -> Unit,
    onToggleNewKey: () -> Unit,
    onAddKey: () -> Unit,
    onActivateKey: (String) -> Unit,
    onRemoveKey: (String) -> Unit,
    onOpenModelSheet: () -> Unit,
    onDiscover: () -> Unit,
    onValidate: () -> Unit,
) {
    val visibleKinds = remember(state.agentKind) { providersForAgent(state.agentKind) }
    var cardExpanded by rememberSaveable(state.agentKind, selectedKind) { mutableStateOf(true) }
    var connectionExpanded by rememberSaveable(selectedKind) { mutableStateOf(false) }
    var endpointExpanded by rememberSaveable(state.agentKind) { mutableStateOf(false) }
    var keysExpanded by rememberSaveable(state.agentKind, selectedKind) { mutableStateOf(false) }
    var addKeyExpanded by rememberSaveable(savedKeys.isEmpty()) { mutableStateOf(savedKeys.isEmpty()) }
    val activeKey = savedKeys.firstOrNull { it.isActive }
    val activeKeyStatus = activeKey?.let { keyConnectionStatuses[it.id] }
    val context = LocalContext.current

    ExpressiveHeroCard(accent = MaterialTheme.colorScheme.primary) {
        Column(
            Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
        ) {
            // Unified Top "Model & access" header with collapsible setup & M3 live status pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { cardExpanded = !cardExpanded }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.agent_model_access),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${stringResource(selectedKind.titleRes())} · ${model.ifBlank { stringResource(R.string.agent_select_model) }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val (hubLabel, hubDot, hubPulse) = when (state.apiPingStatus) {
                    ApiPingStatus.OK -> Triple("Ready", PocketGreen, false)
                    ApiPingStatus.PINGING -> Triple("Testing", MaterialTheme.colorScheme.primary, true)
                    ApiPingStatus.FAILED -> Triple("Error", MaterialTheme.colorScheme.error, false)
                    ApiPingStatus.IDLE -> Triple("Idle", MaterialTheme.colorScheme.onSurfaceVariant, false)
                }
                ExpressiveStatusPill(label = hubLabel, dotColor = hubDot, pulse = hubPulse)
                Icon(
                    if (cardExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (cardExpanded) stringResource(R.string.st_collapse) else stringResource(R.string.st_expand),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(
                visible = cardExpanded,
                enter = fadeIn(tween(160)) + expandVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
                exit = fadeOut(tween(120)) + shrinkVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
            ) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // 1. Provider selector
                    PremiumSummaryRow(
                        icon = Icons.Default.Link,
                        title = stringResource(selectedKind.titleRes()),
                        subtitle = stringResource(selectedKind.subtitleRes()),
                        expanded = connectionExpanded,
                        onClick = { connectionExpanded = !connectionExpanded },
                    )

                    AnimatedVisibility(
                        connectionExpanded,
                        enter = fadeIn(tween(150)) + expandVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
                        exit = fadeOut(tween(120)) + shrinkVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Column {
                                    visibleKinds.forEachIndexed { index, kind ->
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onProvider(kind)
                                                    connectionExpanded = false
                                                    endpointExpanded = kind == ProviderKind.CUSTOM
                                                }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(stringResource(kind.titleRes()), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                                Text(stringResource(kind.subtitleRes()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                            }
                                            AgentSelectionDot(selectedKind == kind)
                                        }
                                        if (index != visibleKinds.lastIndex) {
                                            HorizontalDivider(Modifier.padding(start = 14.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (selectedKind != ProviderKind.CLAUDE) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                        // 2. Endpoint & Protocol
                        PremiumSummaryRow(
                            icon = Icons.Default.Info,
                            title = stringResource(if (selectedKind == ProviderKind.CUSTOM) R.string.agent_custom_api_settings else R.string.agent_endpoint_protocol),
                            subtitle = buildString {
                                append(baseUrl.ifBlank { stringResource(R.string.st_base_url_required) })
                                if (state.agentKind == AgentKind.DEEPSEEK_HARNESS && selectedKind in DSH_PROTOCOL_PROVIDERS) {
                                    append(" · ")
                                    append(if (selectedKind.fixedProtocol) defaultDshApiForProvider(selectedKind) else dshApi)
                                }
                            },
                            expanded = endpointExpanded,
                            onClick = { endpointExpanded = !endpointExpanded },
                        )

                        AnimatedVisibility(
                            endpointExpanded,
                            enter = fadeIn(tween(150)) + expandVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
                            exit = fadeOut(tween(120)) + shrinkVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (selectedKind == ProviderKind.CUSTOM) {
                                    Text(
                                        stringResource(R.string.st_custom_endpoint_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OutlinedTextField(
                                    value = baseUrl,
                                    onValueChange = { if (!selectedKind.fixedBaseUrl) onBaseUrl(it) },
                                    label = { Text(stringResource(R.string.provider_base_url)) },
                                    supportingText = if (selectedKind.fixedBaseUrl) ({ Text(stringResource(R.string.provider_fixed_by, stringResource(selectedKind.titleRes()))) }) else null,
                                    readOnly = selectedKind.fixedBaseUrl,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                )
                                if (selectedKind == ProviderKind.LLM_ROUTER) {
                                    OutlinedTextField(
                                        value = openRouterProviderOrder,
                                        onValueChange = onOpenRouterProviderOrder,
                                        label = { Text(stringResource(R.string.st_provider_order)) },
                                        placeholder = { Text("exacto, together") },
                                        supportingText = {
                                            Text(stringResource(R.string.st_provider_order_help))
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(stringResource(R.string.st_allow_provider_fallbacks), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text(
                                                stringResource(R.string.st_allow_provider_fallbacks_help),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Switch(
                                            checked = openRouterAllowFallbacks,
                                            onCheckedChange = onOpenRouterAllowFallbacks,
                                            enabled = openRouterProviderOrder.isNotBlank(),
                                        )
                                    }
                                }
                                if (state.agentKind == AgentKind.DEEPSEEK_HARNESS && selectedKind in DSH_PROTOCOL_PROVIDERS && !selectedKind.fixedProtocol) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(stringResource(R.string.provider_gateway_protocol), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.height(6.dp))
                                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                            Column {
                                                listOf("anthropic-messages", "openai-completions", "openai-responses").forEach { option ->
                                                    Row(
                                                        Modifier.fillMaxWidth().clickable { onDshApi(option) }.padding(horizontal = 14.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(option, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontFamily = ExpressiveMonoFontFamily)
                                                        AgentSelectionDot(dshApi == option)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                        // 3. AI Model Selection + Discovery
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = !isDiscovering, onClick = onDiscover),
                            ) {
                                Text(
                                    if (isDiscovering) stringResource(R.string.agent_discovering) else if (models.isEmpty()) stringResource(R.string.agent_discover_models) else stringResource(R.string.agent_models_count, models.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }

                        PremiumSummaryRow(
                            icon = Icons.Default.AutoAwesome,
                            title = stringResource(R.string.agent_ai_model),
                            subtitle = model.ifBlank { stringResource(R.string.agent_select_model) },
                            expanded = false,
                            onClick = onOpenModelSheet,
                        )
                    } else {
                        Text(
                            stringResource(R.string.st_claude_setup_token_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }

                    if (status != null) {
                        Column(modifier = Modifier.padding(start = 52.dp, end = 8.dp, bottom = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (statusOk) Icons.Default.Info else Icons.Default.Warning,
                                    null,
                                    tint = if (statusOk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (statusOk) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            statusProviderMessage?.let { providerMessage ->
                                Text(
                                    stringResource(R.string.st_provider_message, providerMessage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 22.dp, top = 4.dp),
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    // 4. Credentials / API Keys
                    PremiumSummaryRow(
                        icon = Icons.Default.Key,
                        title = stringResource(if (selectedKind == ProviderKind.CLAUDE) R.string.agent_subscription_token else R.string.agent_credentials),
                        subtitle = buildString {
                            append(activeKey?.name ?: if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.st_no_subscription_token_saved) else stringResource(R.string.st_no_api_key_saved))
                            if (activeKey != null) {
                                append(" · ")
                                append(stringResource(R.string.st_active))
                            }
                            activeKeyStatus?.let {
                                append(" · ")
                                append(when (it.successful) { true -> stringResource(R.string.agent_status_verified); false -> it.label; null -> stringResource(R.string.provider_checking) })
                            }
                        },
                        positive = activeKeyStatus?.successful == true,
                        error = activeKeyStatus?.successful == false,
                        expanded = keysExpanded,
                        onClick = { keysExpanded = !keysExpanded },
                    )

                    activeKeyStatus?.let { keyStatus ->
                        if (!keysExpanded) {
                            Text(
                                keyStatus.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = when (keyStatus.successful) {
                                    true -> PocketGreen
                                    false -> MaterialTheme.colorScheme.error
                                    null -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(start = 52.dp, end = 8.dp, bottom = 8.dp),
                            )
                            keyStatus.providerMessage?.let { providerMessage ->
                                Text(
                                    stringResource(R.string.st_provider_message, providerMessage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 52.dp, end = 8.dp, bottom = 8.dp),
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        keysExpanded,
                        enter = fadeIn(tween(150)) + expandVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
                        exit = fadeOut(tween(120)) + shrinkVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.st_saved_tokens_count, savedKeys.size) else stringResource(R.string.st_saved_keys_count, savedKeys.size),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    if (addKeyExpanded) stringResource(R.string.action_cancel) else stringResource(R.string.st_add_key_plus),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { addKeyExpanded = !addKeyExpanded }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            savedKeys.forEach { key ->
                                val keyStatus = keyConnectionStatuses[key.id]
                                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                    Column {
                                        Row(
                                            Modifier.fillMaxWidth().clickable { onActivateKey(key.id) }.padding(start = 14.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(key.name, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
                                                Text(
                                                    if (key.isActive) stringResource(R.string.st_active) else stringResource(R.string.st_tap_to_activate),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (key.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            AgentSelectionDot(key.isActive)
                                            IconButton(onClick = { onRemoveKey(key.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                                Icon(Icons.Default.DeleteSweep, stringResource(R.string.action_remove), Modifier.size(18.dp))
                                            }
                                        }
                                        keyStatus?.let {
                                            Row(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (it.successful == null) CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 1.6.dp)
                                                else Icon(if (it.successful) Icons.Default.CheckCircle else Icons.Default.Warning, null, tint = if (it.successful) PocketGreen else MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(7.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(it.message, style = MaterialTheme.typography.labelSmall, color = if (it.successful == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                                                    it.providerMessage?.let { providerMessage ->
                                                        Text(stringResource(R.string.st_provider_message, providerMessage), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(addKeyExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = newKeyName,
                                        onValueChange = { input ->
                                            if ((input.startsWith("sk-") || input.startsWith("ant-") || input.length > 30) && !input.contains(" ") && newApiKey.isBlank()) {
                                                onNewApiKey(input.trim())
                                                onNewKeyName(context.getString(R.string.st_key_default_name, context.getString(selectedKind.titleRes())))
                                            } else onNewKeyName(input)
                                        },
                                        label = { Text(if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.st_token_name) else stringResource(R.string.provider_key_name)) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    OutlinedTextField(
                                        value = newApiKey,
                                        onValueChange = onNewApiKey,
                                        label = { Text(if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.provider_claude_token) else stringResource(R.string.provider_api_key)) },
                                        singleLine = true,
                                        visualTransformation = if (newKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        trailingIcon = {
                                            IconButton(onClick = onToggleNewKey, modifier = Modifier.minimumInteractiveComponentSize()) {
                                                Icon(if (newKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, stringResource(R.string.st_toggle_visibility))
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    Button(
                                        onClick = { onAddKey(); addKeyExpanded = false },
                                        enabled = newKeyName.isNotBlank() && newApiKey.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = CircleShape,
                                    ) {
                                        Text(
                                            if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.st_save_token) else stringResource(R.string.st_save_api_key),
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = onValidate,
                        enabled = (apiKey.isNotBlank() || selectedKind == ProviderKind.CUSTOM) && !isDiscovering && !isValidating &&
                            (selectedKind == ProviderKind.CLAUDE || (baseUrl.isNotBlank() && model.isNotBlank())),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("agent_validate_button"),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                    ) {
                        if (isValidating) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(if (selectedKind == ProviderKind.CLAUDE) Icons.Default.Check else Icons.Default.Refresh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            when {
                                isValidating && selectedKind == ProviderKind.CLAUDE -> stringResource(R.string.st_saving_token)
                                isValidating -> stringResource(R.string.st_testing_connection)
                                selectedKind == ProviderKind.CLAUDE -> stringResource(R.string.st_save_subscription_token)
                                else -> stringResource(R.string.agent_test_connection)
                            },
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    if (selectedKind == ProviderKind.CLAUDE && savedKeys.isNotEmpty() && state.provider.kind == ProviderKind.CLAUDE) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onTest,
                            enabled = state.apiPingStatus != ApiPingStatus.PINGING && !isValidating,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                        ) {
                            if (state.apiPingStatus == ApiPingStatus.PINGING) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                            } else {
                                Icon(Icons.Default.Refresh, null, Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(if (state.apiPingStatus == ApiPingStatus.PINGING) R.string.st_testing_connection else R.string.agent_test_connection),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        state.apiPingMessage?.takeIf { state.apiPingStatus != ApiPingStatus.IDLE }?.let { message ->
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (state.apiPingStatus == ApiPingStatus.FAILED) Icons.Default.Warning else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else PocketGreen,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PremiumSummaryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    positive: Boolean = false,
    error: Boolean = false,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    error -> MaterialTheme.colorScheme.error
                    positive -> PocketGreen
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = if (expanded) stringResource(R.string.st_collapse) else stringResource(R.string.st_expand),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Compact Runtime Updates Card.
 */
@Composable
private fun AgentUpdateBlock(
    state: AppUiState,
    onCheck: () -> Unit,
    onUpdate: (AgentKind) -> Unit,
) {
    ExpressiveTonalCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.agent_runtime_updates),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        state.agentUpdateMessage ?: stringResource(R.string.agent_updates_current),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val canCheck = !state.agentUpdatesChecking && state.agentUpdating == null && state.agentInstalling == null
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(enabled = canCheck, onClick = onCheck),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (state.agentUpdatesChecking) {
                            CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 1.6.dp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.agent_check_updates),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            state.agentUpdates.forEach { (agent, update) ->
                val updating = state.agentUpdating == agent
                val downloaded = state.agentUpdateDownloadedBytes
                val total = state.agentUpdateTotalBytes
                val fraction = if (updating && downloaded != null && total != null && total > 0L) {
                    (downloaded.toFloat() / total).coerceIn(0f, 1f)
                } else state.agentUpdateProgress.coerceIn(0f, 1f)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(agent.localizedTitle(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "v${update.installedVersion} → v${update.latestVersion}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = ExpressiveMonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                                Text(
                                    stringResource(R.string.st_update_badge),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (updating) {
                            state.agentUpdateMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            if (state.agentUpdateIndeterminate) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(CircleShape))
                            } else {
                                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().clip(CircleShape))
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (downloaded != null || total != null) {
                                        buildString {
                                            append(formatAgentBytes(downloaded ?: 0L))
                                            total?.let { append(" / ${formatAgentBytes(it)}") }
                                        }
                                    } else {
                                        stringResource(R.string.st_processing_files)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = ExpressiveMonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    buildString {
                                        append("${(fraction * 100).toInt()}%")
                                        state.agentUpdateBytesPerSecond?.takeIf { it > 0L }?.let {
                                            append(" · ${formatAgentBytes(it)}/s")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = ExpressiveMonoFontFamily,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        } else {
                            Button(
                                onClick = { onUpdate(agent) },
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                                enabled = state.agentUpdating == null && state.agentInstalling == null,
                                shape = CircleShape,
                            ) {
                                Text(stringResource(R.string.st_update_agent, agent.localizedTitle()), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatAgentBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1_024L -> "%.1f KB".format(bytes / 1_024.0)
    else -> "$bytes B"
}

@Composable
private fun AgentSelectionDot(selected: Boolean) {
    Box(
        Modifier
            .size(22.dp)
            .border(
                if (selected) 2.dp else 1.5.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
    }
}

/** Provides popular default models for providers when discovery hasn't been run or is unavailable. */
private fun defaultModelsForProvider(kind: ProviderKind, context: android.content.Context): List<DiscoveredModel> = when (kind) {
    ProviderKind.DEEPSEEK -> listOf(
        DiscoveredModel("deepseek-v4-flash", "DeepSeek-V4 Flash"),
    )
    ProviderKind.OPENCODE_ZEN -> listOf(
        DiscoveredModel(ProviderKind.OPENCODE_ZEN.defaultModel, context.getString(R.string.md_model_opencode_default)),
    )
    ProviderKind.NVIDIA_NIM -> listOf(
        DiscoveredModel(ProviderKind.NVIDIA_NIM.defaultModel, "Qwen 2.5 Coder 32B"),
    )
    ProviderKind.ANTHROPIC -> listOf(
        DiscoveredModel("claude-3-7-sonnet-20250219", "Claude 3.7 Sonnet (Hybrid)"),
        DiscoveredModel("claude-3-5-sonnet-20241022", "Claude 3.5 Sonnet v2"),
        DiscoveredModel("claude-3-5-haiku-20241022", "Claude 3.5 Haiku"),
    )
    ProviderKind.LLM_ROUTER -> listOf(
        DiscoveredModel("deepseek/deepseek-r1", "DeepSeek R1 (via OpenRouter)"),
        DiscoveredModel("anthropic/claude-3.7-sonnet", "Claude 3.7 Sonnet"),
        DiscoveredModel("openai/gpt-4o", "GPT-4o"),
        DiscoveredModel("meta-llama/llama-3.3-70b-instruct", "Llama 3.3 70B"),
    )
    ProviderKind.KIMI -> listOf(
        DiscoveredModel("kimi-k2.6", "Kimi K2.6"),
        DiscoveredModel("moonshot-v1-8k", "Moonshot v1 8K"),
        DiscoveredModel("moonshot-v1-32k", "Moonshot v1 32K"),
    )
    else -> if (kind.defaultModel.isNotBlank()) listOf(
        DiscoveredModel(kind.defaultModel, context.getString(R.string.md_model_default, context.getString(kind.titleRes()), kind.defaultModel))
    ) else emptyList()
}
