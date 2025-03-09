package ru.alexeystarchikov.moneywallet.models

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class DateTypeConverterUnitTest {
    @Test
    fun `toDate should convert`() {
        val result = DateTypeConverter.toDate("2002-12-03 17:50:31")
        assertEquals(LocalDateTime(2002, 12, 3, 17, 50, 31), result)
    }

    @Test
    fun `toString should convert`() {
        val result = DateTypeConverter.toString(LocalDateTime(2002, 12, 3, 17, 50, 31))
        assertEquals("2002-12-03 17:50:31", result)
    }
}