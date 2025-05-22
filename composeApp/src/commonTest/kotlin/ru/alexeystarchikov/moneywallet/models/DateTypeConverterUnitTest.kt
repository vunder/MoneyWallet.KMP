package ru.alexeystarchikov.moneywallet.models

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DateTypeConverterUnitTest {
    @Test
    fun `toDate should convert`() {
        val result = DateTypeConverter.toDate("2002-12-03 17:50:31")
        assertEquals(LocalDateTime(2002, 12, 3, 17, 50, 31), result)
    }

    @Test
    fun `toDate should return null`() {
        listOf(null, "", " ", "\t").forEach { value ->
            val result = DateTypeConverter.toDate(value)
            assertNull(result)
        }
    }

    @Test
    fun `toString should convert`() {
        val result = DateTypeConverter.toString(LocalDateTime(2002, 12, 3, 17, 50, 31))
        assertEquals("2002-12-03 17:50:31", result)
    }

    @Test
    fun `toNullableString should convert`() {
        val result = DateTypeConverter.toNullableString(LocalDateTime(2002, 12, 3, 17, 50, 31))
        assertEquals("2002-12-03 17:50:31", result)
    }

    @Test
    fun `toNullableString should return null`() {
        val result = DateTypeConverter.toNullableString(null)
        assertNull(result)
    }
}