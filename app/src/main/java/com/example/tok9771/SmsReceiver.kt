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
                Triple(
                    sender,
                    message.messageBody.orEmpty(),
                    message.timestampMillis
                )
            }
            .groupBy { it.first }
            .forEach { (sender, parts) ->
                val body = parts.joinToString(" ") { it.second }
                val receivedAt = parts.minOf { it.third }
                when {
                    SenderFilter.is9771(sender) ->
                        handleTokenMessage(context, body, receivedAt, sender)

                    // Some operators deliver short codes under an alphanumeric ID such as
                    // "FIRS". Fall back to the message content so those are not lost.
                    TokenSmsMatcher.looksLikeToken(body) -> {
                        Prefs.addLog(context, "Token SMS arrived from non-9771 sender: $sender")
                        handleTokenMessage(context, body, receivedAt, sender)
                    }
                }
            }
    }

    private fun handleTokenMessage(
        context: Context,
        body: String,
        receivedAt: Long,
        sender: String = "9771"
    ) {
        val details = SmsParser.parseDetails(body, receivedAt, ZoneId.systemDefault())

        if (details != null) {
            val date = details.date
            Prefs.saveTokenDate(context, details, body, receivedAt)
            Scheduler.reschedule(context)
            val expiryMinute = details.expiryMinute
            val expiryText = if (expiryMinute != null) {
                val sendMinute = SendTiming.sendMinute(
                    configuredMinute = Prefs.getSendMinute(context),
                    expiryMinute = expiryMinute,
                    followSmsTime = true
                )
                " Valid until ${Scheduler.formatMinute(expiryMinute)}. Auto-send set for ${Scheduler.formatMinute(sendMinute)}."
            } else {
                ""
            }
            Notifier.show(
                context,
                NOTIFY_ID,
                Notifier.CHANNEL_AUTOMATION,
                "Next token date saved",
                "The next 9771 token is due on ${date.format(Prefs.dateFormatter)}.$expiryText",
                bigText = "Date found in SMS from $sender: ${date.format(Prefs.dateFormatter)}.$expiryText\n\nMessage: $body",
                actions = listOf(
                    "Open app" to Notifier.openAppPendingIntent(context, NOTIFY_ID + 1)
                )
            )
        } else {
            Prefs.addLog(context, "SMS from $sender did not contain a date: ${body.take(120)}")
            Notifier.show(
                context,
                NOTIFY_ID + 2,
                Notifier.CHANNEL_AUTOMATION,
                "$sender message received — no date found",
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
