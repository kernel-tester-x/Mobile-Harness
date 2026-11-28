package com.jarves.mh.runtime

import com.jarves.mh.model.ChatMessage
import com.jarves.mh.model.DevStack
import com.jarves.mh.model.RuntimeEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

object LocalAgentEngine {
    private const val MAX_STEPS = 16
    private const val MAX_OUTPUT_TOKENS = 2048

    private const val SYSTEM_PROMPT = """[System Instructions]
You are MH Local AI, an offline coding & automation engineer running directly inside a full Linux + Android/C++ development workspace on the user's phone.
For normal questions, answer clearly and concisely. For tasks involving files, builds, apps, C/C++, Python, Node, debugging, or Android automation, use tools step by step until finished.

Available tools — output ONE <tool>{...}</tool> JSON block per step:
1. <tool>{"name":"list_files","path":"."}</tool>
2. <tool>{"name":"read_file","path":"file.txt"}</tool>
3. <tool>{"name":"write_file","path":"path/to/file","content":"full file text"}</tool>
4. <tool>{"name":"edit_file","path":"path/to/file","old_text":"exact text","new_text":"replacement text"}</tool>
5. <tool>{"name":"grep_search","pattern":"searchText","path":"."}</tool>
6. <tool>{"name":"inspect_package","path":"attachments/file.apk"}</tool>
7. <tool>{"name":"dev_tools_status"}</tool>
8. <tool>{"name":"run_command","cmd":"command to execute in bash/sh"}</tool>

Environment capabilities in run_command:
- Workspace root is `.` (attached user files are in `attachments/`). Phone storage `/sdcard` is mounted and readable/writable.
- Android builds (when Android stack installed): `ANDROID_HOME=/root/android-sdk`, `gradle` 8.14.3, ARM64 `aapt2`. Build debug APKs with:
  `gradle --no-daemon --max-workers=2 -Pandroid.aapt2FromMavenOverride=/root/android-sdk/build-tools/35.0.0/aapt2 assembleDebug`
- C/C++: `gcc-10`, `g++-10`, `gcc`, `g++`, `cmake`, `make`, `pkg-config` (compile & run C/C++ apps directly).
- Scripting & VCS: `python3`, `node`, `npm`, `git`, `curl`.
- Screen automation (when Accessibility service is active): HTTP API on `http://127.0.0.1:8081` (`/health`, `/screen`, `/click`, `/input`, `/back`, `/home`).
Never invent file contents or command output — verify with tools before concluding."""

    /**
     * Runs a multi-step local agent session against the local llama-server HTTP API.
     * @return true if the session completed normally, false if it failed before finishing.
     */
    suspend fun runSession(
        sessionId: String,
        workspace: File,
        prompt: String,
        history: List<ChatMessage>,
        installer: RuntimeInstaller,
        eventBus: MutableSharedFlow<RuntimeEvent>,
        isStopped: () -> Boolean,
    ): Boolean {
        val logFile = File(workspace.parentFile?.parentFile ?: workspace, "local-agent.log")
        val stateSnapshot = LocalLlmService.engineState.value
        val alive = runCatching {
            val c = URL("http://127.0.0.1:8080/health").openConnection() as HttpURLConnection
            c.connectTimeout = 1200
            c.readTimeout = 1200
            (c.responseCode == 200).also { c.disconnect() }
        }.getOrDefault(false)

        if (!alive) {
            val reason = when (stateSnapshot.phase) {
                LocalEnginePhase.STARTING, LocalEnginePhase.LOADING ->
                    "Local AI engine is still loading ${stateSnapshot.modelName.ifBlank { "the model" }} into RAM (${stateSnapshot.loadDurationSeconds}s). Wait until status shows Ready, then resend."
                LocalEnginePhase.ERROR ->
                    "Local AI engine stopped: ${stateSnapshot.errorMessage ?: "Check Agent → Local AI."}"
                else ->
                    "Local AI engine is not running. Open Agent → Local AI and tap Start Engine or Use Model."
            }
            eventBus.emit(RuntimeEvent.SessionFailed(sessionId, reason))
            return false
        }

        val raw = mutableListOf<Pair<String, String>>()
        history.takeLast(6).forEach { m ->
            val r = if (m.fromUser) "user" else "assistant"
            if (m.text.isNotBlank()) raw += r to m.text.take(1500)
        }
        raw += "user" to prompt

        val msgs = buildAlternatingMessages(raw)
        var nudgeCount = 0

        for (step in 0 until MAX_STEPS) {
            if (isStopped()) break
            var sentLen = 0
            val reply = runCatching {
                callServer(msgs, logFile, isStopped) { soFar ->
                    val end = safeVisibleEnd(soFar)
                    if (end > sentLen) {
                        val chunk = soFar.substring(sentLen, end)
                        sentLen = end
                        kotlinx.coroutines.runBlocking {
                            eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, chunk))
                        }
                    }
                }
            }.getOrElse { err ->
                eventBus.emit(RuntimeEvent.SessionFailed(sessionId, "Local AI connection error: ${err.message ?: err.javaClass.simpleName}"))
                return false
            }

            val m = Regex("<tool>([\\s\\S]*?)</tool>").find(reply)
            val visible = reply.substring(minOf(sentLen, reply.length))
                .replace(Regex("<tool>[\\s\\S]*?</tool>"), "")
                .trim()
            if (visible.isNotEmpty() || (m != null && sentLen > 0)) {
                eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, visible + if (m != null) "\n" else ""))
            }

            if (m == null) {
                // Recover once if the model output malformed JSON without closing tag or stalled cleanly
                if (reply.contains("<tool>") && nudgeCount < 2) {
                    nudgeCount++
                    msgs.put(JSONObject().put("role", "assistant").put("content", reply))
                    msgs.put(
                        JSONObject().put("role", "user").put(
                            "content",
                            "Your <tool> block was malformed or unclosed. Output ONE valid single-line JSON object inside <tool>{...}</tool>, or give your final answer without <tool> tags.",
                        ),
                    )
                    continue
                }
                break
            }

            val rawJson = m.groupValues[1].trim()
            val json = runCatching { JSONObject(rawJson) }.getOrNull()
            if (json == null) {
                if (nudgeCount < 2) {
                    nudgeCount++
                    msgs.put(JSONObject().put("role", "assistant").put("content", reply))
                    msgs.put(
                        JSONObject().put("role", "user").put(
                            "content",
                            "Invalid JSON inside <tool>. Fix syntax (escape newlines as \\n and quotes as \\\") and retry ONE valid <tool>{...}</tool> call.",
                        ),
                    )
                    continue
                }
                break
            }

            val toolName = json.optString("name").trim()
            val detail = json.optString("path")
                .ifBlank { json.optString("cmd") }
                .ifBlank { json.optString("pattern") }
            eventBus.emit(RuntimeEvent.ToolStarted(sessionId, toolName.ifBlank { "tool" }, detail))
            val result = executeTool(toolName, json, workspace, installer)
            eventBus.emit(RuntimeEvent.ToolCompleted(sessionId, toolName.ifBlank { "tool" }, result.take(260)))

            msgs.put(JSONObject().put("role", "assistant").put("content", reply))
            msgs.put(JSONObject().put("role", "user").put("content", "Tool result ($toolName):\n${result.take(6000)}"))
        }
        return true
    }

    /** Index up to which streamed text is safe to show (stops before a tool block or a half-typed tag). */
    internal fun safeVisibleEnd(text: String): Int {
        val tag = "<tool>"
        val cut = text.indexOf(tag)
        if (cut >= 0) return cut
        for (k in minOf(tag.length - 1, text.length) downTo 1) {
            if (text.endsWith(tag.substring(0, k))) return text.length - k
        }
        return text.length
    }

    internal fun buildAlternatingMessages(raw: List<Pair<String, String>>): JSONArray {
        val merged = mutableListOf<Pair<String, String>>()
        for ((role, text) in raw) {
            if (merged.isEmpty() && role == "assistant") continue
            if (merged.isNotEmpty() && merged.last().first == role) {
                val prev = merged.removeAt(merged.lastIndex)
                merged += role to "${prev.second}\n\n$text"
            } else {
                merged += role to text
            }
        }
        if (merged.isEmpty()) merged += "user" to "hi"
        val first = merged[0]
        merged[0] = "user" to "$SYSTEM_PROMPT\n\n${first.second}"
        val arr = JSONArray()
        merged.forEach { (r, t) -> arr.put(JSONObject().put("role", r).put("content", t)) }
        return arr
    }

    internal fun resolvePath(workspace: File, raw: String): File {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == ".") return workspace.canonicalFile
        if (trimmed.startsWith("/sdcard/") ||
            trimmed.startsWith("/storage/emulated/0/") ||
            trimmed == "/sdcard" ||
            trimmed == "/storage/emulated/0"
        ) {
            return File(trimmed)
        }
        val directName = trimmed.substringAfterLast('/')
        var rel = trimmed
            .replace(Regex("^/workspace/[^/]+/?"), "")
            .replace(Regex("^/workspace/?"), "")
            .removePrefix("/")
            .ifBlank { "." }
        val directCandidate = File(workspace, rel).canonicalFile
        if (directCandidate.path.startsWith(workspace.canonicalPath) && directCandidate.exists()) {
            return directCandidate
        }
        if (directName.isNotEmpty()) {
            val attachmentsDir = File(workspace, "attachments")
            if (attachmentsDir.exists()) {
                val hit = attachmentsDir.walkTopDown()
                    .firstOrNull { it.isFile && it.name.equals(directName, ignoreCase = true) }
                if (hit != null) return hit
            }
        }
        val f = File(workspace, rel).canonicalFile
        if (!f.path.startsWith(workspace.canonicalPath)) error("Access denied: $raw")
        return f
    }

    private fun executeTool(name: String, args: JSONObject, workspace: File, installer: RuntimeInstaller): String {
        return runCatching {
            when (name) {
                "list_files" -> {
                    val target = resolvePath(workspace, args.optString("path", "."))
                    if (!target.exists()) return "Not found: ${args.optString("path", ".")}"
                    if (target.isFile) return "FILE: ${target.name} (${target.length()} bytes)"
                    val maxDepth = args.optInt("max_depth", 3).coerceIn(1, 5)
                    val items = target.walkTopDown()
                        .onEnter { dir -> dir.name != ".git" && dir.name != "build" && dir.name != ".gradle" }
                        .maxDepth(maxDepth)
                        .filter { it != target }
                        .take(100)
                        .toList()
                    if (items.isEmpty()) "(empty)" else items.joinToString("\n") {
                        val rel = runCatching { it.relativeTo(workspace).path }.getOrDefault(it.absolutePath)
                        if (it.isDirectory) "[dir] $rel" else "$rel (${it.length()} bytes)"
                    }
                }
                "read_file" -> {
                    val f = resolvePath(workspace, args.optString("path"))
                    if (!f.exists() || !f.isFile) return "File not found: ${args.optString("path")}"
                    if (f.length() > 2 * 1024 * 1024) {
                        return "File is large (${f.length()} bytes). Use inspect_package or run_command (head/tail/strings) to inspect sections."
                    }
                    val bytes = f.readBytes()
                    val sampleLen = minOf(bytes.size, 2048)
                    val binaryBytes = (0 until sampleLen).count { idx ->
                        val b = bytes[idx].toInt() and 0xFF
                        b == 0 || (b < 0x09) || (b in 0x0E..0x1F && b != 0x1B)
                    }
                    if (sampleLen > 0 && binaryBytes * 100 / sampleLen > 12) {
                        return "Binary file (${f.name}, ${bytes.size} bytes). Use inspect_package to inspect archives/APKs/PDFs/binaries or run_command."
                    }
                    val text = bytes.toString(Charsets.UTF_8)
                    val offset = args.optInt("offset", 0).coerceAtLeast(0)
                    val limit = args.optInt("limit", 10_000).coerceIn(200, 16_000)
                    if (offset >= text.length) "(offset $offset past EOF ${text.length})" else text.substring(offset, minOf(text.length, offset + limit))
                }
                "write_file" -> {
                    val f = resolvePath(workspace, args.optString("path"))
                    f.parentFile?.mkdirs()
                    f.writeText(args.optString("content"))
                    val rel = runCatching { f.relativeTo(workspace).path }.getOrDefault(f.absolutePath)
                    "Wrote $rel (${f.length()} bytes)"
                }
                "edit_file" -> {
                    val f = resolvePath(workspace, args.optString("path"))
                    if (!f.exists() || !f.isFile) return "File not found: ${args.optString("path")}"
                    val oldText = args.optString("old_text")
                    val newText = args.optString("new_text")
                    if (oldText.isEmpty()) return "edit_file requires non-empty old_text"
                    val content = f.readText()
                    val count = content.windowed(oldText.length).count { it == oldText }
                    if (count == 0) return "old_text not found in ${f.name}"
                    val updated = content.replaceFirst(oldText, newText)
                    f.writeText(updated)
                    val rel = runCatching { f.relativeTo(workspace).path }.getOrDefault(f.absolutePath)
                    "Updated $rel (replaced 1 of $count matches, ${updated.length} chars)"
                }
                "grep_search" -> {
                    val pattern = args.optString("pattern")
                    if (pattern.isBlank()) return "grep_search requires pattern"
                    val root = resolvePath(workspace, args.optString("path", "."))
                    if (!root.exists()) return "Not found: ${args.optString("path", ".")}"
                    val matches = mutableListOf<String>()
                    val targets = if (root.isFile) listOf(root) else root.walkTopDown()
                        .onEnter { d -> d.name != ".git" && d.name != "build" && d.name != ".gradle" && d.name != ".unpacked" }
                        .filter { it.isFile && it.length() in 1L..(512 * 1024L) }
                        .toList()
                    for (file in targets) {
                        if (matches.size >= 50) break
                        val lines = runCatching { file.readLines() }.getOrNull() ?: continue
                        val rel = runCatching { file.relativeTo(workspace).path }.getOrDefault(file.absolutePath)
                        lines.forEachIndexed { idx, line ->
                            if (matches.size < 50 && line.contains(pattern, ignoreCase = true)) {
                                matches += "$rel:${idx + 1}: ${line.trim().take(140)}"
                            }
                        }
                    }
                    if (matches.isEmpty()) "No matches for '$pattern'" else matches.joinToString("\n")
                }
                "dev_tools_status" -> devToolsStatus(workspace, installer)
                "inspect_package" -> inspectPackageFile(installer, workspace, args.optString("path"))
                "run_command" -> runCommandInRuntime(installer, workspace, args.optString("cmd"))
                else -> "Unknown tool: $name"
            }
        }.getOrElse { "Tool error: ${it.message}" }
    }

    private fun devToolsStatus(workspace: File, installer: RuntimeInstaller): String = buildString {
        val installed = runCatching { installer.installedRuntime() }.getOrNull()
        appendLine("Workspace: ${workspace.absolutePath}")
        appendLine("PRoot runtime installed: ${installed != null}")
        DevStack.entries.forEach { stack ->
            appendLine("- ${stack.label}: ${if (installer.isStackInstalled(stack)) "INSTALLED" else "not installed"}")
        }
        val a11yAlive = runCatching {
            val c = (URL("http://127.0.0.1:8081/health").openConnection() as HttpURLConnection).apply {
                connectTimeout = 500
                readTimeout = 500
            }
            (c.responseCode == 200).also { c.disconnect() }
        }.getOrDefault(false)
        appendLine("Accessibility Automation API (127.0.0.1:8081): ${if (a11yAlive) "ONLINE" else "not enabled"}")
        if (installed != null && installed.proot.canExecute() && installed.rootfs.exists()) {
            val probe = runCommandInRuntime(
                installer,
                workspace,
                "for b in gradle aapt2 gcc-10 g++-10 cmake make gdb python3 node npm git; do command -v \$b 2>/dev/null || echo \"\$b:missing\"; done",
            )
            appendLine("Toolchain binaries:\n$probe")
        }
    }.trim()

    private fun runCommandInRuntime(installer: RuntimeInstaller, workspace: File, cmd: String): String {
        if (cmd.isBlank()) return "Empty command"
        val installed = runCatching { installer.installedRuntime() }.getOrNull()
        // Leave PATH unoverridden so RuntimeInstaller.process() preserves ANDROID_HOME, GRADLE_HOME, aapt2, and GCC-10!
        val env = mapOf("TMPDIR" to "/tmp")
        val proc = if (installed != null && installed.proot.canExecute() && installed.rootfs.exists()) {
            installer.process(installed.proot, installed.rootfs, workspace, env, listOf("/bin/sh", "-c", cmd))
        } else {
            ProcessBuilder("sh", "-c", cmd).directory(workspace).redirectErrorStream(true).start()
        }
        val killer = Thread {
            val slept = try {
                Thread.sleep(240_000)
                true
            } catch (_: InterruptedException) {
                false
            }
            if (slept && proc.isAlive) proc.destroyForcibly()
        }
        killer.isDaemon = true
        killer.start()
        val out = proc.inputStream.bufferedReader().readText()
        killer.interrupt()
        val code = proc.waitFor()
        return "Exit $code:\n${out.take(6000)}"
    }

    private fun callServer(messages: JSONArray, logFile: File, isStopped: () -> Boolean, onProgress: (String) -> Unit = {}): String {
        val body = JSONObject()
            .put("model", "local")
            .put("stream", true)
            .put("max_tokens", MAX_OUTPUT_TOKENS)
            .put("temperature", 0.5)
            .put("cache_prompt", true)
            .put("chat_template_kwargs", JSONObject().put("enable_thinking", false))
            .put("messages", messages)

        val conn = (URL("http://127.0.0.1:8080/v1/chat/completions").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5_000
            readTimeout = 30 * 60 * 1000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "text/event-stream")
        }
        val full = StringBuilder()
        val finished = java.util.concurrent.atomic.AtomicBoolean(false)
        val watcher = Thread {
            while (!finished.get()) {
                if (isStopped()) {
                    runCatching { conn.disconnect() }
                    break
                }
                try {
                    Thread.sleep(300)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }
        watcher.isDaemon = true
        watcher.start()
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            if (conn.responseCode !in 200..299) {
                val err = conn.errorStream?.bufferedReader()?.readText().orEmpty().take(300)
                runCatching { logFile.appendText("HTTP ${conn.responseCode}: $err\n") }
                error("HTTP ${conn.responseCode}: $err")
            }
            conn.inputStream.bufferedReader().use { reader ->
                while (!isStopped()) {
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") break
                    val delta = runCatching {
                        JSONObject(data).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta")
                    }.getOrNull() ?: continue
                    val piece = if (delta.isNull("content")) "" else delta.optString("content", "")
                    if (piece.isNotEmpty()) {
                        full.append(piece)
                        onProgress(full.toString())
                    }
                }
            }
        } catch (e: java.io.IOException) {
            if (!isStopped()) throw e
        } finally {
            finished.set(true)
            conn.disconnect()
        }
        return full.toString()
    }

    private fun inspectPackageFile(installer: RuntimeInstaller, projectDir: File, rawPath: String): String {
        val target = resolvePath(projectDir, rawPath)
        if (!target.exists() || !target.isFile) return "File not found: ${target.absolutePath}"
        val lower = target.name.lowercase()
        val outDir = File(projectDir, ".unpacked/${target.nameWithoutExtension}")
        outDir.deleteRecursively()
        outDir.mkdirs()

        val env = mapOf("TMPDIR" to "/tmp")

        if (lower.endsWith(".pdf")) {
            val txtOut = File(outDir, "${target.nameWithoutExtension}.txt")
            val rt = runCatching { installer.installedRuntime() }.getOrNull()
            if (rt != null && rt.proot.canExecute()) {
                val guestFile = runCatching {
                    "/workspace/${target.relativeTo(projectDir).invariantSeparatorsPath}"
                }.getOrDefault(target.absolutePath)
                val guestOut = ".unpacked/${target.nameWithoutExtension}/${target.nameWithoutExtension}.txt"
                installer.process(
                    rt.proot,
                    rt.rootfs,
                    projectDir,
                    env,
                    listOf(
                        "/bin/sh",
                        "-c",
                        "if command -v pdftotext >/dev/null; then pdftotext \"$guestFile\" \"$guestOut\"; elif command -v python3 >/dev/null; then python3 -c \"import sys; import pypdf; r=pypdf.PdfReader('$guestFile'); open('$guestOut','w').write('\\n'.join(p.extract_text() or '' for p in r.pages))\" 2>/dev/null || strings \"$guestFile\" > \"$guestOut\"; fi",
                    ),
                ).waitFor()
            }
            if (txtOut.exists() && txtOut.length() > 0L) {
                return "PDF extracted to ${txtOut.relativeTo(projectDir).path}\n\n" + txtOut.readText().take(12000)
            }
            return "PDF file: ${target.name} (${target.length()} bytes). Install poppler-utils/pypdf in Terminal or inspect via run_command."
        }

        if (lower.endsWith(".apk")) {
            val rt = runCatching { installer.installedRuntime() }.getOrNull()
            if (rt != null && rt.proot.canExecute()) {
                val guestFile = runCatching {
                    "/workspace/${target.relativeTo(projectDir).invariantSeparatorsPath}"
                }.getOrDefault(target.absolutePath)
                val badging = runCommandInRuntime(installer, projectDir, "command -v aapt2 >/dev/null && aapt2 dump badging \"$guestFile\" | head -n 40 || true")
                unzipInto(target, outDir)
                val files = outDir.walkTopDown().filter { it.isFile }.map { it.relativeTo(projectDir).path }.take(100).toList()
                return buildString {
                    if (badging.isNotBlank() && !badging.startsWith("Exit 0:\n\n")) {
                        appendLine("APK metadata ($badging)")
                        appendLine()
                    }
                    appendLine("Unpacked ${target.name} into ${outDir.relativeTo(projectDir).path} (${files.size} files shown):")
                    appendLine(files.joinToString("\n"))
                }
            }
        }

        if (lower.endsWith(".zip") || lower.endsWith(".rpk") || lower.endsWith(".jar") || lower.endsWith(".aab") || lower.endsWith(".docx") || lower.endsWith(".xlsx")) {
            unzipInto(target, outDir)
            val files = outDir.walkTopDown().filter { it.isFile }.map { it.relativeTo(projectDir).path }.take(120).toList()
            if (files.isNotEmpty()) {
                return "Unpacked ${target.name} into ${outDir.relativeTo(projectDir).path} (${files.size} files shown):\n" + files.joinToString("\n")
            }
        }

        val infoOut = runCommandInRuntime(installer, projectDir, "file \"${target.absolutePath}\" 2>/dev/null || ls -lh \"${target.absolutePath}\"")
        return "File info for ${target.name} (${target.length()} bytes):\n$infoOut"
    }

    private fun unzipInto(archive: File, outDir: File) {
        ZipInputStream(FileInputStream(archive)).use { zis ->
            var entry = zis.nextEntry
            var count = 0
            while (entry != null && count < 400) {
                val outFile = File(outDir, entry.name)
                if (outFile.canonicalPath.startsWith(outDir.canonicalPath)) {
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        outFile.outputStream().use { zis.copyTo(it) }
                        count++
                    }
                }
                entry = zis.nextEntry
            }
        }
    }
}
