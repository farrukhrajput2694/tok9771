package com.example.tok9771

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** The contents of the small JSON file that points at the latest APK. */
data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String
)

/**
 * Checks a JSON manifest over HTTPS, downloads the APK into the cache and hands it to
 * Android's package installer. Used only for personal sideloading (no Play Store).
 */
object Updater {
    private const val MAX_APK_BYTES = 150L * 1024 * 1024

    fun currentVersionCode(context: Context): Int = try {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        PackageInfoCompat.getLongVersionCode(info).toInt()
    } catch (_: Exception) {
        0
    }

    fun currentVersionName(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
            ?: "unknown"
    } catch (_: Exception) {
        "unknown"
    }

    fun isNewer(candidate: Int, current: Int): Boolean = candidate > current

    /** Supports absolute links and links relative to the manifest URL. */
    fun resolveApkUrl(manifestUrl: String, apkUrl: String): String {
        val trimmed = apkUrl.trim()
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            return trimmed
        }
        return try {
            URL(URL(manifestUrl), trimmed).toString()
        } catch (_: Exception) {
            trimmed
        }
    }

    suspend fun check(manifestUrl: String): UpdateInfo = withContext(Dispatchers.IO) {
        require(manifestUrl.startsWith("https://", true)) {
            "The update URL must start with https://"
        }
        val connection = openConnection(manifestUrl)
        try {
            val code = connection.responseCode
            require(code in 200..299) { "Server returned HTTP $code" }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parseManifest(body, manifestUrl)
        } finally {
            connection.disconnect()
        }
    }

    suspend fun download(context: Context, info: UpdateInfo): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, "tok9771-update.apk")
        if (target.exists()) target.delete()

        val connection = openConnection(info.apkUrl)
        try {
            val code = connection.responseCode
            require(code in 200..299) { "Download failed with HTTP $code" }
            val length = connection.contentLengthLong
            require(length <= 0 || length <= MAX_APK_BYTES) { "The update file is too large" }
            connection.inputStream.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
        } finally {
            connection.disconnect()
        }

        require(target.length() > 0) { "The downloaded file is empty" }
        val header = ByteArray(2)
        target.inputStream().use { it.read(header) }
        require(header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte()) {
            "The downloaded file is not an APK (check the APK link)"
        }

        val archive = context.packageManager.getPackageArchiveInfo(target.absolutePath, 0)
        requireNotNull(archive) { "The downloaded file is not a valid APK" }
        require(archive.packageName == context.packageName) {
            "The downloaded APK is a different app (${archive.packageName})"
        }
        val downloadedCode = PackageInfoCompat.getLongVersionCode(archive).toInt()
        require(downloadedCode > currentVersionCode(context)) {
            "The downloaded APK (version $downloadedCode) is not newer than the installed app"
        }
        target
    }

    fun canInstallPackages(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        try {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            Prefs.addLog(context, "Could not open install-permission settings: ${e.message}")
        }
    }

    /** True when the installer was opened; false when the permission screen was shown instead. */
    fun installApkFile(context: Context, file: File): Boolean {
        if (!canInstallPackages(context)) {
            openInstallPermissionSettings(context)
            return false
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.updates",
            file
        )
        return startInstaller(context, uri)
    }

    /** Installs an APK the user picked with the system file picker. */
    fun installFromUri(context: Context, uri: Uri): Boolean {
        if (!canInstallPackages(context)) {
            openInstallPermissionSettings(context)
            return false
        }
        return startInstaller(context, uri)
    }

    private fun startInstaller(context: Context, uri: Uri): Boolean = try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
        true
    } catch (e: Exception) {
        Prefs.addLog(context, "Could not open the installer: ${e.message}")
        false
    }

    private fun openConnection(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json, application/vnd.android.package-archive")
            setRequestProperty("User-Agent", "Tok9771-Updater")
        }

    /**
     * Manifest format:
     * {
     *   "versionCode": 6,
     *   "versionName": "1.5",
     *   "apkUrl": "tok9771-1.5.apk",   // or a full https:// link
     *   "notes": "What changed"
     * }
     */
    fun parseManifest(json: String, manifestUrl: String): UpdateInfo {
        val obj = JSONObject(json)
        val versionCode = obj.optInt("versionCode", 0)
        require(versionCode > 0) { "The manifest has no valid versionCode" }
        val apk = obj.optString("apkUrl").trim()
        require(apk.isNotEmpty()) { "The manifest has no apkUrl" }
        val resolved = resolveApkUrl(manifestUrl, apk)
        require(resolved.startsWith("https://", true)) { "The APK link must use https://" }
        return UpdateInfo(
            versionCode = versionCode,
            versionName = obj.optString("versionName", versionCode.toString()),
            apkUrl = resolved,
            notes = obj.optString("notes", "")
        )
    }
}
