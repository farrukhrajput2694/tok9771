package com.example.tok9771

/** Decides whether an SMS sender is the 9771 short code. */
object SenderFilter {

    /**
     * True when the sender is the 9771 short code. Operators sometimes prefix the short code
     * with a country code, so a number ending in 9771 also counts.
     */
    fun is9771(sender: String?): Boolean {
        val raw = sender.orEmpty()
        val digits = raw.filter(Char::isDigit)
        if (digits == "9771" || digits.endsWith("9771")) return true
        // Alphanumeric sender IDs (for example "FIRS-9771") still carry the code.
        return raw.any(Char::isLetter) && raw.contains("9771")
    }
}
