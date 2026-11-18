package ru.alexeystarchikov.moneywallet.services

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ScheduledTransactionProcessorUnitTest {

    @Test
    fun `tax is dated one second after interest`() {
        assertEquals(
            LocalDateTime(2026, 3, 31, 10, 0, 1),
            taxDateAfter(LocalDateTime(2026, 3, 31, 10, 0, 0))
        )
    }

    @Test
    fun `tax after interest at 23-59-59 rolls over to next day`() {
        assertEquals(
            LocalDateTime(2026, 4, 1, 0, 0, 0),
            taxDateAfter(LocalDateTime(2026, 3, 31, 23, 59, 59))
        )
    }
}
