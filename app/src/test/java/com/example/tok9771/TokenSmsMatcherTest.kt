package com.example.tok9771

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TokenSmsMatcherTest {

    private val zone: ZoneId = ZoneId.of("UTC")

    private fun at(date: String): Long =
        LocalDate.parse(date).atStartOfDay(zone).toInstant().toEpochMilli()

    private val tokenMessage =
        "آپ ٹوکن نمبر 4193130321 سے سواری نمبر AVT2691 کے لیے 500 روپے کا فیول ریلیف حاصل کر سکتے ہیں۔ " +
            "یہ ٹوکن ‎08:17 05-Nov‏ تک قابلِ استعمال ہے۔"

    @Test
    fun findsTokenFromAnAlphanumericSender() {
        val match = TokenSmsMatcher.findNewestToken(
            listOf(SmsRecord("FIRS", tokenMessage, at("2026-11-01"))),
            zone
        )
        assertEquals(LocalDate.of(2026, 11, 5), match?.details?.date)
        assertFalse(match?.fromKnownSender ?: true)
    }

    @Test
    fun skipsANewer9771MessageWithoutADate() {
        val messages = listOf(
            SmsRecord("9771", "Your request has been received.", at("2026-11-02")),
            SmsRecord("9771", tokenMessage, at("2026-11-01"))
        )
        val match = TokenSmsMatcher.findNewestToken(messages, zone)
        assertEquals(LocalDate.of(2026, 11, 5), match?.details?.date)
        assertTrue(match?.fromKnownSender ?: false)
    }

    @Test
    fun ignoresUnrelatedMessagesThatContainDates() {
        val messages = listOf(
            SmsRecord("HBL", "Your statement for 05-Dec 2026 is ready.", at("2026-11-20")),
            SmsRecord("923001234567", "Meeting on 06-Dec at 10:00.", at("2026-11-21"))
        )
        assertNull(TokenSmsMatcher.findNewestToken(messages, zone))
    }

    @Test
    fun fallsBackToADatedMessageFrom9771() {
        val match = TokenSmsMatcher.findNewestToken(
            listOf(SmsRecord("9771", "Next date 05-Dec", at("2026-11-01"))),
            zone
        )
        assertEquals(LocalDate.of(2026, 12, 5), match?.details?.date)
        assertTrue(match?.fromKnownSender ?: false)
    }

    @Test
    fun prefersTheNewestTokenMessage() {
        val older = tokenMessage.replace("05-Nov", "03-Nov")
        val newer = tokenMessage.replace("05-Nov", "07-Nov")
        val match = TokenSmsMatcher.findNewestToken(
            listOf(
                SmsRecord("9771", newer, at("2026-11-02")),
                SmsRecord("9771", older, at("2026-11-01"))
            ),
            zone
        )
        assertEquals(LocalDate.of(2026, 11, 7), match?.details?.date)
    }

    @Test
    fun findsTheUsersExactMessageFromAnUnknownSender() {
        val message =
            "آپ ٹوکن نمبر 3390413455 سے سواری نمبر AVT2691 کے لیے 500 روپے کا فیول ریلیف " +
                "حاصل کر سکتے ہیں۔ یہ ٹوکن ‎21:32 10-Dec‏ تک قابلِ استعمال ہے۔"
        val match = TokenSmsMatcher.findNewestToken(
            listOf(SmsRecord("9771", message, at("2026-12-03"))),
            zone
        )
        assertEquals(LocalDate.of(2026, 12, 10), match?.details?.date)
        assertEquals(21 * 60 + 32, match?.details?.expiryMinute)

        val fromAlpha = TokenSmsMatcher.findNewestToken(
            listOf(SmsRecord("FIRS", message, at("2026-12-03"))),
            zone
        )
        assertEquals(LocalDate.of(2026, 12, 10), fromAlpha?.details?.date)
        assertFalse(fromAlpha?.fromKnownSender ?: true)
    }
}
