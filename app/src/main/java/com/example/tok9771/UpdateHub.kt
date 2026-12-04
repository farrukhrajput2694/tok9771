package com.example.tok9771

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Process-wide update state. The persistent banner, the home Update Center and the
 * settings toggle all read the same values, so a check started in one place is
 * reflected everywhere immediately.
 */
object UpdateHub {
    private const val CHECK_INTERVAL_MS = 15L * 60L * 1000L
    private var restored = false

    /** Newest build found on the channel, or null when the app is current/unlinked. */
    var pending by mutableStateOf<UpdateInfo?>(null)
        private set

    var checking by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var upToDate by mutableStateOf(false)
        private set

    var lastCheckedAt by mutableLongStateOf(0L)
        private set

    /** Version the user hid from the banner; a newer build overrides it. */
    var dismissedCode by mutableIntStateOf(0)
        private set

    /** True when there is a known newer build the user has not dismissed. */
    val bannerVisible: Boolean
        get() = pending?.let { it.versionCode > dismissedCode } == true

    fun restore(context: Context) {
        if (restored) return
        restored = true
        val saved = Prefs.getPendingUpdate(context)
        val installed = Updater.currentVersionCode(context)
        val stillValid = saved?.takeIf { Updater.isStillPending(it.versionCode, installed) }
        pending = stillValid
        if (saved != null && stillValid == null) {
            // The user already installed this build; do not offer it again.
            Prefs.clearPendingUpdate(context)
            Prefs.clearDismissedUpdateCode(context)
            dismissedCode = 0
        } else {
            dismissedCode = Prefs.getDismissedUpdateCode(context)
        }
        lastCheckedAt = Prefs.getLastUpdateCheckAt(context)
    }

    /** Drops a saved update once its version is no longer newer than the installed app. */
    fun syncWithInstalled(context: Context) {
        val installed = Updater.currentVersionCode(context)
        if (installed <= 0) return
        val info = pending ?: return
        if (!Updater.isStillPending(info.versionCode, installed)) {
            clearPending(context)
            upToDate = true
            Prefs.addLog(
                context,
                "Update v${info.versionName} already installed as version $installed"
            )
        }
    }

    fun shouldAutoCheck(context: Context): Boolean =
        !checking &&
            Prefs.isAutoUpdateCheckEnabled(context) &&
            Prefs.getUpdateUrl(context).isNotBlank() &&
            System.currentTimeMillis() - Prefs.getLastUpdateCheckAt(context) > CHECK_INTERVAL_MS

    fun dismiss(context: Context) {
        val info = pending ?: return
        dismissedCode = info.versionCode
        Prefs.setDismissedUpdateCode(context, info.versionCode)
        Prefs.addLog(context, "Update v${info.versionName} postponed")
    }

    fun clearPending(context: Context) {
        pending = null
        upToDate = false
        dismissedCode = 0
        Prefs.clearPendingUpdate(context)
        Prefs.clearDismissedUpdateCode(context)
        UpdateInstaller.reset()
    }

    fun reportError(message: String?) {
        error = message
    }

    /**
     * Checks the channel and publishes the result. Returns the newer build when one
     * exists, or null when the installed app is current. Throws when the check fails.
     */
    suspend fun check(context: Context, announce: Boolean = true): UpdateInfo? {
        val url = Prefs.getUpdateUrl(context)
        require(url.isNotBlank()) { "No update source is configured" }
        checking = true
        error = null
        try {
            val info = Updater.check(url)
            val newer = info.takeIf {
                Updater.isNewer(it.versionCode, Updater.currentVersionCode(context))
            }
            if (newer != null) {
                publish(context, newer)
                Prefs.addLog(
                    context,
                    "Update available: v${newer.versionName} (${newer.versionCode})"
                )
            } else {
                clearPending(context)
                upToDate = true
            }
            return newer
        } catch (e: Exception) {
            if (announce) error = e.message ?: "Could not check for updates"
            throw e
        } finally {
            checking = false
            lastCheckedAt = System.currentTimeMillis()
            Prefs.setLastUpdateCheckAt(context, lastCheckedAt)
        }
    }

    private fun publish(context: Context, info: UpdateInfo) {
        val isFreshBuild = info.versionCode != pending?.versionCode
        pending = info
        upToDate = false
        if (isFreshBuild) {
            // A genuinely newer build should be shown even if an older one was hidden.
            dismissedCode = 0
            Prefs.clearDismissedUpdateCode(context)
            UpdateInstaller.reset()
        }
        Prefs.savePendingUpdate(context, info)
    }
}
