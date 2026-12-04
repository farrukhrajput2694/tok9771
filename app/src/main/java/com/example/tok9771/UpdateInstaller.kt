package com.example.tok9771

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/**
 * One shared install flow for the whole app.
 *
 * The banner, the Home update card and the Updates tab all use this object, so a
 * download started in one place keeps its progress, the downloaded APK and the
 * "waiting for install permission" state when the user moves between tabs.
 */
object UpdateInstaller {
    var downloading by mutableStateOf(false)
        private set

    /** 0..1 while the server reports a size, otherwise unused. */
    var progress by mutableFloatStateOf(0f)
        private set

    var progressKnown by mutableStateOf(false)
        private set

    var downloadedFile by mutableStateOf<File?>(null)
        private set

    /** True after Android's "install unknown apps" screen was opened and we still owe an install. */
    var awaitingPermission by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    private var permissionFile: File? = null

    /** Downloads, verifies and immediately opens the Android installer. */
    suspend fun downloadAndInstall(context: Context, info: UpdateInfo): Boolean {
        if (downloading) return false
        error = null
        progress = 0f
        progressKnown = false
        downloading = true
        val result = runCatching {
            val file = Updater.download(context, info) { value ->
                if (value != null) {
                    progressKnown = true
                    progress = value
                }
            }
            downloadedFile = file
            Prefs.addLog(
                context,
                "Update ${info.versionName} (${info.versionCode}) downloaded and verified"
            )
            openInstaller(context, file)
        }
        downloading = false
        result.onFailure { failure ->
            val message = failure.message ?: "Update download failed"
            error = message
            Prefs.addLog(context, "Update failed: $message")
        }
        return result.getOrDefault(false)
    }

    /** Opens the installer for an APK that was already downloaded. */
    fun installDownloaded(context: Context): Boolean {
        val file = downloadedFile ?: return false
        error = null
        return openInstaller(context, file)
    }

    /**
     * Called from Activity.onResume. If the user just granted "install unknown apps",
     * finish the install automatically instead of making them tap Install again.
     */
    fun onReturnToApp(context: Context): Boolean {
        if (!awaitingPermission) return false
        if (!Updater.canInstallPackages(context)) return false
        val file = downloadedFile ?: permissionFile ?: return false
        awaitingPermission = false
        permissionFile = null
        val opened = Updater.installApkFile(context, file)
        if (opened) {
            Prefs.addLog(context, "Opened the installer after returning from permission settings")
        } else {
            error = "Could not open the Android installer. Tap Install update to try again."
        }
        return opened
    }

    /** Clears a download that belongs to an old manifest. */
    fun reset() {
        if (downloading) return
        downloadedFile = null
        awaitingPermission = false
        permissionFile = null
        error = null
        progress = 0f
        progressKnown = false
    }

    fun clearError() {
        error = null
    }

    private fun openInstaller(context: Context, file: File): Boolean {
        if (!Updater.canInstallPackages(context)) {
            awaitingPermission = true
            permissionFile = file
            Updater.openInstallPermissionSettings(context)
            return false
        }
        awaitingPermission = false
        permissionFile = null
        val opened = Updater.installApkFile(context, file)
        if (opened) {
            Prefs.addLog(context, "Opened the Android installer")
        } else {
            error = "Could not open the Android installer. Check install permissions and try again."
        }
        return opened
    }
}
