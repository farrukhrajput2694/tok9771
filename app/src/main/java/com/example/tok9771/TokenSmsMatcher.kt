package com.example.tok9771

import java.time.ZoneId

/** One received SMS, kept free of Android types so it can be unit-tested. */
data class SmsRecord(
    val sender: String?,
    val body: String,
    val timestampMillis: Long
)

/** A token SMS together with the date/time parsed out of it. */
data class TokenMatch(
    val record: SmsRecord,
    val details: SmsParser.Details,
    /** True when the sender looked like the 9771 short code. */
    val fromKnownSender: Boolean
)

/**
 * Picks the best token SMS out of the inbox.
 *
 * Ordering matters because operators send more than one message: a request confirmation,
 * the token itself, delivery receipts, and so on. The newest message is not necessarily
 * the one with the date, so this looks through recent messages and prefers the newest
 * message that both reads like a token SMS and contains a parseable date.
 *
 * Content is also used as a fallback for alphanumeric sender IDs (for example "FIRS"),
 * which would otherwise be rejected by [SenderFilter].
 */
object TokenSmsMatcher {

    private val tokenWords = Regex(
        "(?:ٹوکن|token|فیول\\s+ریلیف|fuel\\s+relief)",
        RegexOption.IGNORE_CASE
    )

    /** True when the body reads like a token/fuel-relief message rather than a receipt. */
    fun looksLikeToken(body: String): Boolean = tokenWords.containsMatchIn(body)

    /**
     * Returns the newest usable token message, or null when none of the recent messages
     * contains both token wording and a valid date.
     */
    fun findNewestToken(
        messages: List<SmsRecord>,
        zone: ZoneId = ZoneId.systemDefault()
    ): TokenMatch? {
        // Inbox queries are already newest-first, but do not rely on the caller.
        val ordered = messages.sortedByDescending { it.timestampMillis }

        // 1. Best signal: a message that talks about a token and has a date.
        ordered.firstNotNullOfOrNull { record ->
            if (!looksLikeToken(record.body)) return@firstNotNullOfOrNull null
            val details = SmsParser.parseDetails(record.body, record.timestampMillis, zone)
                ?: return@firstNotNullOfOrNull null
            TokenMatch(record, details, SenderFilter.is9771(record.sender))
        }?.let { return it }

        // 2. Fallback: a dated message from the 9771 sender, even without the word "token".
        return ordered.firstNotNullOfOrNull { record ->
            if (!SenderFilter.is9771(record.sender)) return@firstNotNullOfOrNull null
            val details = SmsParser.parseDetails(record.body, record.timestampMillis, zone)
                ?: return@firstNotNullOfOrNull null
            TokenMatch(record, details, true)
        }
    }

    /** Senders of the newest messages, for diagnostics when nothing matches. */
    fun describeRecent(messages: List<SmsRecord>, limit: Int = 5): String =
        messages
            .sortedByDescending { it.timestampMillis }
            .take(limit)
            .joinToString("; ") { record ->
                val sender = record.sender?.takeIf { it.isNotBlank() } ?: "unknown"
                "$sender: ${record.body.replace("\n", " ").take(60)}"
            }
}
