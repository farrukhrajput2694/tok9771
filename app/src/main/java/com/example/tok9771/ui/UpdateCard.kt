package com.example.tok9771.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tok9771.Prefs
import com.example.tok9771.UpdateHub
import com.example.tok9771.UpdateInfo
import com.example.tok9771.Updater
import kotlinx.coroutines.launch
import java.io.File

/**
 * In-app updater for the sideloaded APK.
 *
 * Checks a small JSON manifest over HTTPS, downloads the new APK and opens the Android
 * package installer. A downloaded APK can also be installable from the file picker.
 */
@Composable
fun UpdateCard(
    tick: Int,
    snackbar: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Restore the persisted state once so the banner and the card agree.
    remember { UpdateHub.restore(context) }

    var url by remember(tick) { mutableStateOf(Prefs.getUpdateUrl(context)) }
    var showUrlDialog by remember { mutableStateOf(false) }

    var downloading by remember { mutableStateOf(false) }
    var downloadedFile by remember { mutableStateOf<File?>(null) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var installBlocked by remember { mutableStateOf(false) }
    var autoCheck by remember(tick) {
        mutableStateOf(Prefs.isAutoUpdateCheckEnabled(context))
    }

    val available = UpdateHub.pending
    val checking = UpdateHub.checking
    val error = UpdateHub.error
    val upToDate = UpdateHub.upToDate
    val lastCheckedAt = UpdateHub.lastCheckedAt

    val currentCode = remember { Updater.currentVersionCode(context) }
    val currentName = remember { Updater.currentVersionName(context) }

    val accent = when {
        available != null -> TokPalette.Green
        error != null -> TokPalette.Pink
        checking || downloading -> TokPalette.Cyan
        upToDate -> TokPalette.Green
        else -> TokPalette.Violet
    }

    fun requestInstallPermission() {
        installBlocked = true
        Updater.openInstallPermissionSettings(context)
    }

    fun tryInstallUri(uri: Uri) {
        if (!Updater.canInstallPackages(context)) {
            requestInstallPermission()
            return
        }
        installBlocked = false
        if (Updater.installFromUri(context, uri)) {
            Prefs.addLog(context, "Opened the installer for a selected APK")
        } else {
            UpdateHub.reportError("Could not open the Android installer.")
        }
    }

    fun installDownloaded() {
        val file = downloadedFile ?: return
        if (!Updater.canInstallPackages(context)) {
            requestInstallPermission()
            return
        }
        installBlocked = false
        if (Updater.installApkFile(context, file)) {
            Prefs.addLog(context, "Opened the installer for the downloaded update")
        } else {
            UpdateHub.reportError("Could not open the Android installer.")
        }
    }

    val apkPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pickedUri = uri
            tryInstallUri(uri)
        }
    }

    fun checkForUpdate(announce: Boolean) {
        if (UpdateHub.checking) return
        val link = url.trim()
        if (link.isEmpty()) {
            showUrlDialog = true
            return
        }
        scope.launch {
            val result = runCatching { UpdateHub.check(context, announce) }
            if (announce) {
                result.onSuccess { info ->
                    snackbar.showSnackbar(
                        if (info != null) "Version ${info.versionName} is available"
                        else "You are on the latest version"
                    )
                }.onFailure { failure ->
                    snackbar.showSnackbar(failure.message ?: "Could not check for updates")
                }
            }
        }
    }

    fun downloadAndInstall(info: UpdateInfo) {
        if (downloading) return
        scope.launch {
            UpdateHub.reportError(null)
            downloading = true
            val result = runCatching { Updater.download(context, info) }
            downloading = false
            result.onSuccess { file ->
                downloadedFile = file
                Prefs.addLog(
                    context,
                    "Update ${info.versionName} (${info.versionCode}) downloaded"
                )
                if (Updater.canInstallPackages(context)) {
                    installDownloaded()
                } else {
                    requestInstallPermission()
                }
            }.onFailure { failure ->
                UpdateHub.reportError(failure.message ?: "Download failed")
                Prefs.addLog(context, "Update download failed: ${failure.message}")
                snackbar.showSnackbar("Update download failed")
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "update-pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "update-pulse-progress"
    )

    val statusTitle = when {
        downloading -> "DOWNLOADING"
        checking -> "SCANNING"
        available != null -> "v${available?.versionName}"
        upToDate -> "CURRENT"
        error != null -> "LINK ERROR"
        url.isBlank() -> "OFFLINE"
        else -> "LINKED"
    }
    val statusSub = when {
        downloading -> "APK STREAM"
        checking -> "HTTPS MANIFEST"
        available != null -> "NEW BUILD"
        upToDate -> "NO UPDATE"
        error != null -> "CHECK FAILED"
        url.isBlank() -> "NO SOURCE"
        else -> "READY"
    }
    val stateLine = when {
        downloading -> "Receiving the new package"
        checking -> "Scanning the update channel"
        available != null -> "A newer build is waiting"
        upToDate -> "You are running the latest build"
        error != null -> "The channel could not be reached"
        url.isBlank() -> "Link a manifest to enable over-the-air updates"
        else -> "Channel linked Â· ready to check"
    }

    HudCard(accent = accent) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .background(accent.copy(alpha = 0.13f), CutCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (available != null) Icons.Filled.CheckCircle else Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = accent
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column {
                        SectionHeader("Update center")
                        Text(
                            "OTA // SIDELOAD CHANNEL",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.4.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                NeonIconButton(
                    icon = Icons.Filled.Refresh,
                    contentDescription = "Check for updates",
                    tint = accent,
                    onClick = {
                        if (url.isBlank()) showUrlDialog = true
                        else checkForUpdate(announce = true)
                    }
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BuildTile(
                    label = "INSTALLED",
                    value = "v$currentName",
                    sub = "CODE $currentCode",
                    accent = TokPalette.Cyan,
                    modifier = Modifier.weight(1f)
                )
                BuildTile(
                    label = "CHANNEL",
                    value = statusTitle,
                    sub = statusSub,
                    accent = accent,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                PulseDot(color = accent, size = 6.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    stateLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "LAST ${relativeTime(lastCheckedAt)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    letterSpacing = 0.6.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            val info = available
            when {
                downloading -> {
                    Text(
                        "Downloading the new buildâ€¦",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    NeonProgressBar(progress = pulse, height = 8.dp)
                    Text(
                        "The APK is verified before the installer opens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                info != null -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = CutCornerShape(12.dp),
                        color = TokPalette.Green.copy(alpha = 0.07f),
                        border = BorderStroke(1.dp, TokPalette.Green.copy(alpha = 0.32f))
                    ) {
                        Column(
                            Modifier.padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "NEW BUILD AVAILABLE",
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 1.6.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TokPalette.Green
                                )
                                Text(
                                    "v$currentName â†’ v${info.versionName}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = TokPalette.Green
                                )
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    "Version ${info.versionName}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "CODE ${info.versionCode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TokPalette.Green
                                )
                            }
                            if (info.notes.isNotBlank()) {
                                Text(
                                    "WHAT'S NEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 1.4.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    info.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (downloadedFile != null) {
                        Text(
                            "Package verified. Tap install and confirm the Android prompt.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TokPalette.Green
                        )
                        GradientButton("Install update", onClick = { installDownloaded() })
                    } else {
                        GradientButton("Download & install", onClick = { downloadAndInstall(info) })
                    }

                    if (installBlocked) {
                        Text(
                            "Allow \"Install unknown apps\" for TOK//9771, then tap install again.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        OutlinedButton(
                            onClick = { Updater.openInstallPermissionSettings(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open install permission")
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { apkPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Install APK file")
                        }
                        TextButton(
                            onClick = {
                                UpdateHub.dismiss(context)
                                downloadedFile = null
                            }
                        ) {
                            Text("Hide banner")
                        }
                    }
                }

                checking -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = accent
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Scanning the update channelâ€¦",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    ScanLine(color = accent)
                }

                url.isBlank() -> {
                    Text(
                        "Link this app to your HTTPS update file once. After that every new " +
                            "build can be downloaded and installed from this panel.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TerminalLine("source = <not configured>", TokPalette.Amber)
                    GradientButton("Set update URL", onClick = { showUrlDialog = true })
                    OutlinedButton(
                        onClick = { apkPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Install from APK file")
                    }
                }

                else -> {
                    Text(
                        if (upToDate) {
                            "Your build is current. No new package on the channel."
                        } else {
                            "Channel linked. Run a manual check for a newer build."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TerminalLine(url, if (upToDate) TokPalette.Green else TokPalette.Cyan)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { checkForUpdate(announce = true) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Check")
                        }
                        OutlinedButton(
                            onClick = { apkPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Install APK")
                        }
                    }
                    TextButton(onClick = { showUrlDialog = true }) {
                        Text("Change update URL")
                    }
                }
            }

            if (installBlocked && available == null) {
                Text(
                    "Allow \"Install unknown apps\" for TOK//9771 to install an APK file.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                OutlinedButton(
                    onClick = { Updater.openInstallPermissionSettings(context) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open install permission")
                }
            }

            if (pickedUri != null && available == null && !downloading) {
                OutlinedButton(
                    onClick = { pickedUri?.let { tryInstallUri(it) } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Install selected APK")
                }
            }

            error?.let { message ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Filled.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SettingSwitch(
                title = "Automatic update check",
                subtitle = "Checks the channel about once an hour when the app opens",
                checked = autoCheck,
                onCheckedChange = { enabled ->
                    autoCheck = enabled
                    Prefs.setAutoUpdateCheckEnabled(context, enabled)
                }
            )

            Text(
                "Updates keep your token date, settings and logs when the new APK is " +
                    "signed with the same key. Sideloaded apps get an Android install prompt " +
                    "the first time.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showUrlDialog) {
        UpdateUrlDialog(
            initial = url,
            onDismiss = { showUrlDialog = false },
            onSave = { value ->
                Prefs.setUpdateUrl(context, value)
                url = value.trim()
                UpdateHub.clearPending(context)
                UpdateHub.reportError(null)
                downloadedFile = null
                installBlocked = false
                pickedUri = null
                showUrlDialog = false
                if (value.isNotBlank()) checkForUpdate(announce = true)
            }
        )
    }
}

/** Compact readout tile used in the update header. */
@Composable
private fun BuildTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CutCornerShape(10.dp),
        color = accent.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.2f))
    ) {
        Column(
            Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.3.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Monospace
                ),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                sub,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Terminal-style readout for the manifest link. */
@Composable
private fun TerminalLine(text: String, color: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CutCornerShape(8.dp),
        color = Color(0xFF04080D),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                ">",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace
                ),
                color = color
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace
                ),
                color = color.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Thin animated scan line used while the app talks to the update server. */
@Composable
private fun ScanLine(color: Color) {
    val transition = rememberInfiniteTransition(label = "scan")
    val x by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan-x"
    )
    Canvas(Modifier.fillMaxWidth().height(2.dp)) {
        val width = size.width * 0.25f
        val start = (size.width - width) * x
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, color, Color.Transparent),
                startX = start,
                endX = start + width
            ),
            start = Offset(start, size.height / 2f),
            end = Offset(start + width, size.height / 2f),
            strokeWidth = size.height
        )
    }
}

private fun relativeTime(millis: Long): String {
    if (millis <= 0L) return "NEVER"
    val minutes = ((System.currentTimeMillis() - millis).coerceAtLeast(0L)) / 60_000L
    return when {
        minutes < 1L -> "JUST NOW"
        minutes < 60L -> "${minutes}M AGO"
        minutes < 24L * 60L -> "${minutes / 60L}H AGO"
        else -> "${minutes / (24L * 60L)}D AGO"
    }
}

@Composable
private fun UpdateUrlDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Info, contentDescription = null) },
        title = { Text("Update source") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Paste the HTTPS link to update.json. Leave it empty to remove the source.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("update.json") },
                    placeholder = { Text("https://example.com/tok9771/update.json") }
                )
                Text(
                    "The file should look like:\n" +
                        "{\n" +
                        "  \"versionCode\": 10,\n" +
                        "  \"versionName\": \"1.9\",\n" +
                        "  \"apkUrl\": \"tok9771-1.9.apk\",\n" +
                        "  \"notes\": \"What changed\"\n" +
                        "}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(value) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
