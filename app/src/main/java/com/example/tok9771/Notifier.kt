package com.example.tok9771

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object Notifier {
    const val CHANNEL_REMINDERS = "tok_reminders"
    const val CHANNEL_AUTOMATION = "tok_automation"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Token reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Reminders on the day your next 9771 token is available"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
        }

        val automation = NotificationChannel(
            CHANNEL_AUTOMATION,
            "Token automation",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Results of automatically sending TOK to 9771"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
        }

        manager.createNotificationChannel(reminders)
        manager.createNotificationChannel(automation)
    }

    fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            openApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun show(
        context: Context,
        id: Int,
        channel: String,
        title: String,
        text: String,
        bigText: String? = null,
        actions: List<Pair<String, PendingIntent>> = emptyList()
    ) {
        ensureChannels(context)

        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            id,
            openApp,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_token)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)

        if (bigText != null) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
        }
        actions.forEach { (label, actionIntent) ->
            builder.addAction(0, label, actionIntent)
        }

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
            // Notification permission missing; the in-app log still records what happened.
        }
    }
}
