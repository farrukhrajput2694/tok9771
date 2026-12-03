package com.example.tok9771

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telephony.SmsMessage
import java.time.ZoneId

/**
 * Listens for incoming SMS. If the sender is 9771, extracts the token date and schedules
 * everything for that day.
 */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val extras = intent.extras ?: return
        @Suppress("DEPRECATION")
        val format = extras.getString("format")
        val pdus = extras.get("pdus") as? Array<*> ?: return

        val messages = pdus.mapNotNull { raw ->
            val pdu = raw as? ByteArray ?: return@mapNotNull null
            runCatching {
                if (format != null) SmsMessage.createFromPdu(pdu, format)
                else SmsMessage.createFromPdu(pdu)
            }.getOrNull()
        }

        // A long SMS arrives as several PDUs. Join the parts per sender so a date that spans
        // two segments is still found.
        messages
            .mapNotNull { message ->
                val sender = message.originatingAddress
                    ?: message.displayOriginatingAddress
                    ?: return@mapNotNull null
                if (!SenderFilter.is9771(sender)) return@mapNotNull null
                Triple(
                    sender,
                    message.messageBody.orEmpty(),
                    message.timestampMillis
                )
            }
            .groupBy { it.first }
            .forEach { (_, parts) ->
                val body = parts.joinToString(" ") { it.second }
                val receivedAt = parts.minOf { it.third }
                handle9771Message(context, body, receivedAt)
            }
    }

    private fun handle9771Message(context: Context, body: String, receivedAt: Long) {
        val details = SmsParser.parseDetails(body, receivedAt, ZoneId.systemDefault())

        if (details != null) {
            val date = details.date
            Prefs.saveTokenDate(context, details, body, receivedAt)
            Scheduler.reschedule(context)
            val expiryText = details.expiryMinute
                ?.let { " It is valid until ${Scheduler.formatMinute(it)}." }
                .orEmpty()
            Notifier.show(
                context,
                NOTIFY_ID,
                Notifier.CHANNEL_AUTOMATION,
                "Next token date saved",
                "The next 9771 token is due on ${date.format(Prefs.dateFormatter)}.$expiryText",
                bigText = "Date found in SMS from 9771: ${date.format(Prefs.dateFormatter)}.$expiryText\n\nMessage: $body",
                actions = listOf(
                    "Open app" to Notifier.openAppPendingIntent(context, NOTIFY_ID + 1)
                )
            )
        } else {
            Prefs.addLog(context, "SMS from 9771 did not contain a date: ${body.take(120)}")
            Notifier.show(
                context,
                NOTIFY_ID + 2,
                Notifier.CHANNEL_AUTOMATION,
                "9771 message received — no date found",
                "Open the app to set the token date manually.",
                bigText = body,
                actions = listOf(
                    "Open app" to Notifier.openAppPendingIntent(context, NOTIFY_ID + 3)
                )
            )
        }
    }

    private companion object {
        const val NOTIFY_ID = 9771
    }
}
