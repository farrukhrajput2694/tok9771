package com.example.tok9771

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat

/** Reads the most recent SMS from 9771 out of the phone's inbox. */
object SmsInbox {

    data class Message(val body: String, val timestampMillis: Long)

    /**
     * Returns the newest *received* SMS from 9771.
     *
     * Only the inbox is queried, because the app also sends "TOK" to 9771; those outgoing
     * messages live in the sent folder and must never be mistaken for a token SMS.
     */
    fun latestFrom9771(context: Context): Message? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }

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

                while (cursor.moveToNext()) {
                    val address = cursor.getString(addressIndex)
                    if (!SenderFilter.is9771(address)) continue
                    val body = cursor.getString(bodyIndex).orEmpty()
                    val date = cursor.getLong(dateIndex)
                    return Message(body, date)
                }
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
