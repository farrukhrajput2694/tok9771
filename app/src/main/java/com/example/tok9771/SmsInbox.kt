package com.example.tok9771

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat

/** Reads recent SMS out of the phone's inbox. */
object SmsInbox {

    /** How many recent inbox messages to inspect when looking for a token. */
    const val DEFAULT_LIMIT = 80

    fun hasReadPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Returns up to [limit] received SMS messages, newest first, without filtering by sender.
     *
     * Only the inbox is queried, because the app also sends "TOK" to 9771; those outgoing
     * messages live in the sent folder and must never be mistaken for a token SMS.
     */
    fun recent(context: Context, limit: Int = DEFAULT_LIMIT): List<SmsRecord> {
        if (!hasReadPermission(context)) return emptyList()

        val projection = arrayOf(
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.ADDRESS
        )

        return try {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                val bodyIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                val addressIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)

                buildList {
                    while (size < limit && cursor.moveToNext()) {
                        add(
                            SmsRecord(
                                sender = cursor.getString(addressIndex),
                                body = cursor.getString(bodyIndex).orEmpty(),
                                timestampMillis = cursor.getLong(dateIndex)
                            )
                        )
                    }
                }
            }.orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }
}
