package com.example.tok9771

import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * Finds the "next token" date inside an SMS from 9771.
 *
 * Supported forms (case-insensitive):
 *   03-Dec, 03 Dec, 3rd December, 3-Dec-2026, 2026-12-03, 03/12/2026
 *
 * The usual message has no year, so the year is inferred: a date that has already passed
 * relative to the SMS arrival is treated as next year (e.g. "3-Jan" arriving on 30-Dec).
 *
 * A real message looks like:
 *   "... یہ ٹوکن 08:17 05-Nov تک قابلِ استعمال ہے۔"
 * so the time next to the date (if any) is returned as the token expiry time.
 *
 * If the message contains several dates, the one closest to wording such as
 * "next token date" / "available on" / "date" wins. Otherwise the earliest date wins.
 */
object SmsParser {

    /** Date plus the optional "valid until" time and token details found in the message. */
    data class Details(
        val date: LocalDate,
        val expiryMinute: Int?,
        val tokenNumber: String? = null,
        val vehicleNumber: String? = null,
        val amountRupees: Int? = null
    )

    private val englishMonths = mapOf(
        "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
        "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12
    )

    /** Fully Urdu month names, in case the operator localises the whole date. */
    private val urduMonths = mapOf(
        "جنوری" to 1, "فروری" to 2, "مارچ" to 3, "اپریل" to 4,
        "مئی" to 5, "جون" to 6, "جولائی" to 7, "اگست" to 8,
        "ستمبر" to 9, "اکتوبر" to 10, "نومبر" to 11, "دسمبر" to 12
    )

    private val monthAlternation = englishMonths.keys.joinToString("|")
    private val urduMonthAlternation = urduMonths.keys.joinToString("|")

    private val dayMonth = Regex(
        "(?<!\\d)([0-9]{1,2})\\s*[-/.\\s]\\s*($monthAlternation)[a-z]*\\b",
        RegexOption.IGNORE_CASE
    )

    private val dayOrdinalMonth = Regex(
        "(?<!\\d)([0-9]{1,2})(?:st|nd|rd|th)?\\s+($monthAlternation)[a-z]*\\b",
        RegexOption.IGNORE_CASE
    )

    private val monthDay = Regex(
        "\\b($monthAlternation)[a-z]*\\.?\\s+([0-9]{1,2})(?:st|nd|rd|th)?\\b",
        RegexOption.IGNORE_CASE
    )

    private val isoDate = Regex("(?<!\\d)(20[0-9]{2})[-/]([0-9]{1,2})[-/]([0-9]{1,2})(?!\\d)")

    private val numericDate = Regex("(?<!\\d)([0-9]{1,2})[-/]([0-9]{1,2})[-/](20[0-9]{2})(?!\\d)")

    /** "05 نومبر" / "۵ نومبر". */
    private val dayMonthUrdu = Regex(
        "(?<!\\d)([0-9]{1,2})\\s*[-/.\\s]\\s*($urduMonthAlternation)"
    )

    /** "نومبر 05". */
    private val monthDayUrdu = Regex(
        "($urduMonthAlternation)\\s*([0-9]{1,2})(?!\\d)"
    )

    /** Time of day, optionally with am/pm. */
    private val timeOfDay = Regex(
        "(?<![0-9:])([0-9]{1,2}):([0-9]{2})(?:\\s*([AaPp])\\.?\\s*[Mm]\\.?)?(?![0-9])"
    )

    private val keyword = Regex(
        "\\b(?:next\\s+token(?:\\s+date)?|token\\s+date|next\\s+date|" +
            "available\\s+(?:on|from)|date|valid\\s+(?:until|till|up\\s+to))\\b",
        RegexOption.IGNORE_CASE
    )

    /** "ٹوکن نمبر 4193130321" / "token number: 4193130321". */
    private val tokenNumber = Regex(
        "(?:ٹوکن|token)\\s*(?:نمبر|number|no\\.?)?\\s*[:#-]?\\s*([0-9]{4,})",
        RegexOption.IGNORE_CASE
    )

    /** "سواری نمبر AVT2691" / "vehicle number AVT-2691". */
    private val vehicleNumber = Regex(
        "(?:سواری|گاڑی|vehicle)\\s*(?:نمبر|number|no\\.?)?\\s*[:#-]?\\s*" +
            "([A-Za-z]{2,4}[- ]?[0-9]{2,6})",
        RegexOption.IGNORE_CASE
    )

    /** "500 روپے" / "Rs 500". */
    private val amountRupees = Regex(
        "(?:([0-9]{2,5})\\s*(?:روپے|روپۓ|rup(?:ee|ees)?|pkr)|(?:rs\\.?|pkr)\\s*([0-9]{2,5}))",
        RegexOption.IGNORE_CASE
    )

    private data class RawDate(
        val date: LocalDate,
        val position: Int,
        val end: Int,
        val yearless: Boolean
    )

    fun parse(text: String, receivedAtMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate? =
        parseDetails(text, receivedAtMillis, zone)?.date

    fun parseDetails(
        text: String,
        receivedAtMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Details? {
        if (text.isBlank()) return null

        // Normalise digits, bidi marks and Unicode spaces/dashes so an unusual copy of the
        // same message still matches. Every mapping is one character to one character, so the
        // match positions used below stay valid.
        val normalized = normalizeForParsing(text)

        val receivedDate = Instant.ofEpochMilli(receivedAtMillis).atZone(zone).toLocalDate()
        val year = receivedDate.year
        val matches = mutableListOf<RawDate>()

        isoDate.findAll(normalized).forEach { m ->
            safeDate(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
                ?.let { matches += RawDate(it, m.range.first, m.range.last + 1, false) }
        }

        numericDate.findAll(normalized).forEach { m ->
            safeDate(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt())
                ?.let { matches += RawDate(it, m.range.first, m.range.last + 1, false) }
        }

        dayMonth.findAll(normalized).forEach { m ->
            val month = englishMonths[m.groupValues[2].take(3).lowercase(Locale.ROOT)] ?: return@forEach
            safeDate(year, month, m.groupValues[1].toInt())
                ?.let { matches += RawDate(it, m.range.first, m.range.last + 1, true) }
        }

        dayOrdinalMonth.findAll(normalized).forEach { m ->
            val month = englishMonths[m.groupValues[2].take(3).lowercase(Locale.ROOT)] ?: return@forEach
            safeDate(year, month, m.groupValues[1].toInt())
                ?.let { matches += RawDate(it, m.range.first, m.range.last + 1, true) }
        }

        monthDay.findAll(normalized).forEach { m ->
            val month = englishMonths[m.groupValues[1].take(3).lowercase(Locale.ROOT)] ?: return@forEach
            safeDate(year, month, m.groupValues[2].toInt())
                ?.let { matches += RawDate(it, m.range.first, m.range.last + 1, true) }
        }

        dayMonthUrdu.findAll(normalized).forEach { m ->
            val month = urduMonths[m.groupValues[2]] ?: return@forEach
            safeDate(year, month, m.groupValues[1].toInt())
                ?.let { matches += RawDate(it, m.range.first, m.range.last + 1, true) }
        }

        monthDayUrdu.findAll(normalized).forEach { m ->
            val month = urduMonths[m.groupValues[1]] ?: return@forEach
            safeDate(year, month, m.groupValues[2].toInt())
                ?.let { matches += RawDate(it, m.range.first, m.range.last + 1, true) }
        }

        if (matches.isEmpty()) return null

        val adjusted = matches
            .distinctBy { it.date to it.position }
            .map { raw ->
                if (raw.yearless && raw.date.isBefore(receivedDate.minusDays(PAST_GRACE_DAYS))) {
                    raw.copy(date = raw.date.plusYears(1))
                } else {
                    raw
                }
            }

        val chosen = chooseDate(normalized, adjusted) ?: return null
        val amount = amountRupees.find(normalized)?.let { m ->
            (m.groupValues[1].ifBlank { m.groupValues[2] }).toIntOrNull()
        }
        return Details(
            date = chosen.date,
            expiryMinute = findExpiryMinute(normalized, chosen),
            tokenNumber = tokenNumber.find(normalized)?.groupValues?.get(1),
            vehicleNumber = vehicleNumber.find(normalized)?.groupValues?.get(1),
            amountRupees = amount
        )
    }

    private fun chooseDate(text: String, dates: List<RawDate>): RawDate? {
        val keywords = keyword.findAll(text).toList()
        if (keywords.isNotEmpty()) {
            val best = dates
                .map { raw -> raw to keywordDistance(raw.position, keywords) }
                .filter { (_, distance) -> distance <= MAX_KEYWORD_DISTANCE }
                .minByOrNull { (_, distance) -> distance }

            if (best != null) return best.first
        }

        // No useful wording: trust an explicit (four-digit year) date, else the earliest one.
        val explicit = dates.filter { !it.yearless }
        if (explicit.isNotEmpty()) return explicit.minByOrNull { it.date }
        return dates.minByOrNull { it.date }
    }

    /**
     * Picks the time closest to the chosen date, e.g. "08:17 05-Nov" or "05-Nov, 8:17 pm".
     * Returns minutes after midnight, or null when the message has no time.
     */
    private fun findExpiryMinute(text: String, date: RawDate): Int? {
        val candidates = timeOfDay.findAll(text).mapNotNull { m ->
            minuteOfDay(m.groupValues[1], m.groupValues[2], m.groupValues[3])?.let { minute ->
                val distance = when {
                    m.range.last < date.position -> date.position - m.range.last
                    m.range.first > date.end -> m.range.first - date.end
                    else -> 0
                }
                Triple(minute, distance, m.range.last < date.position)
            }
        }.filter { it.second <= MAX_TIME_DISTANCE }

        // Prefer the nearest time; on a tie prefer the one written before the date.
        val best = candidates.minWithOrNull(
            compareBy<Triple<Int, Int, Boolean>> { it.second }
                .thenBy { if (it.third) 0 else 1 }
        )
        return best?.first
    }

    private fun minuteOfDay(hourText: String, minuteText: String, meridiem: String): Int? {
        var hour = hourText.toIntOrNull() ?: return null
        val minute = minuteText.toIntOrNull() ?: return null
        if (minute !in 0..59) return null

        if (meridiem.isNotEmpty()) {
            if (hour !in 1..12) return null
            when (meridiem.lowercase(Locale.ROOT)) {
                "p" -> if (hour != 12) hour += 12
                "a" -> if (hour == 12) hour = 0
            }
            return hour * 60 + minute
        }

        if (hour !in 0..23) return null
        return hour * 60 + minute
    }

    /**
     * Normalises text before matching:
     *  - Arabic-Indic (٠-٩) and Urdu/Persian (۰-۹) digits to ASCII,
     *  - invisible bidi/zero-width marks and non-breaking spaces to a plain space,
     *  - Unicode dashes to an ASCII hyphen.
     *
     * Each character maps to exactly one character, so [MatchResult] positions stay valid.
     */
    private fun normalizeForParsing(text: String): String = buildString(text.length) {
        for (c in text) {
            append(
                when {
                    c in '\u0660'..'\u0669' -> '0' + (c - '\u0660')
                    c in '\u06F0'..'\u06F9' -> '0' + (c - '\u06F0')
                    // Bidi and zero-width marks that can sit inside a date/time.
                    c == '\u200E' || c == '\u200F' || c == '\u061C' -> ' '
                    c in '\u202A'..'\u202E' -> ' '
                    c in '\u2066'..'\u2069' -> ' '
                    c == '\u200B' || c == '\u200C' || c == '\u200D' || c == '\uFEFF' -> ' '
                    // Plain, non-breaking and thin spaces.
                    c == '\u00A0' || c == '\u1680' || c == '\u2000' || c == '\u2001' ||
                        c == '\u2002' || c == '\u2003' || c == '\u2004' || c == '\u2005' ||
                        c == '\u2006' || c == '\u2007' || c == '\u2008' || c == '\u2009' ||
                        c == '\u200A' || c == '\u202F' || c == '\u205F' || c == '\u3000' -> ' '
                    // Hyphen variants.
                    c in '\u2010'..'\u2015' || c == '\u2212' || c == '\uFE63' -> '-'
                    else -> c
                }
            )
        }
    }

    /**
     * Distance in characters between a date and the nearest matching keyword.
     * Dates that come after the keyword are preferred.
     */
    private fun keywordDistance(position: Int, keywords: List<MatchResult>): Int =
        keywords.minOf { kw ->
            when {
                position >= kw.range.last -> position - kw.range.last
                else -> (kw.range.first - position) + BEFORE_KEYWORD_PENALTY
            }
        }

    private fun safeDate(year: Int, month: Int, day: Int): LocalDate? =
        try {
            LocalDate.of(year, month, day)
        } catch (_: DateTimeException) {
            null
        }

    private const val BEFORE_KEYWORD_PENALTY = 30
    private const val MAX_KEYWORD_DISTANCE = 80
    private const val MAX_TIME_DISTANCE = 40

    /**
     * A date this many days in the past is still treated as "this year", so an SMS that is
     * delivered slightly late (for example after the 08:17 expiry) can still trigger a catch-up
     * send instead of being scheduled a whole year later.
     */
    private const val PAST_GRACE_DAYS = 2L
}
