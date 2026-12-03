package com.example.tok9771

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.ZoneId

/**
 * Owns all AlarmManager alarms:
 *  - one alarm per reminder time on the token day,
 *  - one alarm at the effective send time (the SMS expiry time plus a small delay, or the
 *    configured fallback time) that sends TOK.
 *
 * Every time the date or settings change we cancel the previous set and schedule the new one.
 */
object Scheduler {
    const val ACTION_REMINDER = "com.example.tok9771.action.REMINDER"
    const val ACTION_AUTO_SEND = "com.example.tok9771.action.AUTO_SEND"
    const val EXTRA_DATE = "date_epoch_day"
    const val EXTRA_MINUTE = "minute"

    fun formatMinute(minute: Int): String = "%02d:%02d".format(minute / 60, minute % 60)

    fun canUseExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return am.canScheduleExactAlarms()
    }

    /** The minute at which TOK will actually be sent on the token day. */
    fun effectiveSendMinute(context: Context): Int =
        SendTiming.sendMinute(
            configuredMinute = Prefs.getSendMinute(context),
            expiryMinute = Prefs.getExpiryMinute(context),
            followSmsTime = Prefs.isFollowSmsExpiryEnabled(context)
        )

    /** The minutes at which reminders will actually fire on the token day. */
    fun effectiveReminderMinutes(context: Context): Set<Int> {
        if (!Prefs.areRemindersEnabled(context)) return emptySet()
        return SendTiming.reminderMinutes(
            configuredMinutes = Prefs.getReminderMinutes(context),
            expiryMinute = Prefs.getExpiryMinute(context),
            followSmsTime = Prefs.isFollowSmsExpiryEnabled(context)
        )
    }

    fun isUsingSmsExpiry(context: Context): Boolean =
        Prefs.isFollowSmsExpiryEnabled(context) && Prefs.hasExpiryTime(context)

    fun reschedule(context: Context) {
        cancelPrevious(context)

        val date = Prefs.getNextTokenDate(context) ?: return
        if (date.isBefore(LocalDate.now())) return

        val reminders = effectiveReminderMinutes(context)
        val sendMinute = effectiveSendMinute(context)
        val autoSend = Prefs.isAutoSendEnabled(context)
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val exactAllowed = canUseExactAlarms(context)

        reminders.forEach { minute ->
            schedule(
                context, am, date, minute, ACTION_REMINDER,
                ReminderReceiver::class.java, exactAllowed
            )
        }
        if (autoSend) {
            val today = LocalDate.now()
            val sendAt = date.atTime(sendMinute / 60, sendMinute % 60)
            val missedToday = date == today &&
                !sendAt.isAfter(java.time.LocalDateTime.now()) &&
                !Prefs.isAlreadySentFor(context, date)

            if (missedToday) {
                // The send time already passed (e.g. phone was off). Retry shortly.
                Prefs.addLog(context, "Auto-send time already passed; retrying shortly")
                scheduleAt(
                    context, am, date, sendMinute, ACTION_AUTO_SEND,
                    AutoSendReceiver::class.java, System.currentTimeMillis() + 5_000,
                    exactAllowed
                )
            } else {
                schedule(
                    context, am, date, sendMinute, ACTION_AUTO_SEND,
                    AutoSendReceiver::class.java, exactAllowed
                )
            }
        }

        Prefs.setScheduledState(context, buildState(date, reminders, sendMinute, autoSend))
    }

    private fun buildState(
        date: LocalDate,
        reminders: Set<Int>,
        sendMinute: Int,
        autoSend: Boolean
    ): String =
        listOf(
            date.toEpochDay().toString(),
            "r:" + reminders.sorted().joinToString(","),
            "s:" + if (autoSend) sendMinute.toString() else "-"
        ).joinToString("|")

    private fun cancelPrevious(context: Context) {
        val state = Prefs.getScheduledState(context) ?: return
        val parts = state.split('|')
        val epochDay = parts.getOrNull(0)?.toLongOrNull() ?: return
        val reminders = parts.getOrNull(1)
            ?.removePrefix("r:")
            ?.split(',')
            ?.mapNotNull { it.trim().toIntOrNull() }
            .orEmpty()
        val sendMinute = parts.getOrNull(2)
            ?.removePrefix("s:")
            ?.toIntOrNull()

        val am = context.getSystemService(AlarmManager::class.java) ?: return
        reminders.forEach { minute ->
            am.cancel(pendingIntent(context, ReminderReceiver::class.java, ACTION_REMINDER, epochDay, minute))
        }
        if (sendMinute != null) {
            am.cancel(pendingIntent(context, AutoSendReceiver::class.java, ACTION_AUTO_SEND, epochDay, sendMinute))
        }
        Prefs.setScheduledState(context, null)
    }

    private fun <T : BroadcastReceiver> schedule(
        context: Context,
        am: AlarmManager,
        date: LocalDate,
        minute: Int,
        action: String,
        receiverClass: Class<T>,
        exactAllowed: Boolean
    ) {
        val triggerAt = date.atTime(minute / 60, minute % 60)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        scheduleAt(context, am, date, minute, action, receiverClass, triggerAt, exactAllowed)
    }

    private fun <T : BroadcastReceiver> scheduleAt(
        context: Context,
        am: AlarmManager,
        date: LocalDate,
        minute: Int,
        action: String,
        receiverClass: Class<T>,
        triggerAt: Long,
        exactAllowed: Boolean
    ) {
        if (triggerAt <= System.currentTimeMillis() + 2_000) return

        val pi = pendingIntent(context, receiverClass, action, date.toEpochDay(), minute)
        try {
            if (exactAllowed) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (e: SecurityException) {
            Prefs.addLog(context, "Could not set exact alarm: ${e.message}")
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    private fun <T : BroadcastReceiver> pendingIntent(
        context: Context,
        receiverClass: Class<T>,
        action: String,
        epochDay: Long,
        minute: Int
    ): PendingIntent {
        val typeFlag = if (action == ACTION_AUTO_SEND) 5_000 else 0
        val requestCode = ((epochDay % 100_000).toInt() * 10_000) + typeFlag + minute
        val intent = Intent(context, receiverClass)
            .setAction(action)
            .putExtra(EXTRA_DATE, epochDay)
            .putExtra(EXTRA_MINUTE, minute)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
