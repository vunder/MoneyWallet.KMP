package ru.alexeystarchikov.moneywallet

import platform.Foundation.NSUserDefaults
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class IOSPlatformUnitTest {
    private val platform = IOSPlatform()

    @AfterTest
    fun tearDown() {
        NSUserDefaults.standardUserDefaults.removeObjectForKey(LANGUAGES_KEY)
    }

    @Test
    fun `first day of week should respect the region of the preferred language`() {
        setPreferredLanguage("en-GB")

        assertEquals("GB", platform.country)
        assertEquals(1, platform.firstDayOfWeek, "Week starts on Monday in the UK")
    }

    @Test
    fun `Sunday should be 7 like on other platforms`() {
        setPreferredLanguage("en-US")

        assertEquals(7, platform.firstDayOfWeek)
        assertEquals(7, platform.getFirstDayOfWeek("en-US"))
    }

    private fun setPreferredLanguage(value: String) {
        NSUserDefaults.standardUserDefaults.setObject(listOf(value), LANGUAGES_KEY)
    }

    private companion object {
        const val LANGUAGES_KEY = "AppleLanguages"
    }
}
