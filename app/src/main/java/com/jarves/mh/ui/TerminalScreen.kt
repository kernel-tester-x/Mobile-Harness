package com.jarves.mh.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarves.mh.R
import com.jarves.mh.ui.glass.Capsule
import com.jarves.mh.ui.glass.Feel
import com.jarves.mh.ui.glass.Squircle
import com.jarves.mh.ui.glass.artefactGlass
import com.jarves.mh.ui.glass.rememberFeel
import com.jarves.mh.ui.theme.AppThemeMode
import com.jarves.mh.ui.theme.Candy
import com.jarves.mh.ui.theme.ClearType
import com.jarves.mh.ui.theme.ExpressiveMonoFontFamily
import com.jarves.mh.ui.theme.PocketGreen
import com.jarves.mh.ui.theme.clear
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(
    lines: List<TerminalOutputLine>,
    isRunning: Boolean,
    onRun: (String) -> Unit,
    onInput: (String) -> Unit = {},
    onInterrupt: (() -> Unit)? = null,
    onClear: () -> Unit,
    onToggleTheme: () -> Unit,
    themeMode: AppThemeMode,
    title: String = stringResource(R.string.ws_terminal_linux_title),
    subtitle: String = stringResource(R.string.ws_terminal_linux_subtitle),
    liveOutput: String = "",
    currentCommand: String? = null,
    commandDraft: String? = null,
    onCommandDraftConsumed: () -> Unit = {},
    promptPath: String = "/workspace",
    onStop: (() -> Unit)? = null,
    showThemeAction: Boolean = false,
    showQuickCommands: Boolean = true,
    compactHeader: Boolean = false,
) {
    val feel = rememberFeel()
    val c = clear
    var commandInput by remember { mutableStateOf(TextFieldValue()) }
    var commandHistory by remember { mutableStateOf(emptyList<String>()) }
    var historyIndex by remember { mutableStateOf(-1) }
    var altActive by rememberSaveable { mutableStateOf(false) }
    var ctrlActive by rememberSaveable { mutableStateOf(false) }
    val terminalScrollState = rememberScrollState()
    val inputFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val scope = rememberCoroutineScope()
    val terminalPromptPath = if (promptPath == "/workspace") "~" else "~${promptPath.removePrefix("/workspace")}"
    val openTerminalKeyboard = {
        inputFocusRequester.requestFocus()
        scope.launch {
            delay(80)
            keyboardController?.show()
        }
    }
    val submitCommand = {
        if (commandInput.text.isNotBlank()) {
            feel(Feel.Tap)
            val submitted = commandInput.text
            if (isRunning) {
                onInput(submitted)
            } else {
                onRun(submitted)
                commandHistory = (commandHistory + submitted).takeLast(50)
                historyIndex = -1
            }
            commandInput = TextFieldValue()
        }
    }

    LaunchedEffect(commandDraft) {
        if (!commandDraft.isNullOrBlank()) {
            commandInput = TextFieldValue(commandDraft, TextRange(commandDraft.length))
            historyIndex = -1
            onCommandDraftConsumed()
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { terminalScrollState.maxValue }
            .collect { maxValue ->
                terminalScrollState.scrollTo(maxValue)
            }
    }
    LaunchedEffect(lines.size, isRunning, commandInput.text.length) {
        delay(100)
        terminalScrollState.scrollTo(terminalScrollState.maxValue)
    }

    val quickCommands = listOf(
        "uname -a",
        "ls -la",
        "pwd",
        "node -v",
        "python3 --version",
        "df -h",
        "free -m",
        "claude --version",
    )

    Scaffold(
        containerColor = Color.Transparent,
        modifier = if (compactHeader) Modifier else Modifier.statusBarsPadding(),
        topBar = {
            if (compactHeader) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .artefactGlass(
                                    shape = Squircle(13.dp),
                                    wash = Candy.Sky.copy(alpha = 0.16f),
                                    blur = 8.dp,
                                    lensHeight = 8.dp,
                                    lensAmount = 12.dp,
                                    rimColor = Candy.Sky.copy(alpha = 0.40f),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Terminal, contentDescription = null, tint = Candy.Sky, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, style = ClearType.BodyStrong, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(subtitle, style = ClearType.Caption, color = c.inkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (isRunning) {
                            (onStop ?: onInterrupt)?.let { stop ->
                                TerminalStopChip(onClick = {
                                    feel(Feel.Reject)
                                    stop()
                                })
                                Spacer(Modifier.width(6.dp))
                            }
                        }
                        IconButton(
                            onClick = {
                                feel(Feel.Tap)
                                onClear()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("terminal_clear_button"),
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.ws_terminal_clear_output), tint = c.inkSoft, modifier = Modifier.size(20.dp))
                        }
                        if (showThemeAction) {
                            IconButton(
                                onClick = {
                                    feel(Feel.Tick)
                                    onToggleTheme()
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = stringResource(R.string.theme_toggle),
                                    tint = c.inkSoft,
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = c.line)
                }
            } else {
                TopAppBar(
                    modifier = Modifier.padding(top = 6.dp),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .artefactGlass(
                                        shape = Squircle(13.dp),
                                        wash = Candy.Sky.copy(alpha = 0.16f),
                                        blur = 8.dp,
                                        lensHeight = 8.dp,
                                        lensAmount = 12.dp,
                                        rimColor = Candy.Sky.copy(alpha = 0.40f),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Terminal,
                                    contentDescription = null,
                                    tint = Candy.Sky,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(title, style = ClearType.Title, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(subtitle, style = ClearType.Caption, color = c.inkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    },
                    actions = {
                        if (isRunning) {
                            (onStop ?: onInterrupt)?.let { stop ->
                                TerminalStopChip(onClick = {
                                    feel(Feel.Reject)
                                    stop()
                                })
                            }
                        }
                        IconButton(
                            onClick = {
                                feel(Feel.Tap)
                                onClear()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("terminal_clear_button"),
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.ws_terminal_clear_output), tint = c.inkSoft)
                        }
                        if (showThemeAction) {
                            IconButton(
                                onClick = {
                                    feel(Feel.Tick)
                                    onToggleTheme()
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = stringResource(R.string.theme_toggle),
                                    tint = c.inkSoft,
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
        ) {
            if (showQuickCommands && !keyboardVisible) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickCommands.forEach { cmd ->
                        Box(
                            modifier = Modifier
                                .artefactGlass(
                                    shape = Capsule,
                                    wash = if (c.dark) c.capsule else c.glass,
                                    blur = 8.dp,
                                    lensHeight = 6.dp,
                                    lensAmount = 10.dp,
                                    rimColor = c.rim,
                                )
                                .clickable {
                                    feel(Feel.Tap)
                                    onRun(cmd)
                                }
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = cmd,
                                fontFamily = ExpressiveMonoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = c.ink,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            val isDark = when (themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val terminalWash = if (isDark) Color(0xFF0A0F1D).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.76f)
            val promptGreen = if (isDark) PocketGreen else Color(0xFF0D7A3E)
            val commandTextColor = if (isDark) Color(0xFFF0F6FC) else c.ink
            val outputTextColor = if (isDark) Color(0xFFD5DCE8) else c.ink
            val emptyStateColor = if (isDark) Color(0xFF94A3B8) else c.inkSoft

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .artefactGlass(
                        shape = Squircle(26.dp),
                        wash = terminalWash,
                        blur = 14.dp,
                        lensHeight = 12.dp,
                        lensAmount = 16.dp,
                        rimColor = if (isDark) c.rim else c.line,
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(terminalScrollState)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (lines.isEmpty()) {
                                Text(
                                    stringResource(R.string.workspace_terminal_ready),
                                    fontFamily = ExpressiveMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = emptyStateColor,
                                )
                            }

                            lines.forEach { item ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TerminalCommandPrompt(promptPath = terminalPromptPath, command = item.command, isDark = isDark)
                                    if (item.output.isNotEmpty()) {
                                        Text(
                                            text = sanitizeTerminalOutput(item.output),
                                            fontFamily = ExpressiveMonoFontFamily,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp,
                                            color = if (item.exitCode != 0) Candy.Tomato else outputTextColor,
                                            modifier = Modifier.padding(start = 8.dp),
                                        )
                                    }
                                }
                            }

                            if (isRunning && currentCommand != null) {
                                TerminalCommandPrompt(promptPath = terminalPromptPath, command = currentCommand, isDark = isDark)
                            }

                            if (liveOutput.isNotBlank()) {
                                Text(
                                    sanitizeTerminalOutput(liveOutput),
                                    fontFamily = ExpressiveMonoFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = outputTextColor,
                                )
                            }
                        }
                    }

                    run {
                        val prefix = if (isRunning) "" else "root@pocket:$terminalPromptPath# "
                        val prefixVisualTransformation = remember(prefix, isDark) {
                            VisualTransformation { text ->
                                val transformed = buildAnnotatedString {
                                    withStyle(SpanStyle(color = promptGreen, fontWeight = FontWeight.Bold)) {
                                        append(prefix)
                                    }
                                    withStyle(SpanStyle(color = commandTextColor, fontWeight = FontWeight.SemiBold)) {
                                        append(text.text)
                                    }
                                }
                                val offsetMapping = object : OffsetMapping {
                                    override fun originalToTransformed(offset: Int): Int =
                                        (offset + prefix.length).coerceIn(0, prefix.length + text.length)

                                    override fun transformedToOriginal(offset: Int): Int =
                                        (offset - prefix.length).coerceIn(0, text.length)
                                }
                                TransformedText(transformed, offsetMapping)
                            }
                        }

                        BasicTextField(
                            value = commandInput,
                            onValueChange = { next ->
                                if (ctrlActive && next.text.length > commandInput.text.length) {
                                    val inserted = next.text.substring(
                                        commandInput.selection.start.coerceAtMost(next.text.length),
                                        next.selection.end.coerceAtMost(next.text.length),
                                    )
                                    if (inserted.any { it.equals('c', ignoreCase = true) }) {
                                        if (isRunning) {
                                            onInterrupt?.invoke()
                                        } else {
                                            commandInput = TextFieldValue()
                                        }
                                        ctrlActive = false
                                    } else {
                                        commandInput = next
                                        ctrlActive = false
                                    }
                                } else {
                                    commandInput = next
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(inputFocusRequester)
                                .testTag("terminal_command_input"),
                            singleLine = false,
                            visualTransformation = prefixVisualTransformation,
                            cursorBrush = SolidColor(promptGreen),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = ExpressiveMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = commandTextColor,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = { submitCommand() },
                                onDone = { submitCommand() },
                                onGo = { submitCommand() },
                            ),
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TerminalKeyButton("↑", stringResource(R.string.ws_terminal_previous_command)) {
                    feel(Feel.Tick)
                    commandHistory.getOrNull(if (historyIndex < 0) commandHistory.lastIndex else (historyIndex - 1).coerceAtLeast(0))?.let {
                        historyIndex = if (historyIndex < 0) commandHistory.lastIndex else (historyIndex - 1).coerceAtLeast(0)
                        commandInput = TextFieldValue(it, TextRange(it.length))
                    }
                }
                TerminalKeyButton("↓", stringResource(R.string.ws_terminal_next_command)) {
                    feel(Feel.Tick)
                    if (historyIndex >= 0) {
                        historyIndex = (historyIndex + 1).takeIf { it < commandHistory.size } ?: -1
                        commandInput = TextFieldValue(commandHistory.getOrNull(historyIndex) ?: "", TextRange((commandHistory.getOrNull(historyIndex) ?: "").length))
                    }
                }
                TerminalIconKeyButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.ws_terminal_cursor_left)) {
                    feel(Feel.Tick)
                    commandInput = commandInput.copy(selection = TextRange((commandInput.selection.start - 1).coerceAtLeast(0)))
                }
                TerminalIconKeyButton(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.ws_terminal_cursor_right)) {
                    feel(Feel.Tick)
                    commandInput = commandInput.copy(selection = TextRange((commandInput.selection.end + 1).coerceAtMost(commandInput.text.length)))
                }
                TerminalKeyButton("ALT", stringResource(R.string.ws_terminal_alt_modifier), active = altActive, fixedWidth = true) {
                    feel(Feel.Tick)
                    altActive = !altActive
                }
                TerminalKeyButton("ESC", stringResource(R.string.ws_terminal_escape)) {
                    feel(Feel.Tap)
                    commandInput = TextFieldValue()
                }
                TerminalKeyButton("CTRL", stringResource(R.string.ws_terminal_ctrl_modifier), active = ctrlActive, fixedWidth = true) {
                    feel(Feel.Tick)
                    ctrlActive = !ctrlActive
                    if (ctrlActive) openTerminalKeyboard()
                }
            }
        }
    }
}

@Composable
private fun TerminalKeyButton(
    label: String,
    description: String,
    active: Boolean = false,
    fixedWidth: Boolean = false,
    onClick: () -> Unit,
) {
    val c = clear
    Box(
        modifier = Modifier
            .height(38.dp)
            .then(if (fixedWidth) Modifier.width(82.dp) else Modifier)
            .artefactGlass(
                shape = Capsule,
                wash = if (active) Candy.Sky.copy(alpha = 0.85f) else if (c.dark) c.capsule else c.glass,
                blur = 8.dp,
                lensHeight = 6.dp,
                lensAmount = 10.dp,
                rimColor = if (active) Color.White.copy(alpha = 0.45f) else c.rim,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (active) "$label ✓" else label,
            fontFamily = ExpressiveMonoFontFamily,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) Color.White else c.ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun TerminalIconKeyButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    val c = clear
    Box(
        modifier = Modifier
            .size(38.dp)
            .artefactGlass(
                shape = CircleShape,
                wash = if (c.dark) c.capsule else c.glass,
                blur = 8.dp,
                lensHeight = 6.dp,
                lensAmount = 10.dp,
                rimColor = c.rim,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = c.ink, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun TerminalCommandPrompt(promptPath: String, command: String, isDark: Boolean = true) {
    val promptGreen = if (isDark) PocketGreen else Color(0xFF0D7A3E)
    val commandColor = if (isDark) Color(0xFFF0F6FC) else clear.ink
    val promptText = remember(promptPath, command, isDark) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = promptGreen, fontWeight = FontWeight.Bold)) {
                append("root@pocket:$promptPath# ")
            }
            withStyle(SpanStyle(color = commandColor, fontWeight = FontWeight.SemiBold)) {
                append(command)
            }
        }
    }
    Text(
        text = promptText,
        modifier = Modifier.fillMaxWidth(),
        fontFamily = ExpressiveMonoFontFamily,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        softWrap = true,
    )
}

@Composable
private fun TerminalStopChip(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(Capsule)
            .background(Candy.Tomato.copy(alpha = 0.22f))
            .artefactGlass(
                shape = Capsule,
                wash = Candy.Tomato.copy(alpha = 0.24f),
                blur = 6.dp,
                lensHeight = 6.dp,
                lensAmount = 10.dp,
                rimColor = Candy.Tomato.copy(alpha = 0.55f),
            )
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Stop, contentDescription = null, tint = Candy.Tomato, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                stringResource(R.string.chat_stop),
                style = ClearType.Caption,
                fontWeight = FontWeight.Bold,
                color = Candy.Tomato,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
