package com.example.tok9771

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SenderFilterTest {

    @Test
    fun acceptsTheExactShortCode() {
        assertTrue(SenderFilter.is9771("9771"))
    }

    @Test
    fun acceptsPrefixesAndFormatting() {
        assertTrue(SenderFilter.is9771("+9771"))
        assertTrue(SenderFilter.is9771("9771-INFO"))
        assertTrue(SenderFilter.is9771("5519771"))
    }

    @Test
    fun rejectsOtherNumbers() {
        assertFalse(SenderFilter.is9771("97712"))
        assertFalse(SenderFilter.is9771("097710"))
        assertFalse(SenderFilter.is9771("12345"))
        assertFalse(SenderFilter.is9771(null))
        assertFalse(SenderFilter.is9771(""))
    }
}
