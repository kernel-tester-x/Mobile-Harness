package com.jarves.mh.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jarves.mh.runtime.LocalChatClient
import com.jarves.mh.ui.theme.ExpressiveMonoFontFamily
import com.jarves.mh.ui.theme.PocketGreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LocalChatCard(
    scope: CoroutineScope,
    engineOnline: Boolean,
    isLoading: Boolean = false,
    modelLabel: String = "",
) {
    val history = remember { mutableStateListOf<LocalChatClient.Msg>() }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var waitSeconds by remember { mutableIntStateOf(0) }
    var gotFirstToken by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var job by remember { mutableStateOf<Job?>(null) }
    val clipboard = LocalClipboardManager.current

    fun sendQuickMessage(rawText: String) {
        val text = rawText.trim()
        if (!engineOnline || busy || text.isEmpty()) return
        input = ""
        error = ""
        history += LocalChatClient.Msg("user", text)
        history += LocalChatClient.Msg("assistant", "")
        val replyIndex = history.lastIndex
        val snapshot = history.take(replyIndex).toList()
        busy = true
        gotFirstToken = false
        waitSeconds = 0
        val ticker = scope.launch { while (isActive) { delay(1000); waitSeconds++ } }
        job = scope.launch {
            val sb = StringBuilder()
            try {
                withContext(Dispatchers.IO) {
                    LocalChatClient.stream(history = snapshot, isCancelled = { !isActive }) { piece ->
                        sb.append(piece)
                        gotFirstToken = true
                        history[replyIndex] = LocalChatClient.Msg("assistant", sb.toString())
                    }
                }
                if (sb.isEmpty()) error = "The engine returned an empty reply."
            } catch (e: Exception) {
                if (isActive) error = "Chat failed: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                ticker.cancel()
                busy = false
            }
        }
    }

    ExpressiveTonalCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        borderColor = if (engineOnline) PocketGreen.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        cornerRadius = 28.dp,
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy)),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (engineOnline) PocketGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ChatBubbleOutline,
                        contentDescription = null,
                        tint = if (engineOnline) PocketGreen else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(8.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Quick Local Test Chat",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = when {
                            engineOnline -> "${modelLabel.ifBlank { "Offline engine" }} · Ready"
                            isLoading -> "Warming up model in RAM… chat unlocks once Ready"
                            else -> "Start engine above to test offline replies"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            engineOnline -> PocketGreen
                            isLoading -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (history.isNotEmpty() && !busy) {
                    TextButton(onClick = { history.clear(); error = "" }) {
                        Text("Clear", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (history.isEmpty() && engineOnline) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "Say hello & check latency",
                        "Write a C++ hello world",
                        "Summarize tips for fast code",
                    ).forEach { starter ->
                        AssistChip(
                            onClick = { sendQuickMessage(starter) },
                            label = { Text(starter, style = MaterialTheme.typography.labelSmall) },
                            shape = CircleShape,
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        )
                    }
                }
            }

            if (history.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    history.takeLast(6).forEach { m ->
                        val mine = m.role == "user"
                        var copied by remember(m.content) { mutableStateOf(false) }
                        LaunchedEffect(copied) {
                            if (copied) {
                                delay(1400)
                                copied = false
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (mine) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                0.5.dp,
                                if (mine) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (mine) "You" else "Local AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (mine) MaterialTheme.colorScheme.primary else PocketGreen,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (!mine && m.content.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(m.content))
                                                copied = true
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize().size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                contentDescription = "Copy reply",
                                                tint = if (copied) PocketGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                                if (mine) {
                                    Text(
                                        text = m.content.ifEmpty { "…" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                } else {
                                    MarkdownText(
                                        markdown = m.content.ifEmpty { "…" },
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (busy && !gotFirstToken) {
                Text(
                    text = "Generating… ${waitSeconds}s",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = ExpressiveMonoFontFamily,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (error.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = {
                    Text(
                        if (engineOnline) "Message the local model…" else "Start engine above first…",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                enabled = !busy,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    enabled = engineOnline && !busy && input.isNotBlank(),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    onClick = { sendQuickMessage(input) },
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send", style = MaterialTheme.typography.labelLarge)
                }
                if (busy) {
                    OutlinedButton(
                        onClick = { job?.cancel() },
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
