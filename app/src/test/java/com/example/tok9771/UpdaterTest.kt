package com.example.tok9771

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {

    @Test
    fun newerVersionCodeIsAnUpdate() {
        assertTrue(Updater.isNewer(5, 4))
        assertTrue(Updater.isNewer(4, 3))
    }

    @Test
    fun sameOrOlderVersionCodeIsNotAnUpdate() {
        assertFalse(Updater.isNewer(4, 4))
        assertFalse(Updater.isNewer(3, 4))
    }

    @Test
    fun resolvesRelativeApkLinksAgainstTheManifest() {
        assertEquals(
            "https://example.com/tok9771/tok9771-1.4.apk",
            Updater.resolveApkUrl(
                "https://example.com/tok9771/update.json",
                "tok9771-1.4.apk"
            )
        )
    }

    @Test
    fun keepsAbsoluteApkLinks() {
        assertEquals(
            "https://cdn.example.com/builds/tok9771.apk",
            Updater.resolveApkUrl(
                "https://example.com/update.json",
                "https://cdn.example.com/builds/tok9771.apk"
            )
        )
    }
}
