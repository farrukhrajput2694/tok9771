package com.example.tok9771

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import java.time.LocalDate

/**
 * Sends "TOK" to 9771. Triggered either by the scheduled alarm or by the user
 * ("Send TOK now" button / notification action).
 */
class AutoSendReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val isAuto = action == Scheduler.ACTION_AUTO_SEND
        if (!isAuto && action != ACTION_NOW) return

        val savedDate = Prefs.getNextTokenDate(context)

        if (isAuto) {
            if (savedDate == null) return
            val epochDay = intent.getLongExtra(Scheduler.EXTRA_DATE, Long.MIN_VALUE)
            if (epochDay != savedDate.toEpochDay()) return
            if (savedDate != LocalDate.now()) return
            if (Prefs.isAlreadySentFor(context, savedDate)) {
                Prefs.addLog(context, "Auto-send skipped: TOK already sent today")
                return
            }
            // If the user just sent it manually (e.g. from the reminder), do not duplicate.
            val sinceLastSend = System.currentTimeMillis() - Prefs.getLastSendAt(context)
            if (sinceLastSend in 0..MANUAL_SEND_COOLDOWN_MS) {
                Prefs.addLog(context, "Auto-send skipped: TOK was sent manually moments ago")
                return
            }
        }

        send(context, savedDate, isAuto)
    }

    private fun send(context: Context, date: LocalDate?, isAuto: Boolean) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            Prefs.addLog(context, "Could not send TOK: SEND_SMS permission is not granted")
            Notifier.show(
                context,
                NOTIFY_ID,
                Notifier.CHANNEL_AUTOMATION,
                "TOK was not sent — permission missing",
                "Open Tok 9771 and allow SMS permission.",
                bigText = "The app needs the SMS permission to send \"TOK\" to 9771.",
                actions = listOf(
                    "Open app" to Notifier.openAppPendingIntent(context, NOTIFY_ID + 1)
                )
            )
            return
        }

        val sentIntent = PendingIntent.getBroadcast(
            context,
            SENT_REQUEST,
            Intent(context, SmsSentReceiver::class.java)
                .setAction(SmsSentReceiver.ACTION_SENT)
                .putExtra(Scheduler.EXTRA_DATE, date?.toEpochDay() ?: Long.MIN_VALUE)
                .putExtra(SmsSentReceiver.EXTRA_AUTO, isAuto),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val whenText = if (isAuto) "Scheduled auto-send" else "Manual send"
        try {
            val sms = if (android.os.Build.VERSION.SDK_INT >= 31) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            } ?: throw IllegalStateException("SMS service unavailable")
            sms.sendTextMessage(TARGET_NUMBER, null, MESSAGE, sentIntent, null)

            if (isAuto) {
                if (date != null) Prefs.markSent(context, date)
            } else {
                Prefs.recordManualSend(context)
            }
            Prefs.addLog(context, "$whenText: handed \"$MESSAGE\" to the network for $TARGET_NUMBER")

            Notifier.show(
                context,
                NOTIFY_ID,
                Notifier.CHANNEL_AUTOMATION,
                "TOK sent to 9771",
                "The request SMS was handed to your mobile network.",
                bigText = "Sent \"TOK\" to 9771. If no token arrives, open the app and send it again.",
                actions = listOf(
                    "Open app" to Notifier.openAppPendingIntent(context, NOTIFY_ID + 1)
                )
            )
        } catch (e: Exception) {
            Prefs.addLog(context, "Failed to send TOK: ${e.message}")
            Notifier.show(
                context,
                NOTIFY_ID + 2,
                Notifier.CHANNEL_AUTOMATION,
                "Sending TOK failed",
                "Open the app and try again.",
                bigText = "The app could not hand the SMS to the network: ${e.message}",
                actions = listOf(
                    "Open app" to Notifier.openAppPendingIntent(context, NOTIFY_ID + 3)
                )
            )
        }
    }

    companion object {
        const val ACTION_NOW = "com.example.tok9771.action.NOW"
        const val TARGET_NUMBER = "9771"
        const val MESSAGE = "TOK"
        private const val NOTIFY_ID = 2_001
        private const val SENT_REQUEST = 77_001
        private const val MANUAL_SEND_COOLDOWN_MS = 5 * 60 * 1000L
    }
}
