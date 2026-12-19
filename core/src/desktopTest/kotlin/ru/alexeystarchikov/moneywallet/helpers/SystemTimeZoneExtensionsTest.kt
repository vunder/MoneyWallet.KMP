package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import java.util.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class SystemTimeZoneExtensionsTest {
    private val originalTimeZone = TimeZone.getDefault()

    @BeforeTest
    fun setTimeZone() = TimeZone.setDefault(TimeZone.getTimeZone("Europe/Prague"))

    @AfterTest
    fun restoreTimeZone() = TimeZone.setDefault(originalTimeZone)

    @Test
    fun systemTimeZoneFollowsDeviceSetting() {
        assertEquals("Europe/Prague", systemTimeZone().id)
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        assertEquals("America/New_York", systemTimeZone().id)
    }

    @Test
    fun localDateTimeConvertsToInstantAndBack() {
        val local = LocalDateTime(2026, 5, 18, 15, 38)
        val instant = Instant.parse("2026-05-18T13:38:00Z")

        assertEquals(instant, local.toSystemInstant())
        assertEquals(instant.toEpochMilliseconds(), local.toEpochMilliseconds())
        assertEquals(local, instant.toSystemLocalDateTime())
    }

    @Test
    fun nonexistentTimeIsShiftedForwardByTheGap() =
        assertEquals(
            Instant.parse("2026-03-29T01:30:00Z"),
            LocalDateTime(2026, 3, 29, 2, 30).toSystemInstant()
        )

    @Test
    fun ambiguousTimeResolvesToTheFirstOccurrence() =
        assertEquals(
            Instant.parse("2026-10-25T00:30:00Z"),
            LocalDateTime(2026, 10, 25, 2, 30).toSystemInstant()
        )
}
