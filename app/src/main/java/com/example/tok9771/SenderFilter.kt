package com.example.tok9771

/** Decides whether an SMS sender is the 9771 short code. */
object SenderFilter {

    /**
     * True when the sender is the 9771 short code. Operators sometimes prefix the short code
     * with a country code, so a number ending in 9771 also counts.
     */
    fun is9771(sender: String?): Boolean {
        val digits = sender.orEmpty().filter(Char::isDigit)
        return digits == "9771" || digits.endsWith("9771")
    }
}
