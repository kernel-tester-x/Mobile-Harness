package com.jarves.mh.runtime

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

enum class LocalEnginePhase {
    IDLE,
    STARTING,
    LOADING,
    READY,
    STOPPING,
    ERROR,
}

data class LocalLlmEngineState(
    val phase: LocalEnginePhase = LocalEnginePhase.IDLE,
    val modelPath: String = "",
    val modelName: String = "",
    val port: Int = 8080,
    val ctxSize: Int = 4096,
    val pid: Int? = null,
    val ramRssMb: Int = 0,
    val startedAtMillis: Long = 0L,
    val readyAtMillis: Long? = null,
    val lastLogLine: String = "",
    val errorMessage: String? = null,
) {
    val isActiveOrBusy: Boolean
        get() = phase == LocalEnginePhase.STARTING ||
            phase == LocalEnginePhase.LOADING ||
            phase == LocalEnginePhase.READY

    val isStartingOrLoading: Boolean
        get() = phase == LocalEnginePhase.STARTING || phase == LocalEnginePhase.LOADING

    val loadDurationSeconds: Int
        get() = if (startedAtMillis <= 0L) 0 else {
            val end = readyAtMillis ?: System.currentTimeMillis()
            ((end - startedAtMillis) / 1000L).toInt().coerceAtLeast(0)
        }

    fun formatModelDisplayName(): String =
        modelName.ifBlank {
            modelPath.substringAfterLast('/').substringAfterLast('\\')
                .removeSuffix(".gguf")
                .removeSuffix(".GGUF")
        }
}

class LocalLlmService : Service() {
    companion object {
        const val ACTION_START = "com.jarves.mh.LOCAL_LLM_START"
        const val ACTION_STOP = "com.jarves.mh.LOCAL_LLM_STOP"
        const val EXTRA_MODEL_PATH = "model_path"
        private const val CHANNEL_ID = "local_llm_channel"
        private const val NOTIF_ID = 8080
        private const val SERVER_PORT = 8080

        private val lock = Any()

        @Volatile
        private var process: Process? = null
        private var wakeLock: PowerManager.WakeLock? = null

        @Volatile
        private var launchToken: Long = 0L

        private val _engineState = MutableStateFlow(LocalLlmEngineState())
        val engineState: StateFlow<LocalLlmEngineState> = _engineState.asStateFlow()

        fun start(context: Context, modelPath: String): Boolean {
            val cleanPath = File(modelPath).absolutePath
            val modelName = formatModelDisplayName(cleanPath)
            synchronized(lock) {
                val cur = _engineState.value
                val sameModel = cur.modelPath == cleanPath
                val aliveOrReady = process?.isAlive == true || cur.phase == LocalEnginePhase.READY
                if (sameModel && cur.isActiveOrBusy && aliveOrReady) {
                    return false
                }
                _engineState.value = LocalLlmEngineState(
                    phase = LocalEnginePhase.STARTING,
                    modelPath = cleanPath,
                    modelName = modelName,
                    startedAtMillis = System.currentTimeMillis(),
                    lastLogLine = "Preparing local engine & port $SERVER_PORT…",
                )
            }
            val intent = Intent(context, LocalLlmService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MODEL_PATH, cleanPath)
            }
            ContextCompat.startForegroundService(context, intent)
            return true
        }

        fun stop(context: Context) {
            synchronized(lock) {
                ++launchToken
                if (_engineState.value.phase != LocalEnginePhase.IDLE) {
                    _engineState.value = _engineState.value.copy(
                        phase = LocalEnginePhase.STOPPING,
                        lastLogLine = "Stopping local AI engine…",
                        errorMessage = null,
                    )
                }
            }
            runCatching {
                context.startService(
                    Intent(context, LocalLlmService::class.java).apply {
                        action = ACTION_STOP
                    },
                )
            }.onFailure {
                synchronized(lock) {
                    process?.destroyForcibly()
                    process = null
                    _engineState.value = LocalLlmEngineState()
                }
            }
        }

        suspend fun syncWithHealth(context: Context? = null): LocalLlmEngineState = withContext(Dispatchers.IO) {
            val cur = _engineState.value
            val healthCode = probeHealthStatus(SERVER_PORT)
            val procAlive = process?.isAlive == true
            val pid = resolveProcessPid(process) ?: findLlamaServerPid()
            val rssMb = if (pid != null) readProcVmRssMb(pid) else 0
            val runningModel = if (healthCode == 200) probeRunningModelId(SERVER_PORT) else null

            synchronized(lock) {
                val latest = _engineState.value
                val updated = when {
                    healthCode == 200 -> {
                        val resolvedName = runningModel?.takeIf { it.isNotBlank() }
                            ?: latest.modelName.ifBlank { "Offline GGUF" }
                        latest.copy(
                            phase = LocalEnginePhase.READY,
                            modelName = resolvedName,
                            pid = pid ?: latest.pid,
                            ramRssMb = if (rssMb > 0) rssMb else latest.ramRssMb,
                            startedAtMillis = if (latest.startedAtMillis > 0L) latest.startedAtMillis else System.currentTimeMillis(),
                            readyAtMillis = latest.readyAtMillis ?: System.currentTimeMillis(),
                            lastLogLine = if (rssMb > 0) "Ready · ${rssMb} MB RAM" else "Ready on 127.0.0.1:$SERVER_PORT",
                            errorMessage = null,
                        )
                    }
                    healthCode == 503 || (latest.isStartingOrLoading && procAlive) -> {
                        val logTail = context?.let { extractMeaningfulLogLine(File(it.filesDir, "llama-server.log")) }.orEmpty()
                        latest.copy(
                            phase = if (latest.phase == LocalEnginePhase.STARTING && !procAlive) LocalEnginePhase.STARTING else LocalEnginePhase.LOADING,
                            pid = pid ?: latest.pid,
                            ramRssMb = if (rssMb > 0) rssMb else latest.ramRssMb,
                            lastLogLine = logTail.ifBlank { "Loading model tensors into RAM…" },
                            errorMessage = null,
                        )
                    }
                    latest.phase == LocalEnginePhase.READY && !procAlive -> {
                        LocalLlmEngineState(
                            phase = LocalEnginePhase.IDLE,
                            modelPath = latest.modelPath,
                            modelName = latest.modelName,
                        )
                    }
                    else -> latest
                }
                _engineState.value = updated
                updated
            }
        }

        internal fun formatModelDisplayName(path: String): String {
            val fileName = path.substringAfterLast('/').substringAfterLast('\\')
            return fileName.removeSuffix(".gguf").removeSuffix(".GGUF").ifBlank { "Local Model" }
        }

        private fun probeHealthStatus(port: Int): Int = runCatching {
            val c = (URL("http://127.0.0.1:$port/health").openConnection() as HttpURLConnection).apply {
                connectTimeout = 750
                readTimeout = 750
            }
            c.responseCode.also { c.disconnect() }
        }.getOrDefault(-1)

        private fun probeRunningModelId(port: Int): String? = runCatching {
            val c = (URL("http://127.0.0.1:$port/v1/models").openConnection() as HttpURLConnection).apply {
                connectTimeout = 750
                readTimeout = 750
            }
            if (c.responseCode != 200) {
                c.disconnect()
                return@runCatching null
            }
            val body = c.inputStream.bufferedReader().readText()
            c.disconnect()
            JSONObject(body).optJSONArray("data")?.optJSONObject(0)?.optString("id").orEmpty()
                .substringAfterLast('/')
                .substringAfterLast('\\')
                .removeSuffix(".gguf")
                .removeSuffix(".GGUF")
                .ifBlank { null }
        }.getOrNull()

        private fun isPortOpen(port: Int): Boolean = runCatching {
            Socket().use { s ->
                s.connect(InetSocketAddress("127.0.0.1", port), 150)
                true
            }
        }.getOrDefault(false)

        private fun resolveProcessPid(proc: Process?): Int? {
            if (proc == null) return null
            return runCatching {
                val pidField = proc.javaClass.getDeclaredField("pid")
                pidField.isAccessible = true
                pidField.getInt(proc).takeIf { it > 0 }
            }.getOrNull()
        }

        private fun findLlamaServerPid(): Int? = runCatching {
            val procDir = File("/proc")
            procDir.listFiles()?.firstOrNull { dir ->
                dir.isDirectory && dir.name.all(Char::isDigit) &&
                    runCatching { File(dir, "cmdline").readText().contains("libllama_server.so") }.getOrDefault(false)
            }?.name?.toIntOrNull()
        }.getOrNull()

        private fun readProcVmRssMb(pid: Int?): Int {
            if (pid == null || pid <= 0) return 0
            return runCatching {
                val status = File("/proc/$pid/status").readText()
                val match = Regex("VmRSS:\\s+(\\d+)\\s+kB").find(status)
                val kb = match?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                (kb / 1024L).toInt()
            }.getOrDefault(0)
        }

        private fun extractMeaningfulLogLine(logFile: File): String {
            if (!logFile.isFile) return ""
            return runCatching {
                val lines = logFile.readText().lines()
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                lines.lastOrNull { line ->
                    !line.startsWith(".") &&
                        (line.contains("load", true) ||
                            line.contains("tensor", true) ||
                            line.contains("kv", true) ||
                            line.contains("listen", true) ||
                            line.contains("server", true) ||
                            line.contains("error", true) ||
                            line.contains("failed", true) ||
                            line.contains("memory", true) ||
                            line.contains("alloc", true))
                } ?: lines.lastOrNull().orEmpty()
            }.getOrDefault("").take(120)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            Thread {
                killAllAndWaitPort(SERVER_PORT)
                synchronized(lock) {
                    _engineState.value = LocalLlmEngineState(phase = LocalEnginePhase.IDLE)
                }
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }.start()
            return START_NOT_STICKY
        }

        val modelPath = intent?.getStringExtra(EXTRA_MODEL_PATH) ?: return START_NOT_STICKY
        val cleanPath = File(modelPath).absolutePath
        val modelName = formatModelDisplayName(cleanPath)

        val myToken: Long
        synchronized(lock) {
            val cur = _engineState.value
            val procAlive = process?.isAlive == true
            if (cur.modelPath == cleanPath && cur.isActiveOrBusy && procAlive && cur.phase != LocalEnginePhase.STARTING) {
                return START_STICKY
            }
            if (cur.modelPath == cleanPath && cur.phase == LocalEnginePhase.READY && probeHealthStatus(SERVER_PORT) == 200) {
                return START_STICKY
            }
            myToken = ++launchToken
            _engineState.value = LocalLlmEngineState(
                phase = LocalEnginePhase.STARTING,
                modelPath = cleanPath,
                modelName = modelName,
                startedAtMillis = if (cur.modelPath == cleanPath && cur.startedAtMillis > 0L) cur.startedAtMillis else System.currentTimeMillis(),
                lastLogLine = "Freeing port $SERVER_PORT & preparing RAM…",
            )
        }

        ensureChannel()
        startForeground(NOTIF_ID, buildNotification("Loading $modelName…"))
        acquireWakeLock()

        Thread {
            try {
                killAllAndWaitPort(SERVER_PORT)
                if (launchToken != myToken) return@Thread

                val modelFile = File(cleanPath)
                if (!modelFile.isFile || modelFile.length() <= 0L) {
                    synchronized(lock) {
                        if (launchToken == myToken) {
                            _engineState.value = _engineState.value.copy(
                                phase = LocalEnginePhase.ERROR,
                                errorMessage = "Model file missing or 0 B: ${modelFile.name}",
                                lastLogLine = "Model file not found",
                            )
                        }
                    }
                    releaseWakeLock()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@Thread
                }

                val bin = File(applicationInfo.nativeLibraryDir, "libllama_server.so")
                if (!bin.exists()) {
                    synchronized(lock) {
                        if (launchToken == myToken) {
                            _engineState.value = _engineState.value.copy(
                                phase = LocalEnginePhase.ERROR,
                                errorMessage = "libllama_server.so is missing in this build.",
                                lastLogLine = "Binary missing",
                            )
                        }
                    }
                    releaseWakeLock()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@Thread
                }

                val logFile = File(filesDir, "llama-server.log")
                runCatching { logFile.writeText("") }

                val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val mi = ActivityManager.MemoryInfo()
                am.getMemoryInfo(mi)
                val totalGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
                val adaptiveCtx = when {
                    totalGb >= 7.0 -> 12288
                    totalGb >= 5.0 -> 8192
                    else -> 4096
                }

                val pb = ProcessBuilder(
                    bin.absolutePath,
                    "-m", cleanPath,
                    "--jinja",
                    "--flash-attn", "on",
                    "--ctx-size", adaptiveCtx.toString(),
                    "--parallel", "1",
                    "--cache-type-k", "q8_0",
                    "--cache-type-v", "q8_0",
                    "--batch-size", "256",
                    "--ubatch-size", "256",
                    "--threads", LocalModelManager.recommendedThreads().toString(),
                    "--threads-batch", LocalModelManager.recommendedThreads().toString(),
                    "--reasoning-budget", "0",
                    "--host", "127.0.0.1",
                    "--port", SERVER_PORT.toString(),
                )
                pb.redirectErrorStream(true)
                pb.redirectOutput(logFile)

                val startedProc = pb.start()
                synchronized(lock) {
                    if (launchToken != myToken) {
                        startedProc.destroyForcibly()
                        return@Thread
                    }
                    process = startedProc
                }

                val initialPid = resolveProcessPid(startedProc) ?: findLlamaServerPid()
                synchronized(lock) {
                    if (launchToken == myToken) {
                        _engineState.value = _engineState.value.copy(
                            phase = LocalEnginePhase.LOADING,
                            ctxSize = adaptiveCtx,
                            pid = initialPid,
                            lastLogLine = "Loading weights into memory (ctx $adaptiveCtx)…",
                        )
                    }
                }

                monitorProcess(myToken, startedProc, cleanPath, modelName, adaptiveCtx, logFile)
            } catch (e: Exception) {
                File(filesDir, "llama-server.log").appendText("\nLaunch error: ${e.message}\n")
                synchronized(lock) {
                    if (launchToken == myToken) {
                        _engineState.value = _engineState.value.copy(
                            phase = LocalEnginePhase.ERROR,
                            errorMessage = "Launch failed: ${e.message ?: e.javaClass.simpleName}",
                            lastLogLine = "Launch failed",
                        )
                    }
                }
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }.start()

        return START_STICKY
    }

    private fun monitorProcess(
        myToken: Long,
        proc: Process,
        modelPath: String,
        modelName: String,
        ctxSize: Int,
        logFile: File,
    ) {
        var notifiedReady = false
        while (launchToken == myToken) {
            if (!proc.isAlive) {
                val exit = runCatching { proc.exitValue() }.getOrDefault(-1)
                val logHint = extractMeaningfulLogLine(logFile).ifBlank { "Engine exited (code $exit)" }
                synchronized(lock) {
                    if (launchToken == myToken) {
                        if (process === proc) process = null
                        val cur = _engineState.value
                        if (cur.phase == LocalEnginePhase.STOPPING) {
                            _engineState.value = LocalLlmEngineState(phase = LocalEnginePhase.IDLE)
                        } else {
                            _engineState.value = cur.copy(
                                phase = LocalEnginePhase.ERROR,
                                pid = null,
                                ramRssMb = 0,
                                errorMessage = if (exit == 137 || exit == 9) {
                                    "Stopped due to memory limit or signal ($logHint)"
                                } else {
                                    logHint
                                },
                                lastLogLine = logHint,
                            )
                        }
                    }
                }
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return
            }

            val pid = resolveProcessPid(proc) ?: findLlamaServerPid()
            val rssMb = readProcVmRssMb(pid)
            val healthCode = probeHealthStatus(SERVER_PORT)
            val logLine = extractMeaningfulLogLine(logFile)

            synchronized(lock) {
                if (launchToken != myToken) return
                val cur = _engineState.value
                if (cur.phase == LocalEnginePhase.STOPPING) return
                if (healthCode == 200) {
                    _engineState.value = cur.copy(
                        phase = LocalEnginePhase.READY,
                        modelPath = modelPath,
                        modelName = modelName,
                        ctxSize = ctxSize,
                        pid = pid ?: cur.pid,
                        ramRssMb = rssMb,
                        readyAtMillis = cur.readyAtMillis ?: System.currentTimeMillis(),
                        lastLogLine = if (rssMb > 0) "Ready · ${rssMb} MB RAM · ctx $ctxSize" else "Ready on 127.0.0.1:$SERVER_PORT",
                        errorMessage = null,
                    )
                } else {
                    _engineState.value = cur.copy(
                        phase = LocalEnginePhase.LOADING,
                        modelPath = modelPath,
                        modelName = modelName,
                        ctxSize = ctxSize,
                        pid = pid ?: cur.pid,
                        ramRssMb = rssMb,
                        lastLogLine = logLine.ifBlank {
                            if (rssMb > 0) "Loading weights into RAM · ${rssMb} MB" else "Loading model…"
                        },
                        errorMessage = null,
                    )
                }
            }

            if (healthCode == 200 && !notifiedReady) {
                notifiedReady = true
                runCatching {
                    val nm = getSystemService(NotificationManager::class.java)
                    val ramText = if (rssMb > 0) " (${rssMb} MB)" else ""
                    nm.notify(NOTIF_ID, buildNotification("Ready: $modelName$ramText"))
                }
            }

            try {
                Thread.sleep(if (notifiedReady) 2500L else 450L)
            } catch (_: InterruptedException) {
                break
            }
        }
    }

    private fun killAllAndWaitPort(port: Int) {
        synchronized(lock) {
            runCatching { process?.destroyForcibly() }
            process = null
        }
        runCatching {
            Runtime.getRuntime().exec(arrayOf("sh", "-c", "pkill -9 -f libllama_server.so 2>/dev/null || true"))
                .waitFor()
        }
        val deadline = System.currentTimeMillis() + 2500L
        while (isPortOpen(port) && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(100L)
            } catch (_: InterruptedException) {
                break
            }
        }
    }

    private fun acquireWakeLock() {
        runCatching {
            if (wakeLock?.isHeld != true) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mh:LocalLlmWakeLock")
                    .apply { acquire(60 * 60 * 1000L) }
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_CRITICAL) {
            synchronized(lock) {
                ++launchToken
                process?.destroyForcibly()
                process = null
                _engineState.value = _engineState.value.copy(
                    phase = LocalEnginePhase.ERROR,
                    pid = null,
                    ramRssMb = 0,
                    errorMessage = "Auto-offloaded due to low system RAM (level=$level).",
                    lastLogLine = "Offloaded to protect system stability",
                )
            }
            File(filesDir, "llama-server.log").appendText("\nAuto-offloaded model due to low system RAM (level=$level)\n")
            releaseWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        synchronized(lock) {
            ++launchToken
            process?.destroyForcibly()
            process = null
            if (_engineState.value.phase != LocalEnginePhase.ERROR) {
                _engineState.value = LocalLlmEngineState(phase = LocalEnginePhase.IDLE)
            }
        }
        releaseWakeLock()
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Local AI Engine", NotificationManager.IMPORTANCE_LOW),
                )
            }
        }
    }

    private fun buildNotification(text: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("MH Local AI")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true)
            .build()
    }
}
