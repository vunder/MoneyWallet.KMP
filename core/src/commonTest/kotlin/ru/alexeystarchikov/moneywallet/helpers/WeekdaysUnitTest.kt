package ru.alexeystarchikov.moneywallet.helpers

import kotlin.test.Test
import kotlin.test.assertEquals

class WeekdaysUnitTest {
    @Test
    fun normalizeWeekdayReadsLegacySunday() {
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6, 0), (0..7).map(::normalizeWeekday))
    }

    @Test
    fun weekdaysStartFromFirstDayOfWeek() {
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 0), weekdaysFrom(1))
        assertEquals(listOf(6, 0, 1, 2, 3, 4, 5), weekdaysFrom(6))
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6), weekdaysFrom(7))
        assertEquals(weekdaysFrom(7), weekdaysFrom(0))
    }

    @Test
    fun weekdayNameUsesMondayFirstNames() {
        val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        assertEquals(
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
            (0..7).map(names::weekdayName)
        )
    }
}
