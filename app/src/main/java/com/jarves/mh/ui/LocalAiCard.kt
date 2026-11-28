package com.jarves.mh.ui

import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarves.mh.model.ProviderKind
import com.jarves.mh.model.ProviderProfile
import com.jarves.mh.runtime.LocalEnginePhase
import com.jarves.mh.runtime.LocalLlmEngineState
import com.jarves.mh.runtime.LocalLlmService
import com.jarves.mh.runtime.LocalModelManager
import com.jarves.mh.runtime.LocalModelPreset
import com.jarves.mh.ui.theme.ExpressiveMonoFontFamily
import com.jarves.mh.ui.theme.PocketGreen
import com.jarves.mh.ui.theme.PocketOrange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

private val cardShape = RoundedCornerShape(28.dp)
private val pillShape = CircleShape

data class BgDownloadState(
    val activeId: String? = null,
    val progressPct: Int = 0,
    val statusMsg: String = "",
)

object LocalBgDownloader {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private val _state = MutableStateFlow(BgDownloadState())
    val state = _state.asStateFlow()

    fun cancel() {
        job?.cancel()
        job = null
        _state.value = BgDownloadState(statusMsg = "Download cancelled")
    }

    fun start(context: Context, url: String, filename: String, id: String, onReady: (File) -> Unit) {
        job?.cancel()
        job = scope.launch {
            val dir = LocalModelManager.modelsDir(context)
            val part = File(dir, "$filename.part")
            val finalFile = File(dir, filename)
            val urls = listOf(url, url.replace("https://huggingface.co/", "https://hf-mirror.com/"))
            var ok = false
            for (u in urls) {
                if (!isActive) break
                try {
                    val existing = if (part.exists()) part.length() else 0L
                    val conn = (URL(u).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15000
                        readTimeout = 30000
                        if (existing > 0) setRequestProperty("Range", "bytes=$existing-")
                    }
                    val code = conn.responseCode
                    val append = code == 206
                    val total = if (append) existing + conn.contentLengthLong else conn.contentLengthLong
                    var downloaded = if (append) existing else 0L
                    conn.inputStream.use { input ->
                        FileOutputStream(part, append).use { out ->
                            val buf = ByteArray(1024 * 1024)
                            var lastUi = 0L
                            while (isActive) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                out.write(buf, 0, n)
                                downloaded += n
                                val now = System.currentTimeMillis()
                                if (now - lastUi > 350) {
                                    lastUi = now
                                    val pct = if (total > 0) ((downloaded * 100) / total).toInt().coerceIn(0, 99) else 0
                                    _state.value = BgDownloadState(id, pct, "${downloaded / (1024 * 1024)} MB")
                                }
                            }
                        }
                    }
                    if (isActive && part.exists() && part.length() > 0L) {
                        if (finalFile.exists()) finalFile.delete()
                        part.renameTo(finalFile)
                        MediaScannerConnection.scanFile(context, arrayOf(finalFile.absolutePath), null, null)
                        ok = true
                        break
                    }
                } catch (_: Exception) {
                }
            }
            if (ok) {
                _state.value = BgDownloadState(null, 100, "Saved to Downloads")
                withContext(Dispatchers.Main) { onReady(finalFile) }
            } else if (isActive) {
                _state.value = BgDownloadState(null, 0, "Download failed; tap to retry")
            }
        }
    }
}

private fun detectQuant(name: String): String {
    val m = Regex("(I?Q\\d+_[A-Z0-9_]+|F16|BF16)", RegexOption.IGNORE_CASE).find(name)
    return m?.value?.uppercase() ?: "GGUF"
}

private fun ramFitLabel(bytes: Long, ramGb: Double): String {
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    val needed = gb * 1.35 + 1.2
    return if (ramGb >= needed + 0.8) "Fits RAM" else if (ramGb >= needed - 0.5) "Tight Fit" else "Heavy"
}

/**
 * Imports a GGUF model safely using a `.part` staging file and `0 B` guard so
 * failed or empty SAF reads never overwrite or leave corrupt 0-byte `.gguf` files.
 */
private suspend fun importGgufWithGuard(context: Context, uri: Uri): File = withContext(Dispatchers.IO) {
    var name = "imported-model.gguf"
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && c.moveToFirst()) {
            name = c.getString(idx)?.takeIf { it.isNotBlank() } ?: name
        }
    }
    val safeName = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    val dir = LocalModelManager.modelsDir(context)
    val part = File(dir, "$safeName.part")
    val dst = File(dir, safeName)
    try {
        val input = context.contentResolver.openInputStream(uri) ?: error("Could not read selected file")
        var totalBytes = 0L
        input.use { src ->
            FileOutputStream(part, false).buffered(1024 * 1024).use { out ->
                val buf = ByteArray(1024 * 1024)
                while (true) {
                    val read = src.read(buf)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    totalBytes += read
                }
            }
        }
        check(totalBytes > 0L && part.length() > 0L) { "Selected file is 0 B or empty" }
        if (dst.exists()) dst.delete()
        check(part.renameTo(dst)) { "Failed to finalize imported model" }
        MediaScannerConnection.scanFile(context, arrayOf(dst.absolutePath), null, null)
        dst
    } catch (t: Throwable) {
        part.delete()
        throw t
    }
}

private fun applyLocalModel(
    context: Context,
    provider: ProviderProfile,
    onSaveProvider: (ProviderProfile, String) -> Unit,
    scope: CoroutineScope,
    file: File,
    onStatus: (String) -> Unit,
) {
    onSaveProvider(
        provider.copy(
            kind = ProviderKind.LOCAL_AI,
            baseUrl = "http://127.0.0.1:8080/v1",
            model = file.absolutePath,
            dshApi = "openai-completions",
        ),
        "local-offline",
    )
    scope.launch { onStatus(LocalModelManager.tryAutoStartServer(context, file)) }
}

@Composable
internal fun localEngineStatusTokens(engineState: LocalLlmEngineState): Triple<String, Color, Boolean> {
    return when (engineState.phase) {
        LocalEnginePhase.READY -> Triple("Ready", PocketGreen, false)
        LocalEnginePhase.STARTING -> Triple("Starting", MaterialTheme.colorScheme.primary, true)
        LocalEnginePhase.LOADING -> Triple("Loading", MaterialTheme.colorScheme.primary, true)
        LocalEnginePhase.STOPPING -> Triple("Stopping", PocketOrange, true)
        LocalEnginePhase.ERROR -> Triple("Error", MaterialTheme.colorScheme.error, false)
        LocalEnginePhase.IDLE -> Triple("Idle", MaterialTheme.colorScheme.onSurfaceVariant, false)
    }
}

@Composable
fun LocalAiCard(
    context: Context,
    provider: ProviderProfile,
    onSaveProvider: (ProviderProfile, String) -> Unit,
    scope: CoroutineScope,
) {
    val dlState by LocalBgDownloader.state.collectAsState()
    val engineState by LocalLlmService.engineState.collectAsStateWithLifecycle()
    val resumeTick = rememberOnResumeTick()

    var filter by rememberSaveable { mutableStateOf("All") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var hfResults by remember { mutableStateOf<List<LocalModelPreset>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }
    var localStatusMsg by remember { mutableStateOf("") }
    var filesTick by remember { mutableIntStateOf(0) }
    var pendingDeleteFile by remember { mutableStateOf<File?>(null) }
    var showDiscovery by rememberSaveable { mutableStateOf(true) }
    var loadElapsedSeconds by remember { mutableIntStateOf(0) }
    val clipboard = LocalClipboardManager.current

    val allFilesGranted = remember(resumeTick, filesTick) {
        Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()
    }
    val ramGb = remember { LocalModelManager.getTotalRamGb(context) }
    val freeGb = remember(filesTick, resumeTick) { LocalModelManager.getFreeStorageGb(context) }
    val downloadedFiles = remember(filesTick, resumeTick, dlState.activeId, dlState.progressPct) {
        LocalModelManager.listDownloadedModels(context).filter { it.length() > 0L && !it.name.endsWith(".part") }
    }

    // Reconcile state cleanly on enter & when returning to the app
    LaunchedEffect(resumeTick, filesTick) {
        LocalLlmService.syncWithHealth(context)
    }

    // Live elapsed timer during model load
    LaunchedEffect(engineState.phase, engineState.startedAtMillis) {
        if (engineState.isStartingOrLoading && engineState.startedAtMillis > 0L) {
            while (true) {
                loadElapsedSeconds = ((System.currentTimeMillis() - engineState.startedAtMillis) / 1000L).toInt().coerceAtLeast(0)
                delay(1000)
            }
        } else {
            loadElapsedSeconds = engineState.loadDurationSeconds
        }
    }

    val serverReady = engineState.phase == LocalEnginePhase.READY
    val serverBusyLoading = engineState.isStartingOrLoading
    val serverStopping = engineState.phase == LocalEnginePhase.STOPPING
    val (statusLabel, statusDotColor, statusPulse) = localEngineStatusTokens(engineState)
    val heroAccent by animateColorAsState(statusDotColor, animationSpec = tween(220), label = "localHeroAccent")

    val storageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        filesTick++
        scope.launch { LocalLlmService.syncWithHealth(context) }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            localStatusMsg = "Importing AI model to Downloads..."
            val importedRes = runCatching { importGgufWithGuard(context, uri) }
            filesTick++
            importedRes.onSuccess { dst ->
                applyLocalModel(context, provider, onSaveProvider, scope, dst) { localStatusMsg = it }
            }.onFailure {
                localStatusMsg = "Import failed: ${it.message}"
            }
        }
    }

    val allModels = remember(hfResults, filter, downloadedFiles) {
        val base = if (hfResults.isNotEmpty()) hfResults else LocalModelManager.presets
        base.filter { m ->
            when (filter) {
                "Downloaded" -> downloadedFiles.any { it.name.equals(m.filename, true) }
                "Censored" -> !m.uncensored
                "Uncensored" -> m.uncensored
                "Fast 4-6GB" -> m.sizeGb <= 4.0
                else -> true
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // ── 1. Top Engine Hero & Model & Access Summary ──
        ExpressiveHeroCard(
            accent = if (engineState.phase == LocalEnginePhase.IDLE) MaterialTheme.colorScheme.primary else heroAccent,
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .animateContentSize(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = when (engineState.phase) {
                            LocalEnginePhase.READY -> PocketGreen.copy(alpha = 0.16f)
                            LocalEnginePhase.ERROR -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (serverBusyLoading || serverStopping) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.4.dp,
                                    color = statusDotColor,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Memory,
                                    contentDescription = null,
                                    tint = when (engineState.phase) {
                                        LocalEnginePhase.READY -> PocketGreen
                                        LocalEnginePhase.ERROR -> MaterialTheme.colorScheme.onErrorContainer
                                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Model & access",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val sub = when (engineState.phase) {
                            LocalEnginePhase.READY -> {
                                val ramPart = if (engineState.ramRssMb > 0) " · ${engineState.ramRssMb} MB RAM" else ""
                                "${engineState.modelName.ifBlank { "Offline AI active" }}$ramPart"
                            }
                            LocalEnginePhase.STARTING -> "Starting ${engineState.modelName} · ${loadElapsedSeconds}s"
                            LocalEnginePhase.LOADING -> {
                                val ramPart = if (engineState.ramRssMb > 0) " · ${engineState.ramRssMb} MB" else ""
                                "Loading ${engineState.modelName} · ${loadElapsedSeconds}s$ramPart"
                            }
                            LocalEnginePhase.STOPPING -> "Stopping engine…"
                            LocalEnginePhase.ERROR -> engineState.errorMessage ?: "Engine stopped unexpectedly"
                            LocalEnginePhase.IDLE -> "Local GGUF Engine · 127.0.0.1:8080"
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = ExpressiveMonoFontFamily,
                            color = when (engineState.phase) {
                                LocalEnginePhase.READY -> PocketGreen
                                LocalEnginePhase.ERROR -> MaterialTheme.colorScheme.error
                                LocalEnginePhase.STARTING, LocalEnginePhase.LOADING -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    ExpressiveStatusPill(
                        label = statusLabel,
                        dotColor = statusDotColor,
                        pulse = statusPulse,
                    )
                }

                // Live loading telemetry bar & log output so users never double-tap while loading
                if (serverBusyLoading || serverStopping) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            color = statusDotColor,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        )
                        if (engineState.lastLogLine.isNotBlank()) {
                            Text(
                                text = engineState.lastLogLine,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = ExpressiveMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val activeOrFirst = downloadedFiles.firstOrNull { it.absolutePath == provider.model } ?: downloadedFiles.firstOrNull()
                    when {
                        serverReady -> {
                            Button(
                                onClick = {
                                    LocalLlmService.stop(context)
                                    localStatusMsg = "Stopped local AI engine."
                                },
                                shape = pillShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Stop Engine", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        serverBusyLoading -> {
                            OutlinedButton(
                                onClick = {
                                    LocalLlmService.stop(context)
                                    localStatusMsg = "Cancelled model load."
                                },
                                shape = pillShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Cancel Load", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        else -> {
                            Button(
                                enabled = !serverStopping,
                                onClick = {
                                    if (activeOrFirst != null) {
                                        applyLocalModel(context, provider, onSaveProvider, scope, activeOrFirst) { localStatusMsg = it }
                                    } else {
                                        localStatusMsg = "Download or import a .gguf model first."
                                    }
                                },
                                shape = pillShape,
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (engineState.phase == LocalEnginePhase.ERROR) "Retry Start" else "Start Engine",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        shape = pillShape,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import AI", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Text(
                    text = buildString {
                        append(String.format("%.1f GB RAM · %.1f GB free · %d models", ramGb, freeGb, downloadedFiles.size))
                        if (serverReady && engineState.ctxSize > 0) append(" · ctx ${engineState.ctxSize}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = ExpressiveMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (!allFilesGranted) {
                    Button(
                        onClick = {
                            runCatching {
                                storageLauncher.launch(
                                    Intent(
                                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                        Uri.parse("package:${context.packageName}"),
                                    ),
                                )
                            }
                        },
                        shape = pillShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text("Grant All Files Access (Required for Downloads)")
                    }
                }

                if (engineState.phase == LocalEnginePhase.ERROR && !engineState.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = engineState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                } else if (localStatusMsg.isNotEmpty() && !serverBusyLoading) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = localStatusMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                // Downloaded / Imported Models inside the Top Model & Access card
                if (downloadedFiles.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No downloaded GGUF models yet. Import a .gguf file or download one below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        downloadedFiles.forEach { file ->
                            val isSelected = provider.model == file.absolutePath
                            val isLoadedInEngine = engineState.modelPath == file.absolutePath
                            val modelRunning = isLoadedInEngine && serverReady
                            val modelLoading = isLoadedInEngine && serverBusyLoading
                            val sizeGb = file.length() / (1024.0 * 1024.0 * 1024.0)
                            val quant = detectQuant(file.name)
                            val fit = ramFitLabel(file.length(), ramGb)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        modelRunning -> PocketGreen.copy(alpha = 0.75f)
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    },
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = file.nameWithoutExtension,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = String.format("%.2f GB · %s · %s", sizeGb, quant, fit),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = ExpressiveMonoFontFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    when {
                                        modelRunning -> {
                                            ExpressiveStatusPill(label = "Running", dotColor = PocketGreen)
                                        }
                                        modelLoading -> {
                                            ExpressiveStatusPill(
                                                label = "Loading…",
                                                dotColor = MaterialTheme.colorScheme.primary,
                                                pulse = true,
                                            )
                                        }
                                        isSelected -> {
                                            ExpressiveStatusPill(
                                                label = "Selected",
                                                dotColor = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        else -> {
                                            IconButton(
                                                onClick = { pendingDeleteFile = file },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete ${file.name}",
                                                    tint = MaterialTheme.colorScheme.error,
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    applyLocalModel(context, provider, onSaveProvider, scope, file) { localStatusMsg = it }
                                                },
                                                shape = pillShape,
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                            ) {
                                                Text("Use", style = MaterialTheme.typography.labelLarge)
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

        // ── 2. Direct Local Chat ──
        LocalChatCard(
            scope = scope,
            engineOnline = serverReady,
            isLoading = serverBusyLoading,
            modelLabel = engineState.modelName,
        )

        // ── 3. Mi Band / Vela Skills Quick Installer ──
        ExpressiveTonalCard(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            cornerRadius = 24.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Mi Band 10 / Vela QuickApp Skills",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Project-scoped skill installer",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(LocalModelManager.miBandSkillCommand()))
                        localStatusMsg = "Copied Mi Band 10 skill installer!"
                    },
                    shape = pillShape,
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // ── 4. Local AI Gallery / Model Discovery ──
        ExpressiveTonalCard(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            cornerRadius = 28.dp,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showDiscovery = !showDiscovery }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Discover & Search Models",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Curated GGUF presets & Hugging Face search",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = if (showDiscovery) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (showDiscovery) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                AnimatedVisibility(
                    visible = showDiscovery,
                    enter = fadeIn(tween(180)) + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                    exit = fadeOut(tween(140)) + shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("All", "Downloaded", "Censored", "Uncensored", "Fast 4-6GB").forEach { tag ->
                                FilterChip(
                                    selected = filter == tag,
                                    onClick = { filter = tag },
                                    label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                                    shape = pillShape,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search Hugging Face GGUF…", style = MaterialTheme.typography.bodySmall) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    searching = true
                                    scope.launch {
                                        hfResults = runCatching { LocalModelManager.searchHuggingFaceGguf(searchQuery) }.getOrDefault(emptyList())
                                        searching = false
                                    }
                                },
                                shape = pillShape,
                                modifier = Modifier.height(50.dp),
                            ) {
                                Text(if (searching) "…" else "Search", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        allModels.forEach { preset ->
                            val targetFile = File(LocalModelManager.modelsDir(context), preset.filename)
                            val isDownloaded = targetFile.exists() && targetFile.length() > 10_000_000L
                            val isDownloading = dlState.activeId == preset.id
                            val isLoadedPreset = engineState.modelPath == targetFile.absolutePath
                            val isExpanded = expandedId == preset.id
                            val (compat, compatArgb) = LocalModelManager.compatibilityLabel(ramGb, preset)

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (isDownloaded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable { expandedId = if (isExpanded) null else preset.id },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = preset.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (preset.uncensored) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                                                ) {
                                                    Text(
                                                        text = if (preset.uncensored) "Uncensored" else "Standard",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (preset.uncensored) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${preset.sizeLabel} · $compat",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = ExpressiveMonoFontFamily,
                                                color = Color(compatArgb),
                                            )
                                            Text(
                                                text = preset.reviewNote,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    if (isDownloading) {
                                        LinearProgressIndicator(
                                            progress = { dlState.progressPct / 100f },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${dlState.progressPct}% · ${dlState.statusMsg}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = ExpressiveMonoFontFamily,
                                                modifier = Modifier.weight(1f),
                                            )
                                            TextButton(onClick = { LocalBgDownloader.cancel() }) {
                                                Text("Cancel", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    } else if (isDownloaded) {
                                        val isThisLoading = isLoadedPreset && serverBusyLoading
                                        val isThisReady = isLoadedPreset && serverReady
                                        Button(
                                            enabled = !isThisLoading && !isThisReady,
                                            onClick = { applyLocalModel(context, provider, onSaveProvider, scope, targetFile) { localStatusMsg = it } },
                                            shape = pillShape,
                                            modifier = Modifier.fillMaxWidth().height(46.dp),
                                        ) {
                                            Text(
                                                text = when {
                                                    isThisReady -> "Running in Engine"
                                                    isThisLoading -> "Loading into RAM…"
                                                    else -> "Use Model"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                LocalBgDownloader.start(context, preset.downloadUrl, preset.filename, preset.id) { file ->
                                                    filesTick++
                                                    applyLocalModel(context, provider, onSaveProvider, scope, file) { localStatusMsg = it }
                                                }
                                            },
                                            shape = pillShape,
                                            modifier = Modifier.fillMaxWidth().height(46.dp),
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(String.format("Download (%.2f GB)", preset.sizeGb), style = MaterialTheme.typography.labelLarge)
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = isExpanded,
                                        enter = fadeIn(tween(150)) + expandVertically(),
                                        exit = fadeOut(tween(150)) + shrinkVertically(),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Download/MobileHarnessModels/${preset.filename}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = ExpressiveMonoFontFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            if (isDownloaded && !isDownloading) {
                                                OutlinedButton(
                                                    onClick = {
                                                        LocalBgDownloader.start(context, preset.downloadUrl, preset.filename, preset.id) { file ->
                                                            filesTick++
                                                            applyLocalModel(context, provider, onSaveProvider, scope, file) { localStatusMsg = it }
                                                        }
                                                    },
                                                    shape = pillShape,
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Text("Re-download & Use")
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
        }

        pendingDeleteFile?.let { targetDel ->
            AlertDialog(
                onDismissRequest = { pendingDeleteFile = null },
                shape = RoundedCornerShape(28.dp),
                title = { Text("Delete this model?", style = MaterialTheme.typography.headlineSmall) },
                text = {
                    Text(
                        "Do you really want to delete ${targetDel.name}? This cannot be undone.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                dismissButton = {
                    OutlinedButton(onClick = { pendingDeleteFile = null }, shape = pillShape) { Text("Cancel") }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            runCatching { targetDel.delete() }
                            filesTick++
                            localStatusMsg = "Deleted ${targetDel.name}"
                            pendingDeleteFile = null
                        },
                        shape = pillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) { Text("Delete") }
                },
            )
        }
    }
}

/**
 * Preserved compatible signature for external callers; uses `.part` and `0 B` guards on Import AI.
 */
@Composable
fun LocalAiBottomPanel(
    context: Context,
    activeModel: String,
    onSelectModel: (String) -> Unit,
    scope: CoroutineScope,
) {
    val engineState by LocalLlmService.engineState.collectAsStateWithLifecycle()
    var filesTick by remember { mutableIntStateOf(0) }
    var statusMsg by remember { mutableStateOf("") }
    val ramGb = remember { LocalModelManager.getTotalRamGb(context) }
    val models = remember(filesTick) {
        LocalModelManager.listDownloadedModels(context).filter { it.length() > 0L && !it.name.endsWith(".part") }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            statusMsg = "Importing AI model..."
            val importedRes = runCatching { importGgufWithGuard(context, uri) }
            filesTick++
            importedRes.onSuccess { dst ->
                onSelectModel(dst.absolutePath)
                statusMsg = LocalModelManager.tryAutoStartServer(context, dst)
            }.onFailure { statusMsg = "Import failed: ${it.message}" }
        }
    }

    ExpressiveTonalCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        cornerRadius = 28.dp,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Local GGUF Engine",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                val (label, dotColor, pulse) = localEngineStatusTokens(engineState)
                ExpressiveStatusPill(label = label, dotColor = dotColor, pulse = pulse)
                Spacer(Modifier.width(6.dp))
                TextButton(onClick = { picker.launch(arrayOf("*/*")) }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import AI")
                }
            }
            if (statusMsg.isNotEmpty()) {
                Text(statusMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            if (models.isEmpty()) {
                Text(
                    "No downloaded models yet in Download/MobileHarnessModels/",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                models.forEach { file ->
                    val isSelected = activeModel == file.absolutePath
                    val isThisRunning = engineState.modelPath == file.absolutePath && engineState.phase == LocalEnginePhase.READY
                    val isThisLoading = engineState.modelPath == file.absolutePath && engineState.isStartingOrLoading
                    val sizeGb = file.length() / (1024.0 * 1024.0 * 1024.0)
                    val quant = detectQuant(file.name)
                    val fit = ramFitLabel(file.length(), ramGb)
                    Surface(
                        shape = cardShape,
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = String.format("%.2f GB · %s · %s", sizeGb, quant, fit),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = ExpressiveMonoFontFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            when {
                                isThisRunning -> ExpressiveStatusPill(label = "Running", dotColor = PocketGreen)
                                isThisLoading -> ExpressiveStatusPill(label = "Loading…", dotColor = MaterialTheme.colorScheme.primary, pulse = true)
                                isSelected -> ExpressiveStatusPill(label = "Selected", dotColor = MaterialTheme.colorScheme.primary)
                                else -> Button(
                                    onClick = {
                                        onSelectModel(file.absolutePath)
                                        scope.launch { statusMsg = LocalModelManager.tryAutoStartServer(context, file) }
                                    },
                                    shape = pillShape,
                                ) { Text("Use") }
                            }
                        }
                    }
                }
            }
        }
    }
}
