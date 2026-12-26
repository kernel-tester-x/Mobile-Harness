package com.jarves.mh.ui

import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarves.mh.BuildConfig
import com.jarves.mh.R
import com.jarves.mh.data.ApiKeyInfo
import com.jarves.mh.model.AgentKind
import com.jarves.mh.model.DSH_PROTOCOL_PROVIDERS
import com.jarves.mh.model.DevStack
import com.jarves.mh.model.ProviderKind
import com.jarves.mh.model.ProviderProfile
import com.jarves.mh.model.providersForAgent
import com.jarves.mh.network.ConnectionValidation
import com.jarves.mh.network.DiscoveredModel
import com.jarves.mh.network.ModelDiscoveryResult
import com.jarves.mh.runtime.AntigravityAuthStatus
import com.jarves.mh.runtime.AppLogExporter
import com.jarves.mh.ui.glass.ArtefactGlassStyle
import com.jarves.mh.ui.glass.EasedTopScrim
import com.jarves.mh.ui.glass.Feel
import com.jarves.mh.ui.glass.GlassChip
import com.jarves.mh.ui.glass.GlassPill
import com.jarves.mh.ui.glass.GlassSettings
import com.jarves.mh.ui.glass.GlassStage
import com.jarves.mh.ui.glass.GlassToggle
import com.jarves.mh.ui.glass.MotionSettings
import com.jarves.mh.ui.glass.MotionStyle
import com.jarves.mh.ui.glass.Squircle
import com.jarves.mh.ui.glass.Wallpaper
import com.jarves.mh.ui.glass.rememberFeel
import com.jarves.mh.ui.theme.AppFont
import com.jarves.mh.ui.theme.AppLanguage
import com.jarves.mh.ui.theme.Candy
import com.jarves.mh.ui.theme.ClearAppearance
import com.jarves.mh.ui.theme.ClearType
import com.jarves.mh.ui.theme.clear
import com.jarves.mh.ui.theme.AppThemeMode
import com.jarves.mh.ui.theme.ExpressiveMonoFontFamily
import com.jarves.mh.ui.theme.PocketGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private enum class SettingsSection { APPEARANCE, LANGUAGE, TOOLS, RUNTIME, DIAGNOSTICS, BACKUP, UPDATE_CHANNEL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: AppUiState,
    onSaveProvider: (ProviderProfile, String) -> Unit,
    onDiscoverModels: suspend (ProviderProfile, String) -> ModelDiscoveryResult,
    onValidateProvider: suspend (ProviderProfile, String, List<DiscoveredModel>) -> ConnectionValidation,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetLanguage: (String) -> Unit = {},
    onPing: () -> Unit,
    onClearTerminal: () -> Unit,
    getSavedApiKey: (ProviderKind) -> String,
    getSavedApiKeys: (ProviderKind) -> List<ApiKeyInfo>,
    onAddApiKey: (ProviderKind, String, String) -> List<ApiKeyInfo>,
    onActivateApiKey: (ProviderKind, String) -> List<ApiKeyInfo>,
    onRemoveApiKey: (ProviderKind, String) -> List<ApiKeyInfo>,
    onInstallDevStack: (DevStack) -> Unit = {},
    onRemoveDevStack: (DevStack) -> Unit = {},
    onInstallAgent: (AgentKind) -> Unit = {},
    onCheckAgentUpdates: () -> Unit = {},
    onUpdateAgent: (AgentKind) -> Unit = {},
    onStartAntigravityLogin: () -> Unit = {},
    onSubmitAntigravityCode: (String) -> Unit = {},
    onLogoutAntigravity: () -> Unit = {},
    onRefreshAntigravityModels: () -> Unit = {},
    onSetAntigravityModel: (String) -> Unit = {},
    onSetAntigravityEffort: (String) -> Unit = {},
    initialDebugUpdateManifestUrl: String = "",
    onSetDebugUpdateManifestUrl: (String) -> Unit = {},
    onClearDebugUpdateManifestUrl: () -> Unit = {},
    onRefreshDiagnostics: () -> Unit = {},
    onStopInactiveProcesses: () -> Unit = {},
    onClearRuntimeCache: () -> Unit = {},
    showBackupDot: Boolean = false,
    onBackupOpened: () -> Unit = {},
    openBackup: Boolean = false,
) {
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf<SettingsSection?>(null) }
    LaunchedEffect(openBackup) {
        if (openBackup) {
            expanded = SettingsSection.BACKUP
            onBackupOpened()
        }
    }
    var terminalCleared by remember { mutableStateOf(false) }
    var showReliabilityHelp by rememberSaveable { mutableStateOf(false) }
    var stackPendingRemoval by remember { mutableStateOf<DevStack?>(null) }
    val bottomInset = LocalExpressiveBottomInset.current

    stackPendingRemoval?.let { stack ->
        AlertDialog(
            onDismissRequest = { stackPendingRemoval = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.tools_remove_dialog_title, stack.localizedLabel()), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.tools_remove_dialog_desc), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        stackPendingRemoval = null
                        onRemoveDevStack(stack)
                    },
                ) { Text(stringResource(R.string.action_remove), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { stackPendingRemoval = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    fun toggle(section: SettingsSection) {
        expanded = if (expanded == section) null else section
    }

    Box(Modifier.fillMaxSize()) {
        EasedTopScrim(modifier = Modifier.align(Alignment.TopCenter))
        Scaffold(
            containerColor = Color.Transparent,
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
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                stringResource(R.string.settings_title),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                stringResource(R.string.settings_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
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
                    start = 20.dp,
                    top = 8.dp,
                    end = 20.dp,
                    bottom = bottomInset + 20.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    val activeGlassName = ArtefactGlassStyle.Presets.indexOf(GlassSettings.style)
                        .let { idx -> ArtefactGlassStyle.PresetNames.getOrElse(idx) { "Crystal" } }
                    val appearanceSummary = if (ClearAppearance.clean) {
                        "Clean · ${state.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }}"
                    } else {
                        "Liquid Glass · $activeGlassName · ${GlassSettings.wallpaper.name}"
                    }
                    SettingsAccordion(
                        title = stringResource(R.string.settings_appearance),
                        subtitle = appearanceSummary,
                        icon = Icons.Default.Tune,
                        expanded = expanded == SettingsSection.APPEARANCE,
                        onClick = { toggle(SettingsSection.APPEARANCE) },
                    ) {
                        ArtefactAppearanceStudio(
                            themeMode = state.themeMode,
                            onSetThemeMode = onSetThemeMode,
                        )
                    }
                }

                item {
                    SettingsAccordion(
                        title = stringResource(R.string.backup_title),
                        subtitle = stringResource(R.string.backup_subtitle),
                        icon = Icons.Default.Backup,
                        expanded = expanded == SettingsSection.BACKUP,
                        onClick = {
                            toggle(SettingsSection.BACKUP)
                            onBackupOpened()
                        },
                        showDot = showBackupDot,
                    ) {
                        BackupRestoreSection(
                            busy = state.isRunning || state.projectTerminalRunning || state.androidBuildRunning ||
                                state.projectExportRunning || state.agentInstalling != null || state.devStackInstalling != null,
                        )
                        Spacer(Modifier.height(6.dp))
                        LocalToolsSettingsCard()
                    }
                }

                item {
                    SettingsAccordion(
                        title = stringResource(R.string.diagnostics_title),
                        subtitle = stringResource(R.string.diagnostics_subtitle),
                        icon = Icons.Default.Memory,
                        expanded = expanded == SettingsSection.DIAGNOSTICS,
                        onClick = {
                            val opening = expanded != SettingsSection.DIAGNOSTICS
                            toggle(SettingsSection.DIAGNOSTICS)
                            if (opening) onRefreshDiagnostics()
                        },
                    ) {
                        DeveloperDiagnosticsContent(
                            state = state,
                            onRefresh = onRefreshDiagnostics,
                            onStopInactiveProcesses = onStopInactiveProcesses,
                            onClearRuntimeCache = onClearRuntimeCache,
                        )
                    }
                }

                item {
                    val currentLang = AppLanguage.fromCode(state.languageCode)
                    val langSubtitle = if (currentLang == AppLanguage.SYSTEM) {
                        stringResource(R.string.language_system_default)
                    } else {
                        "${currentLang.displayName} (${currentLang.nativeName})"
                    }
                    SettingsAccordion(
                        title = stringResource(R.string.settings_language),
                        subtitle = langSubtitle,
                        icon = Icons.Default.Language,
                        expanded = expanded == SettingsSection.LANGUAGE,
                        onClick = { toggle(SettingsSection.LANGUAGE) },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AppLanguage.entries.forEachIndexed { index, lang ->
                                val isSelected = (state.languageCode == lang.code) ||
                                    (state.languageCode.isBlank() && lang == AppLanguage.SYSTEM)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSetLanguage(lang.code) }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (lang == AppLanguage.SYSTEM) {
                                                stringResource(R.string.language_system_default)
                                            } else {
                                                lang.nativeName
                                            },
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        if (lang != AppLanguage.SYSTEM) {
                                            Text(
                                                text = lang.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    SelectionDot(isSelected)
                                }
                                if (index != AppLanguage.entries.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                }
                            }
                        }
                    }
                }

                item {
                    val installedCount = state.installedDevStacks.count { it != DevStack.WEB }
                    SettingsAccordion(
                        title = stringResource(R.string.settings_tools),
                        subtitle = stringResource(R.string.tools_subtitle, installedCount),
                        icon = Icons.Default.Code,
                        expanded = expanded == SettingsSection.TOOLS,
                        onClick = { toggle(SettingsSection.TOOLS) },
                    ) {
                        Text(stringResource(R.string.st_tools_included_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        DevStack.entries.forEachIndexed { index, stack ->
                            val installed = stack in state.installedDevStacks
                            val installing = state.devStackInstalling == stack
                            val removing = installing && state.devStackRemoving
                            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(stack.localizedLabel(), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        stack.localizedInstallsSummary(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                when {
                                    removing -> Text(stringResource(R.string.tools_removing), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    installing -> Text("${(state.devStackProgress * 100).toInt()}%", color = MaterialTheme.colorScheme.primary, fontFamily = ExpressiveMonoFontFamily, fontWeight = FontWeight.Bold)
                                    installed && stack == DevStack.WEB -> ExpressiveStatusPill(label = stringResource(R.string.tools_included), dotColor = PocketGreen)
                                    installed -> TextButton(
                                        onClick = { stackPendingRemoval = stack },
                                        enabled = state.devStackInstalling == null,
                                    ) { Text(stringResource(R.string.action_remove), color = MaterialTheme.colorScheme.error) }
                                    else -> OutlinedButton(
                                        onClick = { onInstallDevStack(stack) },
                                        enabled = state.devStackInstalling == null,
                                        shape = CircleShape,
                                    ) { Text(stringResource(R.string.action_add)) }
                                }
                            }
                            if (installing) {
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { state.devStackProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                )
                                Spacer(Modifier.height(8.dp))
                                state.devStackBytes?.let { (downloaded, total) ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(
                                                    stringResource(R.string.st_transfer_progress, formatTransferMb(downloaded), formatTransferMb(total)),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = ExpressiveMonoFontFamily,
                                                )
                                                state.devStackBytesPerSecond?.takeIf { it > 0L }?.let { speed ->
                                                    Text(
                                                        stringResource(R.string.st_transfer_speed_eta, formatTransferSpeed(speed), formatTransferEta(downloaded, total, speed)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontFamily = ExpressiveMonoFontFamily,
                                                    )
                                                }
                                            }
                                            Text(
                                                state.devStackMessage ?: stringResource(R.string.st_downloading),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                } ?: Text(
                                    state.devStackMessage ?: stringResource(R.string.st_processing),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (index != DevStack.entries.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                }

                item {
                    SettingsAccordion(
                        title = stringResource(R.string.settings_runtime),
                        subtitle = "Ubuntu 20.04 PRoot · ARM64",
                        icon = Icons.Default.Terminal,
                        expanded = expanded == SettingsSection.RUNTIME,
                        onClick = { toggle(SettingsSection.RUNTIME) },
                    ) {
                        RuntimeInfoRow(stringResource(R.string.runtime_architecture), "ARM64 (aarch64)", monospaceValue = true)
                        RuntimeInfoRow(stringResource(R.string.runtime_environment), "Ubuntu 20.04 PRoot")
                        RuntimeInfoRow(
                            stringResource(R.string.runtime_active_agent),
                            state.agentKind.localizedTitle() + if (state.installedAgentVersions.containsKey(state.agentKind)) "" else " · " + stringResource(R.string.st_not_installed),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        Text(
                            stringResource(R.string.runtime_installed_agents),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (state.installedAgentVersions.isEmpty()) {
                            RuntimeInfoRow(stringResource(R.string.st_status), stringResource(R.string.st_no_verified_agent))
                        } else {
                            AgentKind.entries.forEach { agent ->
                                state.installedAgentVersions[agent]?.let { version ->
                                    RuntimeInfoRow(agent.localizedTitle(), "v$version", monospaceValue = true)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { onClearTerminal(); terminalCleared = true },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Default.DeleteSweep, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(if (terminalCleared) stringResource(R.string.runtime_history_cleared) else stringResource(R.string.runtime_clear_history))
                        }
                        OutlinedButton(
                            onClick = { showReliabilityHelp = !showReliabilityHelp },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(stringResource(R.string.runtime_advanced_reliability))
                        }
                        AnimatedVisibility(showReliabilityHelp) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    stringResource(R.string.st_reliability_help),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
                                            .onFailure { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) { Text(stringResource(R.string.st_open_developer_options)) }
                            }
                        }
                    }
                }

                if (BuildConfig.DEBUG) {
                    item {
                        DebugUpdateChannelSection(
                            initialUrl = initialDebugUpdateManifestUrl,
                            onSave = onSetDebugUpdateManifestUrl,
                            onClear = onClearDebugUpdateManifestUrl,
                        )
                    }
                }

                item {
                    ExpressiveTonalCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        cornerRadius = 24.dp,
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.Settings, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    Text(stringResource(R.string.settings_app_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                    Text(
                                        "v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = ExpressiveMonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_POLICY_URL)),
                                            )
                                        }
                                    }
                                    .padding(vertical = 6.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Default.PrivacyTip,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.settings_privacy), fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        stringResource(R.string.settings_privacy_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = stringResource(R.string.settings_privacy),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun DeveloperDiagnosticsContent(
    state: AppUiState,
    onRefresh: () -> Unit,
    onStopInactiveProcesses: () -> Unit,
    onClearRuntimeCache: () -> Unit,
) {
    val diagnostics = state.diagnostics
    val busy = state.isRunning || state.projectTerminalRunning || state.androidBuildRunning
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onRefresh, enabled = !diagnostics.loading) {
            if (diagnostics.loading) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.Refresh, null, Modifier.size(17.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.diagnostics_refresh))
        }
    }
    DiagnosticsCard(stringResource(R.string.diagnostics_memory)) {
        RuntimeInfoRow(stringResource(R.string.diagnostics_app_memory), formatDiagnosticBytes(diagnostics.appPssBytes), monospaceValue = true)
        RuntimeInfoRow(
            stringResource(R.string.diagnostics_java_heap),
            "${formatDiagnosticBytes(diagnostics.javaHeapBytes)} / ${formatDiagnosticBytes(diagnostics.javaHeapMaxBytes)}",
            monospaceValue = true,
        )
    }
    DiagnosticsCard(stringResource(R.string.diagnostics_processes)) {
        Text(
            if (diagnostics.activeProcesses.isEmpty()) stringResource(R.string.diagnostics_no_processes)
            else diagnostics.activeProcesses.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = ExpressiveMonoFontFamily,
            color = if (diagnostics.activeProcesses.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onStopInactiveProcesses, shape = CircleShape, modifier = Modifier.fillMaxWidth().height(46.dp)) {
            Text(stringResource(R.string.diagnostics_stop_inactive))
        }
    }
    DiagnosticsCard(stringResource(R.string.diagnostics_buffers)) {
        RuntimeInfoRow(stringResource(R.string.diagnostics_messages), diagnostics.messageCount.toString(), monospaceValue = true)
        RuntimeInfoRow(stringResource(R.string.diagnostics_live_activity), diagnostics.liveActivityCount.toString(), monospaceValue = true)
        RuntimeInfoRow(stringResource(R.string.diagnostics_terminal_buffer), formatDiagnosticBytes(diagnostics.terminalBufferBytes), monospaceValue = true)
        RuntimeInfoRow(stringResource(R.string.diagnostics_build_log), formatDiagnosticBytes(diagnostics.buildLogBytes), monospaceValue = true)
        RuntimeInfoRow(stringResource(R.string.diagnostics_logcat_lines), diagnostics.logcatLines.toString(), monospaceValue = true)
        RuntimeInfoRow(stringResource(R.string.diagnostics_file_entries), diagnostics.fileEntries.toString(), monospaceValue = true)
    }
    DiagnosticsCard(stringResource(R.string.diagnostics_runtime_cache)) {
        RuntimeInfoRow(stringResource(R.string.diagnostics_cached_output), formatDiagnosticBytes(diagnostics.runtimeCacheBytes), monospaceValue = true)
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onClearRuntimeCache,
            enabled = !busy,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().height(46.dp),
        ) {
            Icon(Icons.Default.DeleteSweep, null, Modifier.size(17.dp))
            Spacer(Modifier.width(7.dp))
            Text(stringResource(R.string.diagnostics_clear_cache))
        }
        if (busy) {
            Text(
                stringResource(R.string.diagnostics_cache_disabled),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    DiagnosticsCard(stringResource(R.string.diagnostics_recent_exit)) {
        Text(
            diagnostics.recentExit ?: stringResource(R.string.diagnostics_no_recent_exit),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = ExpressiveMonoFontFamily,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DiagnosticsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

private fun formatDiagnosticBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1_024L -> "%.1f KB".format(bytes / 1_024.0)
    else -> "$bytes B"
}

private fun formatTransferMb(bytes: Long): String = "%.1f MB".format(bytes.coerceAtLeast(0L) / 1_048_576.0)

private fun formatTransferSpeed(bytesPerSecond: Long): String = when {
    bytesPerSecond >= 1_048_576L -> "%.1f MB/s".format(bytesPerSecond / 1_048_576.0)
    else -> "%.0f KB/s".format(bytesPerSecond / 1_024.0)
}

private fun formatTransferEta(downloaded: Long, total: Long, bytesPerSecond: Long): String {
    val seconds = ((total - downloaded).coerceAtLeast(0L) / bytesPerSecond.coerceAtLeast(1L)).coerceAtLeast(1L)
    return if (seconds >= 60L) "${seconds / 60}m ${seconds % 60}s" else "${seconds}s"
}

@Composable
private fun SettingsAccordion(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onClick: () -> Unit,
    showDot: Boolean = false,
    content: @Composable () -> Unit,
) {
    val feel = rememberFeel()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = Squircle(28.dp),
        color = clear.desk,
        border = BorderStroke(1.dp, clear.line),
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable {
                        feel(Feel.Tick)
                        onClick()
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                        if (showDot) {
                            Spacer(Modifier.width(6.dp))
                            Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.error, CircleShape))
                        }
                    }
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    if (expanded) stringResource(R.string.st_collapse) else stringResource(R.string.st_expand),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(150)) + expandVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
                exit = fadeOut(tween(120)) + shrinkVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
            ) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
                }
            }
        }
    }
}

@Composable
private fun SelectionDot(selected: Boolean) {
    Box(
        Modifier
            .size(20.dp)
            .border(
                if (selected) 2.dp else 1.5.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
    }
}

@Composable
private fun ModernThemeChoice(title: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "themeBg",
    )
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("theme_choice_${title.lowercase()}"),
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        ),
    ) {
        Column(Modifier.padding(vertical = 14.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                icon,
                title,
                Modifier.size(22.dp),
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun RuntimeInfoRow(label: String, value: String, monospaceValue: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text(
            value,
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (monospaceValue) ExpressiveMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
        )
    }
}

@Composable
private fun DebugUpdateChannelSection(
    initialUrl: String,
    onSave: (String) -> Unit,
    onClear: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var url by rememberSaveable(initialUrl) { mutableStateOf(initialUrl) }
    val isOverridden = initialUrl.isNotBlank()
    SettingsAccordion(
        title = stringResource(R.string.st_update_channel),
        subtitle = if (isOverridden) stringResource(R.string.st_update_channel_overridden) else stringResource(R.string.st_update_channel_default),
        icon = Icons.Default.Tune,
        expanded = expanded,
        onClick = { expanded = !expanded },
    ) {
        Text(
            stringResource(R.string.st_update_channel_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text(stringResource(R.string.st_manifest_url)) },
            placeholder = { Text("https://your-tunnel.example/mobile-harness-update.json") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { onSave(url) },
                enabled = url.startsWith("https://"),
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(46.dp),
            ) {
                Text(if (isOverridden) stringResource(R.string.st_replace) else stringResource(R.string.st_use_and_check))
            }
            OutlinedButton(
                onClick = onClear,
                enabled = isOverridden,
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(46.dp),
            ) {
                Text(stringResource(R.string.st_reset))
            }
        }
        if (isOverridden) {
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.st_current_url, initialUrl),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = ExpressiveMonoFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LocalToolsSettingsCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf("") }
    val toolsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            msg = "Restoring Developer Tools..."
            msg = withContext(Dispatchers.IO) {
                runCatching {
                    val rootfs = File(context.filesDir, "runtime/ubuntu").apply { mkdirs() }
                    val tmp = File(context.cacheDir, "tools-import.tar.gz")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        tmp.outputStream().use { out -> input.copyTo(out, 1024 * 1024) }
                    }
                    val proc = ProcessBuilder("tar", "-xzf", tmp.absolutePath, "-C", rootfs.absolutePath).redirectErrorStream(true).start()
                    val code = proc.waitFor()
                    tmp.delete()
                    if (code == 0) "Developer Tools restored!" else "Restore failed (exit $code)"
                }.getOrElse { "Restore failed: ${it.message}" }
            }
        }
    }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Local Engine & Tools Backup", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
            Text("Test offline engine, export diagnostics, or back up PRoot packages.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val engine = com.jarves.mh.runtime.LocalLlmService.syncWithHealth(context)
                            msg = when (engine.phase) {
                                com.jarves.mh.runtime.LocalEnginePhase.READY ->
                                    "Ready: ${engine.modelName} (${engine.ramRssMb} MB RAM)"
                                com.jarves.mh.runtime.LocalEnginePhase.STARTING,
                                com.jarves.mh.runtime.LocalEnginePhase.LOADING ->
                                    "Loading ${engine.modelName} (${engine.loadDurationSeconds}s)…"
                                com.jarves.mh.runtime.LocalEnginePhase.ERROR ->
                                    "Engine error: ${engine.errorMessage ?: "stopped"}"
                                else -> "Offline AI engine is idle."
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(46.dp),
                ) { Text("Test Engine", style = MaterialTheme.typography.labelMedium) }
                Button(
                    onClick = { msg = AppLogExporter.export(context) },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(46.dp),
                ) { Text("Export Log", style = MaterialTheme.typography.labelMedium) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            msg = "Backing up tools..."
                            msg = withContext(Dispatchers.IO) {
                                runCatching {
                                    val rootfs = File(context.filesDir, "runtime/ubuntu")
                                    val outDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "MobileHarnessBackups").apply { mkdirs() }
                                    val outFile = File(outDir, "mh-tools-backup.tar.gz")
                                    val proc = ProcessBuilder("tar", "-czf", outFile.absolutePath, "-C", rootfs.absolutePath, ".").redirectErrorStream(true).start()
                                    val code = proc.waitFor()
                                    if (code == 0) "Saved to Download/MobileHarnessBackups/mh-tools-backup.tar.gz" else "Backup failed (exit $code)"
                                }.getOrElse { "Backup failed: ${it.message}" }
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(46.dp),
                ) { Text("Backup Tools", style = MaterialTheme.typography.labelMedium) }
                OutlinedButton(
                    onClick = { toolsPicker.launch(arrayOf("*/*")) },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(46.dp),
                ) { Text("Import Tools", style = MaterialTheme.typography.labelMedium) }
            }
            if (msg.isNotEmpty()) {
                Text(msg, style = MaterialTheme.typography.labelSmall, fontFamily = ExpressiveMonoFontFamily, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtefactAppearanceStudio(
    themeMode: AppThemeMode,
    onSetThemeMode: (AppThemeMode) -> Unit,
) {
    val context = LocalContext.current
    val feel = rememberFeel()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Live interactive Liquid Glass preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(Squircle(20.dp))
                .border(1.dp, clear.line, Squircle(20.dp)),
        ) {
            GlassStage(
                wallpaper = GlassSettings.wallpaper,
                content = {
                    Box(Modifier.fillMaxSize())
                },
                chrome = {
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LiquidGlassSurface(
                            shape = Squircle(18.dp),
                            highlightBorder = true,
                        ) {
                            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    text = "Artefact Glass",
                                    style = ClearType.BodyStrong,
                                    color = clear.ink,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Text(
                                    text = if (ClearAppearance.clean) "Clean mode" else "Live refraction",
                                    style = ClearType.Caption,
                                    color = clear.inkSoft,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        GlassPill(
                            label = "Pulse",
                            tint = Candy.Sky,
                            onClick = { feel(Feel.Bloom) },
                        )
                    }
                },
            )
        }

        // Theme mode
        StudioSectionLabel("Theme")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModernThemeChoice(stringResource(R.string.theme_dark), Icons.Default.DarkMode, themeMode == AppThemeMode.DARK, { feel(Feel.Tick); onSetThemeMode(AppThemeMode.DARK) }, Modifier.weight(1f))
            ModernThemeChoice(stringResource(R.string.theme_light), Icons.Default.LightMode, themeMode == AppThemeMode.LIGHT, { feel(Feel.Tick); onSetThemeMode(AppThemeMode.LIGHT) }, Modifier.weight(1f))
            ModernThemeChoice(stringResource(R.string.theme_system), Icons.Default.PhoneAndroid, themeMode == AppThemeMode.SYSTEM, { feel(Feel.Tick); onSetThemeMode(AppThemeMode.SYSTEM) }, Modifier.weight(1f))
        }

        // Surface Mode (Liquid Glass vs Clean)
        StudioSectionLabel("Surface")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassChip(
                label = "Liquid Glass",
                selected = !ClearAppearance.clean,
                onClick = { ClearAppearance.update(context, false) },
            )
            GlassChip(
                label = "Clean",
                selected = ClearAppearance.clean,
                onClick = { ClearAppearance.update(context, true) },
            )
        }

        // Glass Look preset
        if (!ClearAppearance.clean) {
            StudioSectionLabel("Glass Look")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ArtefactGlassStyle.Presets.forEachIndexed { index, preset ->
                    val name = ArtefactGlassStyle.PresetNames.getOrElse(index) { "Preset" }
                    GlassChip(
                        label = name,
                        selected = GlassSettings.style == preset,
                        onClick = { GlassSettings.update(context, preset) },
                    )
                }
            }

            // Ambient Wallpaper
            StudioSectionLabel("Backdrop")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Wallpaper.entries.forEach { wp ->
                    GlassChip(
                        label = wp.name,
                        selected = GlassSettings.wallpaper == wp,
                        onClick = { GlassSettings.updateWallpaper(context, wp) },
                    )
                }
            }
        }

        // Motion Springs
        StudioSectionLabel("Motion Springs")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val motionOptions = listOf(
                "Calm" to MotionStyle.Calm,
                "Normal" to MotionStyle.Normal,
                "Bouncy" to MotionStyle.Bouncy,
                "Jelly" to MotionStyle.Jelly,
            )
            motionOptions.forEach { (label, style) ->
                GlassChip(
                    label = label,
                    selected = MotionSettings.style == style,
                    onClick = { MotionSettings.update(context, style) },
                )
            }
        }

        // Typography
        StudioSectionLabel("Typography")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassChip(
                label = "Outfit Studio",
                selected = !AppFont.system,
                onClick = { AppFont.update(context, false) },
            )
            GlassChip(
                label = "System",
                selected = AppFont.system,
                onClick = { AppFont.update(context, true) },
            )
        }

        // Tactile Haptics
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Tactile Haptics",
                    style = ClearType.BodyStrong,
                    color = clear.ink,
                )
                Text(
                    text = "Crisp studio feedback on glass controls",
                    style = ClearType.Caption,
                    color = clear.inkSoft,
                )
            }
            GlassToggle(
                checked = GlassSettings.haptics,
                onCheckedChange = { GlassSettings.updateHaptics(context, it) },
            )
        }
    }
}

@Composable
private fun StudioSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = ClearType.Caption,
        color = clear.inkFaint,
        letterSpacing = 0.8.sp,
    )
}
