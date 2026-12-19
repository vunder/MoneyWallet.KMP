package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDate
import java.util.TimeZone
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Material3 DatePicker exchanges dates as UTC midnight milliseconds, whatever the device time zone is. */
class LocalDateEpochMillisecondsTest {
    private val originalTimeZone = TimeZone.getDefault()
    private val date = LocalDate(2026, 5, 18)
    private val utcMidnight = 1_779_062_400_000L

    @AfterTest
    fun restoreTimeZone() = TimeZone.setDefault(originalTimeZone)

    @Test
    fun utcMidnightIsDecodedToSameDateInAnyTimeZone() = forEachTimeZone { zone ->
        assertEquals(date, LocalDate.fromEpochMilliseconds(utcMidnight), zone)
    }

    @Test
    fun dateIsEncodedAsUtcMidnightInAnyTimeZone() = forEachTimeZone { zone ->
        assertEquals(utcMidnight, date.toEpochMilliseconds(), zone)
    }

    private fun forEachTimeZone(check: (String) -> Unit) =
        listOf("UTC", "Europe/Prague", "America/New_York", "Pacific/Kiritimati").forEach { zone ->
            TimeZone.setDefault(TimeZone.getTimeZone(zone))
            check(zone)
        }
}
