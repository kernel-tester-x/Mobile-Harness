package com.jarves.mh.runtime

import com.jarves.mh.ui.inferMimeTypeByExtension
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalAgentAndLlmTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun safeVisibleEndHidesFullAndPartialToolTags() {
        assertEquals(5, LocalAgentEngine.safeVisibleEnd("Hello<tool>{\"name\":\"list_files\"}</tool>"))
        assertEquals(6, LocalAgentEngine.safeVisibleEnd("Done.\n<too"))
        assertEquals(6, LocalAgentEngine.safeVisibleEnd("Done.\n<"))
        assertEquals(11, LocalAgentEngine.safeVisibleEnd("Plain reply"))
    }

    @Test
    fun buildAlternatingMessagesMergesSystemPromptAndAdjacentTurns() {
        val messages = LocalAgentEngine.buildAlternatingMessages(
            listOf(
                "assistant" to "stale preamble",
                "user" to "hi",
                "user" to "check workspace",
                "assistant" to "checking",
                "assistant" to "done",
                "user" to "build apk",
            ),
        )
        assertEquals(3, messages.length())
        assertEquals("user", messages.getJSONObject(0).getString("role"))
        assertTrue(messages.getJSONObject(0).getString("content").contains("check workspace"))
        assertTrue(messages.getJSONObject(0).getString("content").contains("dev_tools_status"))
        assertEquals("assistant", messages.getJSONObject(1).getString("role"))
        assertTrue(messages.getJSONObject(1).getString("content").contains("checking\n\ndone"))
        assertEquals("user", messages.getJSONObject(2).getString("role"))
        assertEquals("build apk", messages.getJSONObject(2).getString("content"))
    }

    @Test
    fun resolvePathSupportsWorkspaceSdcardAndAttachmentsFallback() {
        val workspace = tempFolder.newFolder("ws")
        val attachments = File(workspace, "attachments").apply { mkdirs() }
        val samplePdf = File(attachments, "spec.pdf").apply { writeText("pdf") }
        val sdcardTarget = LocalAgentEngine.resolvePath(workspace, "/sdcard/Download/test.gguf")
        assertEquals(File("/sdcard/Download/test.gguf"), sdcardTarget)

        val resolvedAttachment = LocalAgentEngine.resolvePath(workspace, "spec.pdf")
        assertEquals(samplePdf.canonicalFile, resolvedAttachment.canonicalFile)
    }

    @Test(expected = IllegalStateException::class)
    fun resolvePathBlocksDirectoryTraversalOutsideWorkspace() {
        val workspace = tempFolder.newFolder("ws_isolated")
        LocalAgentEngine.resolvePath(workspace, "../../etc/passwd")
    }

    @Test
    fun engineStateLifecycleHelpersReflectBusyAndName() {
        val idle = LocalLlmEngineState()
        assertFalse(idle.isActiveOrBusy)
        assertFalse(idle.isStartingOrLoading)
        assertEquals("", idle.formatModelDisplayName())

        val loading = LocalLlmEngineState(
            phase = LocalEnginePhase.LOADING,
            modelPath = "/sdcard/Download/qwen2.5-coder-3b-q4_k_m.gguf",
            startedAtMillis = System.currentTimeMillis() - 4_000L,
        )
        assertTrue(loading.isActiveOrBusy)
        assertTrue(loading.isStartingOrLoading)
        assertEquals("qwen2.5-coder-3b-q4_k_m", loading.formatModelDisplayName())

        val ready = loading.copy(phase = LocalEnginePhase.READY)
        assertTrue(ready.isActiveOrBusy)
        assertFalse(ready.isStartingOrLoading)
    }

    @Test
    fun inferMimeTypeByExtensionSupportsAnyFileCategory() {
        assertEquals("application/vnd.android.package-archive", inferMimeTypeByExtension("apk"))
        assertEquals("application/zip", inferMimeTypeByExtension("rpk"))
        assertEquals("application/x-gguf", inferMimeTypeByExtension("gguf"))
        assertEquals("application/pdf", inferMimeTypeByExtension("PDF"))
        assertEquals("text/plain", inferMimeTypeByExtension("cpp"))
        assertEquals("text/plain", inferMimeTypeByExtension("kt"))
        assertEquals("audio/*", inferMimeTypeByExtension("mp3"))
        assertEquals("video/*", inferMimeTypeByExtension("mp4"))
        assertEquals("application/octet-stream", inferMimeTypeByExtension("custombin"))
    }
}
