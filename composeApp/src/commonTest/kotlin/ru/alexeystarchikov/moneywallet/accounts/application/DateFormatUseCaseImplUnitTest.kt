package ru.alexeystarchikov.moneywallet.accounts.application

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class DateFormatUseCaseImplUnitTest {
    private val sut = DateFormatUseCaseImpl()

    @Test
    fun `invoke should format LocalDateTime to ISO date string`() {
        val input = LocalDateTime(2024, 6, 15, 14, 30, 45)
        val result = sut(input)
        assertEquals("2024-06-15", result.text)
    }

    @Test
    fun `invoke should preserve date component and ignore time`() {
        val input = LocalDateTime(2025, 12, 31, 23, 59, 59)
        val result = sut(input)
        assertEquals("2025-12-31", result.text)
    }

    @Test
    fun `invoke should handle January dates`() {
        val input = LocalDateTime(2024, 1, 1, 0, 0, 0)
        val result = sut(input)
        assertEquals("2024-01-01", result.text)
    }

    @Test
    fun `invoke should return FormattedDate object`() {
        val input = LocalDateTime(2023, 7, 20, 10, 15, 30)
        val result = sut(input)
        assertNotNull(result)
        assertNotNull(result.text)
    }

    @Test
    fun `invoke should format single digit month and day with leading zero`() {
        val input = LocalDateTime(2024, 3, 5, 12, 0, 0)
        val result = sut(input)
        assertEquals("2024-03-05", result.text)
    }
}
