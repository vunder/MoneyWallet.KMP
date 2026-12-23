package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class LocalDateTimeExtensionsUnitTests {
    @Test
    fun `LocalDate_daysInMonth in Jan`() {
        val result = LocalDate(2024, 1, 10).daysInMonth()

        assertEquals(31, result)
    }

    @Test
    fun `LocalDate_daysInMonth in Feb`() {
        val result = LocalDate(2023, 2, 1).daysInMonth()

        assertEquals(28, result)
    }

    @Test
    fun `LocalDate_daysInMonth in Feb long`() {
        val result = LocalDate(2024, 2, 1).daysInMonth()

        assertEquals(29, result)
    }

    @Test
    fun `LocalDate_daysInMonth in April`() {
        val result = LocalDate(2024, 4, 10).daysInMonth()

        assertEquals(30, result)
    }

    @Test
    fun `backToMonth should return prev year if desired month is ahead`() {
        val now = LocalDate(2023, 10, 1)
        val result = now.backToMonth(12)

        assertEquals("2022-12-01", result.toString())
    }

    @Test
    fun `backToMonth should return current month if desired month is the same as current`() {
        val now = LocalDate(2023, 10, 1)
        val result = now.backToMonth(10)

        assertEquals("2023-10-01", result.toString())
    }

    @Test
    fun `backToMonth should return current year if desired month is behind`() {
        val now = LocalDate(2023, 10, 1)
        val result = now.backToMonth(6)

        assertEquals("2023-06-01", result.toString())
    }

    @Test
    fun `backToMonth should return current Jan for Dec`() {
        val now = LocalDate(2023, 12, 1)
        val result = now.backToMonth(1)

        assertEquals("2023-01-01", result.toString())
    }

    @Test
    fun `backToMonth should return prev Jul for Jun`() {
        val now = LocalDate(2023, 6, 1)
        val result = now.backToMonth(7)

        assertEquals("2022-07-01", result.toString())
    }

    @Test
    fun `backToMonth should return prev Dec for Jan`() {
        val now = LocalDate(2023, 1, 1)
        val result = now.backToMonth(12)

        assertEquals("2022-12-01", result.toString())
    }

    @Test
    fun `backToMonth should consider days in month`() {
        listOf(
            Triple(LocalDate(2025, 8, 31), 4, "2025-04-30"),
            Triple(LocalDate(2025, 9, 30), 2, "2025-02-28")
        ).forEach { (now, month, expected) ->
            val result = now.backToMonth(month)

            assertEquals(expected, result.toString())
        }
    }

    @Test
    fun `startOfWeek for Sunday-first week`() {
        // 20 December 2026 is Sunday
        assertEquals(LocalDate(2026, 12, 13), LocalDate(2026, 12, 19).startOfWeek(7))
        (20..26).forEach { day ->
            assertEquals(LocalDate(2026, 12, 20), LocalDate(2026, 12, day).startOfWeek(7), "$day")
        }
        assertEquals(LocalDate(2026, 12, 27), LocalDate(2026, 12, 27).startOfWeek(7))
    }

    @Test
    fun `startOfWeek for Monday-first week`() {
        assertEquals(LocalDate(2026, 12, 14), LocalDate(2026, 12, 20).startOfWeek(1))
        (21..27).forEach { day ->
            assertEquals(LocalDate(2026, 12, 21), LocalDate(2026, 12, day).startOfWeek(1), "$day")
        }
        assertEquals(LocalDate(2026, 12, 28), LocalDate(2026, 12, 28).startOfWeek(1))
    }

    @Test
    fun `startOfWeek for Saturday-first week`() {
        assertEquals(LocalDate(2026, 12, 12), LocalDate(2026, 12, 18).startOfWeek(6))
        (19..25).forEach { day ->
            assertEquals(LocalDate(2026, 12, 19), LocalDate(2026, 12, day).startOfWeek(6), "$day")
        }
    }

    @Test
    fun `startOfWeek crosses month and year boundaries`() {
        // 1 January 2027 is Friday
        assertEquals(LocalDate(2026, 12, 27), LocalDate(2027, 1, 1).startOfWeek(7))
        assertEquals(LocalDate(2026, 12, 28), LocalDate(2027, 1, 1).startOfWeek(1))
    }

    @Test
    fun `startOfWeek accepts 0 as Sunday`() {
        // Platform.ios returns 0 for Sunday
        (20..26).forEach { day ->
            assertEquals(LocalDate(2026, 12, 20), LocalDate(2026, 12, day).startOfWeek(0), "$day")
        }
    }
}
