package ru.alexeystarchikov.moneywallet.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdateChannelTest {
    private fun latest(release: String?, beta: String?) = """
        {
          ${release?.let { """"release": {"windows": {"version":"$it","url":"r/$it.msi"}, "macos": {"version":"$it","url":"r/$it.dmg"}}""" } ?: ""}
          ${if (release != null && beta != null) "," else ""}
          ${beta?.let { """"beta": {"windows": {"version":"$it","url":"b/$it.msi"}, "macos": {"version":"$it","url":"b/$it.dmg"}}""" } ?: ""}
        }
    """.trimIndent()

    @Test
    fun versionComparisonIsNumericNotLexical() {
        assertTrue(isNewerVersion("1.10.0", "1.9.9"))
        assertTrue(isNewerVersion("2.0.0", "1.99.99"))
        assertTrue(isNewerVersion("1.4.3", "1.4.2"))
        assertFalse(isNewerVersion("1.4.2", "1.4.2"))
        assertFalse(isNewerVersion("1.4.1", "1.4.2"))
        assertFalse(isNewerVersion("garbage", "1.4.2"))
    }

    @Test
    fun currentVersionMayCarryBuildSuffix() {
        assertTrue(isNewerVersion("1.4.3", "1.4.2-123"))
        assertFalse(isNewerVersion("1.4.2", "1.4.2.456"))
    }

    @Test
    fun releaseChannelIgnoresBeta() {
        val entry = pickUpdateEntry(latest("1.4.2", "1.5.0"), beta = false, os = "windows")
        assertEquals(UpdateEntry("1.4.2", "r/1.4.2.msi"), entry)
    }

    @Test
    fun betaChannelPicksNewerBeta() {
        val entry = pickUpdateEntry(latest("1.4.2", "1.5.0"), beta = true, os = "macos")
        assertEquals(UpdateEntry("1.5.0", "b/1.5.0.dmg"), entry)
    }

    @Test
    fun betaChannelFallsBackToReleaseWhenReleaseIsNewer() {
        val entry = pickUpdateEntry(latest("1.10.0", "1.9.0"), beta = true, os = "windows")
        assertEquals(UpdateEntry("1.10.0", "r/1.10.0.msi"), entry)
    }

    @Test
    fun missingSlotsAreHandled() {
        assertEquals(UpdateEntry("1.4.2", "r/1.4.2.msi"), pickUpdateEntry(latest("1.4.2", null), beta = true, os = "windows"))
        assertNull(pickUpdateEntry(latest(null, "1.5.0"), beta = false, os = "windows"))
        assertEquals(UpdateEntry("1.5.0", "b/1.5.0.msi"), pickUpdateEntry(latest(null, "1.5.0"), beta = true, os = "windows"))
        assertNull(pickUpdateEntry("{}", beta = true, os = "windows"))
        assertNull(pickUpdateEntry("not json", beta = true, os = "windows"))
    }
}
