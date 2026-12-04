package com.example.tok9771

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Telephony
import androidx.core.content.ContextCompat

/** Reads recent SMS out of the phone's SMS store. */
object SmsInbox {

    /** How many recent messages to inspect when looking for a token. */
    const val DEFAULT_LIMIT = 120

    /** Result of reading the SMS store, including why nothing could be read. */
    data class Scan(
        val messages: List<SmsRecord>,
        val error: String? = null
    )

    fun hasReadPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Returns the recent SMS messages, newest first, without filtering by sender.
     *
     * Only received messages are returned, because the app also sends "TOK" to 9771; those
     * outgoing messages must never be mistaken for a token SMS.
     *
     * Some OEM builds expose `content://sms/inbox` inconsistently, so this falls back to the
     * full `content://sms` store (filtered to received messages) when the inbox query is empty
     * or throws. The failure reason is returned so the UI can report it instead of silently
     * reporting "no messages".
     */
    fun scan(context: Context, limit: Int = DEFAULT_LIMIT): Scan {
        if (!hasReadPermission(context)) {
            return Scan(emptyList(), "Read SMS permission is not granted")
        }

        var lastError: String? = null

        val inbox = runCatching { query(context, Telephony.Sms.Inbox.CONTENT_URI, null, limit) }
            .onFailure { lastError = describe(it) }
            .getOrNull()
        if (!inbox.isNullOrEmpty()) return Scan(inbox)

        // Fallback: the whole SMS store, keeping only received messages.
        val received = "${Telephony.Sms.TYPE} = ${Telephony.Sms.MESSAGE_TYPE_INBOX}"
        val all = runCatching {
            query(context, Telephony.Sms.CONTENT_URI, received, limit)
        }.onFailure { lastError = describe(it) }.getOrNull()
        if (!all.isNullOrEmpty()) return Scan(all)

        return Scan(emptyList(), lastError)
    }

    /** Convenience wrapper for callers that only need the messages. */
    fun recent(context: Context, limit: Int = DEFAULT_LIMIT): List<SmsRecord> =
        scan(context, limit).messages

    private fun query(
        context: Context,
        uri: Uri,
        selection: String?,
        limit: Int
    ): List<SmsRecord> {
        val projection = arrayOf(
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.ADDRESS
        )

        return context.contentResolver.query(
            uri,
            projection,
            selection,
            null,
            "${Telephony.Sms.DATE} DESC"
        )?.use { cursor ->
            val bodyIndex = cursor.getColumnIndex(Telephony.Sms.BODY)
            val dateIndex = cursor.getColumnIndex(Telephony.Sms.DATE)
            val addressIndex = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
            if (dateIndex < 0) return emptyList()

            buildList {
                while (size < limit && cursor.moveToNext()) {
                    add(
                        SmsRecord(
                            sender = if (addressIndex >= 0) cursor.getString(addressIndex) else null,
                            body = if (bodyIndex >= 0) cursor.getString(bodyIndex).orEmpty() else "",
                            timestampMillis = cursor.getLong(dateIndex)
                        )
                    )
                }
            }
        }.orEmpty()
    }

    private fun describe(error: Throwable): String =
        "${error.javaClass.simpleName}: ${error.message ?: "unknown error"}"
}
