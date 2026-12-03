package com.example.tok9771

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate

/** Shows the reminder shortly before the token expires. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Scheduler.ACTION_REMINDER) return

        val savedDate = Prefs.getNextTokenDate(context) ?: return
        val epochDay = intent.getLongExtra(Scheduler.EXTRA_DATE, Long.MIN_VALUE)
        if (epochDay != savedDate.toEpochDay()) return
        if (savedDate != LocalDate.now()) return

        val minute = intent.getIntExtra(Scheduler.EXTRA_MINUTE, -1)
        val sendMinute = Scheduler.effectiveSendMinute(context)
        val expiryMinute = Prefs.getExpiryMinute(context)
        val usingSmsExpiry = Scheduler.isUsingSmsExpiry(context)

        val autoSendText = if (Prefs.isAutoSendEnabled(context)) {
            "Auto-send of \"TOK\" to 9771 is set for ${Scheduler.formatMinute(sendMinute)}."
        } else {
            "Auto-send is off, so remember to send \"TOK\" to 9771 yourself."
        }
        val expiryText = if (usingSmsExpiry && expiryMinute != null) {
            "The SMS says this token is valid until ${Scheduler.formatMinute(expiryMinute)}."
        } else {
            ""
        }

        val sendNow = PendingIntent.getBroadcast(
            context,
            20_000 + minute.coerceAtLeast(0),
            Intent(context, AutoSendReceiver::class.java)
                .setAction(AutoSendReceiver.ACTION_NOW)
                .putExtra(Scheduler.EXTRA_DATE, savedDate.toEpochDay()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        Notifier.show(
            context,
            NOTIFY_ID,
            Notifier.CHANNEL_REMINDERS,
            if (usingSmsExpiry && expiryMinute != null) {
                "Token expires today at ${Scheduler.formatMinute(expiryMinute)}"
            } else {
                "Token day: send TOK to 9771"
            },
            "Your next token date is today (${savedDate.format(Prefs.dateFormatter)}).",
            bigText = "Your next token date is today, ${savedDate.format(Prefs.dateFormatter)}.\n\n" +
                "$expiryText\n\nSend \"TOK\" to 9771 to request the token. $autoSendText",
            actions = listOf(
                "Send TOK now" to sendNow,
                "Open app" to Notifier.openAppPendingIntent(context, 30_000 + minute.coerceAtLeast(0))
            )
        )

        Prefs.addLog(context, "Reminder shown at ${Scheduler.formatMinute(minute)}")
    }

    private companion object {
        const val NOTIFY_ID = 1_000
    }
}
