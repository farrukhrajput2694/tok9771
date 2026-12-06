package com.example.tok9771

import android.content.Context
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * All persistent state lives here. SharedPreferences is used because it is safe to read and
 * write from BroadcastReceivers (which is where SMS and alarm events arrive).
 */
object Prefs {
    private const val NAME = "tok9771_prefs"
    private const val KEY_DATE = "next_token_epoch_day"
    private const val KEY_SMS = "last_sms_body"
    private const val KEY_RECEIVED = "last_received_at"
    private const val KEY_EXPIRY_MINUTE = "token_expiry_minute"
    private const val KEY_TOKEN_NUMBER = "token_number"
    private const val KEY_VEHICLE_NUMBER = "vehicle_number"
    private const val KEY_AMOUNT_RUPEES = "amount_rupees"
    private const val KEY_ONBOARDING_DONE = "onboarding_done"
    private const val KEY_UPDATE_URL = "update_manifest_url"
    private const val KEY_UPDATE_CHECKED_AT = "update_checked_at"
    private const val KEY_AUTO_UPDATE_CHECK = "auto_update_check"
    private const val KEY_PENDING_UPDATE_CODE = "pending_update_code"
    private const val KEY_PENDING_UPDATE_NAME = "pending_update_name"
    private const val KEY_PENDING_UPDATE_NOTES = "pending_update_notes"
    private const val KEY_PENDING_UPDATE_APK = "pending_update_apk"
    private const val KEY_DISMISSED_UPDATE_CODE = "dismissed_update_code"
    private const val KEY_AUTO_SEND = "auto_send_enabled"
    private const val KEY_SEND_MINUTE = "send_minute"
    private const val KEY_REMINDERS_ON = "reminders_enabled"
    private const val KEY_REMINDER_MINUTES = "reminder_minutes"
    private const val KEY_FOLLOW_EXPIRY = "follow_sms_expiry"
    private const val KEY_LAST_SENT = "last_sent_epoch_day"
    private const val KEY_LAST_SEND_AT = "last_send_at"
    private const val KEY_LOGS = "logs"
    private const val KEY_SCHEDULE = "scheduled_state"

    /**
     * Stable update channel: this URL always resolves to the newest published GitHub
     * release, so the app does not need to be rebuilt when a new version is shipped.
     */
    const val OFFICIAL_UPDATE_URL =
        "https://github.com/farrukhrajput2694/tok9771/releases/latest/download/update.json"

    const val NO_DATE = Long.MIN_VALUE
    const val DEFAULT_SEND_MINUTE = 23 * 60 + 58
    val DEFAULT_REMINDERS = setOf(8 * 60, 12 * 60, 18 * 60, 22 * 60)

    val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")
    private val logTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM HH:mm:ss")

    private fun sp(context: Context) =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    // ----- next token date -------------------------------------------------

    fun getNextTokenDate(context: Context): LocalDate? {
        val v = sp(context).getLong(KEY_DATE, NO_DATE)
        return if (v == NO_DATE) null else LocalDate.ofEpochDay(v)
    }

    fun saveTokenDate(
        context: Context,
        details: SmsParser.Details,
        smsBody: String,
        receivedAtMillis: Long
    ) {
        val editor = sp(context).edit()
            .putLong(KEY_DATE, details.date.toEpochDay())
            .putString(KEY_SMS, smsBody)
            .putLong(KEY_RECEIVED, receivedAtMillis)
        if (details.expiryMinute != null) {
            editor.putInt(KEY_EXPIRY_MINUTE, details.expiryMinute)
            // A real token SMS carries the authoritative expiry time, so always follow it.
            editor.putBoolean(KEY_FOLLOW_EXPIRY, true)
        } else {
            editor.remove(KEY_EXPIRY_MINUTE)
        }
        putOrRemove(editor, KEY_TOKEN_NUMBER, details.tokenNumber)
        putOrRemove(editor, KEY_VEHICLE_NUMBER, details.vehicleNumber)
        if (details.amountRupees != null) {
            editor.putInt(KEY_AMOUNT_RUPEES, details.amountRupees)
        } else {
            editor.remove(KEY_AMOUNT_RUPEES)
        }
        editor.apply()

        val expiryText = details.expiryMinute
            ?.let { ", valid until ${Scheduler.formatMinute(it)} (auto time set)" }
            .orEmpty()
        addLog(context, "SMS from 9771 saved next token date: ${details.date.format(dateFormatter)}$expiryText")
    }

    private fun putOrRemove(
        editor: android.content.SharedPreferences.Editor,
        key: String,
        value: String?
    ) {
        if (value.isNullOrBlank()) editor.remove(key) else editor.putString(key, value)
    }

    fun getTokenNumber(context: Context): String? = sp(context).getString(KEY_TOKEN_NUMBER, null)

    fun getVehicleNumber(context: Context): String? = sp(context).getString(KEY_VEHICLE_NUMBER, null)

    fun getAmountRupees(context: Context): Int? {
        val sp = sp(context)
        return if (sp.contains(KEY_AMOUNT_RUPEES)) sp.getInt(KEY_AMOUNT_RUPEES, 0) else null
    }

    fun getExpiryMinute(context: Context): Int? {
        val sp = sp(context)
        return if (sp.contains(KEY_EXPIRY_MINUTE)) sp.getInt(KEY_EXPIRY_MINUTE, 0) else null
    }

    fun hasExpiryTime(context: Context): Boolean = sp(context).contains(KEY_EXPIRY_MINUTE)

    fun setManualDate(context: Context, date: LocalDate) {
        sp(context).edit()
            .putLong(KEY_DATE, date.toEpochDay())
            .putString(KEY_SMS, "Date entered manually")
            .putLong(KEY_RECEIVED, System.currentTimeMillis())
            .remove(KEY_EXPIRY_MINUTE)
            .remove(KEY_TOKEN_NUMBER)
            .remove(KEY_VEHICLE_NUMBER)
            .remove(KEY_AMOUNT_RUPEES)
            .apply()
        addLog(context, "Date entered manually: ${date.format(dateFormatter)}")
    }

    fun clearDate(context: Context) {
        sp(context).edit()
            .putLong(KEY_DATE, NO_DATE)
            .remove(KEY_SMS)
            .remove(KEY_RECEIVED)
            .remove(KEY_EXPIRY_MINUTE)
            .remove(KEY_TOKEN_NUMBER)
            .remove(KEY_VEHICLE_NUMBER)
            .remove(KEY_AMOUNT_RUPEES)
            .apply()
        addLog(context, "Next token date cleared")
    }

    fun getLastSmsBody(context: Context): String? = sp(context).getString(KEY_SMS, null)

    fun getLastReceivedAt(context: Context): Long = sp(context).getLong(KEY_RECEIVED, 0L)

    // ----- automation settings --------------------------------------------

    fun isAutoSendEnabled(context: Context): Boolean =
        sp(context).getBoolean(KEY_AUTO_SEND, true)

    fun setAutoSendEnabled(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_AUTO_SEND, enabled).apply()
        addLog(context, if (enabled) "Auto-send enabled" else "Auto-send disabled")
    }

    fun getSendMinute(context: Context): Int =
        sp(context).getInt(KEY_SEND_MINUTE, DEFAULT_SEND_MINUTE).coerceIn(0, 1439)

    fun setSendMinute(context: Context, minute: Int) {
        sp(context).edit().putInt(KEY_SEND_MINUTE, minute.coerceIn(0, 1439)).apply()
        addLog(context, "Auto-send time set to ${Scheduler.formatMinute(minute)}")
    }

    fun areRemindersEnabled(context: Context): Boolean =
        sp(context).getBoolean(KEY_REMINDERS_ON, true)

    fun setRemindersEnabled(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_REMINDERS_ON, enabled).apply()
        addLog(context, if (enabled) "Reminders enabled" else "Reminders disabled")
    }

    fun getReminderMinutes(context: Context): Set<Int> {
        val raw = sp(context).getString(KEY_REMINDER_MINUTES, null) ?: return DEFAULT_REMINDERS
        return raw.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..1439 }
            .toSet()
    }

    fun setReminderMinutes(context: Context, minutes: Collection<Int>) {
        val cleaned = minutes.filter { it in 0..1439 }.distinct().sorted()
        sp(context).edit()
            .putString(KEY_REMINDER_MINUTES, cleaned.joinToString(","))
            .apply()
        addLog(context, "Reminder times: " + cleaned.joinToString(", ") { Scheduler.formatMinute(it) })
    }

    fun addReminderMinute(context: Context, minute: Int) {
        setReminderMinutes(context, getReminderMinutes(context) + minute)
    }

    fun removeReminderMinute(context: Context, minute: Int) {
        setReminderMinutes(context, getReminderMinutes(context) - minute)
    }

    /**
     * When true (default), the expiry time written in the SMS drives the auto-send and
     * reminder times. When false, the fixed times chosen in the app are used.
     */
    fun isFollowSmsExpiryEnabled(context: Context): Boolean =
        sp(context).getBoolean(KEY_FOLLOW_EXPIRY, true)

    fun setFollowSmsExpiryEnabled(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_FOLLOW_EXPIRY, enabled).apply()
        addLog(
            context,
            if (enabled) "Times follow the expiry time written in the SMS"
            else "Using fixed times chosen in the app"
        )
    }

    // ----- duplicate-send protection --------------------------------------

    fun isAlreadySentFor(context: Context, date: LocalDate): Boolean =
        sp(context).getLong(KEY_LAST_SENT, NO_DATE) == date.toEpochDay()

    /** Records an automatic send so the scheduled alarm does not send twice. */
    fun markSent(context: Context, date: LocalDate) {
        sp(context).edit()
            .putLong(KEY_LAST_SENT, date.toEpochDay())
            .putLong(KEY_LAST_SEND_AT, System.currentTimeMillis())
            .apply()
    }

    /** Records a manual send; it does not block the scheduled automatic send. */
    fun recordManualSend(context: Context) {
        sp(context).edit()
            .putLong(KEY_LAST_SEND_AT, System.currentTimeMillis())
            .apply()
    }

    fun getLastSendAt(context: Context): Long = sp(context).getLong(KEY_LAST_SEND_AT, 0L)

    // ----- schedule bookkeeping -------------------------------------------

    fun getScheduledState(context: Context): String? = sp(context).getString(KEY_SCHEDULE, null)

    fun setScheduledState(context: Context, state: String?) {
        sp(context).edit().putString(KEY_SCHEDULE, state).apply()
    }

    // ----- activity log ----------------------------------------------------

    @Synchronized
    fun addLog(context: Context, message: String) {
        val entry = LocalDateTime.now().format(logTimeFormatter) + "  " + message
        val existing = sp(context).getString(KEY_LOGS, "").orEmpty()
        val lines = buildList {
            add(entry)
            addAll(existing.lineSequence().filter { it.isNotBlank() }.take(39))
        }
        sp(context).edit().putString(KEY_LOGS, lines.joinToString("\n")).apply()
    }

    fun getLogs(context: Context): List<String> =
        sp(context).getString(KEY_LOGS, "").orEmpty()
            .lineSequence()
            .filter { it.isNotBlank() }
            .toList()

    fun clearLogs(context: Context) {
        sp(context).edit().putString(KEY_LOGS, "").apply()
    }

    // ----- onboarding -------------------------------------------------------

    fun isOnboardingDone(context: Context): Boolean =
        sp(context).getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingDone(context: Context) {
        sp(context).edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
    }

    // ----- app updates ------------------------------------------------------

    /** HTTPS URL of the JSON manifest that describes the latest APK. */
    fun getUpdateUrl(context: Context): String =
        sp(context).getString(KEY_UPDATE_URL, OFFICIAL_UPDATE_URL).orEmpty()

    fun setUpdateUrl(context: Context, url: String) {
        val cleaned = url.trim()
        sp(context).edit().putString(KEY_UPDATE_URL, cleaned).apply()
        addLog(
            context,
            if (cleaned.isEmpty()) "App update source cleared"
            else "App update source set to $cleaned"
        )
    }

    fun getLastUpdateCheckAt(context: Context): Long =
        sp(context).getLong(KEY_UPDATE_CHECKED_AT, 0L)

    fun setLastUpdateCheckAt(context: Context, atMillis: Long) {
        sp(context).edit().putLong(KEY_UPDATE_CHECKED_AT, atMillis).apply()
    }

    /** When true (default), the app quietly checks the update channel when it opens. */
    fun isAutoUpdateCheckEnabled(context: Context): Boolean =
        sp(context).getBoolean(KEY_AUTO_UPDATE_CHECK, true)

    fun setAutoUpdateCheckEnabled(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_AUTO_UPDATE_CHECK, enabled).apply()
        addLog(
            context,
            if (enabled) "Automatic update checks enabled"
            else "Automatic update checks disabled"
        )
    }

    /**
     * The newest build the app already knows about. Stored so the "update available"
     * banner survives restarts and can be shown on every tab.
     */
    fun getPendingUpdate(context: Context): UpdateInfo? {
        val store = sp(context)
        val code = store.getInt(KEY_PENDING_UPDATE_CODE, 0)
        if (code <= 0) return null
        val name = store.getString(KEY_PENDING_UPDATE_NAME, null) ?: return null
        val apk = store.getString(KEY_PENDING_UPDATE_APK, null) ?: return null
        return UpdateInfo(
            versionCode = code,
            versionName = name,
            apkUrl = apk,
            notes = store.getString(KEY_PENDING_UPDATE_NOTES, "").orEmpty()
        )
    }

    fun savePendingUpdate(context: Context, info: UpdateInfo) {
        sp(context).edit()
            .putInt(KEY_PENDING_UPDATE_CODE, info.versionCode)
            .putString(KEY_PENDING_UPDATE_NAME, info.versionName)
            .putString(KEY_PENDING_UPDATE_NOTES, info.notes)
            .putString(KEY_PENDING_UPDATE_APK, info.apkUrl)
            .apply()
    }

    fun clearPendingUpdate(context: Context) {
        sp(context).edit()
            .remove(KEY_PENDING_UPDATE_CODE)
            .remove(KEY_PENDING_UPDATE_NAME)
            .remove(KEY_PENDING_UPDATE_NOTES)
            .remove(KEY_PENDING_UPDATE_APK)
            .apply()
    }

    fun getDismissedUpdateCode(context: Context): Int =
        sp(context).getInt(KEY_DISMISSED_UPDATE_CODE, 0)

    fun setDismissedUpdateCode(context: Context, versionCode: Int) {
        sp(context).edit().putInt(KEY_DISMISSED_UPDATE_CODE, versionCode).apply()
    }

    fun clearDismissedUpdateCode(context: Context) {
        sp(context).edit().remove(KEY_DISMISSED_UPDATE_CODE).apply()
    }
}
