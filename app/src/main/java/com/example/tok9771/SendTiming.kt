package com.example.tok9771

/**
 * Turns the token expiry time from the SMS (e.g. "valid until 08:17") into the actual
 * auto-send and reminder times.
 *
 * The user chose to send a few minutes *after* expiry so the new token does not replace
 * the still-valid one, and to remind 1 hour and 15 minutes before expiry.
 */
object SendTiming {

    /** Minutes after the SMS expiry time at which "TOK" is sent. */
    const val EXPIRY_DELAY_MINUTES = 3

    private const val MINUTES_PER_DAY = 24 * 60
    private const val LAST_MINUTE_OF_DAY = MINUTES_PER_DAY - 1

    /** Reminder offsets before the expiry time, in minutes. */
    private val REMINDERS_BEFORE_EXPIRY = listOf(60, 15)

    fun sendMinute(configuredMinute: Int, expiryMinute: Int?, followSmsTime: Boolean): Int {
        if (!followSmsTime || expiryMinute == null) {
            return configuredMinute.coerceIn(0, LAST_MINUTE_OF_DAY)
        }
        return (expiryMinute + EXPIRY_DELAY_MINUTES).coerceIn(0, LAST_MINUTE_OF_DAY)
    }

    fun reminderMinutes(
        configuredMinutes: Set<Int>,
        expiryMinute: Int?,
        followSmsTime: Boolean
    ): Set<Int> {
        if (!followSmsTime || expiryMinute == null) return configuredMinutes
        return REMINDERS_BEFORE_EXPIRY
            .map { (expiryMinute - it).coerceIn(0, LAST_MINUTE_OF_DAY) }
            .toSet()
    }
}
