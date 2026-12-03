package com.example.tok9771

import org.junit.Assert.assertEquals
import org.junit.Test

class SendTimingTest {

    @Test
    fun sendsThreeMinutesAfterExpiry() {
        assertEquals(
            8 * 60 + 20,
            SendTiming.sendMinute(configuredMinute = 23 * 60 + 58, expiryMinute = 8 * 60 + 17, followSmsTime = true)
        )
    }

    @Test
    fun usesConfiguredTimeWithoutExpiry() {
        assertEquals(
            23 * 60 + 58,
            SendTiming.sendMinute(configuredMinute = 23 * 60 + 58, expiryMinute = null, followSmsTime = true)
        )
    }

    @Test
    fun usesConfiguredTimeWhenFollowingIsOff() {
        assertEquals(
            23 * 60 + 58,
            SendTiming.sendMinute(configuredMinute = 23 * 60 + 58, expiryMinute = 8 * 60 + 17, followSmsTime = false)
        )
    }

    @Test
    fun doesNotCrossMidnight() {
        assertEquals(
            23 * 60 + 59,
            SendTiming.sendMinute(configuredMinute = 0, expiryMinute = 23 * 60 + 58, followSmsTime = true)
        )
    }

    @Test
    fun remindsOneHourAndFifteenMinutesBeforeExpiry() {
        assertEquals(
            setOf(7 * 60 + 17, 8 * 60 + 2),
            SendTiming.reminderMinutes(
                configuredMinutes = setOf(8 * 60, 12 * 60, 18 * 60, 22 * 60),
                expiryMinute = 8 * 60 + 17,
                followSmsTime = true
            )
        )
    }

    @Test
    fun remindersNeverGoNegative() {
        assertEquals(
            setOf(0),
            SendTiming.reminderMinutes(
                configuredMinutes = setOf(8 * 60),
                expiryMinute = 5,
                followSmsTime = true
            )
        )
    }

    @Test
    fun keepsConfiguredRemindersWhenFollowingIsOff() {
        val configured = setOf(8 * 60, 18 * 60)
        assertEquals(
            configured,
            SendTiming.reminderMinutes(configured, expiryMinute = 8 * 60 + 17, followSmsTime = false)
        )
    }
}
