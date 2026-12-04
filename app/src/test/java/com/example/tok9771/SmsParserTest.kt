package com.example.tok9771

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SmsParserTest {

    private val zone: ZoneId = ZoneId.of("UTC")

    private fun at(date: String): Long =
        LocalDate.parse(date).atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun parsesDayMonthLikeTheRealMessage() {
        val result = SmsParser.parse(
            "Your next token date is 03-Dec. Send TOK to 9771.",
            at("2026-12-01"),
            zone
        )
        assertEquals(LocalDate.of(2026, 12, 3), result)
    }

    @Test
    fun acceptsSameDay() {
        val result = SmsParser.parse("Next token: 03-Dec", at("2026-12-03"), zone)
        assertEquals(LocalDate.of(2026, 12, 3), result)
    }

    @Test
    fun rollsDecemberMessageIntoJanuary() {
        val result = SmsParser.parse("Next token date 3-Jan", at("2026-12-30"), zone)
        assertEquals(LocalDate.of(2027, 1, 3), result)
    }

    @Test
    fun parsesMonthNameFirst() {
        val result = SmsParser.parse("Token available on 3rd December", at("2026-11-20"), zone)
        assertEquals(LocalDate.of(2026, 12, 3), result)
    }

    @Test
    fun parsesIsoDate() {
        val result = SmsParser.parse("Next token date: 2026-12-03", at("2026-11-20"), zone)
        assertEquals(LocalDate.of(2026, 12, 3), result)
    }

    @Test
    fun parsesNumericDateWithYear() {
        val result = SmsParser.parse("Date 03/12/2026", at("2026-11-20"), zone)
        assertEquals(LocalDate.of(2026, 12, 3), result)
    }

    @Test
    fun prefersDateNextToTheKeywordOverAnEarlierReferenceDate() {
        val result = SmsParser.parse(
            "On 03-Dec we processed your request. Next token date: 05-Dec.",
            at("2026-12-03"),
            zone
        )
        assertEquals(LocalDate.of(2026, 12, 5), result)
    }

    @Test
    fun acceptsDateBeforeTheKeyword() {
        val result = SmsParser.parse("03-Dec is your next token date.", at("2026-12-01"), zone)
        assertEquals(LocalDate.of(2026, 12, 3), result)
    }

    @Test
    fun parsesTheRealUrduMessage() {
        // Verbatim sample, including the invisible LRM/RLM marks around the date.
        val sample =
            "آپ ٹوکن نمبر 4193130321 سے سواری نمبر AVT2691 کے لیے 500 روپے کا فیول ریلیف حاصل کر سکتے ہیں۔ " +
                "یہ ٹوکن ‎08:17 05-Nov‏ تک قابلِ استعمال ہے۔"
        assertEquals(
            LocalDate.of(2026, 11, 5),
            SmsParser.parse(sample, at("2026-11-01"), zone)
        )
    }

    @Test
    fun realMessageDoesNotMistakeTokenNumberOrTimeForADate() {
        val sample =
            "آپ ٹوکن نمبر 4193130321 سے سواری نمبر AVT2691 کے لیے 500 روپے کا فیول ریلیف حاصل کر سکتے ہیں۔ " +
                "یہ ٹوکن ‎08:17 05-Nov‏ تک قابلِ استعمال ہے۔"
        val parsed = SmsParser.parseDetails(sample, at("2026-11-01"), zone)
        assertEquals(LocalDate.of(2026, 11, 5), parsed?.date)
        assertEquals(8 * 60 + 17, parsed?.expiryMinute)
        assertEquals("4193130321", parsed?.tokenNumber)
        assertEquals("AVT2691", parsed?.vehicleNumber)
        assertEquals(500, parsed?.amountRupees)
    }

    @Test
    fun rollsTheRealMessageForwardWhenReceivedAfterTheDate() {
        val sample =
            "یہ ٹوکن ‎08:17 05-Nov‏ تک قابلِ استعمال ہے۔"
        assertEquals(
            LocalDate.of(2027, 11, 5),
            SmsParser.parse(sample, at("2026-12-03"), zone)
        )
    }

    @Test
    fun parsesUrduDigits() {
        val sample = "یہ ٹوکن ۰۸:۱۷ ۰۵-Nov تک قابلِ استعمال ہے۔"
        val parsed = SmsParser.parseDetails(sample, at("2026-11-01"), zone)
        assertEquals(LocalDate.of(2026, 11, 5), parsed?.date)
        assertEquals(8 * 60 + 17, parsed?.expiryMinute)
    }

    @Test
    fun keepsASlightlyLateMessageOnTheSameYearForCatchUp() {
        val sample = "یہ ٹوکن ‎08:17 05-Nov‏ تک قابلِ استعمال ہے۔"
        assertEquals(
            LocalDate.of(2026, 11, 5),
            SmsParser.parse(sample, at("2026-11-06"), zone)
        )
    }

    @Test
    fun rollsAnOldMessageToNextYear() {
        val sample = "یہ ٹوکن ‎08:17 05-Nov‏ تک قابلِ استعمال ہے۔"
        assertEquals(
            LocalDate.of(2027, 11, 5),
            SmsParser.parse(sample, at("2026-11-10"), zone)
        )
    }

    @Test
    fun ignoresInvalidDate() {
        assertNull(SmsParser.parse("31-Feb is not a real date", at("2026-01-01"), zone))
    }

    @Test
    fun returnsNullWhenNoDate() {
        assertNull(SmsParser.parse("Your token request is being processed.", at("2026-01-01"), zone))
    }

    @Test
    fun parsesAFullyUrduMonthName() {
        val sample = "یہ ٹوکن 08:17 05-نومبر تک قابلِ استعمال ہے۔"
        assertEquals(
            LocalDate.of(2026, 11, 5),
            SmsParser.parse(sample, at("2026-11-01"), zone)
        )
    }

    @Test
    fun parsesUrduMonthBeforeTheDay() {
        val sample = "یہ ٹوکن 08:17 نومبر 05 تک قابلِ استعمال ہے۔"
        assertEquals(
            LocalDate.of(2026, 11, 5),
            SmsParser.parse(sample, at("2026-11-01"), zone)
        )
    }

    @Test
    fun parsesTheUsersExactMessage() {
        // Verbatim message, including the invisible LRM/RLM marks around "21:32 10-Dec".
        val sample =
            "آپ ٹوکن نمبر 3390413455 سے سواری نمبر AVT2691 کے لیے 500 روپے کا فیول ریلیف " +
                "حاصل کر سکتے ہیں۔ یہ ٹوکن ‎21:32 10-Dec‏ تک قابلِ استعمال ہے۔"
        val parsed = SmsParser.parseDetails(sample, at("2026-12-03"), zone)
        assertEquals(LocalDate.of(2026, 12, 10), parsed?.date)
        assertEquals(21 * 60 + 32, parsed?.expiryMinute)
        assertEquals("3390413455", parsed?.tokenNumber)
        assertEquals("AVT2691", parsed?.vehicleNumber)
        assertEquals(500, parsed?.amountRupees)
    }

    @Test
    fun parsesTheSameMessageWithAUnicodeDashAndNonBreakingSpace() {
        // Some keyboards/clipboard paths replace the hyphen and the space.
        val sample =
            "آپ ٹوکن نمبر 3390413455 سے سواری نمبر AVT2691 کے لیے 500 روپے کا فیول ریلیف " +
                "حاصل کر سکتے ہیں۔ یہ ٹوکن ‎21:32\u00A010\u2013Dec‏ تک قابلِ استعمال ہے۔"
        val parsed = SmsParser.parseDetails(sample, at("2026-12-03"), zone)
        assertEquals(LocalDate.of(2026, 12, 10), parsed?.date)
        assertEquals(21 * 60 + 32, parsed?.expiryMinute)
    }
}
