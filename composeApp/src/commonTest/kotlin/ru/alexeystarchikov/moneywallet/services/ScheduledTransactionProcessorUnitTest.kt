package ru.alexeystarchikov.moneywallet.services

import dev.mokkery.MockMode
import dev.mokkery.mock
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScheduledTransactionProcessorUnitTest {
    private val processor = ScheduledTransactionProcessor(
        database = mock(MockMode.autofill),
        memoProcessor = mock(MockMode.autofill),
        calculateInterestUseCase = mock(MockMode.autofill),
        widgetHelper = mock(MockMode.autofill),
        notifier = mock(MockMode.autofill),
        permissionsController = mock(MockMode.autofill),
        platform = mock(MockMode.autofill),
        transactionPreferences = mock(MockMode.autofill),
    )

    private fun at(hour: Int, minute: Int, day: Int = 17) = LocalDateTime(2026, 11, day, hour, minute)

    // One expired transaction: best times are 9, 12, 15, 18, 21 (±30 min).
    private fun isTime(now: LocalDateTime, lastRun: LocalDateTime) =
        processor.isTimeForScheduledNotification(1, 0, 0, now, lastRun)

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

    @Test
    fun `no repeat reminder within an hour of the last one`() {
        assertFalse(isTime(now = at(12, 20), lastRun = at(12, 0)))
    }

    @Test
    fun `reminder allowed when last run was more than an hour ago`() {
        assertTrue(isTime(now = at(12, 0), lastRun = at(10, 0)))
    }

    @Test
    fun `same time on the previous day does not block today's reminder`() {
        assertTrue(isTime(now = at(12, 20), lastRun = at(12, 0, day = 16)))
    }
}
