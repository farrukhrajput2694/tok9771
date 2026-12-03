package com.example.tok9771

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Reports whether the network accepted the TOK SMS. */
class SmsSentReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SENT) return

        val isAuto = intent.getBooleanExtra(EXTRA_AUTO, false)
        val label = if (isAuto) "Scheduled auto-send" else "Manual send"
        val success = resultCode == Activity.RESULT_OK

        if (success) {
            Prefs.addLog(context, "$label result: SMS sent successfully")
        } else {
            Prefs.addLog(context, "$label result: SMS failed (code $resultCode)")
            Notifier.show(
                context,
                NOTIFY_ID,
                Notifier.CHANNEL_AUTOMATION,
                "TOK may not have been sent",
                "The network reported error code $resultCode.",
                bigText = "The request SMS to 9771 failed with code $resultCode. " +
                    "Open the app and use \"Send TOK now\" to retry.",
                actions = listOf(
                    "Open app" to Notifier.openAppPendingIntent(context, NOTIFY_ID + 1)
                )
            )
        }
    }

    companion object {
        const val ACTION_SENT = "com.example.tok9771.action.SMS_SENT"
        const val EXTRA_AUTO = "auto"
        private const val NOTIFY_ID = 2_002
    }
}
