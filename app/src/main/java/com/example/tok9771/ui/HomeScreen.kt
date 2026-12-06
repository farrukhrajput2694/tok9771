@file:OptIn(ExperimentalLayoutApi::class)

package com.example.tok9771.ui

import android.Manifest
import android.os.Build
import android.os.PowerManager
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tok9771.AutoSendReceiver
import com.example.tok9771.Prefs
import com.example.tok9771.R
import com.example.tok9771.Scheduler
import com.example.tok9771.SendTiming
import com.example.tok9771.SenderFilter
import com.example.tok9771.SmsInbox
import com.example.tok9771.TokenSmsMatcher
import com.example.tok9771.UpdateHub
import com.example.tok9771.UpdateInstaller
import com.example.tok9771.Updater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    tick: Int,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenUpdates: () -> Unit,
    snackbar: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val date = remember(tick) { Prefs.getNextTokenDate(context) }
    val expiryMinute = remember(tick) { Prefs.getExpiryMinute(context) }
    val tokenNumber = remember(tick) { Prefs.getTokenNumber(context) }
    val vehicle = remember(tick) { Prefs.getVehicleNumber(context) }
    val amount = remember(tick) { Prefs.getAmountRupees(context) }
    val lastBody = remember(tick) { Prefs.getLastSmsBody(context) }
    val receivedAt = remember(tick) { Prefs.getLastReceivedAt(context) }
    val effectiveSend = remember(tick) { Scheduler.effectiveSendMinute(context) }
    val reminders = remember(tick) { Scheduler.effectiveReminderMinutes(context) }
    val followSmsTime = remember(tick) { Scheduler.isUsingSmsExpiry(context) }
    val autoSendOn = remember(tick) { Prefs.isAutoSendEnabled(context) }
    val sentForDate = date != null && Prefs.isAlreadySentFor(context, date)
    val logs = remember(tick) { Prefs.getLogs(context) }

    // Update on refresh/tick (not every second) to avoid constant recomposition/jank.
    val now = remember(tick) { LocalDateTime.now() }

    var confirmSend by remember { mutableStateOf(false) }
    val today = now.toLocalDate()
    val daysToDate = date?.let { ChronoUnit.DAYS.between(today, it) } ?: 0
    val expiryDateTime = if (date != null && expiryMinute != null) {
        date.atTime(expiryMinute / 60, expiryMinute % 60)
    } else {
        null
    }
    val sendDateTime = date?.atTime(effectiveSend / 60, effectiveSend % 60)

    val missingSetup = remember(tick) {
        buildList {
            if (!hasPermission(context, Manifest.permission.RECEIVE_SMS)) add("Receive SMS")
            if (!hasPermission(context, Manifest.permission.READ_SMS)) add("Read SMS")
            if (!hasPermission(context, Manifest.permission.SEND_SMS)) add("Send SMS")
            if (Build.VERSION.SDK_INT >= 33 &&
                !hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            ) {
                add("Notifications")
            }
            if (!Scheduler.canUseExactAlarms(context)) add("Exact alarms")
            val batteryOk = context.getSystemService(PowerManager::class.java)
                ?.isIgnoringBatteryOptimizations(context.packageName) ?: true
            if (!batteryOk) add("Background activity")
        }
    }
    var scanning by remember { mutableStateOf(false) }

    fun scanInbox() {
        if (scanning) return
        if (!SmsInbox.hasReadPermission(context)) {
            Prefs.addLog(context, "Inbox scan failed: Read SMS permission is not granted")
            scope.launch {
                snackbar.showSnackbar("Read SMS permission is missing - grant it in Settings.")
            }
            return
        }
        scanning = true
        scope.launch {
            val scan = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                SmsInbox.scan(context)
            }
            val recent = scan.messages
            if (recent.isEmpty()) {
                if (scan.error != null) {
                    Prefs.addLog(context, "Inbox scan could not read SMS: ${scan.error}")
                    snackbar.showSnackbar("Could not read SMS: ${scan.error}. See Activity log.")
                } else {
                    Prefs.addLog(context, "Inbox scan found no SMS messages")
                    snackbar.showSnackbar("No SMS messages found in the inbox.")
                }
                scanning = false
                return@launch
            }

            val match = TokenSmsMatcher.findNewestToken(recent)
            if (match != null) {
                Prefs.saveTokenDate(context, match.details, match.record.body, match.record.timestampMillis)
                Scheduler.reschedule(context)
                onRefresh()
                val senderLabel = match.record.sender ?: "unknown"
                val source = if (match.fromKnownSender) "" else " (sender $senderLabel)"
                Prefs.addLog(context, "Inbox scan saved token for ${match.details.date.format(Prefs.dateFormatter)}$source")
            } else {
                val recent9771 = recent.firstOrNull { SenderFilter.is9771(it.sender) }
                if (recent9771 != null) {
                    Prefs.addLog(context, "Inbox scan: 9771 SMS has no token date: ${recent9771.body.take(160)}")
                    snackbar.showSnackbar("9771 SMS found but no token date. See Activity log.")
                } else {
                    Prefs.addLog(context, "Inbox scan: no 9771 token SMS. Recent: ${TokenSmsMatcher.describeRecent(recent)}")
                    snackbar.showSnackbar("No 9771 token SMS found. See Activity log.")
                }
            }
            scanning = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (date == null) {
            EmptyHeroCard(
                onScan = { scanInbox() },
                onSetDate = {
                    openDatePicker(context, LocalDate.now()) { picked ->
                        Prefs.setManualDate(context, picked)
                        Scheduler.reschedule(context)
                        onRefresh()
                    }
                }
            )
        } else {
            HeroCard(
                date = date,
                daysToDate = daysToDate,
                pill = when {
                    sentForDate -> "SENT"
                    date.isBefore(today) -> "PASSED"
                    date == today -> "TODAY"
                    daysToDate == 1L -> "TOMORROW"
                    else -> "IN $daysToDate DAYS"
                },
                headlineLabel = when {
                    sentForDate -> "STATUS"
                    expiryDateTime != null && now.isBefore(expiryDateTime) -> "EXPIRES IN"
                    sendDateTime != null && now.isBefore(sendDateTime) -> "AUTO-SEND IN"
                    date.isAfter(today) -> "NEXT TOKEN"
                    else -> "STATUS"
                },
                headline = when {
                    sentForDate -> "TOK sent"
                    expiryDateTime != null && now.isBefore(expiryDateTime) ->
                        formatDuration(Duration.between(now, expiryDateTime))
                    sendDateTime != null && now.isBefore(sendDateTime) ->
                        formatDuration(Duration.between(now, sendDateTime))
                    date.isAfter(today) -> "$daysToDate day(s)"
                    else -> "Window closed"
                },
                supporting = when {
                    sentForDate -> "The automatic send is already done for this date."
                    expiryDateTime != null && now.isBefore(expiryDateTime) ->
                        "Valid until ${Scheduler.formatMinute(expiryMinute!!)} on " +
                            date.format(Prefs.dateFormatter)
                    sendDateTime != null && now.isBefore(sendDateTime) ->
                        "TOK goes to 9771 at ${Scheduler.formatMinute(effectiveSend)}"
                    date.isAfter(today) ->
                        "Token date ${date.format(Prefs.dateFormatter)}"
                    else -> "The token time has passed. Send TOK now or set a new date."
                },
                progress = tokenProgress(date, expiryDateTime, receivedAt, now),
                tokenNumber = tokenNumber,
                vehicle = vehicle,
                amount = amount,
                sendLine = when {
                    sentForDate -> "TOK already sent for this date"
                    sendDateTime != null && now.isBefore(sendDateTime) ->
                        "TOK in ${formatDuration(Duration.between(now, sendDateTime))} " +
                            "Â· ${Scheduler.formatMinute(effectiveSend)}"
                    autoSendOn -> "Auto-send is on Â· ${Scheduler.formatMinute(effectiveSend)}"
                    else -> "Auto-send is off"
                },
                onSendNow = { confirmSend = true },
                onScan = { scanInbox() },
                onChangeDate = {
                    openDatePicker(context, date) { picked ->
                        Prefs.setManualDate(context, picked)
                        Scheduler.reschedule(context)
                        onRefresh()
                    }
                }
            )
        }

        if (UpdateHub.bannerVisible) {
            HomeUpdateCard(snackbar = snackbar, onOpenUpdates = onOpenUpdates)
        }

        if (missingSetup.isNotEmpty()) {
            SetupCard(missing = missingSetup, onOpenSettings = onOpenSettings)
        }

        if (date != null) {
            ScheduleCard(
                date = date,
                expiryMinute = expiryMinute,
                reminders = reminders,
                sendMinute = effectiveSend,
                followSmsTime = followSmsTime,
                sent = sentForDate
            )
        }

        RecentActivityCard(logs = logs, onOpenActivity = onOpenActivity)

        if (!UpdateHub.bannerVisible) {
            UpdateStatusCard(onOpenUpdates = onOpenUpdates)
        }

        if (lastBody != null && date != null) {
            HudCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionHeader("Last 9771 message")
                    Text(
                        lastBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
    }

    if (confirmSend) {
        AlertDialog(
            onDismissRequest = { confirmSend = false },
            icon = { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null) },
            title = { Text("Send TOK now?") },
            text = { Text("This immediately sends the SMS \"TOK\" to 9771.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmSend = false
                        context.sendBroadcast(
                            IntentFactory.sendNow(context)
                        )
                        scope.launch { snackbar.showSnackbar("TOK handed to the mobile network.") }
                    }
                ) {
                    Text("Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSend = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HeroCard(
    date: LocalDate,
    daysToDate: Long,
    pill: String,
    headlineLabel: String,
    headline: String,
    supporting: String,
    progress: Float?,
    tokenNumber: String?,
    vehicle: String?,
    amount: Int?,
    sendLine: String,
    onSendNow: () -> Unit,
    onScan: () -> Unit,
    scanning: Boolean = false,
    onChangeDate: () -> Unit
) {
    val accent = when {
        pill == "SENT" -> TokPalette.Green
        pill == "PASSED" -> TokPalette.Pink
        pill == "TODAY" -> TokPalette.Amber
        else -> TokPalette.Cyan
    }
    val shape = RoundedCornerShape(32.dp)


    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.90f)),
        shadowElevation = 12.dp
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFF8FCFF),
                            Color(0xFFEEF7FB),
                            Color(0xFFE7F2F8)
                        )
                    )
                )
        ) {
            // Full-card solid tint (fills entire rounded card, no transparent fade).
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.18f),
                                accent.copy(alpha = 0.08f),
                                TokPalette.Ice.copy(alpha = 0.10f),
                                accent.copy(alpha = 0.12f)
                            )
                        )
                    )
            )
            // Soft animated aura, clipped to card.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(260.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.20f), Color.Transparent)
                        )
                    )
            )
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 22.dp, bottom = 8.dp)
                    .size(170.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(TokPalette.Cyan.copy(alpha = 0.12f), Color.Transparent)
                        )
                    )
            )

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PulseDot(color = accent)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "NEXT TOKEN",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            date.format(Prefs.dateFormatter).uppercase(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    StatusPill(label = pill, color = accent)
                }

                // Main focal area
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.70f))
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                headlineLabel.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                            Text(
                                headline,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = when {
                                        headline.length > 10 -> 32.sp
                                        headline.length > 7 -> 40.sp
                                        else -> 50.sp
                                    },
                                    lineHeight = when {
                                        headline.length > 10 -> 36.sp
                                        headline.length > 7 -> 44.sp
                                        else -> 54.sp
                                    },
                                    letterSpacing = (-0.8).sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                supporting,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 20.sp
                            )
                        }

                        Box(contentAlignment = Alignment.Center) {
                            if (progress != null) {
                                ProgressRing(
                                    progress = progress,
                                    color = accent,
                                    modifier = Modifier.size(102.dp)
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = accent.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
                                    modifier = Modifier.size(102.dp)
                                ) {
                                    Column(
                                        Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            when {
                                                daysToDate > 0 -> daysToDate.toString()
                                                daysToDate == 0L -> "0"
                                                else -> "!"
                                            },
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        )
                                        Text(
                                            when {
                                                daysToDate == 1L -> "DAY LEFT"
                                                daysToDate > 1L -> "DAYS LEFT"
                                                daysToDate == 0L -> "TODAY"
                                                else -> "PAST DUE"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            letterSpacing = 0.8.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (tokenNumber != null || vehicle != null || amount != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tokenNumber?.let { InfoChip("Token $it", icon = Icons.Filled.Star) }
                        vehicle?.let { InfoChip(it, icon = Icons.Filled.Place) }
                        amount?.let { InfoChip("Rs $it", icon = Icons.Filled.CheckCircle) }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.75f))
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(28.dp)
                                .background(accent.copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.size(8.dp).background(accent, CircleShape))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            sendLine,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientButton("Send TOK now", onClick = onSendNow)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassButton(
                            text = if (scanning) "Scanning..." else "Scan inbox",
                            onClick = onScan,
                            modifier = Modifier.weight(1f),
                            icon = Icons.Filled.Refresh
                        )
                        GlassButton(
                            text = "Change date",
                            onClick = onChangeDate,
                            modifier = Modifier.weight(1f),
                            icon = Icons.Filled.DateRange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHeroCard(onScan: () -> Unit, scanning: Boolean = false, onSetDate: () -> Unit) {
    val shape = RoundedCornerShape(32.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.90f)),
        shadowElevation = 12.dp
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFF8FCFF), Color(0xFFEEF7FB), Color(0xFFE7F2F8))
                    )
                )
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                TokPalette.Cyan.copy(alpha = 0.18f),
                                TokPalette.Teal.copy(alpha = 0.07f),
                                TokPalette.Ice.copy(alpha = 0.10f),
                                TokPalette.Cyan.copy(alpha = 0.10f)
                            )
                        )
                    )
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(220.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(TokPalette.Cyan.copy(alpha = 0.20f), Color.Transparent)
                        )
                    )
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = TokPalette.Cyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, TokPalette.Cyan.copy(alpha = 0.20f))
                    ) {
                        Box(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(R.drawable.ic_logo_mark),
                                contentDescription = null,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "NO TOKEN YET",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TokPalette.Cyan
                        )
                        Text(
                            "Waiting for your 9771 token",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                Text(
                    "When the 9771 SMS arrives, TOK//9771 reads the date, expiry time, token number and vehicle, then schedules reminders and the automatic TOK send.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 21.sp
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientButton(if (scanning) "Scanning inbox..." else "Scan inbox", onClick = onScan)
                    GlassButton(
                        text = "Set date manually",
                        onClick = onSetDate,
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Filled.DateRange
                    )
                }
            }
        }
    }
}
@Composable
private fun SetupCard(missing: List<String>, onOpenSettings: () -> Unit) {
    HudCard(Modifier.fillMaxWidth(), accent = TokPalette.Amber) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .background(TokPalette.Amber.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = TokPalette.Amber
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Finish setup",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    missing.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onOpenSettings) {
                Text("Review", color = TokPalette.Amber)
            }
        }
    }
}

@Composable
private fun HomeUpdateCard(
    snackbar: SnackbarHostState,
    onOpenUpdates: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val info = UpdateHub.pending ?: return
    val downloading = UpdateInstaller.downloading
    val progress = UpdateInstaller.progress
    val progressKnown = UpdateInstaller.progressKnown
    val downloaded = UpdateInstaller.downloadedFile != null
    val awaitingPermission = UpdateInstaller.awaitingPermission
    val error = UpdateInstaller.error
    val percent = (progress * 100).toInt().coerceIn(0, 100)

    HudCard(Modifier.fillMaxWidth(), accent = TokPalette.Green) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .background(TokPalette.Green.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = TokPalette.Green
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "UPDATE READY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = TokPalette.Green
                    )
                    Text(
                        "v${info.versionName} Â· code ${info.versionCode}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = TokPalette.Green.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, TokPalette.Green.copy(alpha = 0.5f))
                ) {
                    Text(
                        "NEW",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = TokPalette.Green
                    )
                }
            }

            if (info.notes.isNotBlank()) {
                Text(
                    info.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when {
                downloading -> {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Downloading and verifying the new APKÂ·",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (progressKnown) {
                            Text(
                                "$percent%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = TokPalette.Cyan
                            )
                        }
                    }
                    NeonProgressBar(
                        progress = if (progressKnown) progress else 0.35f,
                        height = 8.dp
                    )
                }

                awaitingPermission -> {
                    Text(
                        "Allow \"Install unknown apps\" for TOK//9771. The installer opens " +
                            "automatically when you return here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { Updater.openInstallPermissionSettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open install permission")
                    }
                }

                else -> {
                    GradientButton(
                        text = "Install update",
                        onClick = {
                            if (downloaded) {
                                val opened = UpdateInstaller.installDownloaded(context)
                                if (!opened && !UpdateInstaller.awaitingPermission) {
                                    scope.launch {
                                        snackbar.showSnackbar(
                                            UpdateInstaller.error ?: "Could not open the installer"
                                        )
                                    }
                                }
                            } else {
                                scope.launch {
                                    UpdateInstaller.downloadAndInstall(context, info)
                                    UpdateInstaller.error?.let { snackbar.showSnackbar(it) }
                                }
                            }
                        }
                    )
                    TextButton(
                        onClick = onOpenUpdates,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Update details")
                    }
                }
            }

            if (error != null && !downloading) {
                Text(
                    error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun UpdateStatusCard(onOpenUpdates: () -> Unit) {
    val pending = UpdateHub.pending
    val hasUpdate = pending != null && pending.versionCode > UpdateHub.dismissedCode
    val accent = if (hasUpdate) TokPalette.Green else TokPalette.Cyan

    HudCard(Modifier.fillMaxWidth(), accent = accent) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenUpdates)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .background(accent.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = accent
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    "App updates",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    when {
                        hasUpdate -> "v${pending!!.versionName} is ready to install"
                        UpdateHub.upToDate -> "You are on the latest build"
                        UpdateHub.error != null -> "Update check failed Â· tap to review"
                        else -> "Open the update center to check for new builds"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "OPEN",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                color = accent
            )
        }
    }
}

@Composable
private fun ScheduleCard(
    date: LocalDate,
    expiryMinute: Int?,
    reminders: Set<Int>,
    sendMinute: Int,
    followSmsTime: Boolean,
    sent: Boolean
) {
    val items = buildList {
        if (expiryMinute != null) {
            add(
                ScheduleItem(
                    expiryMinute,
                    "Token Reminder",
                    "From the SMS",
                    Icons.Filled.Info
                )
            )
        }
        reminders.forEach { minute ->
            add(ScheduleItem(minute, "Reminder", "Notification with Send TOK now", Icons.Filled.Notifications))
        }
        add(
            ScheduleItem(
                sendMinute,
                if (sent) "Token sent" else "Send Token",
                if (followSmsTime && expiryMinute != null) {
                    "3 minutes after expiry"
                } else {
                    "Fallback time"
                },
                Icons.AutoMirrored.Filled.Send
            )
        )
    }.sortedBy { it.minute }

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "//",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        fontWeight = FontWeight.Bold,
                        color = TokPalette.Teal
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "PLAN FOR ${date.format(shortDateFormatter).uppercase()}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (followSmsTime && expiryMinute != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TokPalette.Cyan.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, TokPalette.Cyan.copy(alpha = 0.28f))
                    ) {
                        Text(
                            "follows SMS",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = TokPalette.Cyan
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            items.forEachIndexed { index, item ->
                val last = index == items.lastIndex
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        Scheduler.formatMinute(item.minute),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        modifier = Modifier.width(48.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .padding(top = 5.dp)
                                .size(9.dp)
                                .background(
                                    if (item.accent) {
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF5FD9E8), TokPalette.Teal)
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF8FD9E2), Color(0xFF7CB8CC))
                                        )
                                    },
                                    CircleShape
                                )
                        )
                        if (!last) {
                            Box(
                                Modifier
                                    .padding(top = 3.dp)
                                    .width(1.5.dp)
                                    .height(30.dp)
                                    .background(
                                        Color(0xFF9DB6C8).copy(alpha = 0.55f),
                                        RoundedCornerShape(50)
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(bottom = if (last) 0.dp else 14.dp)
                    ) {
                        Text(
                            item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private data class ScheduleItem(
    val minute: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Boolean = false
)

@Composable
private fun RecentActivityCard(logs: List<String>, onOpenActivity: () -> Unit) {
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader("Recent activity")
                TextButton(onClick = onOpenActivity) { Text("View all") }
            }
            if (logs.isEmpty()) {
                Text(
                    "Nothing yet. The app logs every SMS, reminder and send here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                logs.take(3).forEach { line ->
                    Text(
                        "Â· $line",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private val shortDateFormatter: DateTimeFormatter
    get() = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

private fun tokenProgress(
    date: LocalDate,
    expiry: LocalDateTime?,
    receivedAt: Long,
    now: LocalDateTime
): Float? {
    if (expiry == null) return null
    val start = if (receivedAt > 0) {
        Instant.ofEpochMilli(receivedAt).atZone(ZoneId.systemDefault()).toLocalDateTime()
    } else {
        date.atStartOfDay()
    }
    if (!expiry.isAfter(start)) return 1f
    val total = Duration.between(start, expiry).seconds.toFloat()
    val elapsed = Duration.between(start, now).seconds.toFloat()
    return (elapsed / total).coerceIn(0f, 1f)
}

private object IntentFactory {
    fun sendNow(context: android.content.Context) =
        android.content.Intent(context, AutoSendReceiver::class.java)
            .setAction(AutoSendReceiver.ACTION_NOW)
}






