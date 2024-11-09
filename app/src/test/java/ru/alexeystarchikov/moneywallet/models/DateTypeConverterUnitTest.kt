package ru.alexeystarchikov.moneywallet.models

import kotlinx.datetime.LocalDateTime
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

class DateTypeConverterUnitTest {
    @Test
    fun `toDate should convert`() {
        val result = DateTypeConverter.toDate("2002-12-03 17:50:31")
        Assertions.assertEquals(LocalDateTime(2002, 12, 3, 17, 50, 31), result)
    }

    @Test
    fun `toString should convert`() {
        val result = DateTypeConverter.toString(LocalDateTime(2002, 12, 3, 17, 50, 31))
        Assertions.assertEquals("2002-12-03 17:50:31", result)
    }
}