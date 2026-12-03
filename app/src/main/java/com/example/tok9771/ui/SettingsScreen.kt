package com.example.tok9771.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tok9771.Notifier
import com.example.tok9771.Prefs
import com.example.tok9771.R
import com.example.tok9771.Scheduler
import com.example.tok9771.SendTiming
import com.example.tok9771.UpdateHub
import com.example.tok9771.Updater
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun SettingsScreen(
    tick: Int,
    onRefresh: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    snackbar: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    remember { UpdateHub.restore(context) }

    val date = remember(tick) { Prefs.getNextTokenDate(context) }
    val expiryMinute = remember(tick) { Prefs.getExpiryMinute(context) }
    val autoSend = remember(tick) { Prefs.isAutoSendEnabled(context) }
    val sendMinute = remember(tick) { Prefs.getSendMinute(context) }
    val followSmsExpiry = remember(tick) { Prefs.isFollowSmsExpiryEnabled(context) }
    val usingSmsExpiry = followSmsExpiry && expiryMinute != null
    val effectiveSend = remember(tick) { Scheduler.effectiveSendMinute(context) }
    val remindersOn = remember(tick) { Prefs.areRemindersEnabled(context) }
    val reminderMinutes = remember(tick) { Prefs.getReminderMinutes(context) }
    val effectiveReminders = remember(tick) { Scheduler.effectiveReminderMinutes(context) }
    val autoUpdateCheck = remember(tick) { Prefs.isAutoUpdateCheckEnabled(context) }
    val updateSource = remember(tick) { Prefs.getUpdateUrl(context) }
    val pendingUpdate = UpdateHub.pending
    val updateBannerVisible = pendingUpdate != null &&
        pendingUpdate.versionCode > UpdateHub.dismissedCode

    val exactAllowed = remember(tick) { Scheduler.canUseExactAlarms(context) }
    val batteryUnrestricted = remember(tick) {
        context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(56.dp)
                        .background(haloBrush(TokPalette.Violet), CircleShape)
                )
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CutCornerShape(11.dp))
                        .background(neonBrush())
                        .padding(1.5.dp)
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(CutCornerShape(10.dp))
                            .background(Color(0xFF060D16)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_logo_mark),
                            contentDescription = null,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.size(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "CONFIG // CONTROL",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "TOK//9771 · v${Updater.currentVersionName(context)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    letterSpacing = 0.6.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ----- automation ----------------------------------------------------
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader("Automation")

                SettingSwitch(
                    title = "Auto-send \"TOK\"",
                    subtitle = if (usingSmsExpiry) {
                        "Sends at ${Scheduler.formatMinute(effectiveSend)} " +
                            "(${SendTiming.EXPIRY_DELAY_MINUTES} min after expiry)"
                    } else {
                        "Sends at ${Scheduler.formatMinute(effectiveSend)} on the token day"
                    },
                    checked = autoSend,
                    onCheckedChange = { enabled ->
                        Prefs.setAutoSendEnabled(context, enabled)
                        Scheduler.reschedule(context)
                        onRefresh()
                    }
                )

                HorizontalDivider()

                SettingSwitch(
                    title = "Follow the time in the SMS",
                    subtitle = if (expiryMinute != null) {
                        "Use \"valid until ${Scheduler.formatMinute(expiryMinute)}\" for send " +
                            "and reminder times"
                    } else {
                        "No expiry time in the current SMS, fixed times are used"
                    },
                    checked = followSmsExpiry,
                    onCheckedChange = { enabled ->
                        Prefs.setFollowSmsExpiryEnabled(context, enabled)
                        Scheduler.reschedule(context)
                        onRefresh()
                    }
                )

                OutlinedButton(
                    onClick = {
                        openTimePicker(context, sendMinute) { minute ->
                            Prefs.setSendMinute(context, minute)
                            Scheduler.reschedule(context)
                            onRefresh()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (usingSmsExpiry) {
                            "Fallback send time (${Scheduler.formatMinute(sendMinute)})"
                        } else {
                            "Change auto-send time (${Scheduler.formatMinute(sendMinute)})"
                        }
                    )
                }

                HorizontalDivider()

                SettingSwitch(
                    title = "Reminders",
                    subtitle = if (usingSmsExpiry) {
                        "${effectiveReminders.size} reminder(s), 1 hour and 15 minutes before expiry"
                    } else {
                        "${effectiveReminderCount(remindersOn, reminderMinutes)} reminder(s) on the token day"
                    },
                    checked = remindersOn,
                    onCheckedChange = { enabled ->
                        Prefs.setRemindersEnabled(context, enabled)
                        Scheduler.reschedule(context)
                        onRefresh()
                    }
                )

                if (remindersOn) {
                    if (usingSmsExpiry && expiryMinute != null) {
                        effectiveReminders.sorted().forEach { minute ->
                            val minutesBefore = expiryMinute - minute
                            ReminderRow(
                                minute = minute,
                                detail = when (minutesBefore) {
                                    60 -> "1 hour before expiry"
                                    15 -> "15 minutes before expiry"
                                    else -> "$minutesBefore minutes before expiry"
                                },
                                onRemove = null
                            )
                        }
                        Text(
                            "Turn off \"Follow the time in the SMS\" to choose your own reminder " +
                                "times.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        reminderMinutes.sorted().forEach { minute ->
                            ReminderRow(
                                minute = minute,
                                detail = "Fixed reminder time",
                                onRemove = {
                                    Prefs.removeReminderMinute(context, minute)
                                    Scheduler.reschedule(context)
                                    onRefresh()
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                openTimePicker(context, 8 * 60) { minute ->
                                    Prefs.addReminderMinute(context, minute)
                                    Scheduler.reschedule(context)
                                    onRefresh()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Add reminder time")
                        }
                    }
                }
            }
        }

        // ----- token date -----------------------------------------------------
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Next token")
                Text(
                    date?.format(Prefs.dateFormatter) ?: "No date saved",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (date != null && expiryMinute != null) {
                    Text(
                        "Valid until ${Scheduler.formatMinute(expiryMinute)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            openDatePicker(context, date ?: LocalDate.now()) { picked ->
                                Prefs.setManualDate(context, picked)
                                Scheduler.reschedule(context)
                                onRefresh()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Filled.DateRange,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(if (date == null) "Set date" else "Change date")
                    }
                    if (date != null) {
                        TextButton(
                            onClick = {
                                Prefs.clearDate(context)
                                Scheduler.reschedule(context)
                                onRefresh()
                            }
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text("Clear")
                        }
                    }
                }
            }
        }

        // ----- permissions ----------------------------------------------------
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Permissions & reliability")

                StatusRow(
                    label = "Receive SMS",
                    detail = "Reads the message from 9771",
                    ok = hasPermission(context, Manifest.permission.RECEIVE_SMS)
                )
                StatusRow(
                    label = "Read SMS inbox",
                    detail = "Finds a token SMS from before install",
                    ok = hasPermission(context, Manifest.permission.READ_SMS)
                )
                StatusRow(
                    label = "Send SMS",
                    detail = "Sends TOK to 9771",
                    ok = hasPermission(context, Manifest.permission.SEND_SMS)
                )
                StatusRow(
                    label = "Notifications",
                    detail = "Reminders and send results",
                    ok = Build.VERSION.SDK_INT < 33 ||
                        hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                )
                StatusRow(
                    label = "Exact alarms",
                    detail = "Keeps the send on time",
                    ok = exactAllowed
                )
                StatusRow(
                    label = "Background activity",
                    detail = "Stops the system from delaying the send",
                    ok = batteryUnrestricted
                )

                GradientButton(
                    text = "Grant SMS & notification permissions",
                    onClick = onRequestPermissions
                )

                if (Build.VERSION.SDK_INT >= 31 && !exactAllowed) {
                    OutlinedButton(
                        onClick = onOpenExactAlarmSettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow exact alarms (recommended)")
                    }
                }

                if (!batteryUnrestricted) {
                    OutlinedButton(
                        onClick = {
                            try {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            } catch (_: Exception) {
                                context.startActivity(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow background (battery) access")
                    }
                }

                OutlinedButton(
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text("Open app settings")
                }

                Text(
                    "On Xiaomi, Huawei, Oppo, Vivo and Samsung phones, also disable battery " +
                        "optimisation for Tok 9771.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ----- notifications --------------------------------------------------
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Notifications")
                Text(
                    "Send a sample reminder to check that notifications are allowed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = {
                        Notifier.show(
                            context,
                            5_555,
                            Notifier.CHANNEL_REMINDERS,
                            "Test reminder",
                            "This is how token reminders will look.",
                            bigText = "Test notification from Tok 9771. On the token day you " +
                                "will get reminders like this, and \"TOK\" is sent to 9771 " +
                                "automatically after the token expires."
                        )
                        Prefs.addLog(context, "Test notification shown")
                        onRefresh()
                        scope.launch { snackbar.showSnackbar("Test notification sent") }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Filled.Notifications,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text("Test notification")
                }
            }
        }

        // ----- app updates ----------------------------------------------------
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("App updates")

                SettingSwitch(
                    title = "Automatic update check",
                    subtitle = "Checks the channel about once an hour when the app opens",
                    checked = autoUpdateCheck,
                    onCheckedChange = { enabled ->
                        Prefs.setAutoUpdateCheckEnabled(context, enabled)
                        onRefresh()
                    }
                )

                HorizontalDivider()

                when {
                    pendingUpdate != null && updateBannerVisible -> Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PulseDot(color = TokPalette.Green, size = 6.dp)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            "v${pendingUpdate.versionName} is ready to install",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TokPalette.Green,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    else -> Text(
                        if (updateSource.isBlank()) {
                            "No update source linked yet. Set it in the Update center on Home."
                        } else {
                            "Channel linked. No newer build is waiting."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (updateSource.isNotBlank()) {
                    Text(
                        updateSource,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (updateSource.isBlank()) {
                            scope.launch {
                                snackbar.showSnackbar(
                                    "Set an update URL in the Update center on Home first"
                                )
                            }
                        } else {
                            scope.launch {
                                val result = runCatching { UpdateHub.check(context) }
                                result.onSuccess { info ->
                                    snackbar.showSnackbar(
                                        if (info != null) {
                                            "Version ${info.versionName} is available"
                                        } else {
                                            "You are on the latest version"
                                        }
                                    )
                                }.onFailure { failure ->
                                    snackbar.showSnackbar(
                                        failure.message ?: "Could not check for updates"
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text("Check for updates now")
                }
            }
        }

        // ----- about ----------------------------------------------------------
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionHeader("About")
                Text(
                    "TOK//9771 · version ${Updater.currentVersionName(context)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Offline app. Reads SMS from 9771, reminds you before the token expires, " +
                        "and sends TOK automatically shortly after expiry.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ReminderRow(
    minute: Int,
    detail: String,
    onRemove: (() -> Unit)?
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            Scheduler.formatMinute(minute),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        if (onRemove != null) {
            TextButton(onClick = onRemove) { Text("Remove") }
        }
    }
}

private fun effectiveReminderCount(enabled: Boolean, minutes: Set<Int>): Int =
    if (enabled) minutes.size else 0
