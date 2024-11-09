package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

class LocalDateTimeExtensionsUnitTests {
    @Test
    fun `LocalDate_daysInMonth in Jan`() {
        val result = LocalDate(2024, 1, 10).daysInMonth()

        Assertions.assertEquals(31, result)
    }

    @Test
    fun `LocalDate_daysInMonth in Feb`() {
        val result = LocalDate(2023, 2, 1).daysInMonth()

        Assertions.assertEquals(28, result)
    }

    @Test
    fun `LocalDate_daysInMonth in Feb long`() {
        val result = LocalDate(2024, 2, 1).daysInMonth()

        Assertions.assertEquals(29, result)
    }

    @Test
    fun `LocalDate_daysInMonth in April`() {
        val result = LocalDate(2024, 4, 10).daysInMonth()

        Assertions.assertEquals(30, result)
    }

    @Test
    fun `backToMonth should return prev year if desired month is ahead`() {
        val now = LocalDate(2023, 10, 1)
        val result = now.backToMonth(12)

        Assertions.assertEquals("2022-12-01", result.toString())
    }

    @Test
    fun `backToMonth should return current month if desired month is the same as current`() {
        val now = LocalDate(2023, 10, 1)
        val result = now.backToMonth(10)

        Assertions.assertEquals("2023-10-01", result.toString())
    }

    @Test
    fun `backToMonth should return current year if desired month is behind`() {
        val now = LocalDate(2023, 10, 1)
        val result = now.backToMonth(6)

        Assertions.assertEquals("2023-06-01", result.toString())
    }

    @Test
    fun `backToMonth should return current Jan for Dec`() {
        val now = LocalDate(2023, 12, 1)
        val result = now.backToMonth(1)

        Assertions.assertEquals("2023-01-01", result.toString())
    }

    @Test
    fun `backToMonth should return prev Jul for Jun`() {
        val now = LocalDate(2023, 6, 1)
        val result = now.backToMonth(7)

        Assertions.assertEquals("2022-07-01", result.toString())
    }

    @Test
    fun `backToMonth should return prev Dec for Jan`() {
        val now = LocalDate(2023, 1, 1)
        val result = now.backToMonth(12)

        Assertions.assertEquals("2022-12-01", result.toString())
    }
}