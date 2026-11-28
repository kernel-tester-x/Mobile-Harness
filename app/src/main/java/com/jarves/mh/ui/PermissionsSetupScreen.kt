package com.jarves.mh.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.jarves.mh.accessibility.AgentAccessibilityService
import com.jarves.mh.ui.theme.KintixAmbientCanvas
import com.jarves.mh.ui.theme.PocketGreen

private fun areNotificationsGranted(context: Context): Boolean {
    val runtimeOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    return runtimeOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
}

internal fun isAccessibilityEnabled(context: Context): Boolean {
    if (AgentAccessibilityService.isRunning()) return true
    val enabled = runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
    }.getOrNull().orEmpty()
    return enabled.contains(AgentAccessibilityService::class.java.simpleName, ignoreCase = true)
}

@Composable
fun PermissionsSetupScreen(
    onContinue: () -> Unit,
) {
    val context = LocalContext.current
    val resumeTick = rememberOnResumeTick()
    var actionTick by remember { mutableIntStateOf(0) }
    val refreshKey = resumeTick + actionTick

    val allFilesGranted = remember(refreshKey) {
        Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()
    }
    val notificationsGranted = remember(refreshKey) {
        areNotificationsGranted(context)
    }
    val accessibilityGranted = remember(refreshKey) {
        isAccessibilityEnabled(context)
    }
    val writeSettingsGranted = remember(refreshKey) {
        Settings.System.canWrite(context)
    }

    var notificationPrompted by rememberSaveable { mutableStateOf(false) }

    val openNotifSettings = {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        actionTick++
        if (!granted && !areNotificationsGranted(context)) {
            openNotifSettings()
        }
    }

    val settingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        actionTick++
    }

    val grantedCount = listOf(
        allFilesGranted,
        notificationsGranted,
        accessibilityGranted,
        writeSettingsGranted,
    ).count { it }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        KintixAmbientCanvas {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ExpressiveHeroCard(accent = if (grantedCount == 4) PocketGreen else MaterialTheme.colorScheme.primary) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Kintix Studio Permissions",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    "Updates instantly when granted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            ExpressiveStatusPill(
                                label = "$grantedCount / 4",
                                dotColor = if (grantedCount >= 3) PocketGreen else MaterialTheme.colorScheme.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { grantedCount / 4f },
                            color = if (grantedCount == 4) PocketGreen else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        )
                        Text(
                            "Grant these permissions once so Local AI, file imports, background downloads, and screen automation work seamlessly.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                PermCard(
                    icon = Icons.Default.FolderOpen,
                    title = "All Files Access",
                    desc = if (allFilesGranted) "Granted — AI models, attachments & backups ready" else "Needed to read & save AI models, backups, and device files",
                    done = allFilesGranted,
                    testTag = "perm_all_files_button",
                    onClick = {
                        runCatching {
                            settingsLauncher.launch(
                                Intent(
                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:${context.packageName}"),
                                ),
                            )
                        }
                    },
                )
                PermCard(
                    icon = Icons.Default.NotificationsActive,
                    title = "Notifications",
                    desc = if (notificationsGranted) "Granted — keeps Local AI & background tasks alive" else "Keeps Local AI engine & model downloads running reliably",
                    done = notificationsGranted,
                    testTag = "perm_notifications_button",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= 33 && !notificationPrompted && !notificationsGranted) {
                            notificationPrompted = true
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openNotifSettings()
                        }
                    },
                )
                PermCard(
                    icon = Icons.Default.AccessibilityNew,
                    title = "Accessibility Screen Control",
                    desc = if (accessibilityGranted) "Enabled — screen automation active on 127.0.0.1:8081" else "Optional: enables AI screen reading & hands-free UI automation",
                    done = accessibilityGranted,
                    testTag = "perm_accessibility_button",
                    onClick = {
                        runCatching {
                            settingsLauncher.launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }
                    },
                )
                PermCard(
                    icon = Icons.Default.Tune,
                    title = "Modify System Settings",
                    desc = if (writeSettingsGranted) "Granted — system controls ready" else "Optional: lets automation adjust brightness or screen rotation",
                    done = writeSettingsGranted,
                    testTag = "perm_write_settings_button",
                    onClick = {
                        runCatching {
                            settingsLauncher.launch(
                                Intent(
                                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                    Uri.parse("package:${context.packageName}"),
                                ),
                            )
                        }
                    },
                )

                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onContinue,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("permissions_continue_button"),
                ) {
                    Text(
                        if (grantedCount == 4) "All Set — Continue" else "Continue to Kintix Studio",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun PermCard(
    icon: ImageVector,
    title: String,
    desc: String,
    done: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (done) PocketGreen.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = tween(220),
        label = "permCardBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (done) PocketGreen.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        animationSpec = tween(220),
        label = "permCardBorder",
    )
    ExpressiveTonalCard(
        containerColor = bgColor,
        borderColor = borderColor,
        cornerRadius = 24.dp,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        if (done) PocketGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        RoundedCornerShape(13.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (done) Icons.Default.Check else icon,
                    contentDescription = null,
                    tint = if (done) PocketGreen else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                Text(
                    desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (done) PocketGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (done) {
                ExpressiveStatusPill(
                    label = "Granted",
                    dotColor = PocketGreen,
                    onClick = onClick,
                    modifier = Modifier.testTag(testTag),
                )
            } else {
                OutlinedButton(
                    onClick = onClick,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(testTag),
                ) {
                    Text("Allow", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
