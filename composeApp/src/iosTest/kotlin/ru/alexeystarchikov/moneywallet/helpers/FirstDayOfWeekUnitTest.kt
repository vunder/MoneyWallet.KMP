package ru.alexeystarchikov.moneywallet.helpers

import platform.Foundation.NSUserDefaults
import ru.alexeystarchikov.moneywallet.currentPlatform
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FirstDayOfWeekUnitTest {
    @AfterTest
    fun tearDown() {
        NSUserDefaults.standardUserDefaults.removeObjectForKey(LANGUAGES_KEY)
    }

    @Test
    fun `first day of week should respect the region of the preferred language`() {
        setPreferredLanguage("en-GB")

        assertEquals("GB", currentPlatform.country)
        assertEquals(1, currentPlatform.firstDayOfWeek, "Week starts on Monday in the UK")
    }

    private fun setPreferredLanguage(value: String) {
        NSUserDefaults.standardUserDefaults.setObject(listOf(value), LANGUAGES_KEY)
    }

    private companion object {
        const val LANGUAGES_KEY = "AppleLanguages"
    }
}
